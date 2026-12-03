package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** FUT-03 D-15: the net's bulge is a closed-form function of the age since the goal, so a replay draws the same net. */
class GoalNetTest {

    @Test
    void quietBeforeAndAfterTheGoal() {
        assertEquals(0, GoalNet.push(-0.1));
        assertEquals(0, GoalNet.push(Double.NaN));
        assertEquals(0, GoalNet.push(GoalNet.BULGE_S));
        assertEquals(0, GoalNet.bulge(GoalNet.BULGE_S + 1, 1, 0, 0.8, 0));
    }

    @Test
    void movesWithinHalfASecondAndNeverMoreThanThePeak() {
        double max = 0;
        for (double a = 0; a < GoalNet.BULGE_S; a += 0.01) {
            max = Math.max(max, Math.abs(GoalNet.push(a)));
        }
        assertTrue(max > 0.3 * GoalNet.BULGE_M);
        assertTrue(max <= GoalNet.BULGE_M);
    }

    @Test
    void theBackMovesMoreThanTheFrontAndNearTheCrossingMostOfAll() {
        double age = 0.08;
        assertEquals(0, GoalNet.bulge(age, 0, 0, GoalNet.CROSS_Z_M, 0)); // the goal line is fixed
        double near = Math.abs(GoalNet.bulge(age, 1, 0, GoalNet.CROSS_Z_M, 0));
        double far = Math.abs(GoalNet.bulge(age, 1, 3.5, GoalNet.CROSS_Z_M, 0));
        assertTrue(near > far);
        assertTrue(near > Math.abs(GoalNet.bulge(age, 0.5, 0, GoalNet.CROSS_Z_M, 0)));
    }

    @Test
    void noGoalYetIsTheSlackNet() {
        assertEquals(GoalNet.DEPTH_M, GoalNet.depthAt(1, Double.NaN, 0, 1, 0));
        assertEquals(GoalNet.depthAt(1, 0.2, 1, 1, 0.5), GoalNet.depthAt(1, 0.2, 1, 1, 0.5)); // same age, same net
    }

    @Test
    void theBackSagsBelowTheBar() {
        assertEquals(2.4, GoalNet.heightAt(0, 1, 2.4), 1e-9);
        assertTrue(GoalNet.heightAt(1, 1, 2.4) < 2.4);
    }
}
