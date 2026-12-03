package com.rndmodgames.futtoboru.ui.shell;

import com.rndmodgames.PreferencesManager;

// Ported from DarkBlade core/src/main/java/com/rndmodgames/darkblade/settings/UiThemeOptions.java (U-20a)
/**
 * U-20a: the front-end look the player chose: the theme ({@link ShellTheme#IDS}) and reduced motion (no screen fade,
 * no pops). Read once from the preferences in {@code Futtoboru.create()}; pure logic otherwise (tests set it directly).
 */
public final class ShellOptions {

    private static String themeId = ShellTheme.DEFAULT_ID;
    private static boolean reducedMotion;

    private ShellOptions() {
    }

    public static String themeId() {
        return themeId;
    }

    /** an unknown or missing id gives the default theme */
    public static void setThemeId(String id) {
        themeId = normalize(id);
    }

    public static boolean reducedMotion() {
        return reducedMotion;
    }

    public static void setReducedMotion(boolean reduced) {
        reducedMotion = reduced;
    }

    /** the id when it is a shipped theme, else {@link ShellTheme#DEFAULT_ID} */
    public static String normalize(String id) {
        String trimmed = id == null ? null : id.trim();
        return trimmed != null && ShellTheme.IDS.contains(trimmed) ? trimmed : ShellTheme.DEFAULT_ID;
    }

    /** reads the saved theme and reduced motion (defaults when none) */
    public static void load(PreferencesManager preferences) {
        if (preferences == null) {
            return;
        }
        themeId = normalize(preferences.getUiTheme());
        reducedMotion = preferences.getReducedMotion();
        AccessOptions.setTextSize(preferences.getTextSize());
        AccessOptions.setHighContrast(preferences.getHighContrast());
        AccessOptions.setColourBlindSafe(preferences.getColourBlindSafe());
        AccessOptions.setLargeBall(preferences.getLargeBall());
    }

    /** tests */
    public static void reset() {
        themeId = ShellTheme.DEFAULT_ID;
        reducedMotion = false;
        AccessOptions.reset();
    }
}
