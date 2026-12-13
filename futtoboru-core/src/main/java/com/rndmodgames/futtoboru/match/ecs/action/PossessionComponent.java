package com.rndmodgames.futtoboru.match.ecs.action;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * Who last played the ball and whether a keeper holds it (E-14), on the ball entity. Read by the laws (E-16:
 * offside "when the ball is played", carrying) and events (E-17: possession). {@link ActionSystem} adds it to the ball
 * on its first tick if the ball has none. While {@link #held}, the ball system leaves the ball to the keeper's hands.
 */
public final class PossessionComponent implements Component, HashedComponent {

    /** Creation index ({@code IdentityComponent.index}) of the last player to play the ball, -1 = nobody yet. */
    public int lastTouchIndex = -1;
    /** {@code Team.ordinal()} of that player, -1 = nobody yet. */
    public int lastTouchTeam = -1;
    /** {@link ActionIntent} ordinal of the last touch. */
    public int lastTouchIntent;
    /** Tick of the last touch, -1 = none. */
    public long lastTouchTick = -1;
    /**
     * B-14: the last touch by another player before the current toucher's run of touches (who gave him the ball):
     * creation index (-1 none), team, intent ordinal and tick.
     */
    public int prevTouchIndex = -1, prevTouchTeam = -1, prevTouchIntent;
    public long prevTouchTick = -1;
    /** Touches so far this match. */
    public long touches;

    /** A keeper holds the ball in his hands. */
    public boolean held;
    /** Creation index of the holding keeper, -1 = none. */
    public int holderIndex = -1;
    /** Distance carried since the ball came into his hands (or since his last bounce), m. */
    public double carriedM;
    /** Holder position last tick, for {@link #carriedM}. */
    public double holderLastX, holderLastY;
    /** Times a keeper reached the carrying limit and had to let the ball go (for the laws, E-16). */
    public int carryLimitReleases;

    /**
     * TAC65-06: through balls played by each side (team ordinal), counted at the kick. A stat for tests and reports:
     * not hashed, never read by play, so it changes no match.
     */
    public final int[] throughBalls = new int[2];

    public void touch(int index, int team, ActionIntent intent, long tick) {
        if (index != lastTouchIndex) {
            prevTouchIndex = lastTouchIndex;
            prevTouchTeam = lastTouchTeam;
            prevTouchIntent = lastTouchIntent;
            prevTouchTick = lastTouchTick;
        }
        lastTouchIndex = index;
        lastTouchTeam = team;
        lastTouchIntent = intent.ordinal();
        lastTouchTick = tick;
        touches++;
    }

    /**
     * ARGMD-01: the man credited with a goal for {@code scoringTeam} (ordinal): the last toucher, except that a shot or
     * header blocked by a body (a bare touch of the other side) and diverted in is the shooter's goal, not an own goal.
     */
    public int scorerIndex(int scoringTeam) {
        if (lastTouchTeam >= 0 && lastTouchTeam != scoringTeam && lastTouchIntent == ActionIntent.NONE.ordinal()
                && prevTouchTeam == scoringTeam && prevTouchIndex >= 0
                && (prevTouchIntent == ActionIntent.SHOT.ordinal() || prevTouchIntent == ActionIntent.HEADER.ordinal())) {
            return prevTouchIndex;
        }
        return lastTouchIndex;
    }

    public void hold(int keeperIndex, double x, double y) {
        held = true;
        holderIndex = keeperIndex;
        carriedM = 0;
        holderLastX = x;
        holderLastY = y;
    }

    public void release() {
        held = false;
        holderIndex = -1;
        carriedM = 0;
    }

    /** Steps carried so far at {@code stepLengthM} per step. */
    public double carrySteps(double stepLengthM) {
        return carriedM / stepLengthM;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("pos.lastIndex", lastTouchIndex);
        h.mix("pos.lastTeam", lastTouchTeam);
        h.mix("pos.lastIntent", lastTouchIntent);
        h.mix("pos.lastTick", lastTouchTick);
        h.mix("pos.touches", touches);
        h.mix("pos.prevIndex", prevTouchIndex);
        h.mix("pos.prevTeam", prevTouchTeam);
        h.mix("pos.prevIntent", prevTouchIntent);
        h.mix("pos.prevTick", prevTouchTick);
        h.mix("pos.held", held ? 1 : 0);
        h.mix("pos.holder", holderIndex);
        h.mix("pos.carried", carriedM);
        h.mix("pos.holderX", holderLastX);
        h.mix("pos.holderY", holderLastY);
        h.mix("pos.carryLimit", carryLimitReleases);
    }
}
