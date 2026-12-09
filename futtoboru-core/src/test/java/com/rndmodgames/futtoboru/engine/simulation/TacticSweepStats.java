package com.rndmodgames.futtoboru.engine.simulation;

/**
 * TAC-12: the statistics of the developer tactic sweep ({@link TacticSweepTests}), pure functions over per-match
 * samples so a unit test can feed synthetic data. Intervals are 95% (normal approximation of the mean, Wilson for a
 * share). The "luck band" is the points per match a side can gain over a season by luck alone and still be
 * unremarkable: a step is only called DOMINANT when it beats the default by more than that band AND the interval
 * excludes zero (see {@code docs/BUILD.md}, "Tactic sweep").
 */
final class TacticSweepStats {

    static final double Z95 = 1.959964;

    private TacticSweepStats() {
    }

    /** A mean and its 95% interval. */
    record Interval(double mean, double lo, double hi) {
        boolean excludesZero() {
            return lo > 0 || hi < 0;
        }

        double halfWidth() {
            return (hi - lo) / 2;
        }

        Interval shifted(double by) {
            return new Interval(mean + by, lo + by, hi + by);
        }
    }

    /** What the sweep says about one step. */
    enum Flag {
        /** Beats the default beyond the luck band, interval excludes 0, and no counter beats it. */
        DOMINANT,
        /** As DOMINANT, but a counter of the catalogue beats it in play (fine: that is what a counter is). */
        DOMINANT_COUNTERED,
        /** Loses to the default beyond the luck band with the interval excluding 0 (a trap for the player). */
        TRAP,
        /** Its stated effect does not show (enough matches to see it, nothing moved). */
        USELESS,
        /** Nothing seen, but too few matches to tell (the interval is wider than the luck band). */
        UNDERPOWERED
    }

    /** 3 for a win, 1 for a draw, 0 for a defeat. */
    static int points(int goalsFor, int goalsAgainst) {
        return goalsFor > goalsAgainst ? 3 : goalsFor == goalsAgainst ? 1 : 0;
    }

    static double mean(double[] x) {
        double s = 0;
        for (double v : x) {
            s += v;
        }
        return x.length == 0 ? 0 : s / x.length;
    }

    /** Sample standard deviation (n-1). */
    static double sd(double[] x) {
        if (x.length < 2) {
            return 0;
        }
        double m = mean(x);
        double s = 0;
        for (double v : x) {
            s += (v - m) * (v - m);
        }
        return Math.sqrt(s / (x.length - 1));
    }

    /** The mean of {@code x} with its 95% interval. */
    static Interval meanCi(double[] x) {
        double m = mean(x);
        double se = x.length < 2 ? Double.POSITIVE_INFINITY : sd(x) / Math.sqrt(x.length);
        return new Interval(m, m - Z95 * se, m + Z95 * se);
    }

    /** The Wilson 95% interval of a share k/n. */
    static Interval wilson(int k, int n) {
        if (n <= 0) {
            return new Interval(0, 0, 1);
        }
        double p = (double) k / n;
        double z2 = Z95 * Z95;
        double denom = 1 + z2 / n;
        double centre = (p + z2 / (2 * n)) / denom;
        double half = Z95 * Math.sqrt(p * (1 - p) / n + z2 / (4.0 * n * n)) / denom;
        return new Interval(p, Math.max(0, centre - half), Math.min(1, centre + half));
    }

    /** True when the step beats the default by more than {@code band} points per match and the interval excludes 0. */
    static boolean beatsBeyondLuck(Interval ppmDiff, double band) {
        return ppmDiff.mean() > band && ppmDiff.lo() > 0;
    }

    static boolean losesBeyondLuck(Interval ppmDiff, double band) {
        return ppmDiff.mean() < -band && ppmDiff.hi() < 0;
    }

    /**
     * The flag of one step on one engine (null: nothing to say).
     *
     * @param ppmDiff    points per match of the step side minus the default side, paired
     * @param shifts     the step's goals-for, goals-against and squared goal-difference shifts against the
     *                   default-vs-default control (null entries are skipped)
     * @param expectsEffect true when the catalogue gives the step an effect on this engine
     * @param countered  true when a counter of the catalogue beat the step in play (only read for a dominant step)
     * @param band       the luck band in points per match
     * @param goalPower  the goals-per-match shift the sweep must be able to see (half-width of the goals-for and
     *                   goals-against intervals, shifts[0] and shifts[1]) before it calls an unmoved step USELESS
     */
    static Flag flag(Interval ppmDiff, Interval[] shifts, boolean expectsEffect, boolean countered, double band,
            double goalPower) {
        if (beatsBeyondLuck(ppmDiff, band)) {
            return countered ? Flag.DOMINANT_COUNTERED : Flag.DOMINANT;
        }
        if (losesBeyondLuck(ppmDiff, band)) {
            return Flag.TRAP;
        }
        if (!expectsEffect) {
            return null;
        }
        boolean shows = ppmDiff.excludesZero();
        for (Interval s : shifts) {
            shows |= s != null && s.excludesZero();
        }
        if (shows) {
            return null;
        }
        boolean powered = ppmDiff.halfWidth() <= band;
        for (int i = 0; i < Math.min(2, shifts.length); i++) {
            powered &= shifts[i] == null || shifts[i].halfWidth() <= goalPower;
        }
        return powered ? Flag.USELESS : Flag.UNDERPOWERED;
    }
}
