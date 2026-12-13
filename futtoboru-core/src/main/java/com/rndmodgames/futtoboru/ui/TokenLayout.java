package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.Color;

/**
 * TB-R2: the pure rules of a board token, with no drawing: how a man's name reads on the plate ("E. Marsland"), the
 * pill, the fit band's glow and the ink that stays readable on a shirt. The actor draws what this says.
 */
public final class TokenLayout {

    /** how the glow of a band is drawn: the theme token of its colour, additive or normal blend, its strength */
    public record Glow(String token, boolean additive, float alpha) {
    }

    /** a glow on a dark skin ({@code glowAdditive} in the skin's data) is added to the ground (additive blend), on a light skin it is laid over it */
    static final float ADDITIVE_ALPHA = 0.85f;
    static final float NORMAL_ALPHA = 0.6f;

    private TokenLayout() {
    }

    /**
     * The name plate: the first name's initial and the surname ("Edward", "Marsland" gives "E. Marsland"). A man known
     * by his surname only keeps it; empty gives "".
     */
    public static String plate(String first, String last) {
        String l = last == null ? "" : last.trim();
        String f = first == null ? "" : first.trim();
        if (f.isEmpty() || l.isEmpty()) {
            return l.isEmpty() ? f : l;
        }
        int cp = f.codePointAt(0);
        return new String(Character.toChars(Character.toUpperCase(cp))) + ". " + l;
    }

    /** the plate of a full name text: the first word becomes its initial, the rest is the surname */
    public static String plate(String full) {
        if (full == null || full.isBlank()) {
            return "";
        }
        String t = full.trim();
        int cut = t.indexOf(' ');
        if (cut < 0 || (cut == 2 && t.charAt(1) == '.')) {
            return t; // one word, or "E. Marsland" already
        }
        return plate(t.substring(0, cut), t.substring(cut + 1));
    }

    /** the role pill's text: the role as the model gives it, trimmed; none gives "" (no pill is drawn) */
    public static String pill(String role) {
        return role == null ? "" : role.trim();
    }

    /** the word inside the disc: the era's place word, trimmed */
    public static String placeWord(String place) {
        return place == null ? "" : place.trim();
    }

    /** the glow of a fit band (1..5); null for no band. Additive on a dark skin, a normal blend on a light one. */
    public static Glow glow(int band, boolean darkSkin) {
        if (band < 1) {
            return null;
        }
        int b = Math.min(5, band);
        return new Glow("fit.glow." + b, darkSkin, darkSkin ? ADDITIVE_ALPHA : NORMAL_ALPHA);
    }

    /** the luma of a colour, 0..1 */
    public static float luma(Color c) {
        return 0.299f * c.r + 0.587f * c.g + 0.114f * c.b;
    }

    /** the ink of a word on a shirt: the dark ink on a light shirt, the light ink on a dark one */
    public static Color ink(Color shirt) {
        return luma(shirt) > 0.6f ? UiTheme.color("token.ink.dark") : UiTheme.color("token.ink.light");
    }

    /** the shirt faded into the board's ground (a chalk token is a shirt drawn in chalk): {@code t} 0 keeps the shirt */
    public static Color faded(Color shirt, Color ground, float t) {
        return shirt.cpy().lerp(ground, Math.max(0f, Math.min(1f, t)));
    }

    /** the rim of a disc: the shirt shaded towards black */
    public static Color rim(Color shirt) {
        return shirt.cpy().lerp(UiTheme.color("token.shadow"), 0.45f);
    }

    /** the scale a text of {@code natural} width takes to fit {@code avail}: 1 when it fits, never below {@code floor} */
    public static float fitScale(float natural, float avail, float floor) {
        if (natural <= 0f || avail <= 0f || natural <= avail) {
            return 1f;
        }
        return Math.max(floor, avail / natural);
    }
}
