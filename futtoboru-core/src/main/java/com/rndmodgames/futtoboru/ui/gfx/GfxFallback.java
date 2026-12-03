package com.rndmodgames.futtoboru.ui.gfx;

import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;

/**
 * GFX-FALLBACK: why a Match setting draws less than in full, for the "Reduced" mark and its tooltip on the Settings
 * screen. Pure logic over {@link GraphicsQuality} (no GL apart from the guarded {@link #glRenderer()}).
 *
 * <ul>
 * <li>{@link #FORCED}: {@code -Dfuttoboru.gfx.off} turned every module off.</li>
 * <li>{@link #SOFTWARE}: Auto picked Low because the GL renderer draws with the CPU.</li>
 * <li>{@link #QUALITY}: the quality level turns a module off or lowers one of its knobs below the High level.</li>
 * <li>{@link #LIGHT_FAILED}: the light map could not be made on this machine (the flat dusk wash instead).</li>
 * </ul>
 * A switch the player turned off is a choice, not a reduction: no reason.
 */
public final class GfxFallback {

    public static final String FORCED = "settings_match_reduced_forced";
    public static final String SOFTWARE = "settings_match_reduced_software";
    public static final String QUALITY = "settings_match_reduced_quality";
    public static final String LIGHT_FAILED = "settings_match_reduced_light";

    /** The quality module of the lighting row (the light map and the dusk wash). */
    public static final String LIGHT = "light";

    private GfxFallback() {
    }

    /**
     * Whether the current level draws the module less than High does: its {@code on} knob is 0, a knob is lower, or
     * its {@code ticks} knob is higher (it works less often). Ultra is never the reference: Settings offers up to High.
     */
    public static boolean reducedByLevel(GraphicsQuality q, String module) {
        String level = q.quality();
        if (GraphicsQuality.ULTRA.equals(level) || GraphicsQuality.HIGH.equals(level)) {
            return false;
        }
        boolean reduced = false;
        for (String knob : q.knobs(module)) {
            float now = q.knob(module, knob);
            q.select(GraphicsQuality.HIGH);
            float full = q.knob(module, knob);
            q.select(level);
            reduced |= GraphicsQuality.TICKS.equals(knob) ? now > full : now < full;
        }
        return reduced;
    }

    /**
     * The tooltip key of why a Settings switch draws less, or null when it draws in full or the player turned it off.
     *
     * @param q the knobs as the next match will read them ({@link MatchGraphics#apply})
     * @param switchId one of {@link MatchGraphics#SWITCHES}
     * @param chosenOn the player's switch
     * @param auto whether the quality choice is Auto
     * @param renderer {@code glGetString(GL_RENDERER)}, null when unknown
     */
    public static String reason(GraphicsQuality q, String switchId, boolean chosenOn, boolean auto, String renderer) {
        return reason(q, MatchGraphics.modules(switchId), chosenOn, auto, renderer);
    }

    /** As {@link #reason(GraphicsQuality, String, boolean, boolean, String)} for the lighting row (no switch). */
    public static String lightReason(GraphicsQuality q, boolean mapFailed, boolean auto, String renderer) {
        if (q.switches().forcedOff()) {
            return FORCED;
        }
        if (mapFailed) {
            return LIGHT_FAILED;
        }
        return reason(q, List.of(LIGHT), true, auto, renderer);
    }

    private static String reason(GraphicsQuality q, List<String> modules, boolean chosenOn, boolean auto,
            String renderer) {
        if (q.switches().forcedOff()) {
            return FORCED;
        }
        if (!chosenOn) {
            return null;
        }
        for (String module : modules) {
            if (reducedByLevel(q, module)) {
                boolean software = auto && GraphicsQuality.LOW.equals(q.quality())
                        && GraphicsQuality.isSoftwareRenderer(renderer)
                        && System.getProperty(GraphicsQuality.QUALITY_PROPERTY) == null;
                return software ? SOFTWARE : QUALITY;
            }
        }
        return null;
    }

    /** The GL renderer name; null with no GL context or when the driver will not say. */
    public static String glRenderer() {
        try {
            return Gdx.gl == null ? null : Gdx.gl.glGetString(GL20.GL_RENDERER);
        } catch (RuntimeException noGl) {
            return null;
        }
    }
}
