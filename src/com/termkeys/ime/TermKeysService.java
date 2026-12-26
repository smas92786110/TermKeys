package com.termkeys.ime;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.inputmethodservice.InputMethodService;
import android.os.Build;
import android.os.SystemClock;
import android.text.InputType;
import android.view.InputDevice;
import android.view.KeyCharacterMap;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;

public final class TermKeysService extends InputMethodService
        implements TermKeyboardView.Listener, SharedPreferences.OnSharedPreferenceChangeListener {

    private KeyboardPrefs prefs;
    private TermKeyboardView keyboardView;
    private FrameLayout rootContainer;

    @Override
    public void onCreate() {
        super.onCreate();
        prefs = new KeyboardPrefs(this);
        prefs.raw().registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onDestroy() {
        if (prefs != null) {
            prefs.raw().unregisterOnSharedPreferenceChangeListener(this);
        }
        super.onDestroy();
    }

    @Override
    public View onCreateInputView() {
        rootContainer = new FrameLayout(this);
        keyboardView = new TermKeyboardView(this, prefs, this);
        rootContainer.addView(keyboardView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT));

        rootContainer.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int bottom = 0;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    android.graphics.Insets nav = insets.getInsets(WindowInsets.Type.navigationBars());
                    bottom = nav.bottom;
                } else {
                    bottom = insets.getSystemWindowInsetBottom();
                }
                if (keyboardView != null) {
                    keyboardView.setSystemBottomInset(bottom);
                }
                return insets;
            }
        });

        applyWindowColors();
        return rootContainer;
    }

    @Override
    public void onStartInputView(EditorInfo info, boolean restarting) {
        super.onStartInputView(info, restarting);
        if (rootContainer != null) {
            rootContainer.setVisibility(View.VISIBLE);
        }
        if (keyboardView != null) {
            keyboardView.setVisibility(View.VISIBLE);
            keyboardView.reloadPreferences();
            keyboardView.resetTransientState();
            keyboardView.ensureLayout();
        }
        applyWindowColors();
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        if (rootContainer != null) {
            rootContainer.setVisibility(View.VISIBLE);
        }
        if (keyboardView != null) {
            keyboardView.setVisibility(View.VISIBLE);
            keyboardView.ensureLayout();
        }
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (keyboardView != null) {
            keyboardView.resetTransientState();
        }
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        // Never cover Termux or code editors with Android's fullscreen extract overlay
        return false;
    }

    @Override
    public boolean onEvaluateInputViewShown() {
        if (prefs != null && prefs.isAlwaysShowWithHardwareKeyboard()) {
            return true;
        }
        return super.onEvaluateInputViewShown();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (keyboardView != null) {
            keyboardView.reloadPreferences();
        }
        applyWindowColors();
    }

    private void applyWindowColors() {
        Window window = getWindow() != null ? getWindow().getWindow() : null;
        if (window == null || prefs == null) return;
        KeyboardTheme theme = KeyboardTheme.byId(prefs.getThemeId());
        try {
            window.setNavigationBarColor(theme.background);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onAction(KeySpec.Action action, int activeMetaState) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null && action.type != KeySpec.ActionType.SWITCH_IME) {
            return;
        }

        int combinedMeta = activeMetaState | action.metaState;

        switch (action.type) {
            case TEXT:
                handleTextAction(ic, action.text, combinedMeta);
                break;
            case KEYCODE:
                sendHardwareKey(ic, action.keyCode, combinedMeta);
                break;
            case SPACE:
                handleSpaceAction(ic, combinedMeta);
                break;
            case BACKSPACE:
                sendHardwareKey(ic, KeyEvent.KEYCODE_DEL, combinedMeta);
                break;
            case ENTER:
                handleEnterAction(ic, combinedMeta);
                break;
            case PASTE:
                handlePaste(ic);
                break;
            case SWITCH_IME:
                showImePicker();
                break;
            default:
                break;
        }
    }

    @Override
    public void onTrackpadMove(int direction) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        int code = direction < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        sendHardwareKey(ic, code, 0);
    }

    @Override
    public void onDeleteWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (isTerminalEditor(getCurrentInputEditorInfo())) {
            // Standard bash / zsh / vim / readline delete-previous-word
            sendHardwareKey(ic, KeyEvent.KEYCODE_W,
                    KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON);
            return;
        }
        CharSequence before = ic.getTextBeforeCursor(64, 0);
        if (before == null || before.length() == 0) {
            sendHardwareKey(ic, KeyEvent.KEYCODE_DEL, 0);
            return;
        }
        int len = before.length();
        int del = 0;
        while (del < len && Character.isWhitespace(before.charAt(len - 1 - del))) {
            del++;
        }
        while (del < len && !Character.isWhitespace(before.charAt(len - 1 - del))) {
            del++;
        }
        if (del > 0) {
            ic.deleteSurroundingText(del, 0);
        }
    }

    @Override
    public void onLayerChanged(KeyboardLayouts.Layer newLayer) {
        // Hook available for future status feedback
    }

    private void handleSpaceAction(InputConnection ic, int meta) {
        boolean hasCtrlOrAlt = (meta & (KeyEvent.META_CTRL_ON | KeyEvent.META_ALT_ON)) != 0;
        if (hasCtrlOrAlt) {
            sendHardwareKey(ic, KeyEvent.KEYCODE_SPACE, meta);
        } else {
            ic.commitText(" ", 1);
        }
    }

    private void handleEnterAction(InputConnection ic, int meta) {
        EditorInfo info = getCurrentInputEditorInfo();
        boolean hasModifier = (meta & (KeyEvent.META_CTRL_ON | KeyEvent.META_ALT_ON | KeyEvent.META_SHIFT_ON)) != 0;

        if (!hasModifier && !isTerminalEditor(info) && info != null) {
            int imeAction = info.imeOptions & EditorInfo.IME_MASK_ACTION;
            boolean noEnterAction = (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0;
            boolean isMultiLine = (info.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
            if (!noEnterAction && !isMultiLine
                    && (imeAction == EditorInfo.IME_ACTION_GO
                    || imeAction == EditorInfo.IME_ACTION_SEARCH
                    || imeAction == EditorInfo.IME_ACTION_SEND
                    || imeAction == EditorInfo.IME_ACTION_NEXT
                    || imeAction == EditorInfo.IME_ACTION_DONE)) {
                ic.performEditorAction(imeAction);
                return;
            }
        }
        sendHardwareKey(ic, KeyEvent.KEYCODE_ENTER, meta);
    }

    private void handleTextAction(InputConnection ic, String text, int meta) {
        if (text == null || text.isEmpty()) return;

        boolean ctrl = (meta & KeyEvent.META_CTRL_ON) != 0;
        boolean alt = (meta & KeyEvent.META_ALT_ON) != 0;
        boolean shift = (meta & KeyEvent.META_SHIFT_ON) != 0;

        if ((ctrl || alt) && text.length() == 1) {
            char c = text.charAt(0);
            int[] mapped = charToKeyCodeAndShift(c);
            if (mapped != null) {
                int finalMeta = meta | mapped[1];
                sendHardwareKey(ic, mapped[0], finalMeta);
                return;
            }
            // Fallback for Alt + unmapped symbol: send ESC + char
            if (alt && !ctrl) {
                ic.commitText("\u001b" + (shift ? text.toUpperCase() : text), 1);
                return;
            }
        }

        String out = text;
        if (shift && text.length() == 1) {
            out = applyShiftToChar(text.charAt(0));
        }
        ic.commitText(out, 1);
    }

    private void handlePaste(InputConnection ic) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm == null || !cm.hasPrimaryClip()) return;
        ClipData clip = cm.getPrimaryClip();
        if (clip == null || clip.getItemCount() == 0) return;
        CharSequence seq = clip.getItemAt(0).coerceToText(this);
        if (seq != null && seq.length() > 0) {
            ic.commitText(seq.toString(), 1);
        }
    }

    private void showImePicker() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.showInputMethodPicker();
        }
    }

    private boolean isTerminalEditor(EditorInfo info) {
        if (info == null) return true;
        if (info.inputType == InputType.TYPE_NULL) return true;
        String pkg = info.packageName;
        if (pkg != null) {
            String p = pkg.toLowerCase();
            if (p.contains("termux") || p.contains("terminal") || p.contains("ssh")
                    || p.contains("connectbot") || p.contains("juicessh")) {
                return true;
            }
        }
        return false;
    }

    private void sendHardwareKey(InputConnection ic, int keyCode, int metaState) {
        long now = SystemClock.uptimeMillis();
        KeyEvent down = new KeyEvent(
                now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE,
                InputDevice.SOURCE_KEYBOARD
        );
        KeyEvent up = new KeyEvent(
                now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState,
                KeyCharacterMap.VIRTUAL_KEYBOARD, 0,
                KeyEvent.FLAG_SOFT_KEYBOARD | KeyEvent.FLAG_KEEP_TOUCH_MODE,
                InputDevice.SOURCE_KEYBOARD
        );
        ic.sendKeyEvent(down);
        ic.sendKeyEvent(up);
    }

    private static String applyShiftToChar(char c) {
        if (c >= 'a' && c <= 'z') {
            return String.valueOf(Character.toUpperCase(c));
        }
        switch (c) {
            case '1': return "!";
            case '2': return "@";
            case '3': return "#";
            case '4': return "$";
            case '5': return "%";
            case '6': return "^";
            case '7': return "&";
            case '8': return "*";
            case '9': return "(";
            case '0': return ")";
            case '-': return "_";
            case '=': return "+";
            case '[': return "{";
            case ']': return "}";
            case '\\': return "|";
            case ';': return ":";
            case '\'': return "\"";
            case ',': return "<";
            case '.': return ">";
            case '/': return "?";
            case '`': return "~";
            default: return String.valueOf(c);
        }
    }

    /**
     * Maps ASCII character to {keyCode, extraShiftMeta} for hardware KeyEvent dispatch
     * when Ctrl or Alt modifiers are active.
     */
    private static int[] charToKeyCodeAndShift(char c) {
        final int SH = KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;
        if (c >= 'a' && c <= 'z') {
            return new int[]{KeyEvent.KEYCODE_A + (c - 'a'), 0};
        }
        if (c >= 'A' && c <= 'Z') {
            return new int[]{KeyEvent.KEYCODE_A + (c - 'A'), SH};
        }
        if (c >= '0' && c <= '9') {
            return new int[]{KeyEvent.KEYCODE_0 + (c - '0'), 0};
        }
        switch (c) {
            case ' ': return new int[]{KeyEvent.KEYCODE_SPACE, 0};
            case '-': return new int[]{KeyEvent.KEYCODE_MINUS, 0};
            case '_': return new int[]{KeyEvent.KEYCODE_MINUS, SH};
            case '=': return new int[]{KeyEvent.KEYCODE_EQUALS, 0};
            case '+': return new int[]{KeyEvent.KEYCODE_EQUALS, SH};
            case '[': return new int[]{KeyEvent.KEYCODE_LEFT_BRACKET, 0};
            case '{': return new int[]{KeyEvent.KEYCODE_LEFT_BRACKET, SH};
            case ']': return new int[]{KeyEvent.KEYCODE_RIGHT_BRACKET, 0};
            case '}': return new int[]{KeyEvent.KEYCODE_RIGHT_BRACKET, SH};
            case '\\': return new int[]{KeyEvent.KEYCODE_BACKSLASH, 0};
            case '|': return new int[]{KeyEvent.KEYCODE_BACKSLASH, SH};
            case ';': return new int[]{KeyEvent.KEYCODE_SEMICOLON, 0};
            case ':': return new int[]{KeyEvent.KEYCODE_SEMICOLON, SH};
            case '\'': return new int[]{KeyEvent.KEYCODE_APOSTROPHE, 0};
            case '"': return new int[]{KeyEvent.KEYCODE_APOSTROPHE, SH};
            case ',': return new int[]{KeyEvent.KEYCODE_COMMA, 0};
            case '<': return new int[]{KeyEvent.KEYCODE_COMMA, SH};
            case '.': return new int[]{KeyEvent.KEYCODE_PERIOD, 0};
            case '>': return new int[]{KeyEvent.KEYCODE_PERIOD, SH};
            case '/': return new int[]{KeyEvent.KEYCODE_SLASH, 0};
            case '?': return new int[]{KeyEvent.KEYCODE_SLASH, SH};
            case '`': return new int[]{KeyEvent.KEYCODE_GRAVE, 0};
            case '~': return new int[]{KeyEvent.KEYCODE_GRAVE, SH};
            case '!': return new int[]{KeyEvent.KEYCODE_1, SH};
            case '@': return new int[]{KeyEvent.KEYCODE_2, SH};
            case '#': return new int[]{KeyEvent.KEYCODE_3, SH};
            case '$': return new int[]{KeyEvent.KEYCODE_4, SH};
            case '%': return new int[]{KeyEvent.KEYCODE_5, SH};
            case '^': return new int[]{KeyEvent.KEYCODE_6, SH};
            case '&': return new int[]{KeyEvent.KEYCODE_7, SH};
            case '*': return new int[]{KeyEvent.KEYCODE_8, SH};
            case '(': return new int[]{KeyEvent.KEYCODE_9, SH};
            case ')': return new int[]{KeyEvent.KEYCODE_0, SH};
            default: return null;
        }
    }
}
