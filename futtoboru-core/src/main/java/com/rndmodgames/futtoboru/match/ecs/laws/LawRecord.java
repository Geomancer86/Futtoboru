package com.rndmodgames.futtoboru.match.ecs.laws;

/**
 * One decision of the Laws in the current tick (E-16), for event detection (E-17: OFFSIDE_POSITION, APPEAL with both
 * umpires and the referee, FOUL, GOAL / DISPUTED_GOAL, OUT, SENDING_OFF, half-time, full time). Instances are
 * preallocated and reused by {@link LawsSystem}; copy what you keep.
 */
public final class LawRecord {

    /** Types. */
    public static final int OUT_OF_PLAY = 1, GOAL = 2, DISPUTED_GOAL = 3, OFFSIDE = 4, FOUL = 5, HANDBALL = 6,
            CARRYING = 7, SENDING_OFF = 8, HALF_TIME = 9, FULL_TIME = 10, RESTART_TAKEN = 11,
            /** RULE-EFF1: the penalty taker played the ball twice (IFAB 1892): an indirect free kick, no appeal. */
            SECOND_TOUCH = 12;
    /** Foul kinds. */
    public static final int FOUL_NONE = 0, FOUL_FROM_BEHIND = 1, FOUL_KEEPER_CHARGE = 2,
            /** A fair charge that floored a man, claimed as a foul. */
            FOUL_ROUGH = 3,
            /** B-16: a tackle's lunge that took the man's legs instead of the ball (tripping: a foul since 1863). */
            FOUL_TRIP = 6,
            /** B-16: a man of the other side put down or upset from behind in the play for the ball (pushing). */
            FOUL_PUSH = 7;
    /** Votes. */
    public static final int NO_VOTE = -1, VOTE_NO = 0, VOTE_YES = 1;

    public long tick;
    /** One of the type constants. */
    public int type;
    /** FOUL only: one of the foul kinds. */
    public int foulKind;
    /** An appeal was made (offside, fouls, handball, carrying, disputed goal); false for an unappealed offside. */
    public boolean appealed;
    /** {@code Team.ordinal()} of the side appealing (claiming), -1 none. */
    public int appealingTeam = -1;
    /** Creation indices of the offender and the man wronged, -1 none. */
    public int offender = -1, victim = -1;
    /** Where it happened. */
    public double x, y;
    /** EV-POST: OUT_OF_PLAY / GOAL: the height of the ball centre where it crossed the line (m; 0 for others). */
    public double z;
    /** The truth the officials try to see (offside: metres beyond the line; foul: +1/-1; goal: metres in/out). */
    public double evidence;
    /** Votes of the home and away club umpires ({@link #NO_VOTE} when they did not vote). */
    public int homeUmpireVote = NO_VOTE, awayUmpireVote = NO_VOTE;
    /** The referee was asked (umpires disagreed, or he decides alone from 1891), and his vote. */
    public boolean refereeCalled;
    public int refereeVote = NO_VOTE;
    /** The appeal was upheld (for a disputed goal: the decision on the line was reversed). */
    public boolean given;
    /** The restart that follows ({@code RestartType.ordinal()}, -1 none: play goes on), its team and spot. */
    public int restartType = -1, restartTeam = -1;
    public double restartX, restartY;
    /** GOAL / DISPUTED_GOAL: the side credited with the goal, -1 no goal. */
    public int scoringTeam = -1;
    /** B-19: an appeal no official heard (not decided, play went on). */
    public boolean unheard;
    /** B-19 (MATCH_VOICES 5.1): the lean changed the decision; and the crowd's part of it did. */
    public boolean leanDecided, crowdSwayed;
    /** ENG-LINESMEN (1891+): a linesman's club lean in his flag decided it (then {@link #leanDecided} too). */
    public boolean flagLeanDecided;

    void clear() {
        tick = 0;
        type = foulKind = 0;
        appealed = refereeCalled = given = unheard = leanDecided = crowdSwayed = flagLeanDecided = false;
        appealingTeam = offender = victim = restartType = restartTeam = scoringTeam = -1;
        x = y = z = evidence = restartX = restartY = 0;
        homeUmpireVote = awayUmpireVote = refereeVote = NO_VOTE;
    }
}
