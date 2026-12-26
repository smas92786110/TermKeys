package com.termkeys.ime;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public final class SettingsActivity extends Activity {

    private KeyboardPrefs prefs;
    private TextView statusBadge;
    private TextView keyEventLog;
    private LinearLayout themeRow;
    private LinearLayout topRowStyleRow;
    private EditText macroEditor;
    private float density;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new KeyboardPrefs(this);
        density = getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFF12131A);
        scroll.setFillViewport(true);

        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(28));
        scroll.addView(root, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT,
                ScrollView.LayoutParams.WRAP_CONTENT));

        // Handle edge-to-edge system bars cleanly on Android 15-17
        scroll.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top = dp(16);
                int bottom = dp(24);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.ime());
                    top = Math.max(top, bars.top + dp(10));
                    bottom = Math.max(bottom, bars.bottom + dp(18));
                } else {
                    top = Math.max(top, insets.getSystemWindowInsetTop() + dp(10));
                    bottom = Math.max(bottom, insets.getSystemWindowInsetBottom() + dp(18));
                }
                root.setPadding(dp(16), top, dp(16), bottom);
                return insets;
            }
        });

        buildHeader(root);
        buildSetupCard(root);
        buildTestScratchpadCard(root);
        buildThemeCard(root);
        buildTopRowStyleCard(root);
        buildSlidersCard(root);
        buildTogglesCard(root);
        buildMacrosCard(root);
        buildCheatSheetCard(root);

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshImeStatus();
    }

    private void buildHeader(LinearLayout parent) {
        TextView title = new TextView(this);
        title.setText(">_ TermKeys");
        title.setTextSize(26f);
        title.setTextColor(0xFFE2E8F8);
        title.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        parent.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Fast, zero-bloat terminal keyboard built for Termux");
        subtitle.setTextSize(13f);
        subtitle.setTextColor(0xFF8C97BD);
        subtitle.setPadding(0, dp(2), 0, dp(14));
        parent.addView(subtitle);
    }

    private void buildSetupCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "SETUP");

        statusBadge = new TextView(this);
        statusBadge.setTextSize(13f);
        statusBadge.setTypeface(Typeface.MONOSPACE);
        statusBadge.setPadding(dp(10), dp(8), dp(10), dp(8));
        card.addView(statusBadge);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.topMargin = dp(10);
        card.addView(btnRow, rowLp);

        Button enableBtn = makePillButton("1. Enable Keyboard", 0xFF2D3654, 0xFFE2E8F8);
        enableBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
                } catch (Throwable t) {
                    Toast.makeText(SettingsActivity.this,
                            "Open System Settings > Keyboard > Manage Keyboards",
                            Toast.LENGTH_LONG).show();
                }
            }
        });
        LinearLayout.LayoutParams b1Lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        b1Lp.rightMargin = dp(6);
        btnRow.addView(enableBtn, b1Lp);

        Button switchBtn = makePillButton("2. Select TermKeys", 0xFF7AA2F7, 0xFF10131C);
        switchBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showInputMethodPicker();
                }
            }
        });
        LinearLayout.LayoutParams b2Lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        b2Lp.leftMargin = dp(6);
        btnRow.addView(switchBtn, b2Lp);
    }

    private void buildTestScratchpadCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "LIVE KEY-EVENT TESTER");

        keyEventLog = new TextView(this);
        keyEventLog.setText("Last key event: (tap below & try Ctrl+C, Alt+B, ESC, arrows...)");
        keyEventLog.setTextSize(12f);
        keyEventLog.setTextColor(0xFF9ECE6A);
        keyEventLog.setTypeface(Typeface.MONOSPACE);
        keyEventLog.setPadding(0, 0, 0, dp(8));
        card.addView(keyEventLog);

        EditText tester = new EditText(this);
        tester.setHint("$ tap here to test TermKeys...");
        tester.setHintTextColor(0xFF5A6382);
        tester.setTextColor(0xFFE2E8F8);
        tester.setTextSize(14f);
        tester.setTypeface(Typeface.MONOSPACE);
        tester.setMinLines(2);
        tester.setMaxLines(4);
        tester.setGravity(Gravity.TOP | Gravity.START);
        tester.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        tester.setBackground(makeRoundedBg(0xFF12141E, 0xFF343B58, 8));
        tester.setPadding(dp(10), dp(10), dp(10), dp(10));
        tester.setOnKeyListener(new View.OnKeyListener() {
            @Override
            public boolean onKey(View v, int keyCode, KeyEvent event) {
                if (event.getAction() == KeyEvent.ACTION_DOWN) {
                    StringBuilder sb = new StringBuilder("KeyEvent: ");
                    if (event.isCtrlPressed()) sb.append("CTRL+");
                    if (event.isAltPressed()) sb.append("ALT+");
                    if (event.isShiftPressed()) sb.append("SHIFT+");
                    sb.append(KeyEvent.keyCodeToString(keyCode));
                    keyEventLog.setText(sb.toString());
                }
                return false;
            }
        });
        card.addView(tester);
    }

    private void buildThemeCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "THEME");

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(themeRow);
        card.addView(hsv);

        refreshThemeButtons();
    }

    private void refreshThemeButtons() {
        themeRow.removeAllViews();
        String current = prefs.getThemeId();
        for (final KeyboardTheme t : KeyboardTheme.ALL) {
            boolean selected = t.id.equals(current);
            Button btn = new Button(this);
            btn.setText(t.displayName);
            btn.setAllCaps(false);
            btn.setTextSize(12.5f);
            btn.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            btn.setTextColor(t.textPrimary);
            btn.setBackground(makeRoundedBg(
                    t.keyBg,
                    selected ? t.accentBg : t.keyBorder,
                    8,
                    selected ? dp(2) : dp(1)));
            btn.setPadding(dp(12), dp(8), dp(12), dp(8));
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    prefs.setThemeId(t.id);
                    refreshThemeButtons();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            themeRow.addView(btn, lp);
        }
    }

    private void buildTopRowStyleCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "TOP ROW KEYS");

        TextView desc = new TextView(this);
        desc.setText("Avoids duplicating Termux's built-in ESC/TAB/CTRL/ALT/arrow bar");
        desc.setTextSize(11.5f);
        desc.setTextColor(0xFF7E89B0);
        desc.setPadding(0, 0, 0, dp(8));
        card.addView(desc);

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        hsv.setHorizontalScrollBarEnabled(false);
        topRowStyleRow = new LinearLayout(this);
        topRowStyleRow.setOrientation(LinearLayout.HORIZONTAL);
        hsv.addView(topRowStyleRow);
        card.addView(hsv);

        refreshTopRowButtons();
    }

    private void refreshTopRowButtons() {
        topRowStyleRow.removeAllViews();
        String current = prefs.getTopRowMode();
        String[][] modes = new String[][]{
                {KeyboardPrefs.TOP_ROW_DEV, "Shell & Code (~ _ $ \" ( [ { 📋 FN)"},
                {KeyboardPrefs.TOP_ROW_ACTIONS, "Quick Actions (^C ^D ^L ^R ^A ~/ && 📋 FN)"},
                {KeyboardPrefs.TOP_ROW_CLASSIC, "Classic (ESC TAB CTRL ALT ←↓↑→ FN)"}
        };
        for (final String[] m : modes) {
            boolean selected = m[0].equals(current);
            Button btn = new Button(this);
            btn.setText(m[1]);
            btn.setAllCaps(false);
            btn.setTextSize(12f);
            btn.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            btn.setTextColor(selected ? 0xFF10131C : 0xFFE2E8F8);
            btn.setBackground(makeRoundedBg(
                    selected ? 0xFF7AA2F7 : 0xFF24283B,
                    selected ? 0xFF7AA2F7 : 0xFF343B58,
                    8,
                    dp(1)));
            btn.setPadding(dp(12), dp(8), dp(12), dp(8));
            btn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    prefs.setTopRowMode(m[0]);
                    refreshTopRowButtons();
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            topRowStyleRow.addView(btn, lp);
        }
    }

    private void buildSlidersCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "SIZING & HAPTICS");

        addSlider(card, "Keyboard Height", 75, 135, prefs.getHeightPercent(), "%",
                new IntConsumer() {
                    @Override
                    public void accept(int val) {
                        prefs.setHeightPercent(val);
                    }
                });

        addSlider(card, "Haptic Feedback", 0, 35, prefs.getHapticMs(), " ms",
                new IntConsumer() {
                    @Override
                    public void accept(int val) {
                        prefs.setHapticMs(val);
                    }
                });

        addSlider(card, "Extra Bottom Padding", 0, 36, prefs.getBottomPadDp(), " dp",
                new IntConsumer() {
                    @Override
                    public void accept(int val) {
                        prefs.setBottomPadDp(val);
                    }
                });
    }

    private void buildTogglesCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "FEATURES");

        addToggle(card, "Dedicated Number Row (1–0)",
                "When off, swipe up on Q–P for numbers",
                prefs.isNumberRowEnabled(),
                new BoolConsumer() {
                    @Override
                    public void accept(boolean v) {
                        prefs.setNumberRowEnabled(v);
                    }
                });

        addToggle(card, "Quick Macro / Snippet Bar",
                "Shows custom 1-tap shell commands above ESC strip",
                prefs.isMacroBarEnabled(),
                new BoolConsumer() {
                    @Override
                    public void accept(boolean v) {
                        prefs.setMacroBarEnabled(v);
                    }
                });

        addToggle(card, "Swipe-Up Secondary Symbols",
                "Swipe up or long-press keys for top-right symbol",
                prefs.isSwipeUpEnabled(),
                new BoolConsumer() {
                    @Override
                    public void accept(boolean v) {
                        prefs.setSwipeUpEnabled(v);
                    }
                });

        addToggle(card, "Spacebar Cursor Trackpad",
                "Slide finger left/right on spacebar to move cursor",
                prefs.isTrackpadEnabled(),
                new BoolConsumer() {
                    @Override
                    public void accept(boolean v) {
                        prefs.setTrackpadEnabled(v);
                    }
                });

        addToggle(card, "Key Press Preview Popup",
                "Show enlarged badge above touched key",
                prefs.isPopupEnabled(),
                new BoolConsumer() {
                    @Override
                    public void accept(boolean v) {
                        prefs.setPopupEnabled(v);
                    }
                });

        addToggle(card, "Always Show With Hardware Keyboard",
                "Keep on-screen TermKeys available even with USB/BT keyboard",
                prefs.isAlwaysShowWithHardwareKeyboard(),
                new BoolConsumer() {
                    @Override
                    public void accept(boolean v) {
                        prefs.setAlwaysShowWithHardwareKeyboard(v);
                    }
                });
    }

    private void buildMacrosCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "CUSTOM MACROS (1 PER LINE)");

        macroEditor = new EditText(this);
        macroEditor.setText(prefs.getRawMacros());
        macroEditor.setTextColor(0xFFE2E8F8);
        macroEditor.setTextSize(13f);
        macroEditor.setTypeface(Typeface.MONOSPACE);
        macroEditor.setMinLines(4);
        macroEditor.setMaxLines(8);
        macroEditor.setGravity(Gravity.TOP | Gravity.START);
        macroEditor.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        macroEditor.setBackground(makeRoundedBg(0xFF12141E, 0xFF343B58, 8));
        macroEditor.setPadding(dp(10), dp(8), dp(10), dp(8));
        card.addView(macroEditor);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = dp(8);
        card.addView(row, rlp);

        Button saveBtn = makePillButton("Save Macros", 0xFF9ECE6A, 0xFF10131C);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setRawMacros(macroEditor.getText().toString());
                Toast.makeText(SettingsActivity.this, "Macros saved", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(6);
        row.addView(saveBtn, lp1);

        Button resetBtn = makePillButton("Reset Defaults", 0xFF2D3654, 0xFFE2E8F8);
        resetBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                macroEditor.setText(KeyboardPrefs.DEFAULT_MACROS);
                prefs.setRawMacros(KeyboardPrefs.DEFAULT_MACROS);
                Toast.makeText(SettingsActivity.this, "Default macros restored", Toast.LENGTH_SHORT).show();
            }
        });
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp2.leftMargin = dp(6);
        row.addView(resetBtn, lp2);
    }

    private void buildCheatSheetCard(LinearLayout parent) {
        LinearLayout card = makeCard(parent, "GESTURES & SHORTCUTS");
        TextView tips = new TextView(this);
        tips.setText(
                "• Top row default: ~ _ $ \" ( [ { 📋 FN  (↑ ` = # ' ) ] } ^C ⚡)\n"
                + "• Change Top Row style above (Shell & Code / Quick Actions / Classic)\n"
                + "• Multi-touch chord: Hold CTRL / ALT / SHIFT while tapping any key\n"
                + "• Tap modifier once = Sticky (1 key)  |  Double-tap = LOCKED\n"
                + "• Swipe UP (or hold) any key for its top-right secondary symbol\n"
                + "• Slide finger on SPACEBAR to move cursor left / right\n"
                + "• Swipe LEFT on ⌫ to delete previous word (^W)\n"
                + "• Swipe UP on SYM / ABC (or tap 🌐 in FN) to switch keyboards"
        );
        tips.setTextSize(12.5f);
        tips.setLineSpacing(dp(4), 1f);
        tips.setTextColor(0xFFB4BFE0);
        tips.setTypeface(Typeface.MONOSPACE);
        card.addView(tips);
    }

    private void refreshImeStatus() {
        boolean enabled = false;
        boolean selected = false;
        try {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                List<InputMethodInfo> list = imm.getEnabledInputMethodList();
                for (InputMethodInfo info : list) {
                    if (getPackageName().equals(info.getPackageName())) {
                        enabled = true;
                        break;
                    }
                }
            }
            String current = Settings.Secure.getString(
                    getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
            if (current != null && current.startsWith(getPackageName() + "/")) {
                selected = true;
            }
        } catch (Throwable ignored) {
        }

        if (selected) {
            statusBadge.setText("● Active: TermKeys is enabled and selected");
            statusBadge.setTextColor(0xFF9ECE6A);
            statusBadge.setBackground(makeRoundedBg(0xFF1A2920, 0xFF2F5E3F, 8));
        } else if (enabled) {
            statusBadge.setText("◐ Enabled: Tap '2. Select TermKeys' to activate");
            statusBadge.setTextColor(0xFFE0AF68);
            statusBadge.setBackground(makeRoundedBg(0xFF2A2418, 0xFF66512B, 8));
        } else {
            statusBadge.setText("○ Not enabled yet: Tap '1. Enable Keyboard'");
            statusBadge.setTextColor(0xFFF7768E);
            statusBadge.setBackground(makeRoundedBg(0xFF2B1920, 0xFF6B2D3D, 8));
        }
    }

    private LinearLayout makeCard(LinearLayout parent, String titleText) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(makeRoundedBg(0xFF1A1D2B, 0xFF292E42, 12));
        card.setPadding(dp(14), dp(12), dp(14), dp(14));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        parent.addView(card, lp);

        TextView header = new TextView(this);
        header.setText(titleText);
        header.setTextSize(11f);
        header.setTextColor(0xFF7AA2F7);
        header.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        header.setPadding(0, 0, 0, dp(8));
        card.addView(header);

        return card;
    }

    private Button makePillButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(13f);
        b.setTextColor(fg);
        b.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        b.setBackground(makeRoundedBg(bg, 0x00000000, 8));
        b.setPadding(dp(10), dp(10), dp(10), dp(10));
        return b;
    }

    private void addSlider(LinearLayout card, final String label, final int min, int max,
                           int current, final String unit, final IntConsumer onChanged) {
        final TextView tv = new TextView(this);
        tv.setText(label + ": " + (current == 0 && " ms".equals(unit) ? "Off" : (current + unit)));
        tv.setTextSize(13f);
        tv.setTextColor(0xFFE2E8F8);
        tv.setTypeface(Typeface.MONOSPACE);
        tv.setPadding(0, dp(4), 0, dp(2));
        card.addView(tv);

        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, current - min));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int val = min + progress;
                tv.setText(label + ": " + (val == 0 && " ms".equals(unit) ? "Off" : (val + unit)));
                if (fromUser) {
                    onChanged.accept(val);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(6);
        card.addView(sb, lp);
    }

    private void addToggle(LinearLayout card, String title, String desc,
                           boolean checked, final BoolConsumer onChanged) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        LinearLayout textCol = new LinearLayout(this);
        textCol.setOrientation(LinearLayout.VERTICAL);

        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(13.5f);
        t.setTextColor(0xFFE2E8F8);
        t.setTypeface(Typeface.MONOSPACE);
        textCol.addView(t);

        TextView d = new TextView(this);
        d.setText(desc);
        d.setTextSize(11.5f);
        d.setTextColor(0xFF7E89B0);
        textCol.addView(d);

        row.addView(textCol, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                onChanged.accept(isChecked);
            }
        });
        row.addView(sw);
        card.addView(row);
    }

    private GradientDrawable makeRoundedBg(int fillColor, int strokeColor, int radiusDp) {
        return makeRoundedBg(fillColor, strokeColor, radiusDp, dp(1));
    }

    private GradientDrawable makeRoundedBg(int fillColor, int strokeColor, int radiusDp, int strokePx) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fillColor);
        gd.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) {
            gd.setStroke(strokePx, strokeColor);
        }
        return gd;
    }

    private int dp(int v) {
        return Math.round(v * density);
    }

    private interface IntConsumer {
        void accept(int val);
    }

    private interface BoolConsumer {
        void accept(boolean val);
    }
}
