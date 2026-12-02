package com.rndmodgames.futtoboru.ui.shell;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.badlogic.gdx.graphics.Color;

/**
 * U-20h: the semantic colour tokens of {@code ui/theme.json} ({@code text.*}, {@code accent}, {@code state.*},
 * {@code rating.*}, {@code category.*}...) for a front-end theme, so the in-game screens that ask
 * {@code UiTheme.color("state.positive")} read well on every theme: the meaning stays (green is good, the rating bands
 * run gold to red), the shade is made for the theme's panel. On the light theme (Broadsheet) the shades are dark, so no
 * cream text lands on the cream paper.
 *
 * <p>Every text token is pushed (toward white on a dark theme, toward black on a light one) until it has at least
 * {@link #MIN_CONTRAST}:1 against both the panel (as drawn over the backdrop) and the backdrop itself. The classic
 * (stock) theme overrides nothing: the old colours stay.
 *
 * <p>Plain logic, no GL: unit tested ({@code ThemeTokensTest}).
 */
public final class ThemeTokens {

    /** WCAG AA for body text */
    public static final float MIN_CONTRAST = 4.5f;

    /** the tokens drawn as a fill behind text (not as text) */
    public static final String ROW_OWN = "table.row.own";

    private static final Map<ShellTheme, Map<String, Color>> CACHE = new HashMap<>();

    private final ShellTheme theme;
    private final boolean light;
    private final Color panel;
    private final Color ground;
    private final Map<String, Color> tokens = new LinkedHashMap<>();

    private ThemeTokens(ShellTheme theme) {
        this.theme = theme;
        this.ground = opaque(theme.background);
        this.panel = over(theme.panel, theme.panelAlpha, ground);
        this.light = luminance(panel) > 0.4f;
        if (!theme.isStock()) {
            build();
        }
    }

    /** the token colours of {@code theme} (empty for a stock theme), read once */
    public static synchronized Map<String, Color> of(ShellTheme theme) {
        return CACHE.computeIfAbsent(theme, t -> Collections.unmodifiableMap(new ThemeTokens(t).tokens));
    }

    /** the colour of {@code token} in the current front-end theme, or null to keep the one of ui/theme.json */
    public static Color current(String token) {
        Color color = of(ShellTheme.current()).get(token);
        // CRAM-ACC: high contrast and colour-blind-safe ratings on top of the theme's shade
        return AccessOptions.adjust(token, color == null ? null : new Color(color));
    }

    /** the panel colour the content is drawn on (the panel over the backdrop centre), opaque */
    public static Color panelOf(ShellTheme theme) {
        return over(theme.panel, theme.panelAlpha, opaque(theme.background));
    }

    // ------------------------------------------------------------------ the tokens

    private void build() {
        Color text = opaque(theme.text);
        Color dim = opaque(theme.textDim);
        Color accent = opaque(theme.accent);
        Color danger = opaque(theme.danger);

        Color positive = hue("7cc47f", "2e6b30");
        Color warning = hue("e0a84e", "85570a");
        Color gold = hue("e2bf55", "7a5c00");
        Color goodGreen = hue("a8d89a", "4a7a2a");
        Color negative = readable(danger);

        put("text.primary", text);
        put("text.secondary", readable(dim));
        put("text.muted", readable(mix(dim, panel, 0.25f)));
        put("text.read", readable(dim));
        put("text.unread", text);
        put("text.heading", readable(accent));
        put("accent", readable(accent));
        put("selection", readable(accent));
        put("indicator.unread", readable(accent));

        put("state.positive", positive);
        put("state.negative", negative);
        put("state.warning", warning);
        put("state.winner", gold);
        put("state.critical", negative);
        put("state.injured", negative);
        put("status.filled", positive);
        put("status.vacant", negative);
        put("application.offer", positive);
        put("application.rejected", negative);
        put("modifier.up", positive);
        put("modifier.down", negative);
        put("match.winner", positive);
        put("draw.opponent", goodGreen);
        put("trend.up", positive);
        put("trend.down", negative);
        put("trend.flat", readable(dim));

        // quality bands, gold to red, the middle one the plain text
        put("rating.exceptional", gold);
        put("rating.excellent", hue("6fcf6f", "1f6b1f"));
        put("rating.good", goodGreen);
        put("rating.average", text);
        put("rating.below", hue("e8b27a", "9a5a1a"));
        put("rating.poor", hue("ef8e7c", "a3271b"));

        // the inbox categories: one hue each, readable
        put("category.league", hue("6fc3cf", "1f6470"));
        put("category.cup", gold);
        put("category.authority", hue("e39a52", "8a4a0a"));
        put("category.match", positive);
        put("category.job", hue("d58ac8", "7a2a6a"));
        put("category.system", text);
        put("category.recruitment", hue("a9a9ec", "3a3a8a"));

        // the player's club row in a table: a wash of the accent on the panel (the text stays readable on it)
        put(ROW_OWN, mix(panel, accent, light ? 0.14f : 0.18f));
    }

    private void put(String token, Color color) {
        tokens.put(token, color);
    }

    /** one hue in two shades: the light one for a dark theme, the dark one for a light theme; made readable */
    private Color hue(String forDark, String forLight) {
        return readable(opaque(Color.valueOf(light ? forLight : forDark)));
    }

    /** {@code color} pushed away from the panel until it reads on the panel and on the backdrop */
    private Color readable(Color color) {
        return ensureContrast(color, light, MIN_CONTRAST, panel, ground);
    }

    // ------------------------------------------------------------------ colour maths (WCAG 2)

    /** the colour mixed toward black (light ground) or white (dark ground) until its contrast is at least target */
    static Color ensureContrast(Color color, boolean lightGround, float target, Color... grounds) {
        Color toward = lightGround ? Color.BLACK : Color.WHITE;
        Color result = opaque(color);
        for (int step = 0; step < 40 && minContrast(result, grounds) < target; step++) {
            result = mix(result, toward, 0.05f);
        }
        return result;
    }

    static float minContrast(Color color, Color... grounds) {
        float min = Float.MAX_VALUE;
        for (Color ground : grounds) {
            min = Math.min(min, contrast(color, ground));
        }
        return min;
    }

    /** the WCAG contrast ratio of two opaque colours, 1 to 21 */
    public static float contrast(Color a, Color b) {
        float la = luminance(a);
        float lb = luminance(b);
        return (Math.max(la, lb) + 0.05f) / (Math.min(la, lb) + 0.05f);
    }

    /** the WCAG relative luminance of an opaque colour */
    public static float luminance(Color c) {
        return 0.2126f * linear(c.r) + 0.7152f * linear(c.g) + 0.0722f * linear(c.b);
    }

    private static float linear(float channel) {
        return channel <= 0.03928f ? channel / 12.92f : (float) Math.pow((channel + 0.055f) / 1.055f, 2.4f);
    }

    static Color mix(Color from, Color to, float t) {
        return new Color(from.r + (to.r - from.r) * t, from.g + (to.g - from.g) * t, from.b + (to.b - from.b) * t, 1f);
    }

    /** {@code top} at {@code alpha} drawn over the opaque {@code bottom} */
    static Color over(Color top, float alpha, Color bottom) {
        return mix(bottom, top, alpha);
    }

    private static Color opaque(Color c) {
        return new Color(c.r, c.g, c.b, 1f);
    }
}
