package com.rndmodgames.futtoboru.ui.gfx;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * CRAM-MATCH-UI: the player's Match settings (docs/design/MATCH_AUDIO_GRAPHICS.md section 4.4) as plain values, and
 * how they reach the viewer's {@link GraphicsQuality} and {@link VfxSwitches}. Preference keys are
 * {@code settings.<id>}; a missing or unknown value reads as the default, so a new install and an old save agree.
 * Pure logic (no GL, no preferences object): the reader is a function from a key to its stored text or null.
 */
public final class MatchGraphics {

    private MatchGraphics() {
    }

    public static final String QUALITY = "match_quality";
    public static final String CAMERA = "match_camera";
    public static final String PIXEL_SIZE = "match_pixel_size";

    public static final String AUTO = "auto";
    public static final String CLOSE = "close";
    public static final String WIDE = "wide";

    /** Effect switches (all on by default), as the Settings rows name them. */
    public static final String CROWD = "gfx_crowd";
    public static final String WEATHER = "gfx_weather";
    public static final String SHADOWS = "gfx_shadows";
    public static final String MARKS = "gfx_marks";
    public static final String GROUND = "gfx_ground";
    /** FUT-03 D-06: ball rim, trail, bounce squash and drop line; D-04: the ring under the ball carrier */
    public static final String BALL_AIDS = "gfx_ball_aids";
    public static final String CARRIER_RING = "gfx_carrier_ring";
    public static final String SHAKE = "gfx_shake";
    /** FUT-03 D-10 / C-13: the sepia and newsprint frame of the goal replay (on by default; replays only) */
    public static final String PLATE = "gfx_plate";

    public static final List<String> SWITCHES = List.of(CROWD, WEATHER, SHADOWS, MARKS, GROUND, SHAKE, BALL_AIDS,
            CARRIER_RING, PLATE);
    public static final List<String> QUALITY_CHOICES = List.of(AUTO, GraphicsQuality.LOW, GraphicsQuality.MEDIUM,
            GraphicsQuality.HIGH);
    public static final List<String> CAMERA_CHOICES = List.of(CLOSE, WIDE);
    public static final List<String> PIXEL_CHOICES = List.of(AUTO, "1", "2", "3");

    public static final String TRUE = "true";
    public static final String FALSE = "false";

    /** The preference key of a setting id. */
    public static String prefKey(String id) {
        return "settings." + id;
    }

    /** The visual modules of {@code gfx/quality.json} that one switch turns on and off. */
    public static List<String> modules(String switchId) {
        switch (switchId) {
        case CROWD:
            return List.of("crowd");
        case WEATHER:
            return List.of("weather", "fog", "clouds");
        case SHADOWS:
            return List.of("shadows");
        case MARKS:
            return List.of("marks");
        case GROUND:
            return List.of("touchline", "skyline", "smoke");
        case SHAKE:
            return List.of("camera_fx");
        case BALL_AIDS:
            return List.of("ball_aids");
        case CARRIER_RING:
            return List.of("carrier_ring");
        case PLATE:
            return List.of("plate");
        default:
            throw new IllegalArgumentException("not a match graphics switch: " + switchId);
        }
    }

    /** One of {@link #QUALITY_CHOICES}; {@link #AUTO} for anything else. */
    public static String quality(String stored) {
        return stored != null && QUALITY_CHOICES.contains(stored) ? stored : AUTO;
    }

    public static String camera(String stored) {
        return WIDE.equals(stored) ? WIDE : CLOSE;
    }

    /** One of {@link #PIXEL_CHOICES}; {@link #AUTO} for anything else. */
    public static String pixelSize(String stored) {
        return stored != null && PIXEL_CHOICES.contains(stored) ? stored : AUTO;
    }

    /** A switch is on unless it was stored as "false". */
    public static boolean on(String stored) {
        return !FALSE.equals(stored);
    }

    /** Magnification for a pixel size choice; 0 for Auto (the window picks). */
    public static int magnification(String pixelSize) {
        String p = pixelSize(pixelSize);
        return AUTO.equals(p) ? 0 : Integer.parseInt(p);
    }

    /**
     * Puts the saved choices into the viewer's knobs: the quality level (Auto asks the renderer, so a CPU renderer
     * gets Low: finding G-1) and the module switches. {@code -Dfuttoboru.gfx.quality} still wins over a choice.
     *
     * @param read key (as {@link #prefKey}) to stored text, null when none
     * @param renderer {@code glGetString(GL_RENDERER)}, null when unknown
     * @return the level now in use
     */
    public static String apply(GraphicsQuality quality, UnaryOperator<String> read, String renderer) {
        String chosen = quality(read.apply(prefKey(QUALITY)));
        if (AUTO.equals(chosen)) {
            quality.adoptRenderer(renderer);
            // VIEW-QPICK: Auto follows the first-open measurement; a CPU renderer stays Low, the command line wins
            String suggested = read.apply(prefKey(QualityPick.SUGGESTED));
            if (QualityPick.valid(suggested) && !GraphicsQuality.isSoftwareRenderer(renderer)
                    && System.getProperty(GraphicsQuality.QUALITY_PROPERTY) == null) {
                quality.select(suggested);
            }
        } else if (System.getProperty(GraphicsQuality.QUALITY_PROPERTY) == null) {
            quality.select(chosen);
        }
        VfxSwitches switches = quality.switches();
        for (String id : SWITCHES) {
            boolean on = on(read.apply(prefKey(id)));
            for (String module : modules(id)) {
                if (switches.hasSwitch(module)) {
                    switches.setModule(module, on);
                }
            }
        }
        return quality.quality();
    }

    /** Whether a goal or a hard challenge may shake the camera: its switch is on and Reduce motion is off. */
    public static boolean shakeAllowed(UnaryOperator<String> read, boolean reducedMotion) {
        return !reducedMotion && on(read.apply(prefKey(SHAKE)));
    }
}
