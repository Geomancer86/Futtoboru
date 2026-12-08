package com.rndmodgames.futtoboru.match.ecs.view;

import java.time.LocalDate;
import java.util.Set;

/**
 * VIEW-PAPELITOS (MATCH_ERA_ATMOSPHERE 1.4, effect {@code goal-toss-paper}): in an Argentine ground a home goal brings a
 * shower of torn paper from the home end. It flutters down, settles on the pitch edge and the track strip around the
 * ground, stays there and thins over a few minutes. This class is the pure model: the era gate, the count, and where
 * and when each scrap is, as a function of a hash of the match's cosmetic seed and the goal, and of the view clock.
 * No JDK random, no state beyond the goal log, nothing touches the simulation (the state hash is unchanged). The
 * {@link PapelitosPass} draws it. All numbers are placeholder (D30).
 */
public final class Papelitos {

    public static final String EFFECT = "goal-toss-paper";

    /** Scraps of one goal as a share of the particle pool cap, scaled by the quality's density. placeholder (D30) */
    static final double PAPER_OF_CAP = 0.10;
    /** A big goal (cup climax, late equaliser or lead) throws this much more. */
    static final double BIG_FACTOR = 1.5;
    /** Scraps alive at once (all goals), as a share of the pool cap: older goals give way. */
    static final double LIVE_OF_CAP = 0.25;
    /** Row rarity to share of the full shower. */
    static final double SPARSE_SHARE = 0.5, RARE_SHARE = 0.25;
    /** Goals kept in the log (older showers are long gone). */
    static final int MAX_GOALS = 4;

    /** Scraps leave the stand within this many seconds of the goal. */
    static final double THROW_SPREAD_S = 1.6;
    /** A scrap takes this long to reach the ground, shortest and longest, s. */
    static final double FALL_MIN_S = 5.0, FALL_MAX_S = 9.0;
    /** Release height, m, lowest and highest (over the end stand). */
    static final double Z_MIN = 3.0, Z_MAX = 9.0;
    /** Sideways flutter of a falling scrap, m. */
    static final double SWAY_M = 0.6;
    /** Settled scraps stay this long at most (view seconds); the earliest go at {@link #THIN_MIN} of it. */
    public static final double THIN_S = 240.0;
    static final double THIN_MIN = 0.3;
    /** The last seconds of a settled scrap fade to nothing. */
    static final double FADE_S = 12.0;
    /** Landing zone: share on the end strip behind the goal line, the rest along the touchlines near that end. */
    static final double END_SHARE = 0.55;
    /** Size of a scrap, m. */
    static final double SIZE_MIN = 0.10, SIZE_MAX = 0.20;
    /** Shares of the paper: white, home club colour, the rest sky blue (celeste). */
    static final double WHITE_BAND = 0.40, HOME_BAND = 0.75;

    public static final int WHITE = 0xF4F1E8;
    public static final int CELESTE = 0x75AADB;
    public static final int KIND_WHITE = 0, KIND_HOME = 1, KIND_CELESTE = 2;

    private static final long SALT = 0x5041_5045L;

    private Papelitos() {
    }

    /** The era gate: the shower falls on {@code day} in {@code region}, and how much of the full one (0 = none). */
    public static double allowance(AtmosphereEra era, LocalDate day, String region, Set<String> kinds) {
        if (era == null || day == null) {
            return 0;
        }
        AtmosphereEra.Verdict v = era.allow(EFFECT, day, region, kinds);
        if (!v.allowed()) {
            return 0;
        }
        double rarity = v.rarity() == AtmosphereEra.Rarity.RARE ? RARE_SHARE
                : v.rarity() == AtmosphereEra.Rarity.SPARSE ? SPARSE_SHARE : 1.0;
        return rarity * v.share();
    }

    /**
     * Scraps one goal throws: {@link #PAPER_OF_CAP} of the pool {@code cap} times {@code density}, more on a big goal
     * and scaled by the era's {@code allowance}; never above the live budget ({@link #liveBudget}).
     */
    public static int pieces(double cap, double density, boolean big, double allowance) {
        if (cap <= 0 || allowance <= 0) {
            return 0;
        }
        double n = cap * PAPER_OF_CAP * Math.max(0, density) * (big ? BIG_FACTOR : 1) * allowance;
        return (int) Math.min(liveBudget(cap), Math.round(n));
    }

    /** Most scraps alive at once for a pool of {@code cap}. */
    public static int liveBudget(double cap) {
        return (int) Math.max(0, Math.floor(cap * LIVE_OF_CAP));
    }

    /** Where and when one scrap is: filled by {@link #piece} and {@link #at}. */
    public static final class Scrap {
        /** Release point, m (over the home end stand) and height. */
        public double sx, sy, z0;
        /** Where it lands, m. */
        public double lx, ly;
        /** Seconds after the goal it leaves the stand, seconds it takes to land, seconds it lies before it goes. */
        public double delay, fall, life;
        /** Flutter phase, radians; size m; turn on the ground, radians. */
        public double phase, size, angle;
        /** {@link #KIND_WHITE}, {@link #KIND_HOME} or {@link #KIND_CELESTE}. */
        public int kind;

        /** Result of {@link #at}: ground position (m), height (m), opacity 0..1, whether it lies on the ground. */
        public double x, y, z, alpha;
        public boolean landed;
    }

