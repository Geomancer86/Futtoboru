package com.rndmodgames.futtoboru.match.ecs.ai.brain;

/**
 * Football sense in the engine (B-06H, MATCH_AI_HYBRID 7): pure functions of a man's sense (0..1, the
 * {@code footballIq} rating on the unit scale) and how tired and focused he is. Doubles, no trig, no draws.
 *
 * <pre>
 * fatigue  = clamp01(1 - reserve) * 0.6 + (1 - condition) * 0.4
 * focus    = 1 - fatigue * (1 - concentration) * concentrationLoss
 * senseEff = sense * focus
 * </pre>
 *
 * Low sense ({@code senseEff < low}) shows as ball-watching, fewer options seen, late reactions (worse when tired) and
 * era simplicity; high sense ({@code >= high}) plans three steps ahead and reads the game early.
 */
public final class Sense {

    /** Options seen by a high-sense man: all of them. */
    public static final int ALL = Integer.MAX_VALUE;

    private Sense() {
    }

    private static double clamp01(double v) {
        return v < 0 ? 0 : (v > 1 ? 1 : v);
    }

    /** How tired he is, 0..1: the match reserve spent and his kick-off condition. */
    public static double fatigue(double reserve, double condition) {
        return clamp01(1 - reserve) * 0.6 + (1 - clamp01(condition)) * 0.4;
    }

    /** Effective sense this think, 0..1. */
    public static double effective(double sense, double reserve, double condition, double concentration,
            double concentrationLoss) {
        double focus = 1 - fatigue(reserve, condition) * (1 - concentration) * concentrationLoss;
        return clamp01(sense * focus);
    }

    /** Band: 0 low, 1 mid, 2 high. */
    public static int band(double senseEff, double low, double high) {
        return senseEff < low ? 0 : (senseEff < high ? 1 : 2);
    }

    /** GOAP depth by band: 0 (no plans), 2, 3. */
    public static int planDepth(int band) {
        return band == 0 ? 0 : (band == 1 ? 2 : 3);
    }

    /** Pass options seen by band: 2, 4, all. */
    public static int optionsSeen(int band) {
        return band == 0 ? 2 : (band == 1 ? 4 : ALL);
    }

    /** Re-plan / review period by band, s: 1.0, 0.5, 0.3. */
    public static double reviewS(int band) {
        return band == 0 ? 1.0 : (band == 1 ? 0.5 : 0.3);
    }

    /**
     * Multiplier on his perception sigmas: 1.5 at no sense, 1.0 at 0.5 (the average man reads as before), 0.75 at
     * full; linear on each side of 0.5. No extra draws.
     */
    public static double noise(double senseEff) {
        return senseEff < 0.5 ? 1.5 - senseEff : 1.25 - 0.5 * senseEff;
    }

    /**
     * Extra reaction ticks at the 30 Hz reference: {@code (1 - senseEff) * 3 + fatigue * (1 - concentration) * 2}
     * rounded half down (+3 low, +1 for the fresh average man, 0 high), at most {@code maxExtra}.
     */
    public static int extraReactionTicks(double senseEff, double fatigue, double concentration, int maxExtra) {
        double x = (1 - senseEff) * 3 + fatigue * (1 - concentration) * 2;
        long v = (long) Math.ceil(x - 0.5);
        return (int) Math.max(0, Math.min(maxExtra, v));
    }

    /** Duty adherence, 0.6 at no sense to 1.0 at full. */
    public static double adherence(double senseEff) {
        return 0.6 + 0.4 * senseEff;
    }
}
