package com.termkeys.ime;

import android.graphics.RectF;

public final class KeySpec {
    public enum ActionType {
        NONE,
        TEXT,
        KEYCODE,
        MOD_SHIFT,
        MOD_CTRL,
        MOD_ALT,
        LAYER_ABC,
        LAYER_SYM,
        LAYER_FN,
        PASTE,
        SWITCH_IME,
        TOGGLE_MACROS,
        SPACE,
        BACKSPACE,
        ENTER
    }

    public static final class Action {
        public final ActionType type;
        public final String text;
        public final int keyCode;
        public final int metaState;

        public Action(ActionType type, String text, int keyCode, int metaState) {
            this.type = type;
            this.text = text;
            this.keyCode = keyCode;
            this.metaState = metaState;
        }

        public static Action text(String s) {
            return new Action(ActionType.TEXT, s, 0, 0);
        }

        public static Action key(int keyCode) {
            return new Action(ActionType.KEYCODE, null, keyCode, 0);
        }

        public static Action key(int keyCode, int metaState) {
            return new Action(ActionType.KEYCODE, null, keyCode, metaState);
        }

        public static Action special(ActionType type) {
            return new Action(type, null, 0, 0);
        }
    }

    public final String label;
    public final String subLabel;
    public final Action primary;
    public final Action secondary;
    public final float weight;
    public final boolean repeatable;
    public final boolean isSpecialStyle;
    public final boolean isAccentStyle;
    public final boolean isLetter;

    public final RectF bounds = new RectF();

    public KeySpec(
            String label,
            String subLabel,
            Action primary,
            Action secondary,
            float weight,
            boolean repeatable,
            boolean isSpecialStyle,
            boolean isAccentStyle,
            boolean isLetter) {
        this.label = label;
        this.subLabel = subLabel;
        this.primary = primary;
        this.secondary = secondary;
        this.weight = weight;
        this.repeatable = repeatable;
        this.isSpecialStyle = isSpecialStyle;
        this.isAccentStyle = isAccentStyle;
        this.isLetter = isLetter;
    }

    public static KeySpec letter(String ch, String swipeSymbol) {
        return new KeySpec(
                ch,
                swipeSymbol,
                Action.text(ch),
                swipeSymbol != null ? Action.text(swipeSymbol) : null,
                1.0f,
                false,
                false,
                false,
                true
        );
    }

    public static KeySpec charKey(String ch, String swipeSymbol, float weight) {
        return new KeySpec(
                ch,
                swipeSymbol,
                Action.text(ch),
                swipeSymbol != null ? Action.text(swipeSymbol) : null,
                weight,
                false,
                false,
                false,
                false
        );
    }

    public static KeySpec specialCharKey(String ch, String swipeSymbol, float weight) {
        return new KeySpec(
                ch,
                swipeSymbol,
                Action.text(ch),
                swipeSymbol != null ? Action.text(swipeSymbol) : null,
                weight,
                false,
                true,
                false,
                false
        );
    }

    public static KeySpec keyCodeKey(
            String label,
            int keyCode,
            String subLabel,
            Action secondary,
            float weight,
            boolean repeatable,
            boolean special) {
        return new KeySpec(
                label,
                subLabel,
                Action.key(keyCode),
                secondary,
                weight,
                repeatable,
                special,
                false,
                false
        );
    }

    public static KeySpec comboKey(String label, int keyCode, int metaState, float weight) {
        return new KeySpec(
                label,
                null,
                Action.key(keyCode, metaState),
                null,
                weight,
                false,
                true,
                false,
                false
        );
    }

    public static KeySpec macroKey(String label, String text) {
        return new KeySpec(
                label,
                null,
                Action.text(text),
                null,
                1.0f,
                false,
                true,
                false,
                false
        );
    }
}
