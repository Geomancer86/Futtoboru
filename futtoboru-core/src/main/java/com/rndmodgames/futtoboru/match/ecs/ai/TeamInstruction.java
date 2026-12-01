package com.rndmodgames.futtoboru.match.ecs.ai;

/** A half-time instruction (F-01): a small bias on the side's play, on top of its style. */
public enum TeamInstruction {
    NONE,
    /** "Press them": one more man closes the ball down when the other side has it. */
    PRESS,
    /** "Keep it tight": shorter passing and a narrower team. */
    KEEP_TIGHT,
    /** "Play to the wings": a wider team. */
    WINGS;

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
