package com.termkeys.ime;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

public final class KeyboardPrefs {
    public static final String PREFS_NAME = "termkeys_prefs";

    public static final String KEY_THEME = "theme";
    public static final String KEY_TOP_ROW_MODE = "top_row_mode";
    public static final String KEY_HEIGHT_PCT = "height_pct";
    public static final String KEY_NUMBER_ROW = "number_row";
    public static final String KEY_MACRO_BAR = "macro_bar";
    public static final String KEY_SWIPE_UP = "swipe_up";
    public static final String KEY_TRACKPAD = "trackpad";
    public static final String KEY_POPUP = "popup";
    public static final String KEY_HAPTIC_MS = "haptic_ms";
    public static final String KEY_BOTTOM_PAD_DP = "bottom_pad_dp";
    public static final String KEY_SHOW_WITH_HW = "show_with_hw";
    public static final String KEY_MACROS = "custom_macros";

    public static final String DEFAULT_MACROS =
            "ls -la\ngit status\ncd ~/\n| grep \n:wq\ntmux a\n./";

    private final SharedPreferences prefs;

    public KeyboardPrefs(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public SharedPreferences raw() {
        return prefs;
    }

    public String getThemeId() {
        return prefs.getString(KEY_THEME, KeyboardTheme.TOKYO_NIGHT.id);
    }

    public void setThemeId(String id) {
        prefs.edit().putString(KEY_THEME, id).apply();
    }

    public static final String TOP_ROW_DEV = "dev_symbols";
    public static final String TOP_ROW_ACTIONS = "quick_actions";
    public static final String TOP_ROW_CLASSIC = "classic_term";

    public String getTopRowMode() {
        return prefs.getString(KEY_TOP_ROW_MODE, TOP_ROW_DEV);
    }

    public void setTopRowMode(String mode) {
        prefs.edit().putString(KEY_TOP_ROW_MODE, mode).apply();
    }

    public int getHeightPercent() {
        return prefs.getInt(KEY_HEIGHT_PCT, 100);
    }

    public void setHeightPercent(int pct) {
        prefs.edit().putInt(KEY_HEIGHT_PCT, Math.max(75, Math.min(140, pct))).apply();
    }

    public boolean isNumberRowEnabled() {
        return prefs.getBoolean(KEY_NUMBER_ROW, true);
    }

    public void setNumberRowEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).apply();
    }

    public boolean isMacroBarEnabled() {
        return prefs.getBoolean(KEY_MACRO_BAR, false);
    }

    public void setMacroBarEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MACRO_BAR, enabled).apply();
    }

    public boolean isSwipeUpEnabled() {
        return prefs.getBoolean(KEY_SWIPE_UP, true);
    }

    public void setSwipeUpEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SWIPE_UP, enabled).apply();
    }

    public boolean isTrackpadEnabled() {
        return prefs.getBoolean(KEY_TRACKPAD, true);
    }

    public void setTrackpadEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_TRACKPAD, enabled).apply();
    }

    public boolean isPopupEnabled() {
        return prefs.getBoolean(KEY_POPUP, true);
    }

    public void setPopupEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_POPUP, enabled).apply();
    }

    public int getHapticMs() {
        return prefs.getInt(KEY_HAPTIC_MS, 14);
    }

    public void setHapticMs(int ms) {
        prefs.edit().putInt(KEY_HAPTIC_MS, Math.max(0, Math.min(45, ms))).apply();
    }

    public int getBottomPadDp() {
        return prefs.getInt(KEY_BOTTOM_PAD_DP, 4);
    }

    public void setBottomPadDp(int dp) {
        prefs.edit().putInt(KEY_BOTTOM_PAD_DP, Math.max(0, Math.min(48, dp))).apply();
    }

    public boolean isAlwaysShowWithHardwareKeyboard() {
        return prefs.getBoolean(KEY_SHOW_WITH_HW, false);
    }

    public void setAlwaysShowWithHardwareKeyboard(boolean enabled) {
        prefs.edit().putBoolean(KEY_SHOW_WITH_HW, enabled).apply();
    }

    public String getRawMacros() {
        return prefs.getString(KEY_MACROS, DEFAULT_MACROS);
    }

    public void setRawMacros(String raw) {
        prefs.edit().putString(KEY_MACROS, raw == null ? "" : raw).apply();
    }

    public List<String> getMacrosList() {
        String raw = getRawMacros();
        List<String> list = new ArrayList<>();
        if (raw != null) {
            String[] lines = raw.split("\\r?\\n");
            for (String line : lines) {
                if (!line.isEmpty()) {
                    list.add(line);
                }
            }
        }
        return list;
    }
}
