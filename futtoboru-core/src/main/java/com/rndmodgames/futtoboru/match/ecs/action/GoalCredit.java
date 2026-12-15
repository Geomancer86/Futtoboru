package com.rndmodgames.futtoboru.match.ecs.action;

/**
 * FIX-REV88-D (REV88-08): who a goal is credited to. The last man to play the ball, except when that man is of the side
 * that concedes and his touch was not his own play but the goal he tried to stop: a keeper's hands on a shot or a header
 * going in (caught, fumbled or parried over his line), or a shot or header deflected in off a defender's body. Those
 * goals are the shooter's, as the papers of 1888 gave them (a rush or a scrimmage goal went to the attacking side, not
 * to the keeper it beat) and as the scorers' rule gives them today. A cross turned in off a defender, or any deliberate
 * play of the defending side (a clearance, a pass back, a header, a tackle), stays an own goal. Ecs-0.74.
 */
public final class GoalCredit {

    /**
     * placeholder (D30): seconds from the attacker's shot to the defending touch, and from that touch to the goal, for
     * the goal to stay his.
     */
    public static final double SHOT_WINDOW_SECONDS = 3.0;

    private GoalCredit() {
    }

    /**
     * Creation index of the man the goal is credited to (-1 nobody): the shooter when the last touch was a keeper's
     * or a deflection off the defending side straight from his shot or header, else the last man to play the ball.
     */
    public static int creditedIndex(PossessionComponent poss, int scoringTeam, long nowTick, double tickSeconds) {
        if (poss == null) {
            return -1;
        }
        if (poss.lastTouchTeam < 0 || poss.lastTouchTeam == scoringTeam || poss.prevTouchIndex < 0
                || poss.prevTouchTeam != scoringTeam) {
            return poss.lastTouchIndex;
        }
        ActionIntent last = ActionIntent.values()[poss.lastTouchIntent];
        boolean unintended = last == ActionIntent.NONE || last == ActionIntent.KEEPER_CATCH
                || last == ActionIntent.KEEPER_PUNCH;
        ActionIntent prev = ActionIntent.values()[poss.prevTouchIntent];
        boolean shot = prev == ActionIntent.SHOT || prev == ActionIntent.HEADER;
        boolean straight = (poss.lastTouchTick - poss.prevTouchTick) * tickSeconds <= SHOT_WINDOW_SECONDS
                && (nowTick - poss.lastTouchTick) * tickSeconds <= SHOT_WINDOW_SECONDS;
        return unintended && shot && straight ? poss.prevTouchIndex : poss.lastTouchIndex;
    }
}
