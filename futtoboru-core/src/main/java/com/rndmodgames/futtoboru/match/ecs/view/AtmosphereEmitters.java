package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * C-08 / E-03: pipe haze, cigarette embers and struck matches over the banks, the smoke family beside {@link
 * VfxEventPass}'s breath. Each is asked of the era table through the match's {@link AtmosphereContext} (default deny:
 * no context, no look) and scaled by how full the ground is. A fixed set of sources per look stands at places fixed by
 * the match's {@link ViewFrame#vfxSeed()}; each has its own rhythm on the view clock and, at each beat, puffs or
 * glows with a chance fixed by (seed, beat, source). Nothing is random per frame and nothing touches the match, so the
 * same match always smokes the same way and a scrubbed replay agrees. Counts per quality level are the
 * {@code haze}, {@code embers} and {@code flares} knobs of the {@code particles} module; the particles are {@code
 * ambient}, so they live under the pool's ambient quota and never starve a ball effect.
 */
public final class AtmosphereEmitters {

    /** The quality module whose knobs (haze, embers, flares) size the sources; the module of {@link ParticlePass}. */
    static final String MODULE = "particles";
    public static final String HAZE = "pipe-haze";
    public static final String EMBERS = "cigarette-embers";
    public static final String FLARES = "match-flares";
    public static final String BREATH = "breath-vapour";

    /** Most sources of one look (the knob is clamped to it). */
    static final int MAX_SOURCES = 24;
    /** Seconds between two beats of a source, shortest and longest. placeholder (D30) */
    static final double HAZE_PERIOD_MIN = 1.6, HAZE_PERIOD_MAX = 3.0;
    static final double EMBER_PERIOD_MIN = 2.6, EMBER_PERIOD_MAX = 4.6;
    static final double FLARE_PERIOD_MIN = 12, FLARE_PERIOD_MAX = 26;
    /** Chance a flare beat strikes a match (of 1). placeholder (D30) */
    static final double FLARE_CHANCE = 0.45;
    /** Darkness (LightGrade.darkness) from which matches are struck. placeholder (D30) */
    static final double FLARE_MIN_DARK = 0.2;
    /** Haze never sits below the rope: lowest height of a puff, m. */
    static final double HAZE_Z_MIN = 3.0, HAZE_Z_MAX = 6.0;

    private static final long SALT_HAZE = 0x4841_5A45L;
    private static final long SALT_EMBER = 0x454D_4252L;
    private static final long SALT_FLARE = 0x464C_4152L;

    private final ViewFrame view;
    private final long[][] last = new long[3][MAX_SOURCES];
    private long pushed;
    private final DarknessCue darkCue;

    public AtmosphereEmitters(ViewFrame view) {
        this.view = view;
        this.darkCue = new DarknessCue(view);
        view.setDarknessCue(darkCue);
        for (long[] l : last) {
            Arrays.fill(l, Long.MIN_VALUE);
        }
    }

    /** Is this effect allowed for the match at all (the era table's verdict; no context or table = false). */
    public static boolean allowed(ViewFrame view, String effect) {
        AtmosphereContext ctx = view.atmosphere();
        return ctx != null && ctx.allow(view.atmosphereEra(), effect).allowed();
    }

    /** The era's share of the crowd for the effect, 0 when denied. */
    public static double share(ViewFrame view, String effect) {
        AtmosphereContext ctx = view.atmosphere();
        if (ctx == null || ctx.day() == null) {
            return 0;
        }
        AtmosphereEra.Verdict v = ctx.allow(view.atmosphereEra(), effect);
        return v.allowed() ? view.atmosphereEra().share(effect, ctx.day(), ctx.region(), ctx.eventKinds()) : 0;
    }

