package com.rndmodgames.futtoboru.match.ecs.voice;

/**
 * The hearing rule (B-19, MATCH_VOICES section 2; DarkBlade {@code CommsSystem} without walls): the effective range of
 * a shout at the hearer is {@code range x bonus / (1 + noise x noiseFactor)} and {@code heard = range / distance}.
 * From 1 the shout is understood, from the confused floor it arrives late and may be misread, below it is lost. Pure:
 * no draws, no allocation.
 */
public final class Hearing {

    public static final int LOST = 0, CONFUSED = 1, UNDERSTOOD = 2;

    /** Distances below this count as this (a man shouting in another's ear). */
    static final double MIN_DISTANCE_M = 1.0;

    private Hearing() {
    }

    /** The effective range at a hearer standing in {@code noise}. */
    public static double range(double rangeM, double bonus, double noise, double noiseFactor) {
        return rangeM * bonus / (1 + (noise > 0 ? noise : 0) * noiseFactor);
    }

    /** {@code heard = range / distance} of a shout from {@code distanceM} away. */
    public static double ratio(double rangeM, double bonus, double noise, double noiseFactor, double distanceM) {
        return range(rangeM, bonus, noise, noiseFactor) / Math.max(distanceM, MIN_DISTANCE_M);
    }

    /** The band of a heard ratio: {@link #UNDERSTOOD}, {@link #CONFUSED} or {@link #LOST}. */
    public static int band(double ratio, double confusedFloor) {
        return ratio >= 1 ? UNDERSTOOD : ratio >= confusedFloor ? CONFUSED : LOST;
    }
}
