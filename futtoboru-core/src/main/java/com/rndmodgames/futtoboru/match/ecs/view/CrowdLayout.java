package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * E-21-CROWD: how full each stand is for a match (view only). The ground fill is the tickets sold for THIS match over
 * the ground's capacity; the main (far) side fills first, the ends behind the goals next, the near line last (all
 * shares are placeholders, D30). Pure numbers: no random source, no match state.
 */
public final class CrowdLayout {

    /** Stands: the bank behind the far touchline, the line at the near touchline, the banks behind the goals. */
    public static final int MAIN = 0;
    public static final int NEAR = 1;
    public static final int END = 2;

    /** Fill of each stand at a full ground (placeholder D30). */
    static final double[] FULL = { 1.0, 0.55, 1.0 };
    /** How much faster than the ground a stand fills: the ends first (packed most), then the main side (CROWD polish s2). */
    static final double[] SPEED = { 1.2, 1.0, 1.4 };
    /** Capacity assumed when the ground's is unknown: the placeholder nominal 8000 (CROWD polish s2/s6, D30). */
    public static final int FALLBACK_CAPACITY = 8000;
    /** Most rows of an end bank and of an open touchline rope line (placeholders, polish s2). */
    public static final int MAX_ROWS_END = 14;
    public static final int MAX_ROWS_TOUCHLINE = 6;
    /** Below this fill a stand is empty; above it at least one row shows. */
    public static final double MIN_FILL = 0.03;
    /** How strongly a section groans (muted) at a goal against the side it backs. */
    public static final double DEJECTION = 0.5;
    private static final java.util.concurrent.atomic.AtomicBoolean FALLBACK_LOGGED =
            new java.util.concurrent.atomic.AtomicBoolean();

    private CrowdLayout() {
    }

    /** Share of the ground filled: attendance over capacity, 0..1 (unknown capacity: {@link #FALLBACK_CAPACITY}). */
    public static double groundFill(int attendance, int capacity) {
        int cap = capacity;
        if (cap <= 0) {
            cap = FALLBACK_CAPACITY;
            if (FALLBACK_LOGGED.compareAndSet(false, true)) {
                com.rndmodgames.futtoboru.system.Log.info(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                        "CrowdLayout", "Ground has no capacity: crowd uses the nominal " + FALLBACK_CAPACITY);
            }
        }
        return Math.max(0, Math.min(1, attendance / (double) cap));
    }

    /** Share of the places of a stand that hold a figure, 0..1. */
    public static double standFill(int stand, int attendance, int capacity) {
        double f = groundFill(attendance, capacity);
        return Math.min(FULL[stand], f * SPEED[stand] * FULL[stand]);
    }

    /** Rows drawn of a stand with {@code maxRows}: {@code round(maxRows * fill)}, at least one once fill passes {@link #MIN_FILL}. */
    public static int rows(int maxRows, double fill) {
        if (fill <= MIN_FILL) {
            return 0;
        }
        return Math.max(1, Math.min(maxRows, (int) Math.round(maxRows * fill)));
    }

    /**
     * Share of the people at pitch position {@code x} who back the home side, mirroring the simulation's sections
     * (E-18): league, home everywhere but a small away pocket at the +x end; neutral ground, 0.8 / 0.2 by half.
     */
    public static double homeShareAt(double x, double halfLength, boolean neutral) {
        return neutral ? (x > 0 ? 0.2 : 0.8) : (x >= halfLength ? 0.1 : 0.88);
    }

    /**
     * SND-07: the drawn x of the end a side's supporters stand at, as {@link #homeShareAt} places them: the away pocket
     * behind the +x goal; on a neutral ground the home support behind the -x goal; else the home crowd is all round
     * the ground ({@code NaN}: no one end).
     */
    public static double supportersEndX(boolean home, double halfLength, boolean neutral) {
        if (!home) {
            return halfLength;
        }
        return neutral ? -halfLength : Double.NaN;
    }

    /**
     * How a section reacts to a goal heard at strength {@code cheer} (0..1): it cheers a goal for the side it backs
     * and groans, muted ({@link #DEJECTION}), at one against it. Positive = cheer, negative = dejection.
     */
    public static double reaction(double cheer, boolean goalForHome, double homeShare) {
        boolean backsScorer = goalForHome ? homeShare >= 0.5 : homeShare < 0.5;
        return backsScorer ? cheer : -cheer * DEJECTION;
    }

    /**
     * Capacity of the ground the match is played at: the venue's on a neutral ground (cup semi-final or final), else
     * the home club's; 0 when unknown (as MatchSimulator picks the ground).
     */
    public static int groundCapacity(boolean neutral, String venue,
            java.util.function.Function<String, com.rndmodgames.futtoboru.data.Stadium> grounds,
            com.rndmodgames.futtoboru.data.Stadium homeGround) {
        com.rndmodgames.futtoboru.data.Stadium ground = neutral && venue != null ? grounds.apply(venue) : null;
        if (ground == null || ground.getCapacity() == null) {
            ground = homeGround;
        }
        return ground != null && ground.getCapacity() != null ? ground.getCapacity() : 0;
    }
}
