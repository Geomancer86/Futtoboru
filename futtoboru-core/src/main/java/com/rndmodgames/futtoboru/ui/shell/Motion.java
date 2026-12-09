package com.rndmodgames.futtoboru.ui.shell;

// Ported from DarkBlade core/src/main/java/com/rndmodgames/darkblade/settings/Motion.java (U-20a)
/**
 * U-20a: the timing of the front-end transitions (a screen change, a dialog opening, a fade in). Each takes the fast
 * duration of the theme, capped so the interface never waits on it; none with reduced motion or in a theme without
 * motion. The curve is a smoothstep (plain floats, no allocation).
 */
public final class Motion {

    /** a dialog or a window grows and fades in within this */
    public static final float DIALOG_MAX = 0.12f;

    /** a panel fades in within this */
    public static final float FADE_MAX = 0.15f;

    /** a new screen fades in from the theme background within this (120 to 180 ms) */
    public static final float SCREEN_MAX = 0.18f;

    /** the scale a dialog starts from */
    public static final float POP_FROM = 0.94f;

    private Motion() {
    }

    /**
     * @param themeFast the fast duration of the theme in seconds (0: a theme without motion)
     * @param cap       the longest the transition may take
     * @param reduced   reduced motion is on
     * @return the duration in seconds; 0 for none
     */
    public static float duration(float themeFast, float cap, boolean reduced) {
        return reduced || themeFast <= 0f ? 0f : Math.min(themeFast, cap);
    }

    /** how far along the transition is, 0 to 1 (1 at once for no duration) */
    public static float progress(float elapsed, float duration) {
        if (duration <= 0f) {
            return 1f;
        }
        return Math.max(0f, Math.min(1f, elapsed / duration));
    }

    /** the eased amount, 0 to 1 (a smoothstep of the progress) */
    public static float eased(float elapsed, float duration) {
        float p = progress(elapsed, duration);
        return p * p * (3f - 2f * p);
    }

    /** the scale of a dialog for an eased amount */
    public static float popScale(float eased) {
        return POP_FROM + (1f - POP_FROM) * eased;
    }
}
