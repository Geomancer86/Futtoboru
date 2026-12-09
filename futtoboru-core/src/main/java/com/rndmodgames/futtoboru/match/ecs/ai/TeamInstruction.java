package com.rndmodgames.futtoboru.match.ecs.ai;

/** A half-time instruction (F-01): a small bias on the side's play, on top of its style. */
public enum TeamInstruction {
    NONE,
    /** "Press them": one more man closes the ball down when the other side has it. */
    PRESS,
    /** "Keep it tight": shorter passing and a narrower team. */
    KEEP_TIGHT,
    /** "Play to the wings": a wider team. */
    WINGS,
    /** B-17 "Backs up to halfway": the whole side plays higher up the field (line height). */
    BACKS_UP,
    /** B-17 "Backs stay home": the side sits deeper. */
    STAY_HOME,
    /** B-17 "Long kicks to the forwards": the lofted pass and the clearance weigh more (kick and rush). */
    LONG_KICKS,
    /** B-17 "Every man to his man": backs and halves mark tighter (the marking weight). */
    MAN_FOR_MAN;

    /** B-17: metres the outfield lines move toward the goal attacked, or back (placeholder D30). */
    public static final double BACKS_UP_M = 8, STAY_HOME_M = 6;
    /** B-17: the long kick's weight factor, and the marking weight added (placeholder D30). */
    public static final double LONG_KICK_GAIN = 1.5, MAN_MARK_BIAS = 0.3;

    /** B-17: added to the outfield lines' place along the pitch, metres toward the goal attacked. */
    public double lineBiasM() {
        return this == BACKS_UP ? BACKS_UP_M : this == STAY_HOME ? -STAY_HOME_M : 0;
    }

    /** B-17: factor on the lofted pass and the clearance. */
    public double loftGain() {
        return this == LONG_KICKS ? LONG_KICK_GAIN : 1;
    }

    /** B-17: added to the marking weight (capped at 1 by the caller). */
    public double markWeightBias() {
        return this == MAN_FOR_MAN ? MAN_MARK_BIAS : 0;
    }

    /** Extra chasers when the other side has the ball. */
    public int extraChasers() {
        return this == PRESS ? 1 : 0;
    }

    /** Added to the lateral spread when attacking, share of half the width. */
    public double spreadBias() {
        return this == WINGS ? 0.10 : this == KEEP_TIGHT ? -0.10 : 0;
    }

    /** Added to the distance up to which a pass counts as short, metres. */
    public double shortPassBiasM() {
        return this == KEEP_TIGHT ? 6 : 0;
    }
}
