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
    static final double[] FULL = { 1.0, 0.55, 0.85 };
    /** How much faster than the ground a stand fills (the main side first). */
    static final double[] SPEED = { 1.3, 1.0, 1.0 };
    /** Capacity assumed when the ground's is unknown. */
    public static final int FALLBACK_CAPACITY = CrowdPass.CAPACITY;

    private CrowdLayout() {
    }

    /** Share of the ground filled: attendance over capacity, 0..1 (unknown capacity: {@link #FALLBACK_CAPACITY}). */
    public static double groundFill(int attendance, int capacity) {
        int cap = capacity > 0 ? capacity : FALLBACK_CAPACITY;
        return Math.max(0, Math.min(1, attendance / (double) cap));
    }

    /** Share of the places of a stand that hold a figure, 0..1. */
    public static double standFill(int stand, int attendance, int capacity) {
        double f = groundFill(attendance, capacity);
        return Math.min(FULL[stand], f * SPEED[stand] * FULL[stand]);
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
