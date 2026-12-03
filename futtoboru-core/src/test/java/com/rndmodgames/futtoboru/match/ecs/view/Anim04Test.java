package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Anticipation;
import com.rndmodgames.futtoboru.match.ecs.view.PoseCues.Cue;

/** D-02 / D-09: anticipation frames from armed intents and the ball's flight; feet that hold the ground. */
class Anim04Test {

    @Test
    void armedPassPlantsAndArmedHeaderCrouches() {
        assertEquals(Anticipation.PLANT, PoseCues.anticipation(ActionIntent.PASS, true, 1.0));
        assertEquals(Anticipation.NONE, PoseCues.anticipation(ActionIntent.PASS, true, 5.0));
        assertEquals(Anticipation.NONE, PoseCues.anticipation(ActionIntent.PASS, false, 1.0));
        assertEquals(Anticipation.CROUCH, PoseCues.anticipation(ActionIntent.HEADER, true, 2.0));
        assertEquals(Anticipation.NONE, PoseCues.anticipation(ActionIntent.SHOT, true, 1.0));
    }

    @Test
    void keeperSetsOnlyForAFastBallFlyingAtHim() {
        assertTrue(PoseCues.keeperSet(0, 0, 0, 20, 0, -12, false));
        assertFalse(PoseCues.keeperSet(0, 0, 0, 20, 0, 12, false)); // away
        assertFalse(PoseCues.keeperSet(0, 0, 0, 20, 6, -3, false)); // wide of him
        assertFalse(PoseCues.keeperSet(0, 0, 0, 20, 0, -3, false)); // slow
        assertFalse(PoseCues.keeperSet(0, 0, 0, 60, 0, -12, false)); // far
        assertFalse(PoseCues.keeperSet(0, 0, 0, 20, 0, -12, true)); // holding it
    }

    @Test
    void anticipationUsesExistingBakedFrames() {
        assertArrayEquals(new String[] { "pass", "0" }, IndexActorSprites.anticipate(Anticipation.PLANT, false));
        assertArrayEquals(new String[] { "header", "0" }, IndexActorSprites.anticipate(Anticipation.CROUCH, false));
        assertArrayEquals(new String[] { "catch", "0" }, IndexActorSprites.anticipate(Anticipation.KEEPER_SET, true));
        assertNull(IndexActorSprites.anticipate(Anticipation.KEEPER_SET, false));
        assertNull(IndexActorSprites.anticipate(Anticipation.NONE, false));
    }

    @Test
    void runCyclePhaseFollowsDistanceNotTime() {
        // the same 6 m covered slowly or fast advances the cycle the same
        double slow = 0;
        double fast = 0;
        for (int i = 0; i < 100; i++) {
            slow += IndexActorSprites.stride(3.0, 0.02, 10, 6.0); // 100 * 0.06 m = 6 m
            fast += IndexActorSprites.stride(6.0, 0.01, 10, 6.0);
        }
        assertEquals(slow, fast, 1e-9);
        assertEquals(0, IndexActorSprites.stride(0, 1, 10, 6.0), 0);
    }

    @Test
    void sharpTurnsAreAboutFaceNotDrift() {
        assertTrue(IndexActorSprites.sharpTurn(0, Math.PI));
        assertTrue(IndexActorSprites.sharpTurn(3.0, -3.0 + 0.0) == false);
        assertTrue(IndexActorSprites.sharpTurn(Math.toRadians(170), Math.toRadians(-170)) == false);
        assertTrue(IndexActorSprites.sharpTurn(0, Math.toRadians(110)));
        assertFalse(IndexActorSprites.sharpTurn(0, Math.toRadians(45)));
    }

    @Test
    void noNewCueOrdinalsInTheMiddle() {
        assertEquals(Cue.PASS, Cue.values()[Cue.values().length - 1]);
    }
}
