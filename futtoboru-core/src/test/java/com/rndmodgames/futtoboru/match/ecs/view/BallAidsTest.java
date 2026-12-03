package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** FUT-03 D-06 / D-05: the ball aids' state and the carrier marker shapes, headless. */
class BallAidsTest {

    @Test
    void theTrailKeepsAFewRecentPointsAndForgetsOldOnes() {
        BallAids a = new BallAids();
        for (int i = 0; i < 40; i++) {
            a.update(i * 0.05, i * 0.2, 10, 0);
        }
        assertTrue(a.trailSize() > 1 && a.trailSize() <= BallAids.TRAIL);
        assertTrue(a.trailX(a.trailSize() - 1) > a.trailX(0), "oldest first");
        assertTrue(a.trailAlpha(a.trailSize() - 1) > a.trailAlpha(0));
        a.update(10, 5, 10, 0);
        assertEquals(1, a.trailSize(), "a quiet gap leaves only the newest");
    }

    @Test
    void aJumpOrAReplaySeekStartsTheTrailAgain() {
        BallAids a = new BallAids();
        a.update(1, 0, 0, 0);
        a.update(1.1, 0.5, 0, 0);
        a.update(1.2, 60, 0, 0);
        assertEquals(1, a.trailSize());
        a.update(0.5, 60, 0, 0);
        assertEquals(1, a.trailSize(), "time going back resets");
    }

    @Test
    void aBounceSquashesThenRecovers() {
        BallAids a = new BallAids();
        a.update(1.0, 0, 0, 2);
        assertEquals(0, a.squash(), 1e-9);
        a.update(1.05, 0, 0, 0.05);
        assertTrue(a.squash() > 0.3);
        a.update(1.05 + BallAids.SQUASH_S + 0.01, 0, 0, 0.0);
        assertEquals(0, a.squash(), 1e-9);
    }

    @Test
    void aBallRollingOnTheGroundNeverSquashes() {
        BallAids a = new BallAids();
        for (int i = 0; i < 20; i++) {
            a.update(i * 0.03, i, 0, 0);
            assertEquals(0, a.squash(), 1e-9);
        }
    }

    @Test
    void theDropLineShowsOnlyForAFlyingBall() {
        assertFalse(BallAids.dropLine(0.2));
        assertTrue(BallAids.dropLine(3));
    }

    @Test
    void theCarrierMarkerIsARingUnlessColourBlindSafeMakesTheVisitorsABar() {
        assertEquals(ShadowPass.SHAPE_RING, ShadowPass.carrierShape(0, false));
        assertEquals(ShadowPass.SHAPE_RING, ShadowPass.carrierShape(1, false));
        assertEquals(ShadowPass.SHAPE_RING, ShadowPass.carrierShape(0, true));
        assertEquals(ShadowPass.SHAPE_BAR, ShadowPass.carrierShape(1, true));
    }
}
