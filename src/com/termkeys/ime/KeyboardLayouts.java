package com.termkeys.ime;

import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;

public final class KeyboardLayouts {
    public enum Layer {
        ABC,
        SYM,
        FN
    }

    public static final class Row {
        public final List<KeySpec> keys;
        public final float heightWeight;
        public final boolean isStrip;

        public Row(List<KeySpec> keys, float heightWeight, boolean isStrip) {
            this.keys = keys;
            this.heightWeight = heightWeight;
            this.isStrip = isStrip;
        }
    }

    private static final int CTRL = KeyEvent.META_CTRL_ON | KeyEvent.META_CTRL_LEFT_ON;
    private static final int ALT = KeyEvent.META_ALT_ON | KeyEvent.META_ALT_LEFT_ON;
    private static final int SHIFT = KeyEvent.META_SHIFT_ON | KeyEvent.META_SHIFT_LEFT_ON;

    public static List<Row> buildLayout(Layer layer, String topRowMode,
                                        boolean showNumberRow, boolean showMacroBar, List<String> macros) {
        List<Row> rows = new ArrayList<>();

        if (showMacroBar && macros != null && !macros.isEmpty()) {
            rows.add(buildMacroRow(macros));
        }

        // Row 0: Customizable top utility strip (defaults to non-redundant Shell & Code keys)
        rows.add(buildTopStrip(layer, topRowMode));

        switch (layer) {
            case ABC:
                addAbcRows(rows, showNumberRow);
                break;
            case SYM:
                addSymRows(rows);
                break;
            case FN:
                addFnRows(rows);
                break;
        }
        return rows;
    }

    private static Row buildMacroRow(List<String> macros) {
        List<KeySpec> keys = new ArrayList<>();
        int limit = Math.min(macros.size(), 7);
        for (int i = 0; i < limit; i++) {
            String m = macros.get(i);
            String label = m.length() > 9 ? m.substring(0, 8) + "…" : m;
            keys.add(KeySpec.macroKey(label, m));
        }
        return new Row(keys, 0.72f, true);
    }

    private static Row buildTopStrip(Layer currentLayer, String topRowMode) {
        if (KeyboardPrefs.TOP_ROW_CLASSIC.equals(topRowMode)) {
            return buildClassicTerminalStrip(currentLayer);
        }
        if (KeyboardPrefs.TOP_ROW_ACTIONS.equals(topRowMode)) {
            return buildQuickActionsStrip(currentLayer);
        }
        return buildDevSymbolsStrip(currentLayer);
    }

    /**
     * Default top row: high-frequency shell & programming symbols + Paste + FN,
     * intentionally avoiding keys already provided by Termux's own extra-keys bar.
     */
    private static Row buildDevSymbolsStrip(Layer currentLayer) {
        List<KeySpec> r = new ArrayList<>();
        r.add(KeySpec.specialCharKey("~", "`", 1.0f));
        r.add(KeySpec.specialCharKey("_", "=", 1.0f));
        r.add(KeySpec.specialCharKey("$", "#", 1.0f));
        r.add(KeySpec.specialCharKey("\"", "'", 1.0f));
        r.add(KeySpec.specialCharKey("(", ")", 1.0f));
        r.add(KeySpec.specialCharKey("[", "]", 1.0f));
        r.add(KeySpec.specialCharKey("{", "}", 1.0f));
        r.add(new KeySpec("📋", "^C",
                KeySpec.Action.special(KeySpec.ActionType.PASTE),
                KeySpec.Action.key(KeyEvent.KEYCODE_C, CTRL),
                1.05f, false, true, false, false));

        KeySpec.Action fnPrimary = currentLayer == Layer.FN
                ? KeySpec.Action.special(KeySpec.ActionType.LAYER_ABC)
                : KeySpec.Action.special(KeySpec.ActionType.LAYER_FN);
        String fnLabel = currentLayer == Layer.FN ? "ABC" : "FN";
        r.add(new KeySpec(fnLabel, "⚡",
                fnPrimary,
                KeySpec.Action.special(KeySpec.ActionType.TOGGLE_MACROS),
                1.10f, false, true, false, false));

        return new Row(r, 0.80f, true);
    }

