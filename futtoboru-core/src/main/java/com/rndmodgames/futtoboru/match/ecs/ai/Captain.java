package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;

/**
 * B-17 (FUT-03 "team and era" part 2): the captain on the field. At a dead ball he reads the score and the minute and
 * shifts his side's stance ({@link TeamPhaseComponent#stance}: hold what they have, or go at them) and, for a side whose
 * manager gives no orders from the touchline, picks one of the period orders ({@link TeamInstruction}). A captain with
 * more {@code leadership} reads the game sooner: he acts {@link #LEAD_MINUTES} / 2 earlier at the top of the scale
 * than an average man, as much later at the bottom. Pure: no draws, no allocation; minutes are on a 90-minute match.
 * Placeholder numbers (D30), calibrated by the wave's CAL pass.
 */
public final class Captain {

    /** An average captain acts from these minutes: a one-goal game late on, a two-goal deficit after the interval. */
    public static final double LATE_MINUTE = 60, DEEP_TROUBLE_MINUTE = 45;
    /** Spread of the minute he acts from over the whole leadership scale. */
    public static final double LEAD_MINUTES = 30;

    private Captain() {
    }

    /** The minute from which a captain of this leadership (share 0..1) acts on a trigger whose average is {@code base}. */
    public static double actsFrom(double base, double leadership) {
        return base - LEAD_MINUTES * (leadership - 0.5);
    }

    /** The match minute (on 90) after {@code tick} ticks of a match whose halves last {@code halfTicks}. */
    public static double minute(long tick, long halfTicks) {
        return halfTicks <= 0 ? 0 : 45.0 * tick / halfTicks;
    }

    /** The stance he calls: behind late on, go at them; ahead late on, hold what they have; else balanced. */
    public static int stance(int goalDiff, double minute, double leadership) {
        return stance(goalDiff, minute, leadership, Double.POSITIVE_INFINITY);
    }

    /**
     * CAL-65f: as {@link #stance(int, double, double)}, and a level side goes at them from {@code levelMinute} (the
     * average captain's minute, {@link AiParams#levelAttackMinute}); infinite or past full time, never.
     */
    public static int stance(int goalDiff, double minute, double leadership, double levelMinute) {
        if (goalDiff == 0 && minute >= actsFrom(levelMinute, leadership)) {
            return TeamPhaseComponent.STANCE_ATTACK;
        }
        if (goalDiff < 0 && (minute >= actsFrom(LATE_MINUTE, leadership)
                || goalDiff <= -2 && minute >= actsFrom(DEEP_TROUBLE_MINUTE, leadership))) {
            return TeamPhaseComponent.STANCE_ATTACK;
        }
        if (goalDiff > 0 && minute >= actsFrom(LATE_MINUTE, leadership)) {
            return TeamPhaseComponent.STANCE_HOLD;
        }
        return TeamPhaseComponent.STANCE_BALANCED;
    }

    /**
     * The order he gives a side with no orders from its manager: a goal behind late on, the backs up to halfway; two or
     * more behind, long kicks to the forwards (kick and rush); a goal ahead late on, the backs stay home; two or more
     * ahead, every man to his man; otherwise none.
     */
    public static TeamInstruction order(int goalDiff, double minute, double leadership) {
        switch (stance(goalDiff, minute, leadership)) {
            case TeamPhaseComponent.STANCE_ATTACK:
                return goalDiff <= -2 ? TeamInstruction.LONG_KICKS : TeamInstruction.BACKS_UP;
            case TeamPhaseComponent.STANCE_HOLD:
                return goalDiff >= 2 ? TeamInstruction.MAN_FOR_MAN : TeamInstruction.STAY_HOME;
            default:
                return TeamInstruction.NONE;
        }
    }
}
