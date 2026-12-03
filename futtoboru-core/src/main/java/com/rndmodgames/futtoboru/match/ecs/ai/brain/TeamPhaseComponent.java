package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;

/**
 * A side's phase of play and confirmed possession (B-06H stage 1, MATCH_AI_HYBRID 2 and 3.1), on the team entity next
 * to the tactics. Updated every tick by the decision system ({@link #confirm}, then {@link #step}).
 *
 * <p><b>Confirmed possession.</b> The last touch flickers on deflections: a side owns the ball once it has touched it
 * twice in a row, or held the last touch for the confirm time, or the ball is held.
 */
public final class TeamPhaseComponent implements Component, HashedComponent {

    public static final int STANCE_HOLD = -1, STANCE_BALANCED = 0, STANCE_ATTACK = 1;

    /** This side, {@code Team} ordinal. */
    public final int team;
    /** {@link TeamPhase} ordinal. */
    public int phase = TeamPhase.DEAD_BALL.ordinal();
    public long phaseSince;
    /** Set by the AI captain (B-17); BALANCED until then. */
    public int stance = STANCE_BALANCED;
    /** Confirmed owner (team ordinal, -1 none) and since when. */
    public int ownerTeam = -1;
    public long ownerSince;
    /** The current run of touches: whose, how many, and the touch count last seen. */
    public int streakTeam = -1;
    public int streakCount;
    public long seenTouches;
    /** B-06H S3-03: the side's plan board (two partner slots, the plan token, the plans counter). */
    public final com.rndmodgames.futtoboru.match.ecs.ai.plan.PlanBoard board =
            new com.rndmodgames.futtoboru.match.ecs.ai.plan.PlanBoard();

    public TeamPhaseComponent(int team) {
        this.team = team;
    }

    public TeamPhase phase() {
        return TeamPhase.of(phase);
    }

    /** Updates the confirmed owner from this tick's possession. */
    public void confirm(PossessionComponent poss, long tick, long confirmTicks) {
        if (poss.touches != seenTouches) {
            seenTouches = poss.touches;
            if (poss.lastTouchTeam == streakTeam) {
                streakCount++;
            } else {
                streakTeam = poss.lastTouchTeam;
                streakCount = 1;
            }
        }
        if (streakTeam < 0 || streakTeam == ownerTeam) {
            return;
        }
        if (poss.held || streakCount >= 2 || tick - poss.lastTouchTick >= confirmTicks) {
            ownerTeam = streakTeam;
            ownerSince = tick;
        }
    }

    /** Confirmed possession from this side's view: 1 ours, -1 theirs, 0 nobody. */
    public int owner() {
        return ownerTeam < 0 ? 0 : ownerTeam == team ? 1 : -1;
    }

    /** Runs the transition function; returns the phase. */
    public TeamPhase step(long tick, boolean stopped, boolean setPiece, boolean restartOurs, double fwd,
            boolean pressWanted, TeamPhase.Limits limits) {
        TeamPhase cur = phase();
        TeamPhase next = TeamPhase.next(cur, tick - phaseSince, stopped, setPiece, restartOurs, owner(), fwd,
                pressWanted, limits);
        if (next != cur) {
            phase = next.ordinal();
            phaseSince = tick;
        }
        return next;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("phase.team", team);
        h.mix("phase.phase", phase);
        h.mix("phase.since", phaseSince);
        h.mix("phase.stance", stance);
        h.mix("phase.owner", ownerTeam);
        h.mix("phase.ownerSince", ownerSince);
        h.mix("phase.streakTeam", streakTeam);
        h.mix("phase.streak", streakCount);
        h.mix("phase.touches", seenTouches);
        board.hashInto(h);
    }
}
