package com.termkeys.ime;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.SparseArray;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public final class TermKeyboardView extends View {

    public interface Listener {
        void onAction(KeySpec.Action action, int activeMetaState);
        void onTrackpadMove(int direction); // -1 left, +1 right
        void onDeleteWord();
        void onLayerChanged(KeyboardLayouts.Layer newLayer);
    }

    public enum ModState {
        OFF,
        ONE_SHOT,
        LOCKED
    }

    private static final long DOUBLE_TAP_MS = 380L;
    private static final long LONG_PRESS_MS = 360L;
    private static final long REPEAT_INITIAL_MS = 320L;
    private static final long REPEAT_INTERVAL_MS = 48L;

    private static final class PointerState {
        final int pointerId;
        final KeySpec key;
        final float startX;
        final float startY;
        float curX;
        float curY;
        boolean swipeUp;
        boolean trackpadMode;
        float trackpadLastX;
        boolean backspaceSwipeLeft;
        boolean longPressTriggered;
        boolean repeatTriggered;
        boolean usedAsChord;
        final ModState modStateBeforeDown;
        Runnable pendingRunnable;

        PointerState(int pointerId, KeySpec key, float x, float y, ModState modBefore) {
            this.pointerId = pointerId;
            this.key = key;
            this.startX = x;
            this.startY = y;
            this.curX = x;
            this.curY = y;
            this.trackpadLastX = x;
            this.modStateBeforeDown = modBefore;
        }
    }

    private final Listener listener;
    private final KeyboardPrefs prefs;
    private final Vibrator vibrator;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SparseArray<PointerState> activePointers = new SparseArray<>();

    private KeyboardTheme theme = KeyboardTheme.TOKYO_NIGHT;
    private KeyboardLayouts.Layer currentLayer = KeyboardLayouts.Layer.ABC;
    private List<KeyboardLayouts.Row> rows = new ArrayList<>();

    private ModState shiftState = ModState.OFF;
    private ModState ctrlState = ModState.OFF;
    private ModState altState = ModState.OFF;
    private long lastShiftTapMs = 0L;
    private long lastCtrlTapMs = 0L;
    private long lastAltTapMs = 0L;

    private int systemBottomInsetPx = 0;

    // Paints
    private final Paint bgPaint = new Paint();
    private final Paint keyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint indicatorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint primaryTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint subTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint popupBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint popupBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint popupTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final RectF tempRect = new RectF();
    private final float density;

    public TermKeyboardView(Context context, KeyboardPrefs prefs, Listener listener) {
        super(context);
        this.prefs = prefs;
        this.listener = listener;
        this.density = context.getResources().getDisplayMetrics().density;
        this.vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);

        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Math.max(1f, density * 0.85f));

        popupBorderPaint.setStyle(Paint.Style.STROKE);
        popupBorderPaint.setStrokeWidth(Math.max(1.5f, density * 1.4f));

        primaryTextPaint.setTextAlign(Paint.Align.CENTER);
        primaryTextPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));

        subTextPaint.setTextAlign(Paint.Align.RIGHT);
        subTextPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL));

        popupTextPaint.setTextAlign(Paint.Align.CENTER);
        popupTextPaint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));

        reloadPreferences();
    }

    public void reloadPreferences() {
        this.theme = KeyboardTheme.byId(prefs.getThemeId());
        rebuildRows();
        if (getWidth() > 0 && getHeight() > 0) {
            layoutKeys(getWidth(), getHeight());
        }
        requestLayout();
        invalidate();
    }

    public void ensureLayout() {
        if (rows.isEmpty()) {
            rebuildRows();
        }
        if (getWidth() > 0 && getHeight() > 0) {
            layoutKeys(getWidth(), getHeight());
        }
        requestLayout();
        invalidate();
    }

    public void setLayer(KeyboardLayouts.Layer layer) {
        if (this.currentLayer != layer) {
            this.currentLayer = layer;
            clearAllPointers();
            rebuildRows();
            layoutKeys(getWidth(), getHeight());
            invalidate();
            if (listener != null) {
                listener.onLayerChanged(layer);
            }
        }
    }

    public KeyboardLayouts.Layer getLayer() {
        return currentLayer;
    }

    public void toggleMacroBar() {
        prefs.setMacroBarEnabled(!prefs.isMacroBarEnabled());
        rebuildRows();
        if (getWidth() > 0 && getHeight() > 0) {
            layoutKeys(getWidth(), getHeight());
        }
        requestLayout();
        invalidate();
    }

    public void setSystemBottomInset(int bottomInsetPx) {
        if (this.systemBottomInsetPx != bottomInsetPx) {
            this.systemBottomInsetPx = Math.max(0, bottomInsetPx);
            requestLayout();
            invalidate();
        }
    }

    public void resetTransientState() {
        clearAllPointers();
        if (shiftState == ModState.ONE_SHOT) shiftState = ModState.OFF;
        if (ctrlState == ModState.ONE_SHOT) ctrlState = ModState.OFF;
        if (altState == ModState.ONE_SHOT) altState = ModState.OFF;
        invalidate();
    }

    private void rebuildRows() {
        rows = KeyboardLayouts.buildLayout(
                currentLayer,
                prefs.getTopRowMode(),
                prefs.isNumberRowEnabled(),
                prefs.isMacroBarEnabled(),
                prefs.getMacrosList()
        );
    }

    private float dp(float v) {
        return v * density;
    }

    private float baseRowHeightPx() {
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        float baseDp = landscape ? 37f : 47f;
        return dp(baseDp * (prefs.getHeightPercent() / 100f));
    }

    private int totalBottomPaddingPx() {
        return systemBottomInsetPx + Math.round(dp(prefs.getBottomPadDp()));
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        if (width <= 0) {
            width = getResources().getDisplayMetrics().widthPixels;
        }
        float rowH = baseRowHeightPx();
        float totalH = dp(6f) + totalBottomPaddingPx();
        for (KeyboardLayouts.Row row : rows) {
            totalH += rowH * row.heightWeight;
        }
        setMeasuredDimension(width, Math.round(totalH));
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        layoutKeys(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        layoutKeys(right - left, bottom - top);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (getWidth() > 0 && getHeight() > 0) {
            layoutKeys(getWidth(), getHeight());
        }
        requestLayout();
        invalidate();
    }

    private void layoutKeys(int width, int height) {
        if (width <= 0 || rows.isEmpty()) return;

        float rowH = baseRowHeightPx();
        float sidePad = dp(3f);
        float topY = dp(3f);

        for (KeyboardLayouts.Row row : rows) {
            float rh = rowH * row.heightWeight;
            float totalWeight = 0f;
            for (KeySpec k : row.keys) {
                totalWeight += k.weight;
            }
            float usableW = width - sidePad * 2f;
            float x = sidePad;
            float gapX = dp(row.isStrip ? 2.0f : 2.6f);
            float gapY = dp(row.isStrip ? 2.2f : 3.0f);

            for (KeySpec k : row.keys) {
                float kw = usableW * (k.weight / totalWeight);
                k.bounds.set(x + gapX, topY + gapY, x + kw - gapX, topY + rh - gapY);
                x += kw;
            }
            topY += rh;
        }
    }

    private boolean isModHeld(KeySpec.ActionType modType) {
        for (int i = 0; i < activePointers.size(); i++) {
            PointerState ps = activePointers.valueAt(i);
            if (ps.key.primary.type == modType && !ps.swipeUp) {
                return true;
            }
        }
        return false;
    }

    private boolean isShiftActive() {
        return shiftState != ModState.OFF || isModHeld(KeySpec.ActionType.MOD_SHIFT);
    }

    private boolean isCtrlActive() {
        return ctrlState != ModState.OFF || isModHeld(KeySpec.ActionType.MOD_CTRL);
    }

    private boolean isAltActive() {
        return altState != ModState.OFF || isModHeld(KeySpec.ActionType.MOD_ALT);
    }

    private int computeMetaState() {
        int meta = 0;
        if (isShiftActive()) {
            meta |= KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
        }
        if (isCtrlActive()) {
            meta |= KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
        }
        if (isAltActive()) {
            meta |= KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON;
        }
        return meta;
    }

    private void markHeldModifiersUsedAsChord() {
        for (int i = 0; i < activePointers.size(); i++) {
            PointerState ps = activePointers.valueAt(i);
            KeySpec.ActionType t = ps.key.primary.type;
            if (t == KeySpec.ActionType.MOD_SHIFT
                    || t == KeySpec.ActionType.MOD_CTRL
                    || t == KeySpec.ActionType.MOD_ALT) {
                ps.usedAsChord = true;
            }
        }
    }

    private void consumeOneShotModifiers() {
        if (shiftState == ModState.ONE_SHOT) shiftState = ModState.OFF;
        if (ctrlState == ModState.ONE_SHOT) ctrlState = ModState.OFF;
        if (altState == ModState.ONE_SHOT) altState = ModState.OFF;
    }

    private KeySpec findKeyAt(float x, float y) {
        KeySpec nearest = null;
        float bestDistSq = Float.MAX_VALUE;
        for (KeyboardLayouts.Row row : rows) {
            for (KeySpec k : row.keys) {
                if (k.bounds.contains(x, y)) {
                    return k;
                }
                // Check nearest within small gap tolerance so taps between keys still register
                float cx = Math.max(k.bounds.left, Math.min(x, k.bounds.right));
                float cy = Math.max(k.bounds.top, Math.min(y, k.bounds.bottom));
                float dx = x - cx;
                float dy = y - cy;
                float d2 = dx * dx + dy * dy;
                if (d2 < bestDistSq) {
                    bestDistSq = d2;
                    nearest = k;
                }
            }
        }
        float maxSnap = dp(10f);
        return bestDistSq <= (maxSnap * maxSnap) ? nearest : null;
    }

    private boolean isKeyPressed(KeySpec key) {
        for (int i = 0; i < activePointers.size(); i++) {
            if (activePointers.valueAt(i).key == key) {
                return true;
            }
        }
        return false;
    }

    private void performHaptic(boolean strong) {
        int ms = prefs.getHapticMs();
        if (ms <= 0 || vibrator == null || !vibrator.hasVibrator()) return;
        int dur = strong ? Math.min(45, ms + 8) : ms;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(dur, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                vibrator.vibrate(dur);
            }
        } catch (Throwable ignored) {
        }
    }

    private void clearAllPointers() {
        for (int i = 0; i < activePointers.size(); i++) {
            PointerState ps = activePointers.valueAt(i);
            if (ps.pendingRunnable != null) {
                handler.removeCallbacks(ps.pendingRunnable);
            }
        }
        activePointers.clear();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        int pointerId = event.getPointerId(index);

        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                float x = event.getX(index);
                float y = event.getY(index);
                KeySpec key = findKeyAt(x, y);
                if (key != null) {
                    ModState modBefore = getModStateForKey(key);
                    PointerState ps = new PointerState(pointerId, key, x, y, modBefore);
                    activePointers.put(pointerId, ps);
                    performHaptic(false);
                    scheduleHoldAction(ps);
                    invalidate();
                }
                return true;
            }

            case MotionEvent.ACTION_MOVE: {
                boolean changed = false;
                float swipeUpDist = dp(22f);
                float trackpadStartDist = dp(16f);
                float trackpadStepDist = dp(15f);
                float bkspSwipeDist = dp(34f);

                for (int i = 0; i < event.getPointerCount(); i++) {
                    int pid = event.getPointerId(i);
                    PointerState ps = activePointers.get(pid);
                    if (ps == null) continue;

                    ps.curX = event.getX(i);
                    ps.curY = event.getY(i);
                    float dx = ps.curX - ps.startX;
                    float dy = ps.curY - ps.startY;

                    // Spacebar cursor trackpad
                    if (ps.key.primary.type == KeySpec.ActionType.SPACE && prefs.isTrackpadEnabled()) {
                        if (!ps.trackpadMode && Math.abs(dx) > trackpadStartDist) {
                            ps.trackpadMode = true;
                            ps.trackpadLastX = ps.curX;
                            cancelPending(ps);
                            performHaptic(false);
                            changed = true;
                        }
                        if (ps.trackpadMode) {
                            float delta = ps.curX - ps.trackpadLastX;
                            while (delta >= trackpadStepDist) {
                                ps.trackpadLastX += trackpadStepDist;
                                delta -= trackpadStepDist;
                                if (listener != null) listener.onTrackpadMove(+1);
                                performHaptic(false);
                            }
                            while (delta <= -trackpadStepDist) {
                                ps.trackpadLastX -= trackpadStepDist;
                                delta += trackpadStepDist;
                                if (listener != null) listener.onTrackpadMove(-1);
                                performHaptic(false);
                            }
                        }
                        continue;
                    }

                    // Backspace swipe-left to delete word (^W)
                    if (ps.key.primary.type == KeySpec.ActionType.BACKSPACE) {
                        boolean swLeft = (-dx > bkspSwipeDist) && (Math.abs(dx) > Math.abs(dy) * 1.2f);
                        if (swLeft != ps.backspaceSwipeLeft) {
                            ps.backspaceSwipeLeft = swLeft;
                            if (swLeft) {
                                cancelPending(ps);
                                performHaptic(true);
                            }
                            changed = true;
                        }
                    }

                    // Swipe-up secondary symbol / action
                    if (prefs.isSwipeUpEnabled() && ps.key.secondary != null && !ps.repeatTriggered) {
                        boolean swUp = (-dy > swipeUpDist) && (-dy > Math.abs(dx) * 0.85f);
                        if (swUp != ps.swipeUp) {
                            ps.swipeUp = swUp;
                            if (swUp) {
                                cancelPending(ps);
                                performHaptic(false);
                            }
                            changed = true;
                        }
                    }
                }
                if (changed) invalidate();
                return true;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                PointerState ps = activePointers.get(pointerId);
                if (ps != null) {
                    cancelPending(ps);
                    activePointers.remove(pointerId);
                    handlePointerRelease(ps);
                    invalidate();
                }
                return true;
            }

            case MotionEvent.ACTION_CANCEL: {
                clearAllPointers();
                invalidate();
                return true;
            }
        }
        return super.onTouchEvent(event);
    }

    private ModState getModStateForKey(KeySpec key) {
        switch (key.primary.type) {
            case MOD_SHIFT: return shiftState;
            case MOD_CTRL: return ctrlState;
            case MOD_ALT: return altState;
            default: return ModState.OFF;
        }
    }

    private void cancelPending(PointerState ps) {
        if (ps.pendingRunnable != null) {
            handler.removeCallbacks(ps.pendingRunnable);
            ps.pendingRunnable = null;
        }
    }

    private void scheduleHoldAction(final PointerState ps) {
        if (ps.key.repeatable) {
            ps.pendingRunnable = new Runnable() {
                @Override
                public void run() {
                    if (activePointers.get(ps.pointerId) != ps) return;
                    if (ps.trackpadMode || ps.backspaceSwipeLeft || ps.swipeUp) return;
                    ps.repeatTriggered = true;
                    fireAction(ps.key.primary);
                    performHaptic(false);
                    handler.postDelayed(this, REPEAT_INTERVAL_MS);
                }
            };
            handler.postDelayed(ps.pendingRunnable, REPEAT_INITIAL_MS);
        } else if (ps.key.primary.type == KeySpec.ActionType.MOD_SHIFT) {
            ps.pendingRunnable = new Runnable() {
                @Override
                public void run() {
                    if (activePointers.get(ps.pointerId) != ps || ps.usedAsChord) return;
                    ps.longPressTriggered = true;
                    shiftState = (shiftState == ModState.LOCKED) ? ModState.OFF : ModState.LOCKED;
                    performHaptic(true);
                    invalidate();
                }
            };
            handler.postDelayed(ps.pendingRunnable, LONG_PRESS_MS);
        } else if (ps.key.secondary != null) {
            ps.pendingRunnable = new Runnable() {
                @Override
                public void run() {
                    if (activePointers.get(ps.pointerId) != ps || ps.usedAsChord) return;
                    if (Math.hypot(ps.curX - ps.startX, ps.curY - ps.startY) > dp(20f)) return;
                    ps.longPressTriggered = true;
                    ps.swipeUp = true;
                    performHaptic(true);
                    invalidate();
                }
            };
            handler.postDelayed(ps.pendingRunnable, LONG_PRESS_MS);
        }
    }

    private void handlePointerRelease(PointerState ps) {
        KeySpec key = ps.key;
        KeySpec.ActionType type = key.primary.type;

        if (ps.trackpadMode) {
            return;
        }
        if (ps.backspaceSwipeLeft) {
            if (listener != null) listener.onDeleteWord();
            return;
        }
        if (ps.repeatTriggered) {
            return;
        }

        // Swipe-up or long-press secondary action
        if (ps.swipeUp && key.secondary != null) {
            fireAction(key.secondary);
            return;
        }

        // Modifier keys
        if (type == KeySpec.ActionType.MOD_SHIFT
                || type == KeySpec.ActionType.MOD_CTRL
                || type == KeySpec.ActionType.MOD_ALT) {
            if (ps.longPressTriggered) {
                return;
            }
            if (ps.usedAsChord) {
                // Held as a physical chord: restore to OFF cleanly
                setModState(type, ModState.OFF);
                return;
            }
            handleModifierTap(type, ps.modStateBeforeDown);
            return;
        }

        // Layer / UI toggle keys
        if (type == KeySpec.ActionType.LAYER_ABC) {
            setLayer(KeyboardLayouts.Layer.ABC);
            return;
        }
        if (type == KeySpec.ActionType.LAYER_SYM) {
            setLayer(KeyboardLayouts.Layer.SYM);
            return;
        }
        if (type == KeySpec.ActionType.LAYER_FN) {
            setLayer(KeyboardLayouts.Layer.FN);
            return;
        }
        if (type == KeySpec.ActionType.TOGGLE_MACROS) {
            toggleMacroBar();
            return;
        }

        fireAction(key.primary);
    }

    private void setModState(KeySpec.ActionType type, ModState state) {
        switch (type) {
            case MOD_SHIFT: shiftState = state; break;
            case MOD_CTRL: ctrlState = state; break;
            case MOD_ALT: altState = state; break;
            default: break;
        }
    }

    private void handleModifierTap(KeySpec.ActionType type, ModState before) {
        long now = System.currentTimeMillis();
        long lastTap;
        switch (type) {
            case MOD_SHIFT: lastTap = lastShiftTapMs; lastShiftTapMs = now; break;
            case MOD_CTRL: lastTap = lastCtrlTapMs; lastCtrlTapMs = now; break;
            case MOD_ALT: lastTap = lastAltTapMs; lastAltTapMs = now; break;
            default: return;
        }

        ModState next;
        if (before == ModState.LOCKED) {
            next = ModState.OFF;
        } else if (before == ModState.ONE_SHOT) {
            if (now - lastTap <= DOUBLE_TAP_MS) {
                next = ModState.LOCKED;
            } else {
                next = ModState.OFF;
            }
        } else {
            next = ModState.ONE_SHOT;
        }
        setModState(type, next);
    }

    private void fireAction(KeySpec.Action action) {
        if (action == null) return;
        int meta = computeMetaState();
        markHeldModifiersUsedAsChord();
        if (listener != null) {
            listener.onAction(action, meta);
        }
        consumeOneShotModifiers();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        // Defensive guard: if rows were rebuilt without a size change, compute bounds immediately
        if (rows.isEmpty()) {
            rebuildRows();
        }
        if (!rows.isEmpty() && !rows.get(0).keys.isEmpty()
                && rows.get(0).keys.get(0).bounds.isEmpty()) {
            layoutKeys(w, h);
        }

        // Main background
        bgPaint.setColor(theme.background);
        canvas.drawRect(0, 0, w, h, bgPaint);

        // Draw subtle strip backdrop for top terminal/macro strips
        float stripBottom = 0f;
        for (KeyboardLayouts.Row row : rows) {
            if (row.isStrip && !row.keys.isEmpty()) {
                stripBottom = Math.max(stripBottom, row.keys.get(0).bounds.bottom + dp(2f));
            }
        }
        if (stripBottom > 0f) {
            bgPaint.setColor(theme.stripBackground);
            canvas.drawRect(0, 0, w, stripBottom, bgPaint);
        }

        float radius = dp(6f);
        boolean shiftOn = isShiftActive();
        boolean swipeHintOn = prefs.isSwipeUpEnabled();

        for (KeyboardLayouts.Row row : rows) {
            for (KeySpec k : row.keys) {
                drawKey(canvas, k, row.isStrip, radius, shiftOn, swipeHintOn);
            }
        }

        // Draw floating key preview popups for pressed keys
        if (prefs.isPopupEnabled()) {
            for (int i = 0; i < activePointers.size(); i++) {
                PointerState ps = activePointers.valueAt(i);
                drawPopup(canvas, ps, shiftOn);
            }
        }
    }

    private void drawKey(Canvas canvas, KeySpec k, boolean isStrip, float radius,
                         boolean shiftOn, boolean swipeHintOn) {
        boolean pressed = isKeyPressed(k);
        ModState modState = getEffectiveModVisualState(k);

        int bg;
        int fg = theme.textPrimary;

        if (modState == ModState.LOCKED) {
            bg = theme.modLockedBg;
            fg = theme.textModActive;
        } else if (modState == ModState.ONE_SHOT) {
            bg = theme.modActiveBg;
            fg = theme.textModActive;
        } else if (k.isAccentStyle) {
            bg = pressed ? theme.accentBgPressed : theme.accentBg;
            fg = theme.textAccent;
        } else if (k.isSpecialStyle || isStrip) {
            bg = pressed ? theme.specialKeyBgPressed : theme.specialKeyBg;
        } else {
            bg = pressed ? theme.keyBgPressed : theme.keyBg;
        }

        float r = isStrip ? dp(4.5f) : radius;
        keyPaint.setColor(bg);
        canvas.drawRoundRect(k.bounds, r, r, keyPaint);

        borderPaint.setColor(theme.keyBorder);
        canvas.drawRoundRect(k.bounds, r, r, borderPaint);

        // Modifier locked indicator bar along bottom of keycap
        if (modState == ModState.LOCKED) {
            indicatorPaint.setColor(fg);
            float pad = k.bounds.width() * 0.26f;
            float barH = dp(2.4f);
            canvas.drawRoundRect(
                    k.bounds.left + pad,
                    k.bounds.bottom - barH - dp(2.5f),
                    k.bounds.right - pad,
                    k.bounds.bottom - dp(2.5f),
                    barH, barH, indicatorPaint
            );
        }

        // Primary label
        String display = k.label;
        if (k.isLetter && shiftOn) {
            display = display.toUpperCase();
        }
        if (k.primary.type == KeySpec.ActionType.SPACE) {
            if (isCtrlActive()) {
                display = "CTRL + SPACE";
            } else if (isAltActive()) {
                display = "ALT + SPACE";
            } else {
                display = prefs.isTrackpadEnabled() ? "◂  space  ▸" : "space";
            }
        }

        float keyH = k.bounds.height();
        float keyW = k.bounds.width();
        float textSize;
        if (k.primary.type == KeySpec.ActionType.SPACE) {
            textSize = Math.min(keyH * 0.30f, dp(12.5f));
        } else if (display.length() == 1) {
            textSize = Math.min(keyH * 0.44f, dp(19f));
        } else if (display.length() <= 3) {
            textSize = Math.min(keyH * 0.34f, keyW * 0.38f);
        } else {
            textSize = Math.min(keyH * 0.28f, keyW * 0.22f);
        }
        textSize = Math.max(dp(9.5f), textSize);

        primaryTextPaint.setTextSize(textSize);
        primaryTextPaint.setColor(k.primary.type == KeySpec.ActionType.SPACE ? theme.textSecondary : fg);

        Paint.FontMetrics fm = primaryTextPaint.getFontMetrics();
        float centerX = k.bounds.centerX();
        float verticalOffset = (swipeHintOn && k.subLabel != null && !isStrip) ? dp(2.2f) : 0f;
        float baselineY = k.bounds.centerY() - (fm.ascent + fm.descent) * 0.5f + verticalOffset;
        canvas.drawText(display, centerX, baselineY, primaryTextPaint);

        // Secondary swipe-up hint in top-right corner
        if (swipeHintOn && k.subLabel != null && k.primary.type != KeySpec.ActionType.SPACE) {
            float subSize = Math.max(dp(7.5f), Math.min(keyH * 0.23f, dp(10f)));
            subTextPaint.setTextSize(subSize);
            subTextPaint.setColor(modState != ModState.OFF ? theme.textModActive : theme.textSecondary);
            Paint.FontMetrics sfm = subTextPaint.getFontMetrics();
            float sx = k.bounds.right - dp(3.5f);
            float sy = k.bounds.top - sfm.ascent + dp(1.5f);
            canvas.drawText(k.subLabel, sx, sy, subTextPaint);
        }
    }

    private ModState getEffectiveModVisualState(KeySpec k) {
        switch (k.primary.type) {
            case MOD_SHIFT:
                if (shiftState == ModState.LOCKED) return ModState.LOCKED;
                return isShiftActive() ? ModState.ONE_SHOT : ModState.OFF;
            case MOD_CTRL:
                if (ctrlState == ModState.LOCKED) return ModState.LOCKED;
                return isCtrlActive() ? ModState.ONE_SHOT : ModState.OFF;
            case MOD_ALT:
                if (altState == ModState.LOCKED) return ModState.LOCKED;
                return isAltActive() ? ModState.ONE_SHOT : ModState.OFF;
            default:
                return ModState.OFF;
        }
    }

    private void drawPopup(Canvas canvas, PointerState ps, boolean shiftOn) {
        KeySpec k = ps.key;
        if (k.primary.type == KeySpec.ActionType.SPACE) {
            if (!ps.trackpadMode) return;
        }
        if (k.primary.type == KeySpec.ActionType.MOD_SHIFT
                || k.primary.type == KeySpec.ActionType.MOD_CTRL
                || k.primary.type == KeySpec.ActionType.MOD_ALT) {
            if (!ps.swipeUp) return;
        }

        String label;
        if (ps.trackpadMode) {
            label = "⇄";
        } else if (ps.backspaceSwipeLeft) {
            label = "^W word";
        } else if (ps.swipeUp && k.subLabel != null) {
            label = k.subLabel;
        } else {
            label = (k.isLetter && shiftOn) ? k.label.toUpperCase() : k.label;
        }

        float popW = Math.max(k.bounds.width() * 1.22f, dp(42f));
        if (label.length() > 3) {
            popW = Math.max(popW, dp(66f));
        }
        float popH = Math.max(k.bounds.height() * 1.15f, dp(42f));

        float cx = k.bounds.centerX();
        float left = Math.max(dp(3f), Math.min(cx - popW * 0.5f, getWidth() - popW - dp(3f)));
        float bottom = k.bounds.top - dp(4f);
        float top = bottom - popH;
        if (top < dp(2f)) {
            top = dp(2f);
            bottom = top + popH;
        }

        tempRect.set(left, top, left + popW, bottom);
        popupBgPaint.setColor(theme.popupBg);
        canvas.drawRoundRect(tempRect, dp(8f), dp(8f), popupBgPaint);

        popupBorderPaint.setColor(ps.swipeUp || ps.backspaceSwipeLeft ? theme.accentBg : theme.popupBorder);
        canvas.drawRoundRect(tempRect, dp(8f), dp(8f), popupBorderPaint);

        float textSize = label.length() <= 2 ? dp(22f) : dp(14f);
        popupTextPaint.setTextSize(textSize);
        popupTextPaint.setColor(theme.textPrimary);
        Paint.FontMetrics fm = popupTextPaint.getFontMetrics();
        float by = tempRect.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(label, tempRect.centerX(), by, popupTextPaint);
    }
}
