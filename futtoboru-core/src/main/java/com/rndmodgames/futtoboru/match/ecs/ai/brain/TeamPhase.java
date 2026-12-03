package com.rndmodgames.futtoboru.match.ecs.ai.brain;

/**
 * A side's phase of play (B-06H stage 1, MATCH_AI_HYBRID 3.1) and its transition function, pure: no random draws, no
 * allocation. Read from the laws' state and the true ball (a side's collective sense, not one man's belief).
 */
public enum TeamPhase {
    BUILD_UP, FINAL_THIRD, LOST_BALL, DEFEND_SHAPE, PRESS, SET_PIECE_FOR, SET_PIECE_AGAINST, DEAD_BALL;

    private static final TeamPhase[] ALL = values();

    public static TeamPhase of(int code) {
        return ALL[code];
    }

    public boolean deadBall() {
        return this == SET_PIECE_FOR || this == SET_PIECE_AGAINST || this == DEAD_BALL;
    }

    public boolean defending() {
        return this == LOST_BALL || this == DEFEND_SHAPE || this == PRESS;
    }

    /**
     * Thresholds at the match's tick rate.
     *
     * @param holdThirdTicks hold before BUILD_UP and FINAL_THIRD swap
     * @param lostBallTicks  LOST_BALL lasts this long
     * @param pressHoldTicks hold before DEFEND_SHAPE and PRESS swap
     * @param giveUpTicks    PRESS without a regain this long falls back to DEFEND_SHAPE
     * @param finalThirdM    own-frame ball x where the final third starts
     * @param hystM          hysteresis around it
     * @param deepM          PRESS ends once the ball is this far into our half
     */
    public record Limits(long holdThirdTicks, long lostBallTicks, long pressHoldTicks, long giveUpTicks,
            double finalThirdM, double hystM, double deepM) {
    }

    /**
     * The next phase, checked in the table order of MATCH_AI_HYBRID 3.1.
     *
     * @param held        ticks spent in {@code cur}
     * @param stopped     play is stopped (a dead ball)
     * @param setPiece    the awaited (or last) restart is a corner, a penalty or a free kick near a goal
     * @param restartOurs the awaited (or last) restart is this side's
     * @param owner       confirmed possession: 1 ours, -1 theirs, 0 nobody confirmed
     * @param fwd         ball x in this side's frame (+ toward the goal it attacks)
     * @param pressWanted the press condition: ball in their half and a press order, talk or stance
     */
    public static TeamPhase next(TeamPhase cur, long held, boolean stopped, boolean setPiece, boolean restartOurs,
            int owner, double fwd, boolean pressWanted, Limits l) {
        if (stopped) {
            return setPiece ? (restartOurs ? SET_PIECE_FOR : SET_PIECE_AGAINST) : DEAD_BALL;
        }
        if (cur.deadBall()) {
            boolean ours = owner > 0 || owner == 0 && restartOurs;
            return ours ? attack(fwd, l) : DEFEND_SHAPE;
        }
        switch (cur) {
            case BUILD_UP:
                if (owner < 0) {
                    return LOST_BALL;
                }
                return fwd > l.finalThirdM() + l.hystM() && held >= l.holdThirdTicks() ? FINAL_THIRD : BUILD_UP;
            case FINAL_THIRD:
                if (owner < 0) {
                    return LOST_BALL;
                }
                return fwd < l.finalThirdM() - l.hystM() && held >= l.holdThirdTicks() ? BUILD_UP : FINAL_THIRD;
            case LOST_BALL:
                if (owner > 0) {
                    return attack(fwd, l);
                }
                if (held >= l.lostBallTicks()) {
                    return pressWanted ? PRESS : DEFEND_SHAPE;
                }
                return LOST_BALL;
            case DEFEND_SHAPE:
                if (owner > 0) {
                    return attack(fwd, l);
                }
                return pressWanted && held >= l.pressHoldTicks() ? PRESS : DEFEND_SHAPE;
            case PRESS:
                if (owner > 0) {
                    return attack(fwd, l);
                }
                if (held >= l.giveUpTicks() || held >= l.pressHoldTicks() && fwd < -l.deepM()) {
                    return DEFEND_SHAPE;
                }
                return PRESS;
            default:
                return cur;
        }
    }

    private static TeamPhase attack(double fwd, Limits l) {
        return fwd > l.finalThirdM() ? FINAL_THIRD : BUILD_UP;
    }
}
