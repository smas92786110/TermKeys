package com.termkeys.ime;

public final class KeyboardTheme {
    public final String id;
    public final String displayName;
    public final int background;
    public final int stripBackground;
    public final int keyBg;
    public final int keyBgPressed;
    public final int specialKeyBg;
    public final int specialKeyBgPressed;
    public final int modActiveBg;
    public final int modLockedBg;
    public final int accentBg;
    public final int accentBgPressed;
    public final int keyBorder;
    public final int textPrimary;
    public final int textSecondary;
    public final int textAccent;
    public final int textModActive;
    public final int popupBg;
    public final int popupBorder;

    public KeyboardTheme(
            String id,
            String displayName,
            int background,
            int stripBackground,
            int keyBg,
            int keyBgPressed,
            int specialKeyBg,
            int specialKeyBgPressed,
            int modActiveBg,
            int modLockedBg,
            int accentBg,
            int accentBgPressed,
            int keyBorder,
            int textPrimary,
            int textSecondary,
            int textAccent,
            int textModActive,
            int popupBg,
            int popupBorder) {
        this.id = id;
        this.displayName = displayName;
        this.background = background;
        this.stripBackground = stripBackground;
        this.keyBg = keyBg;
        this.keyBgPressed = keyBgPressed;
        this.specialKeyBg = specialKeyBg;
        this.specialKeyBgPressed = specialKeyBgPressed;
        this.modActiveBg = modActiveBg;
        this.modLockedBg = modLockedBg;
        this.accentBg = accentBg;
        this.accentBgPressed = accentBgPressed;
        this.keyBorder = keyBorder;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.textAccent = textAccent;
        this.textModActive = textModActive;
        this.popupBg = popupBg;
        this.popupBorder = popupBorder;
    }

    public static final KeyboardTheme TOKYO_NIGHT = new KeyboardTheme(
            "tokyo_night", "Tokyo Night",
            0xFF13151F, // background
            0xFF1A1D2B, // stripBackground
            0xFF24283B, // keyBg
            0xFF3B4261, // keyBgPressed
            0xFF1D2130, // specialKeyBg
            0xFF333952, // specialKeyBgPressed
            0xFF3D59A1, // modActiveBg
            0xFF9ECE6A, // modLockedBg
            0xFF7AA2F7, // accentBg
            0xFF5D85D8, // accentBgPressed
            0xFF2F3549, // keyBorder
            0xFFE2E8F8, // textPrimary
            0xFF7E89B0, // textSecondary
            0xFF10131C, // textAccent
            0xFFFFFFFF, // textModActive
            0xFF2E344E, // popupBg
            0xFF7AA2F7  // popupBorder
    );

    public static final KeyboardTheme AMOLED_BLACK = new KeyboardTheme(
            "amoled_black", "AMOLED Pitch Black",
            0xFF000000,
            0xFF090A0D,
            0xFF14161B,
            0xFF2A2F3A,
            0xFF0E1014,
            0xFF232730,
            0xFF1E4D35,
            0xFF3DDC84,
            0xFF3DDC84,
            0xFF2AB368,
            0xFF22262E,
            0xFFF2F5FA,
            0xFF7A8599,
            0xFF000000,
            0xFFFFFFFF,
            0xFF1E222B,
            0xFF3DDC84
    );

    public static final KeyboardTheme DRACULA = new KeyboardTheme(
            "dracula", "Dracula",
            0xFF1E1F29,
            0xFF252734,
            0xFF2C2F3E,
            0xFF44475A,
            0xFF242634,
            0xFF3B3E52,
            0xFF6272A4,
            0xFFBD93F9,
            0xFF50FA7B,
            0xFF38D460,
            0xFF3A3D52,
            0xFFF8F8F2,
            0xFF8C97BD,
            0xFF1A1C24,
            0xFFFFFFFF,
            0xFF383B4E,
            0xFFBD93F9
    );

    public static final KeyboardTheme SOLARIZED_DARK = new KeyboardTheme(
            "solarized_dark", "Solarized Dark",
            0xFF00212B,
            0xFF052B36,
            0xFF073642,
            0xFF145262,
            0xFF032A35,
            0xFF0F4452,
            0xFF268BD2,
            0xFF859900,
            0xFF2AA198,
            0xFF1F7F78,
            0xFF0E4756,
            0xFFEEE8D5,
            0xFF839496,
            0xFF00212B,
            0xFFFFFFFF,
            0xFF0D4452,
            0xFF2AA198
    );

    public static final KeyboardTheme LIGHT_MONO = new KeyboardTheme(
            "light_mono", "Light Mono",
            0xFFE2E6EC,
            0xFFD6DBE3,
            0xFFFFFFFF,
            0xFFD0D7E2,
            0xFFCBD2DC,
            0xFFB4BECE,
            0xFF2563EB,
            0xFF059669,
            0xFF1D4ED8,
            0xFF1E40AF,
            0xFFC4CCD8,
            0xFF111827,
            0xFF64748B,
            0xFFFFFFFF,
            0xFFFFFFFF,
            0xFFFFFFFF,
            0xFF2563EB
    );

    public static final KeyboardTheme[] ALL = new KeyboardTheme[]{
            TOKYO_NIGHT, AMOLED_BLACK, DRACULA, SOLARIZED_DARK, LIGHT_MONO
    };

    public static KeyboardTheme byId(String id) {
        if (id != null) {
            for (KeyboardTheme t : ALL) {
                if (t.id.equals(id)) {
                    return t;
                }
            }
        }
        return TOKYO_NIGHT;
    }
}
