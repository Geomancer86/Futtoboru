package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * VIEW-SQUIBS (MATCH_ERA_ATMOSPHERE 4.6): the supporters' squibs of an away excursion. On a match the era table marks
 * {@code away-excursion} ({@link AwayExcursion}) and allows {@code fireworks-squibs} (from 1893), the travelling
 * support lets off a short volley in the away pocket (behind the +x goal, {@link CrowdLayout#homeShareAt}) as the
 * match kicks off and again whenever the away side scores: a sharp crack (a flash of sparks, never aerial) and a puff of
 * smoke that hangs over the end. Each squib's place, height and delay are a hash of the match's vfx seed and the volley
 * number, so the same match always lets them off the same way; no JDK random, nothing touches the match or its result.
 * A neutral ground has no away pocket and shows none. No sound. All numbers are placeholder (D30).
 */
public final class Squibs {

    public static final String EFFECT = "fireworks-squibs";
    /** Squibs of one volley, base and extra from the quality {@code flares} knob (clamped). placeholder (D30) */
    public static final int BASE = 2, MAX_EXTRA = 4;
    /** Spread of the delays within a volley, s. placeholder (D30) */
    public static final double SPREAD_SECONDS = 1.2;
    /** Match progress under which the kick-off volley may still go off (a view opened late shows none). */
    static final double KICK_OFF_BY = 0.02;
    /** The pocket: metres behind the goal line it starts, and its depth. placeholder (D30) */
    static final double POCKET_FROM_M = 3.0, POCKET_DEPTH_M = 5.0;

    private static final long SALT = 0x5351_4942L;
    private static final int MAX_PENDING = 48;

    private final ViewFrame view;
    private boolean kickedOff;
    private int awayGoals;
    private int volley;
    private int pushed;
    /** Squibs waiting for their moment: due view seconds, x, y, z, seed (parallel arrays, newest last). */
    private final double[] due = new double[MAX_PENDING];
    private final double[] px = new double[MAX_PENDING];
    private final double[] py = new double[MAX_PENDING];
    private final double[] pz = new double[MAX_PENDING];
    private final long[] pseed = new long[MAX_PENDING];
    private int pending;

    public Squibs(ViewFrame view) {
        this.view = view;
    }

    /** Is this match an excursion day the era table lets squibs on? (no context = no; a neutral ground = no) */
    public static boolean day(ViewFrame view) {
        return view.atmosphere() != null && !view.crowdNeutral()
                && view.atmosphere().eventKinds().contains(AwayExcursion.KIND)
                && AtmosphereEmitters.allowed(view, EFFECT);
    }

    /** Squibs in a volley at this quality (0 = particles off). */
    int volleySize() {
        GraphicsQuality q = view.quality();
        if (!q.on(ParticlePass.MODULE)) {
            return 0;
        }
        int extra = q.knobs(AtmosphereEmitters.MODULE).contains("flares") ? (int) q.knob(AtmosphereEmitters.MODULE, "flares") : 0;
        return BASE + Math.max(0, Math.min(MAX_EXTRA, extra));
    }

    /**
     * Squib {@code i} of volley {@code n}: {@code out = {delay s, x, y, z}}. A pure function of the seed, the volley
     * number and the pitch: the x lies in the away pocket behind the +x goal.
     */
    public static void squib(long seed, int n, int i, PitchGeometry g, double[] out) {
        long h = VfxEvents.mix(seed * 31 + SALT + n * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L);
        out[0] = unit(h) * SPREAD_SECONDS;
        out[1] = g.halfLength() + POCKET_FROM_M + unit(VfxEvents.mix(h + 1)) * POCKET_DEPTH_M;
        out[2] = (unit(VfxEvents.mix(h + 2)) * 2 - 1) * g.halfWidth() * 0.35;
        out[3] = 1.6 + unit(VfxEvents.mix(h + 3)) * 2.2;
    }

    /** Queues the squibs that have come due; call once per live frame. */
    public void emit() {
        if (view.pitch() == null || view.fullTime() || !day(view)) {
            return;
        }
        double now = view.viewSeconds();
        int away = view.awayGoals();
        if (!kickedOff) {
            kickedOff = true;
            awayGoals = away;
            if (view.matchProgress() < KICK_OFF_BY) {
                schedule(now);
            }
        } else if (away > awayGoals) {
            awayGoals = away;
            schedule(now);
        } else if (away < awayGoals) {
            awayGoals = away;
        }
        release(now);
    }

    private void schedule(double now) {
        int n = volleySize();
        double[] at = new double[4];
        int v = volley++;
        for (int i = 0; i < n && pending < MAX_PENDING; i++) {
            squib(view.vfxSeed(), v, i, view.pitch(), at);
            due[pending] = now + at[0];
            px[pending] = at[1];
            py[pending] = at[2];
            pz[pending] = at[3];
            pseed[pending] = VfxEvents.seedOf(view.vfxSeed(), v * 16L + i, VfxCatalog.Event.SQUIB_CRACK, i);
            pending++;
        }
    }

    private void release(double now) {
        for (int k = 0; k < pending;) {
            if (due[k] > now) {
                k++;
                continue;
            }
            view.vfx().push(VfxCatalog.Event.SQUIB_CRACK, px[k], py[k], pz[k], 1.0, 0, 0, pseed[k], due[k]);
            view.vfx().push(VfxCatalog.Event.SQUIB_SMOKE, px[k], py[k], pz[k] + 0.3, 1.0, 0, 0,
                    VfxEvents.mix(pseed[k] + 1), due[k]);
            pushed++;
            pending--;
            due[k] = due[pending];
            px[k] = px[pending];
            py[k] = py[pending];
            pz[k] = pz[pending];
            pseed[k] = pseed[pending];
        }
    }

    /** Squibs let off since the start (tests). */
    public int pushed() {
        return pushed;
    }

    private static double unit(long bits) {
        return (bits >>> 11) * 0x1.0p-53;
    }
}
