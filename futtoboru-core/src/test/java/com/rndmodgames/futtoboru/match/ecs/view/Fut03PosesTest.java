package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.view.IndexActorSprites.Motion;

/** FUT-03 D-08: limp, sprint, keeper injured, and the period celebration poses (pure rules and the bake). */
class Fut03PosesTest {

    private static Motion motion(double speed, int injury, boolean sprintedBefore) {
        return IndexActorSprites.motion(false, speed, false, injury, false, 0, 1, false, false, sprintedBefore);
    }

    @Test
    void aHurtManStillPlayingLimps() {
        assertEquals(Motion.LIMP, motion(1.0, 1, false));
        assertEquals(Motion.LIMP, motion(4.0, 2, false));
        assertEquals(Motion.RUN, motion(4.0, 0, false));
        assertEquals(Motion.IDLE, motion(0.0, 1, false));
    }

    @Test
    void aFastManSprintsWithHysteresis() {
        assertEquals(Motion.RUN, motion(6.8, 0, false));
        assertEquals(Motion.SPRINT, motion(7.2, 0, false));
        assertEquals(Motion.SPRINT, motion(6.6, 0, true), "keeps sprinting just below the threshold");
        assertEquals(Motion.RUN, motion(6.0, 0, true));
    }

    @Test
    void theNewPosesAreNamedForTheRightActors() {
        assertEquals("player/limp", IndexActorSprites.animationName(Motion.LIMP, false, false, 3));
        assertEquals("player/sprint", IndexActorSprites.animationName(Motion.SPRINT, false, false, 3));
        assertEquals("player/arms", IndexActorSprites.animationName(Motion.ARMS, false, false, 3));
        assertEquals("player/handshake", IndexActorSprites.animationName(Motion.HANDSHAKE, false, false, 3));
        assertEquals("keeper/injured", IndexActorSprites.animationName(Motion.INJURED, false, true, 0));
        assertEquals("keeper/run", IndexActorSprites.animationName(Motion.SPRINT, false, true, 0));
    }

    @Test
    void theWalkBackIsAWalkAndEndsOnTheSimulation() {
        double end = GoalCelebration.endSeconds();
        assertEquals(0, GoalCelebration.walkBack(0), 0);
        assertEquals(0, GoalCelebration.walkBack(end), 0);
        double peak = 0;
        for (double a = 0; a < end; a += 0.01) {
            peak = Math.max(peak, Math.abs(GoalCelebration.walkBackRate(a)) * GoalCelebration.WALK_BACK_M);
        }
        assertTrue(peak < IndexActorSprites.WALK_MAX_MPS, "the added speed stays a walk: " + peak);
        assertEquals(2, GoalCelebration.MATES, "the two nearest shake his hand");
    }
}
