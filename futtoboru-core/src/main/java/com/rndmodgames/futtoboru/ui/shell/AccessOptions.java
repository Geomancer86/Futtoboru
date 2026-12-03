package com.rndmodgames.futtoboru.ui.shell;

import java.util.List;

import com.badlogic.gdx.graphics.Color;

/**
 * CRAM-ACC (SETTINGS_V2 section 4): the accessibility choices of the player, kept as preferences (never in a save):
 * the text size of the shell fonts, high contrast, and colour-blind-safe ratings (blue to orange instead of green to
 * red; the D46 stars follow). Pure logic; read once from the preferences in {@code Futtoboru.create()}.
 */
public final class AccessOptions {

    /** text size ids, in the order of the Settings choice */
    public static final String SMALL = "small";
    public static final String NORMAL = "normal";
    public static final String LARGE = "large";
    public static final List<String> TEXT_SIZES = List.of(SMALL, NORMAL, LARGE);

    /** WCAG AAA body text, the target of high contrast */
    public static final float HIGH_CONTRAST = 7f;

    private static String textSize = NORMAL;
    private static boolean highContrast;
    private static boolean colourBlindSafe;
    private static boolean largeBall;

    private static final Color BLUE_LIGHT = Color.valueOf("5aa9ff");
    private static final Color BLUE_DARK = Color.valueOf("1f5fa8");
    private static final Color ORANGE_LIGHT = Color.valueOf("ff9a3c");
    private static final Color ORANGE_DARK = Color.valueOf("a34a00");

    private AccessOptions() {
    }

    public static String textSize() {
        return textSize;
    }

    /** an unknown id gives Normal */
    public static void setTextSize(String id) {
        textSize = normalize(id);
    }

    public static String normalize(String id) {
        String trimmed = id == null ? null : id.trim();
        return trimmed != null && TEXT_SIZES.contains(trimmed) ? trimmed : NORMAL;
    }

    /** the factor the shell font sizes are multiplied by */
    public static float textFactor() {
        switch (textSize) {
        case SMALL:
            return 0.9f;
        case LARGE:
            return 1.2f;
        default:
            return 1f;
        }
    }

    public static boolean highContrast() {
        return highContrast;
    }

    public static void setHighContrast(boolean on) {
        highContrast = on;
    }

    public static boolean colourBlindSafe() {
        return colourBlindSafe;
    }

    public static void setColourBlindSafe(boolean on) {
        colourBlindSafe = on;
    }

    /** FUT-03 D-06: the ball drawn larger in the match viewer (view only) */
    public static boolean largeBall() {
        return largeBall;
    }

    public static void setLargeBall(boolean on) {
        largeBall = on;
    }

    /** what a skin made now looks like (text size and contrast): a changed key means the skin is made again */
    public static String skinKey() {
        return textSize + (highContrast ? "+hc" : "");
    }

    /** tests */
    public static void reset() {
        textSize = NORMAL;
        highContrast = false;
        colourBlindSafe = false;
        largeBall = false;
    }

    // ------------------------------------------------------------------ colours

    /**
     * The colour of a semantic token with the accessibility choices applied; {@code base} is what the theme gives (null
     * for a stock theme: theme.json keeps it). Null back keeps the colour as it is.
     */
    public static Color adjust(String token, Color base) {
        Color result = base;
        if (colourBlindSafe) {
            Color cb = colourBlind(token);
            if (cb != null) {
                result = cb;
            }
        }
        if (highContrast) {
            result = contrast(token, result);
        }
        return result == null ? null : new Color(result);
    }

    private static boolean lightGround() {
        return ThemeTokens.luminance(ThemeTokens.panelOf(ShellTheme.current())) > 0.4f;
    }

    /** blue (good) to orange (bad), the middle band keeps its colour; the shade fits the ground */
    static Color colourBlind(String token) {
        boolean light = lightGround();
        Color blue = light ? BLUE_DARK : BLUE_LIGHT;
        Color orange = light ? ORANGE_DARK : ORANGE_LIGHT;
        switch (token) {
        case "rating.exceptional":
        case "rating.excellent":
        case "rating.good":
        case "state.positive":
        case "state.winner":
        case "status.filled":
        case "application.offer":
        case "modifier.up":
        case "match.winner":
        case "trend.up":
        case "draw.opponent":
            return blue;
        case "rating.below":
        case "rating.poor":
        case "state.negative":
        case "state.critical":
        case "state.injured":
        case "status.vacant":
        case "application.rejected":
        case "modifier.down":
        case "trend.down":
            return orange;
        default:
            return null;
        }
    }

    /** text tokens go to plain white or black; every other coloured token is pushed to {@link #HIGH_CONTRAST}:1 */
    private static Color contrast(String token, Color color) {
        boolean light = lightGround();
        if (token.startsWith("text.")) {
            return light ? Color.BLACK : Color.WHITE;
        }
        if (color == null) {
            return null;
        }
        Color panel = ThemeTokens.panelOf(ShellTheme.current());
        return ThemeTokens.ensureContrast(color, light, HIGH_CONTRAST, panel);
    }

    /** the front-end text colour of a skin: the theme's, plain white or black under high contrast */
    static Color shellText(Color themeText) {
        if (!highContrast) {
            return themeText;
        }
        return new Color(lightGround() ? Color.BLACK : Color.WHITE);
    }
}