    /** Fills the fixed properties of scrap {@code i} of goal number {@code goal} (a function of the seed only). */
    public static void piece(long seed, int goal, int i, double halfLength, double halfWidth, Scrap o) {
        long h = VfxEvents.mix(seed * 31 + SALT + goal * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L);
        o.sx = -halfLength - 2 - unit(h, 1) * 10;
        o.sy = (unit(h, 2) * 2 - 1) * (halfWidth + 8);
        o.z0 = Z_MIN + unit(h, 3) * (Z_MAX - Z_MIN);
        o.delay = unit(h, 4) * THROW_SPREAD_S;
        o.fall = FALL_MIN_S + unit(h, 5) * (FALL_MAX_S - FALL_MIN_S);
        double zone = unit(h, 6);
        if (zone < END_SHARE) {
            // the end strip: behind the goal line and the pitch edge in front of it, right across
            o.lx = -halfLength + unit(h, 7) * 9 - 3.5;
            o.ly = (unit(h, 8) * 2 - 1) * (halfWidth + 2.5);
        } else {
            // the track and the pitch edge along the touchlines near that end
            o.lx = -halfLength + unit(h, 7) * 28;
            double side = unit(h, 9) < 0.5 ? -1 : 1;
            o.ly = side * (halfWidth - 1.0 + unit(h, 8) * 4.8);
        }
        o.life = THIN_S * (THIN_MIN + (1 - THIN_MIN) * unit(h, 10));
        o.phase = unit(h, 11) * Math.PI * 2;
        o.size = SIZE_MIN + unit(h, 12) * (SIZE_MAX - SIZE_MIN);
        o.angle = unit(h, 13) * Math.PI;
        double k = unit(h, 14);
        o.kind = k < WHITE_BAND ? KIND_WHITE : k < HOME_BAND ? KIND_HOME : KIND_CELESTE;
    }

    /**
     * The scrap {@code age} seconds after the goal: leaves {@code alpha} 0 before it is thrown and after it is gone;
     * falls with a sway; then lies, fading over its last {@link #FADE_S} seconds.
     */
    public static void at(Scrap o, double age) {
        double t = age - o.delay;
        o.alpha = 0;
        o.landed = false;
        if (t < 0) {
            return;
        }
        if (t < o.fall) {
            double u = t / o.fall;
            // eased: a scrap leaves fast, hangs and drifts, and drops the last metre
            double e = 1 - (1 - u) * (1 - u);
            o.x = o.sx + (o.lx - o.sx) * e + Math.sin(t * 2.6 + o.phase) * SWAY_M * (1 - u);
            o.y = o.sy + (o.ly - o.sy) * e + Math.cos(t * 2.1 + o.phase) * SWAY_M * 0.5 * (1 - u);
            double rise = Math.sin(Math.min(1, u * 3) * Math.PI / 2) * 1.5 * (1 - u);
            o.z = Math.max(0, o.z0 * (1 - u * u) + rise);
            o.alpha = 1;
            return;
        }
        double lay = t - o.fall;
        if (lay >= o.life + FADE_S) {
            return;
        }
        o.x = o.lx;
        o.y = o.ly;
        o.z = 0;
        o.landed = true;
        o.alpha = lay <= o.life ? 1 : 1 - (lay - o.life) / FADE_S;
    }

    /** Seconds after a goal when its last scrap is gone (the log drops the goal after this). */
    public static double lastsS() {
        return THROW_SPREAD_S + FALL_MAX_S + THIN_S + FADE_S;
    }

    /** The colour of a scrap: white, the home club's, or celeste. */
    public static int colour(int kind, int home) {
        return kind == KIND_WHITE ? WHITE : kind == KIND_HOME ? home & 0xFFFFFF : CELESTE;
    }

    private static double unit(long h, int salt) {
        long z = VfxEvents.mix(h + salt * 0xD1B54A32D192ED03L);
        return (z >>> 11) * 0x1.0p-53;
    }

    // ---- the goal log ------------------------------------------------------------------------------------------------

    /** One home goal's shower. */
    public record Shower(double start, int goal, int count) {
    }

    private final java.util.ArrayList<Shower> log = new java.util.ArrayList<>(MAX_GOALS);

    /** A model with an empty log (one per match view). */
    public static Papelitos create() {
        return new Papelitos();
    }

    /** Logs a shower of {@code count} scraps for goal {@code goal} thrown at view time {@code start}. */
    public void add(double start, int goal, int count) {
        if (count <= 0) {
            return;
        }
        if (log.size() == MAX_GOALS) {
            log.remove(0);
        }
        log.add(new Shower(start, goal, count));
    }

    /** Drops showers whose last scrap is gone at view time {@code now}. */
    public void prune(double now) {
        log.removeIf(s -> now - s.start() > lastsS());
    }

    /** The log, oldest first (read only). */
    public java.util.List<Shower> showers() {
        return java.util.Collections.unmodifiableList(log);
    }

    /**
     * How many scraps of shower {@code index} (oldest = 0) may be drawn within {@code budget} live scraps: the newest
     * shower keeps its whole count, each older one what is left, so the sum never goes over the budget.
     */
    public int quota(int index, int budget) {
        int left = Math.max(0, budget);
        for (int k = log.size() - 1; k > index; k--) {
            left -= Math.min(left, log.get(k).count());
        }
        return Math.min(left, log.get(index).count());
    }

    public void clear() {
        log.clear();
    }
}