    /**
     * Alternate top row: 1-tap shell shortcuts & path helpers.
     */
    private static Row buildQuickActionsStrip(Layer currentLayer) {
        List<KeySpec> r = new ArrayList<>();
        r.add(new KeySpec("^C", "^\\",
                KeySpec.Action.key(KeyEvent.KEYCODE_C, CTRL),
                KeySpec.Action.key(KeyEvent.KEYCODE_BACKSLASH, CTRL),
                1.0f, false, true, false, false));
        r.add(new KeySpec("^D", "^Z",
                KeySpec.Action.key(KeyEvent.KEYCODE_D, CTRL),
                KeySpec.Action.key(KeyEvent.KEYCODE_Z, CTRL),
                1.0f, false, true, false, false));
        r.add(new KeySpec("^L", "^U",
                KeySpec.Action.key(KeyEvent.KEYCODE_L, CTRL),
                KeySpec.Action.key(KeyEvent.KEYCODE_U, CTRL),
                1.0f, false, true, false, false));
        r.add(new KeySpec("^R", "^W",
                KeySpec.Action.key(KeyEvent.KEYCODE_R, CTRL),
                KeySpec.Action.key(KeyEvent.KEYCODE_W, CTRL),
                1.0f, false, true, false, false));
        r.add(new KeySpec("^A", "^E",
                KeySpec.Action.key(KeyEvent.KEYCODE_A, CTRL),
                KeySpec.Action.key(KeyEvent.KEYCODE_E, CTRL),
                1.0f, false, true, false, false));
        r.add(KeySpec.specialCharKey("~/", "../", 1.05f));
        r.add(KeySpec.specialCharKey("&&", "||", 1.05f));
        r.add(new KeySpec("📋", "🌐",
                KeySpec.Action.special(KeySpec.ActionType.PASTE),
                KeySpec.Action.special(KeySpec.ActionType.SWITCH_IME),
                1.05f, false, true, false, false));

        KeySpec.Action fnPrimary = currentLayer == Layer.FN
                ? KeySpec.Action.special(KeySpec.ActionType.LAYER_ABC)
                : KeySpec.Action.special(KeySpec.ActionType.LAYER_FN);
        String fnLabel = currentLayer == Layer.FN ? "ABC" : "FN";
        r.add(new KeySpec(fnLabel, "⚡",
                fnPrimary,
                KeySpec.Action.special(KeySpec.ActionType.TOGGLE_MACROS),
                1.10f, false, true, false, false));

        return new Row(r, 0.80f, true);
    }

    /**
     * Classic terminal strip (for users who disable Termux's built-in extra keys bar).
     */
    private static Row buildClassicTerminalStrip(Layer currentLayer) {
        List<KeySpec> r = new ArrayList<>();
        r.add(KeySpec.keyCodeKey("ESC", KeyEvent.KEYCODE_ESCAPE, "^C",
                KeySpec.Action.key(KeyEvent.KEYCODE_C, CTRL), 1.05f, false, true));
        r.add(KeySpec.keyCodeKey("TAB", KeyEvent.KEYCODE_TAB, "S-T",
                KeySpec.Action.key(KeyEvent.KEYCODE_TAB, SHIFT), 1.05f, false, true));
        r.add(new KeySpec("CTRL", "^D",
                KeySpec.Action.special(KeySpec.ActionType.MOD_CTRL),
                KeySpec.Action.key(KeyEvent.KEYCODE_D, CTRL),
                1.15f, false, true, false, false));
        r.add(new KeySpec("ALT", "^Z",
                KeySpec.Action.special(KeySpec.ActionType.MOD_ALT),
                KeySpec.Action.key(KeyEvent.KEYCODE_Z, CTRL),
                1.05f, false, true, false, false));
        r.add(KeySpec.keyCodeKey("←", KeyEvent.KEYCODE_DPAD_LEFT, "HM",
                KeySpec.Action.key(KeyEvent.KEYCODE_MOVE_HOME), 0.95f, true, true));
        r.add(KeySpec.keyCodeKey("↓", KeyEvent.KEYCODE_DPAD_DOWN, "PD",
                KeySpec.Action.key(KeyEvent.KEYCODE_PAGE_DOWN), 0.95f, true, true));
        r.add(KeySpec.keyCodeKey("↑", KeyEvent.KEYCODE_DPAD_UP, "PU",
                KeySpec.Action.key(KeyEvent.KEYCODE_PAGE_UP), 0.95f, true, true));
        r.add(KeySpec.keyCodeKey("→", KeyEvent.KEYCODE_DPAD_RIGHT, "EN",
                KeySpec.Action.key(KeyEvent.KEYCODE_MOVE_END), 0.95f, true, true));

        KeySpec.Action fnPrimary = currentLayer == Layer.FN
                ? KeySpec.Action.special(KeySpec.ActionType.LAYER_ABC)
                : KeySpec.Action.special(KeySpec.ActionType.LAYER_FN);
        String fnLabel = currentLayer == Layer.FN ? "ABC" : "FN";
        r.add(new KeySpec(fnLabel, "📋",
                fnPrimary,
                KeySpec.Action.special(KeySpec.ActionType.PASTE),
                1.05f, false, true, false, false));

        return new Row(r, 0.80f, true);
    }