    /** Queues this frame's puffs, glows and flares into the view event queue; call once per frame while live. */
    public void emit() {
        GraphicsQuality q = view.quality();
        if (!q.on(ParticlePass.MODULE) || view.atmosphere() == null) {
            return;
        }
        double fill = CrowdLayout.groundFill(view.crowdSize(), view.crowdCapacity());
        double now = view.viewSeconds();
        double wind = 0.3 + ViewWeather.lean(view.wetness(), now);
        if (allowed(view, HAZE)) {
            beat(0, SALT_HAZE, VfxCatalog.Event.HAZE, sources(q, "haze"), HAZE_PERIOD_MIN, HAZE_PERIOD_MAX,
                    fill * share(view, HAZE), 1.0, wind, now);
        }
        if (allowed(view, EMBERS)) {
            beat(1, SALT_EMBER, VfxCatalog.Event.EMBER, sources(q, "embers"), EMBER_PERIOD_MIN, EMBER_PERIOD_MAX,
                    fill * share(view, EMBERS), 0.0, 0, now);
        }
        if (allowed(view, FLARES) && darkness() >= FLARE_MIN_DARK) {
            // VIEW-DARKCUE: the last light brings more matches (more sources, a higher chance)
            double boost = darkCue.flareBoost();
            beat(2, SALT_FLARE, VfxCatalog.Event.FLARE, sources(q, "flares", boost), FLARE_PERIOD_MIN,
                    FLARE_PERIOD_MAX, Math.min(1.0, fill * FLARE_CHANCE * boost), 0.0, 0, now);
        }
    }

    /** 0 (full light) .. 1 (dusk) for the match's moment; 0 with no date. */
    double darkness() {
        if (view.kickOff() == null) {
            return 0;
        }
        double elevation = LightGrade.elevationAt(view.kickOff(), view.tick() * view.tickSeconds(), view.latitude(),
                view.longitude());
        return LightGrade.darkness(elevation);
    }

    private static int sources(GraphicsQuality q, String knob) {
        return sources(q, knob, 1.0);
    }

    private static int sources(GraphicsQuality q, String knob, double boost) {
        return Math.max(0, Math.min(MAX_SOURCES, (int) Math.round(q.knob(MODULE, knob) * boost)));
    }

    /** VIEW-DARKCUE: the "light is going" cue of this view (the referee's glance, the caption, the thicker flares). */
    public DarknessCue darknessCue() {
        return darkCue;
    }

    private void beat(int kind, long salt, VfxCatalog.Event event, int n, double pMin, double pMax, double chance,
            double leanFactor, double wind, double now) {
        long seed = view.vfxSeed();
        for (int i = 0; i < n; i++) {
            long h = VfxEvents.mix(seed * 31 + salt + i * 0x9E3779B97F4A7C15L);
            double period = pMin + unit(h) * (pMax - pMin);
            double phase = unit(VfxEvents.mix(h)) * period;
            long beat = (long) Math.floor((now + phase) / period);
            long was = last[kind][i];
            last[kind][i] = beat;
            if (was == Long.MIN_VALUE || beat == was) {
                continue;
            }
            long s = VfxEvents.seedOf(seed, beat, event, i);
            if (unit(s) >= chance) {
                continue;
            }
            double[] at = place(h, event == VfxCatalog.Event.HAZE);
            view.vfx().push(event, at[0], at[1], at[2], 1.0, wind * leanFactor, 0, s, beat * period - phase);
            pushed++;
        }
    }

    /**
     * Where source {@code h} stands: mostly the far bank, some of the near bank and the ends (the stands the crowd
     * fills), at the heads of the crowd (embers, flares) or above them (haze). Fixed by the source's hash.
     */
    double[] place(long h, boolean haze) {
        PitchGeometry g = view.pitch();
        double hl = g.halfLength();
        double hw = g.halfWidth();
        long h1 = VfxEvents.mix(h + 1);
        long h2 = VfxEvents.mix(h + 2);
        long h3 = VfxEvents.mix(h + 3);
        double side = unit(h1);
        double x;
        double y;
        if (side < 0.6) {
            x = (unit(h2) * 2 - 1) * hl * 0.9;
            y = hw + 4 + unit(h3) * 6;
        } else if (side < 0.8) {
            x = (unit(h2) * 2 - 1) * hl * 0.8;
            y = -hw - 3 - unit(h3) * 3;
        } else {
            x = (unit(h2) < 0.5 ? -1 : 1) * (hl + 3 + unit(h3) * 5);
            y = (unit(VfxEvents.mix(h3)) * 2 - 1) * hw * 0.8;
        }
        double z = haze ? HAZE_Z_MIN + unit(VfxEvents.mix(h2)) * (HAZE_Z_MAX - HAZE_Z_MIN)
                : 1.6 + unit(VfxEvents.mix(h2)) * 2.2;
        return new double[] { x, y, z };
    }

    /** Events pushed since the start (tests). */
    public long pushed() {
        return pushed;
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }
}
