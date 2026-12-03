package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * FUT-03 D-10: the look of the goal replay, as numbers. The last {@link #SECONDS} of play at half speed, framed like a
 * newspaper plate and graded sepia, so it is unmistakably not live. Pure; {@link PostPass} draws it. The colours and
 * strengths are {@code placeholder} (D30).
 */
public final class ReplayPlate {

    /** Length of the goal replay in seconds of play. */
    public static final double SECONDS = 4;
    /** Replay speed (a share of normal); Reduce motion plays it at {@link #REDUCED_SPEED}. */
    public static final double SLOW_SPEED = 0.5;
    public static final double REDUCED_SPEED = 1.0;
    /** Newsprint paper and ink of the frame. */
    public static final int PAPER_RGB = 0xE9DFC6;
    public static final int INK_RGB = 0x2B2218;
    /** Sepia: the multiply cast, then a desaturating wash over it. */
    public static final int SEPIA_MULTIPLY_RGB = 0xE6C99C;
    public static final int SEPIA_WASH_RGB = 0x8A7254;
    public static final float SEPIA_WASH_ALPHA = 0.30f;
    /** Frame band as a share of the shorter side of the view, and the ink rule inside it. */
    public static final float BAND = 0.035f;
    public static final float RULE = 0.004f;

    private ReplayPlate() {
    }

    /** Replay speed for the goal replay: half speed, or normal speed with Reduce motion. */
    public static double speed(boolean reducedMotion) {
        return reducedMotion ? REDUCED_SPEED : SLOW_SPEED;
    }

    /** Whole ticks of a replay of {@link #SECONDS} for a tick length in seconds. */
    public static int ticks(double tickSeconds) {
        return Math.max(2, (int) Math.round(SECONDS / Math.max(1e-6, tickSeconds)));
    }
}
