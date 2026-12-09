package com.rndmodgames.futtoboru.match.ecs.ai.brain;

/**
 * A player's role (B-06H stage 1, MATCH_AI_HYBRID 3.2). Stored in {@link BrainComponent#role} as its ordinal;
 * {@link #NONE} (-1) means no role yet, or one dropped at a dead ball, so the next think picks freely.
 */
public enum Role {
    /** He goes for the ball with his side on it (or nobody's): today's {@code onBall}. */
    ON_BALL,
    /** Off the ball with his side on it: today's {@code support}. */
    SUPPORT,
    /** A run in behind for a through ball (executes as {@code support}). */
    RECEIVE,
    /** The other side has it and he is the quickest to it: goes for the ball ({@code onBall}). */
    FIRST_DEFENDER,
    /** The other side has it and he is one of the further chasers: today's {@code press}. */
    COVER,
    /** A back or half defending: shape blended with a goal-side mark ({@code defend}). */
    MARK,
    /** Holds his slot in the shape ({@code defend}). */
    SHAPE,
    /** Possession just lost and he is upfield of the ball: gets back ({@code defend}). */
    RECOVER,
    /** The man in the keeper slot. */
    KEEPER;

    public static final int NONE = -1;

    private static final Role[] ALL = values();

    public static Role of(int code) {
        return code < 0 ? null : ALL[code];
    }

    /** A role that goes for the ball: entering it is never held back (the ball comes first). */
    public boolean goesForBall() {
        return this == ON_BALL || this == FIRST_DEFENDER;
    }

    /** True for the roles of the side with the ball. */
    public boolean attacking() {
        return this == ON_BALL || this == SUPPORT || this == RECEIVE;
    }
}
