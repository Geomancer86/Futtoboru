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

    /** B-09 / B-10: the side's support spots, at most this many. */
    public static final int SPOTS = 3;
    /** Spot kinds: a support spot (B-09), the near and far post, rushing the keeper (B-10). */
    public static final int SPOT_SUPPORT = 0, SPOT_NEAR_POST = 1, SPOT_FAR_POST = 2, SPOT_RUSH = 3;
    /**
     * B-09 support spots (FUT-03 "team and era"): while the side has the ball, the best few spots ahead of it (world
     * x, y), their kind, the man sent to each (AI player order, -1 none), how many are live and the tick they were
     * chosen (-1 never). Rebuilt a few times a second by {@code SupportSpots}.
     */
    public final double[] spotX = new double[SPOTS], spotY = new double[SPOTS];
    public final int[] spotKind = new int[SPOTS];
    public final int[] spotMan = {-1, -1, -1};
    public int spotCount;
    public long spotTick = -1;
    /** B-09 runs: the side's man on the ball (AI player order, -1 none) and since when. */
    public int carrier = -1;
    public long carrierSince;
    /** B-10: the forward sent to rush the opposing keeper (AI player order, -1 none) and until when. */
    public int rusher = -1;
    public long rushUntil;
    /**
     * TAC66-05: the tick this side last won the ball in open play (a defending phase into an attacking one), -1 never.
     * Kept only for a side whose tactic orders the counter-attack ({@code counterS}); hashed only once set, so a side
     * without the order hashes as before.
     */
    public long wonSince = -1;
    /**
     * CAL-TAC66-B: a side with a press zone ({@code pressFromM}): the ball is in its zone in the other side's
     * possession (it is pressing), and the tick its beaten press's window ends (-1 none: the other side played the ball
     * out of the zone, past the press). Hashed only once set, so a side without a zone hashes as before.
     */
    public boolean pressing;
    public long pressBeatenUntil = -1;
    /**
     * CAL-PRESS-B: the tick the other side took the ball out of this side's press zone while it was pressing, -1 none:
     * the press is judged (played through or not) until the window opens, the ball is won back or dead, or it lapses.
     */
    public long pressExit = -1;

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

    /** B-09: the spot (0..SPOTS-1) player {@code i} is sent to, -1 none. */
    public int spotOf(int i) {
        for (int k = 0; k < spotCount; k++) {
            if (spotMan[k] == i) {
                return k;
            }
        }
        return -1;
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
        for (int k = 0; k < SPOTS; k++) {
            h.mix("phase.spotX", spotX[k]);
            h.mix("phase.spotY", spotY[k]);
            h.mix("phase.spotKind", spotKind[k]);
            h.mix("phase.spotMan", spotMan[k]);
        }
        h.mix("phase.spotCount", spotCount);
        h.mix("phase.spotTick", spotTick);
        h.mix("phase.carrier", carrier);
        h.mix("phase.carrierSince", carrierSince);
        h.mix("phase.rusher", rusher);
        h.mix("phase.rushUntil", rushUntil);
        if (wonSince >= 0) {
            h.mix("phase.wonSince", wonSince); // TAC66-05: only a counter-attacking side sets it
        }
        if (pressing || pressBeatenUntil >= 0 || pressExit >= 0) {
            h.mix("phase.pressing", pressing ? 1 : 0); // CAL-TAC66-B: only a side with a press zone sets them
            h.mix("phase.pressBeaten", pressBeatenUntil);
            h.mix("phase.pressExit", pressExit); // CAL-PRESS-B
        }
    }
}
