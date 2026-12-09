package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * E-06: the fireworks display of an occasion (a ground opening, a gala or exhibition evening), view only. After the
 * final whistle, at dusk or night, and only where the era table allows {@code fireworks-display} for the match's
 * day and occasion, a short run of rockets climbs from the pitch and bursts into gold, red or blue stars with
 * sparks falling after them. Rockets, bursts and sparks are events of the particle pool (emissive and additive, with
 * a {@code light} so they light the light map). The whole show is a closed form of (the match's vfx seed, the shot
 * number): when a shot goes off, where, and what colour, are fixed by the hash and the view clock alone, so the same
 * match always shows the same display and a late frame loses nothing. The number of shots is the {@code fireworks}
 * knob of the {@code particles} module. Nothing touches the match or the state hash.
 */
public final class Fireworks {

    public static final String EFFECT = "fireworks-display";
    /** The quality module whose fireworks knob sizes the show; the module of ParticlePass. */
    static final String MODULE = "particles";
    public static final String KNOB = "fireworks";
    /** Most shots of a show (the knob is clamped to it). */
    public static final int MAX_SHOTS = 12;
    /** Seconds after the whistle before the first rocket (the men are leaving). placeholder (D30) */
    public static final double DELAY_SECONDS = 4.0;
    /** Gap between shots, base and jitter, s. placeholder (D30) */
    public static final double GAP_SECONDS = 1.4, GAP_JITTER = 0.8;
    /** Seconds a rocket climbs before it bursts (the rocket emitter's life). */
    public static final double RISE_SECONDS = 1.0;
    /** Height of a burst, m: the rocket's climb after {@link #RISE_SECONDS} (19 m/s up against 10 m/s2). */
    public static final double HEIGHT_M = 19.0 * RISE_SECONDS - 0.5 * 10.0 * RISE_SECONDS * RISE_SECONDS;
    /** Darkness (LightGrade.darkness) from which the display is shown. placeholder (D30) */
    public static final double MIN_DARK = 0.35;

    private static final long SALT = 0x4657_4B53L;

    private final ViewFrame view;
    private int next;
    private boolean burst;
    private int pushed;
    private final double[] at = new double[4];

    public Fireworks(ViewFrame view) {
        this.view = view;
    }

    /** Shot {@code i}: {@code out = {launch seconds after the whistle, x, y, colour 0..2}}. A pure function of the seed. */
    public static void shot(long seed, int i, PitchGeometry g, double[] out) {
        double t = DELAY_SECONDS;
        for (int k = 0; k < i; k++) {
            t += GAP_SECONDS + GAP_JITTER * unit(VfxEvents.mix(seed * 31 + SALT + k));
        }
        long h = VfxEvents.mix(seed * 31 + SALT + 0x1000L + i);
        out[0] = t;
        out[1] = (unit(h) * 2 - 1) * g.halfLength() * 0.6;
        out[2] = (unit(VfxEvents.mix(h)) * 2 - 1) * g.halfWidth() * 0.4;
        out[3] = Math.floor(unit(VfxEvents.mix(h + 7)) * 3);
    }

    /** The shots this view fires (0 = none): the final whistle, the era table, dusk and the quality level agree. */
    int shots() {
        GraphicsQuality q = view.quality();
        if (!q.on(MODULE) || !q.knobs(MODULE).contains(KNOB) || !view.fullTime()
                || view.pitch() == null || view.atmosphere() == null || !AtmosphereEmitters.allowed(view, EFFECT)
                || view.kickOff() == null || darkness() < MIN_DARK) {
            return 0;
        }
        return Math.max(0, Math.min(MAX_SHOTS, (int) q.knob(MODULE, KNOB)));
    }

    private double darkness() {
        double elevation = LightGrade.elevationAt(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                view.longitude());
        return LightGrade.darkness(elevation);
    }

    /** Queues the rockets and bursts that have come due; call once per live frame. */
    public void emit() {
        double since = view.sinceWhistle();
        if (Double.isNaN(since)) {
            next = 0;
            burst = false;
            return;
        }
        int n = shots();
        long seed = view.vfxSeed();
        double whistle = view.viewSeconds() - since;
        while (next < n) {
            shot(seed, next, view.pitch(), at);
            double launch = whistle + at[0];
            if (!burst) {
                if (view.viewSeconds() < launch) {
                    return;
                }
                view.vfx().push(VfxCatalog.Event.FIREWORK_ROCKET, at[1], at[2], 0, 1.0, 0, 0,
                        VfxEvents.seedOf(seed, next, VfxCatalog.Event.FIREWORK_ROCKET, 0), launch);
                burst = true;
                pushed++;
            }
            double top = launch + RISE_SECONDS;
            if (view.viewSeconds() < top) {
                return;
            }
            VfxCatalog.Event kind = switch ((int) at[3]) {
                case 0 -> VfxCatalog.Event.FIREWORK_BURST_GOLD;
                case 1 -> VfxCatalog.Event.FIREWORK_BURST_RED;
                default -> VfxCatalog.Event.FIREWORK_BURST_BLUE;
            };
            view.vfx().push(kind, at[1], at[2], HEIGHT_M, 1.0, 0, 0, VfxEvents.seedOf(seed, next, kind, 0), top);
            view.vfx().push(VfxCatalog.Event.FIREWORK_SPARKS, at[1], at[2], HEIGHT_M, 1.0, 0, 0,
                    VfxEvents.seedOf(seed, next, VfxCatalog.Event.FIREWORK_SPARKS, 0), top);
            pushed++;
            burst = false;
            next++;
        }
    }

    /** Rockets and bursts pushed since the start (tests). */
    public int pushed() {
        return pushed;
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }
}