    private static void addAbcRows(List<Row> rows, boolean showNumberRow) {
        if (showNumberRow) {
            List<KeySpec> nums = new ArrayList<>();
            String[] digits = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
            String[] shifts = {"!", "@", "#", "$", "%", "^", "&", "*", "(", ")"};
            for (int i = 0; i < digits.length; i++) {
                nums.add(KeySpec.charKey(digits[i], shifts[i], 1.0f));
            }
            rows.add(new Row(nums, 0.84f, false));
        }

        // QWERTY row
        List<KeySpec> row1 = new ArrayList<>();
        String[] r1Letters = {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"};
        String[] r1Subs = showNumberRow
                ? new String[]{"`", "~", "-", "_", "=", "+", "[", "]", "{", "}"}
                : new String[]{"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
        for (int i = 0; i < r1Letters.length; i++) {
            row1.add(KeySpec.letter(r1Letters[i], r1Subs[i]));
        }
        rows.add(new Row(row1, 1.0f, false));

        // ASDF row
        List<KeySpec> row2 = new ArrayList<>();
        String[] r2Letters = {"a", "s", "d", "f", "g", "h", "j", "k", "l"};
        String[] r2Subs = {"\\", "|", ";", ":", "'", "\"", "/", "<", ">"};
        for (int i = 0; i < r2Letters.length; i++) {
            row2.add(KeySpec.letter(r2Letters[i], r2Subs[i]));
        }
        rows.add(new Row(row2, 1.0f, false));

        // ZXCV row
        List<KeySpec> row3 = new ArrayList<>();
        row3.add(new KeySpec("⇧", "CAPS",
                KeySpec.Action.special(KeySpec.ActionType.MOD_SHIFT),
                null, 1.45f, false, true, false, false));
        String[] r3Letters = {"z", "x", "c", "v", "b", "n", "m"};
        String[] r3Subs = {"!", "@", "#", "$", "%", "&", "*"};
        for (int i = 0; i < r3Letters.length; i++) {
            row3.add(KeySpec.letter(r3Letters[i], r3Subs[i]));
        }
        row3.add(new KeySpec("⌫", "DEL",
                KeySpec.Action.special(KeySpec.ActionType.BACKSPACE),
                KeySpec.Action.key(KeyEvent.KEYCODE_FORWARD_DEL),
                1.45f, true, true, false, false));
        rows.add(new Row(row3, 1.0f, false));

        // Bottom row: Termux power punctuation directly beside trackpad spacebar
        List<KeySpec> row4 = new ArrayList<>();
        row4.add(new KeySpec("SYM", "🌐",
                KeySpec.Action.special(KeySpec.ActionType.LAYER_SYM),
                KeySpec.Action.special(KeySpec.ActionType.SWITCH_IME),
                1.35f, false, true, false, false));
        row4.add(KeySpec.specialCharKey("/", "\\", 0.90f));
        row4.add(KeySpec.specialCharKey("-", "_", 0.90f));
        row4.add(new KeySpec("space", "⇄",
                KeySpec.Action.special(KeySpec.ActionType.SPACE),
                null, 3.65f, true, false, false, false));
        row4.add(KeySpec.specialCharKey(".", ",", 0.90f));
        row4.add(KeySpec.specialCharKey("|", "~", 0.90f));
        row4.add(new KeySpec("⏎", "^L",
                KeySpec.Action.special(KeySpec.ActionType.ENTER),
                KeySpec.Action.key(KeyEvent.KEYCODE_L, CTRL),
                1.40f, false, true, true, false));
        rows.add(new Row(row4, 0.96f, false));
    }

    private static void addSymRows(List<Row> rows) {
        // Row 1: Numbers
        List<KeySpec> r1 = new ArrayList<>();
        String[] d = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"};
        String[] s1 = {"F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10"};
        int[] fCodes = {
                KeyEvent.KEYCODE_F1, KeyEvent.KEYCODE_F2, KeyEvent.KEYCODE_F3,
                KeyEvent.KEYCODE_F4, KeyEvent.KEYCODE_F5, KeyEvent.KEYCODE_F6,
                KeyEvent.KEYCODE_F7, KeyEvent.KEYCODE_F8, KeyEvent.KEYCODE_F9,
                KeyEvent.KEYCODE_F10
        };
        for (int i = 0; i < 10; i++) {
            r1.add(new KeySpec(d[i], s1[i],
                    KeySpec.Action.text(d[i]),
                    KeySpec.Action.key(fCodes[i]),
                    1.0f, false, false, false, false));
        }
        rows.add(new Row(r1, 0.86f, false));

        // Row 2: Shifted symbols + shell digrams on swipe-up
        List<KeySpec> r2 = new ArrayList<>();
        String[] p2 = {"!", "@", "#", "$", "%", "^", "&", "*", "(", ")"};
        String[] sub2 = {"!=", "~/", "../", "$()", "2>&1", ">>", "&&", "||", "()", "[]"};
        for (int i = 0; i < p2.length; i++) {
            r2.add(KeySpec.charKey(p2[i], sub2[i], 1.0f));
        }
        rows.add(new Row(r2, 1.0f, false));

        // Row 3: Brackets, dashes, quotes
        List<KeySpec> r3 = new ArrayList<>();
        String[] p3 = {"`", "~", "-", "_", "=", "+", "[", "]", "{", "}"};
        String[] sub3 = {"```", "->", "--", "==", "!=", ">=", "<=", "=>", "{}", "<>"};
        for (int i = 0; i < p3.length; i++) {
            r3.add(KeySpec.charKey(p3[i], sub3[i], 1.0f));
        }
        rows.add(new Row(r3, 1.0f, false));

        // Row 4: Slashes, colons, quotes, angles
        List<KeySpec> r4 = new ArrayList<>();
        r4.add(new KeySpec("FN", "⚡",
                KeySpec.Action.special(KeySpec.ActionType.LAYER_FN),
                KeySpec.Action.special(KeySpec.ActionType.TOGGLE_MACROS),
                1.35f, false, true, false, false));
        String[] p4 = {"\\", "|", ";", ":", "'", "\"", "<", ">"};
        String[] sub4 = {"//", "||", ";;", "::", "''", "\"\"", "<<", ">>"};
        for (int i = 0; i < p4.length; i++) {
            r4.add(KeySpec.charKey(p4[i], sub4[i], 0.92f));
        }
        r4.add(new KeySpec("⌫", "DEL",
                KeySpec.Action.special(KeySpec.ActionType.BACKSPACE),
                KeySpec.Action.key(KeyEvent.KEYCODE_FORWARD_DEL),
                1.35f, true, true, false, false));
        rows.add(new Row(r4, 1.0f, false));

        // Bottom row
        List<KeySpec> r5 = new ArrayList<>();
        r5.add(new KeySpec("ABC", "🌐",
                KeySpec.Action.special(KeySpec.ActionType.LAYER_ABC),
                KeySpec.Action.special(KeySpec.ActionType.SWITCH_IME),
                1.35f, false, true, false, false));
        r5.add(KeySpec.specialCharKey(",", "?", 0.90f));
        r5.add(KeySpec.specialCharKey("/", "\\", 0.90f));
        r5.add(new KeySpec("space", "⇄",
                KeySpec.Action.special(KeySpec.ActionType.SPACE),
                null, 3.65f, true, false, false, false));
        r5.add(KeySpec.specialCharKey(".", ":", 0.90f));
        r5.add(KeySpec.specialCharKey("?", "!", 0.90f));
        r5.add(new KeySpec("⏎", "^L",
                KeySpec.Action.special(KeySpec.ActionType.ENTER),
                KeySpec.Action.key(KeyEvent.KEYCODE_L, CTRL),
                1.40f, false, true, true, false));
        rows.add(new Row(r5, 0.96f, false));
    }

    private static void addFnRows(List<Row> rows) {
        // Row 1: F1 - F10
        List<KeySpec> r1 = new ArrayList<>();
        int[] fCodes = {
                KeyEvent.KEYCODE_F1, KeyEvent.KEYCODE_F2, KeyEvent.KEYCODE_F3,
                KeyEvent.KEYCODE_F4, KeyEvent.KEYCODE_F5, KeyEvent.KEYCODE_F6,
                KeyEvent.KEYCODE_F7, KeyEvent.KEYCODE_F8, KeyEvent.KEYCODE_F9,
                KeyEvent.KEYCODE_F10
        };
        for (int i = 0; i < 10; i++) {
            r1.add(KeySpec.keyCodeKey("F" + (i + 1), fCodes[i], null, null, 1.0f, false, false));
        }
        rows.add(new Row(r1, 0.88f, false));

        // Row 2: F11, F12, INS, DEL, HOME, END, PGUP, PGDN
        List<KeySpec> r2 = new ArrayList<>();
        r2.add(KeySpec.keyCodeKey("F11", KeyEvent.KEYCODE_F11, null, null, 1.0f, false, false));
        r2.add(KeySpec.keyCodeKey("F12", KeyEvent.KEYCODE_F12, null, null, 1.0f, false, false));
        r2.add(KeySpec.keyCodeKey("INS", KeyEvent.KEYCODE_INSERT, null, null, 1.0f, false, true));
        r2.add(KeySpec.keyCodeKey("DEL", KeyEvent.KEYCODE_FORWARD_DEL, null, null, 1.0f, true, true));
        r2.add(KeySpec.keyCodeKey("HOME", KeyEvent.KEYCODE_MOVE_HOME, null, null, 1.15f, false, true));
        r2.add(KeySpec.keyCodeKey("END", KeyEvent.KEYCODE_MOVE_END, null, null, 1.15f, false, true));
        r2.add(KeySpec.keyCodeKey("PGUP", KeyEvent.KEYCODE_PAGE_UP, null, null, 1.15f, true, true));
        r2.add(KeySpec.keyCodeKey("PGDN", KeyEvent.KEYCODE_PAGE_DOWN, null, null, 1.15f, true, true));
        rows.add(new Row(r2, 0.98f, false));

        // Row 3: Essential Ctrl shortcuts for bash / zsh / vim / tmux
        List<KeySpec> r3 = new ArrayList<>();
        r3.add(KeySpec.comboKey("^C", KeyEvent.KEYCODE_C, CTRL, 1.0f));
        r3.add(KeySpec.comboKey("^D", KeyEvent.KEYCODE_D, CTRL, 1.0f));
        r3.add(KeySpec.comboKey("^Z", KeyEvent.KEYCODE_Z, CTRL, 1.0f));
        r3.add(KeySpec.comboKey("^L", KeyEvent.KEYCODE_L, CTRL, 1.0f));
        r3.add(KeySpec.comboKey("^R", KeyEvent.KEYCODE_R, CTRL, 1.0f));
        r3.add(KeySpec.comboKey("^A", KeyEvent.KEYCODE_A, CTRL, 1.0f));
        r3.add(KeySpec.comboKey("^E", KeyEvent.KEYCODE_E, CTRL, 1.0f));
        r3.add(KeySpec.comboKey("^W", KeyEvent.KEYCODE_W, CTRL, 1.0f));
        rows.add(new Row(r3, 0.98f, false));

        // Row 4: Modifiers (ESC/TAB/CTRL/ALT accessible here too) + Paste + Macro Bar + Backspace
        List<KeySpec> r4 = new ArrayList<>();
        r4.add(new KeySpec("SYM", null,
                KeySpec.Action.special(KeySpec.ActionType.LAYER_SYM),
                null, 1.15f, false, true, false, false));
        r4.add(KeySpec.keyCodeKey("ESC", KeyEvent.KEYCODE_ESCAPE, null, null, 1.0f, false, true));
        r4.add(KeySpec.keyCodeKey("TAB", KeyEvent.KEYCODE_TAB, "S-T",
                KeySpec.Action.key(KeyEvent.KEYCODE_TAB, SHIFT), 1.0f, false, true));
        r4.add(new KeySpec("CTRL", "^B",
                KeySpec.Action.special(KeySpec.ActionType.MOD_CTRL),
                KeySpec.Action.key(KeyEvent.KEYCODE_B, CTRL),
                1.10f, false, true, false, false));
        r4.add(new KeySpec("ALT", "A-f",
                KeySpec.Action.special(KeySpec.ActionType.MOD_ALT),
                KeySpec.Action.key(KeyEvent.KEYCODE_F, ALT),
                1.0f, false, true, false, false));
        r4.add(new KeySpec("PASTE", null,
                KeySpec.Action.special(KeySpec.ActionType.PASTE),
                null, 1.30f, false, true, false, false));
        r4.add(new KeySpec("⚡BAR", null,
                KeySpec.Action.special(KeySpec.ActionType.TOGGLE_MACROS),
                null, 1.20f, false, true, false, false));
        r4.add(new KeySpec("⌫", "DEL",
                KeySpec.Action.special(KeySpec.ActionType.BACKSPACE),
                KeySpec.Action.key(KeyEvent.KEYCODE_FORWARD_DEL),
                1.25f, true, true, false, false));
        rows.add(new Row(r4, 0.98f, false));

        // Bottom row with full arrow cluster + IME switcher
        List<KeySpec> r5 = new ArrayList<>();
        r5.add(new KeySpec("ABC", null,
                KeySpec.Action.special(KeySpec.ActionType.LAYER_ABC),
                null, 1.35f, false, true, false, false));
        r5.add(new KeySpec("🌐", null,
                KeySpec.Action.special(KeySpec.ActionType.SWITCH_IME),
                null, 1.05f, false, true, false, false));
        r5.add(KeySpec.keyCodeKey("←", KeyEvent.KEYCODE_DPAD_LEFT, "C-←",
                KeySpec.Action.key(KeyEvent.KEYCODE_DPAD_LEFT, CTRL), 1.0f, true, true));
        r5.add(new KeySpec("space", "⇄",
                KeySpec.Action.special(KeySpec.ActionType.SPACE),
                null, 2.55f, true, false, false, false));
        r5.add(KeySpec.keyCodeKey("↓", KeyEvent.KEYCODE_DPAD_DOWN, "PGDN",
                KeySpec.Action.key(KeyEvent.KEYCODE_PAGE_DOWN), 1.0f, true, true));
        r5.add(KeySpec.keyCodeKey("↑", KeyEvent.KEYCODE_DPAD_UP, "PGUP",
                KeySpec.Action.key(KeyEvent.KEYCODE_PAGE_UP), 1.0f, true, true));
        r5.add(KeySpec.keyCodeKey("→", KeyEvent.KEYCODE_DPAD_RIGHT, "C-→",
                KeySpec.Action.key(KeyEvent.KEYCODE_DPAD_RIGHT, CTRL), 1.0f, true, true));
        r5.add(new KeySpec("⏎", null,
                KeySpec.Action.special(KeySpec.ActionType.ENTER),
                null, 1.35f, false, true, true, false));
        rows.add(new Row(r5, 0.96f, false));
    }
}
