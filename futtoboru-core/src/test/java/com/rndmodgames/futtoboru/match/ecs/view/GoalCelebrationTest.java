package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** ANIM-05: the 1888 goal celebration, the scorer's team-mates converge, shake hands, then hand back to the sim. */
class GoalCelebrationTest {

    @Test
    void theTeamMatesConvergeOnTheScorerThenReturnToTheSimulation() {
        for (int rank = 0; rank < GoalCelebration.MATES; rank++) {
            assertEquals(0, GoalCelebration.weight(0, rank), 0, "starts on the sim");
            double reach = rank * GoalCelebration.STAGGER_S + GoalCelebration.APPROACH_S;
            assertEquals(1, GoalCelebration.weight(reach + 0.01, rank), 0, "has reached the scorer");
            double last = 0;
            for (double a = 0; a <= reach; a += 0.01) {
                double w = GoalCelebration.weight(a, rank);
                assertTrue(w >= last - 1e-12, "converging only");
                last = w;
            }
            assertEquals(0, GoalCelebration.weight(GoalCelebration.endSeconds(), rank), 0, "back on the sim, no jump");
            double prev = 1;
            for (double a = GoalCelebration.CONTACT_END_S + rank * GoalCelebration.STAGGER_S; a < GoalCelebration.endSeconds(); a += 0.01) {
                double w = GoalCelebration.weight(a, rank);
                assertTrue(w <= prev + 1e-12, "returning only");
                prev = w;
            }
        }
        assertTrue(GoalCelebration.endSeconds() <= GoalMoment.CELEBRATE_S, "inside the goal moment");
    }

    @Test
    void theHandshakeIsTheShortContactAtTheScorersSide() {
        assertFalse(GoalCelebration.inContact(0.2, 0));
        assertTrue(GoalCelebration.inContact(GoalCelebration.APPROACH_S + 0.05, 0));
        assertFalse(GoalCelebration.inContact(GoalCelebration.CONTACT_END_S + 0.05, 0));
        double d = Math.hypot(GoalCelebration.standX(0, 0.7), GoalCelebration.standY(0, 0.7));
        assertEquals(GoalCelebration.STANDOFF_M, d, 1e-9);
        assertTrue(GoalCelebration.weightRate(0.3, 0) > 0, "closing in");
        assertTrue(GoalCelebration.weightRate(GoalCelebration.CONTACT_END_S + 0.3, 0) < 0, "letting go");
    }

    @Test
    void theNearestThreeAreChosenNearestFirst() {
        int[] slots = { 9, 3, 7, 2, 5 };
        double[] d = { 40, 4, 9, 1, 16 };
        int[] out = new int[GoalCelebration.MATES];
        double[] outD = new double[GoalCelebration.MATES];
        assertEquals(3, GoalCelebration.nearest(slots, d, 5, out, outD));
        assertEquals(2, out[0]);
        assertEquals(3, out[1]);
        assertEquals(7, out[2]);
        assertEquals(1, GoalCelebration.nearest(slots, d, 1, out, outD));
        assertEquals(9, out[0]);
    }

    @Test
    void onlyTheScorerCelebratesAnOwnGoalGetsNone() {
        GoalMoment moment = new GoalMoment();
        GoalCelebration c = new GoalCelebration(moment);
        int scorer = MatchEvent.ref(Team.HOME.ordinal(), 9);
        moment.onEvent(new MatchEvent(5L, 12, MatchEventType.GOAL, Team.HOME, scorer, -1, 40.0, 0.0, 0), 10, null);
        assertTrue(c.celebrating(Team.HOME, 9, 10.2));
        assertFalse(c.celebrating(Team.HOME, 8, 10.2), "team-mates walk over instead of waving");
        assertFalse(c.celebrating(Team.AWAY, 9, 10.2));
        assertFalse(c.celebrating(Team.HOME, 9, 10 + GoalCelebration.endSeconds() + 0.1));
        assertTrue(moment.dejected(Team.AWAY, 4, 10.2), "the conceding side stays dejected");
    }
}
