package com.rndmodgames.futtoboru.match.ecs.action;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** ARGMD-01: a shot blocked by a body and diverted in is the shooter's goal; a clearance into the net is an own goal. */
class PossessionScorerTest {

    @Test
    void aDivertedShotIsTheShootersGoalButAClearanceIsAnOwnGoal() {
        PossessionComponent p = new PossessionComponent();
        p.touch(7, 0, ActionIntent.SHOT, 10);
        p.touch(15, 1, ActionIntent.NONE, 11);
        assertEquals(7, p.scorerIndex(0));
        PossessionComponent q = new PossessionComponent();
        q.touch(7, 0, ActionIntent.SHOT, 10);
        q.touch(15, 1, ActionIntent.CLEAR, 11);
        assertEquals(15, q.scorerIndex(0));
    }
}
