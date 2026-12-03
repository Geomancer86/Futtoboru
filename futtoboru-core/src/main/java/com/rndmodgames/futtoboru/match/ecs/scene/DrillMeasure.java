package com.rndmodgames.futtoboru.match.ecs.scene;

/**
 * R-06a: one thing a drill measured about one man, e.g. {@code SPRINT_SECONDS 11.4} or {@code SHOT_ON_TARGET 1}. The
 * kinds are the constants below.
 */
public record DrillMeasure(long participantId, String kind, double value) {

    /** seconds over the sprint's distance (the 100 yards) */
    public static final String SPRINT_SECONDS = "SPRINT_SECONDS";
    /** a sprint not finished in the time (value 1) */
    public static final String SPRINT_DNF = "SPRINT_DNF";
    /** one shot: 1 on target (inside the posts and under the bar), 0 wide, over or never struck */
    public static final String SHOT_ON_TARGET = "SHOT_ON_TARGET";
    /** one shot: 1 a goal, 0 not */
    public static final String GOAL = "GOAL";
    /** the ball's speed off the foot, metres per second */
    public static final String SHOT_SPEED = "SHOT_SPEED";
    /** the keeper's: 1 a shot on target he kept out, 0 one that went in */
    public static final String SAVE = "SAVE";
    /** one duel: 1 he beat the defender and got his shot away, 0 the defender won the ball or time ran out */
    public static final String DUEL_WON = "DUEL_WON";
    /** the defender's: 1 he won the ball, 0 he was beaten */
    public static final String TACKLE_WON = "TACKLE_WON";
    /** one cross: 1 he met it with his head, 0 he did not reach it */
    public static final String HEADER_WON = "HEADER_WON";
    /** the trial match: balls he played */
    public static final String TOUCHES = "TOUCHES";
}
