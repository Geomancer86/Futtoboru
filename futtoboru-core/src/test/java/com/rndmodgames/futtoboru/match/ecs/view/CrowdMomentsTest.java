package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.ui.gfx.ArtGuard;

/**
 * CROWD-MOMENTS: the scorer's crowd surges and throws hats, a beaten crowd slumps and thins, a cup final's winners
 * run on; all headless, inside the ground's bounds, the same for the same seed, and never touching the match.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class CrowdMomentsTest {

    private static final double DT = 1.0 / 60;

    @AfterEach
    void reset() {
        ArtGuard.forbid(false);
    }

    private static MatchViewer viewer(MatchWorld w) {
        MatchViewer v = SpriteViewerTest.viewer(w, null, ActorSprites.NONE);
        v.view().setCrowdCapacity(10000);
        v.view().setCrowdSize(9000);
        return v;
    }

    private static void frames(MatchViewer v, int n) {
        for (int i = 0; i < n; i++) {
            v.frame(DT);
        }
    }

    private static void goal(MatchViewer v, Team side, double x) {
        v.view().moment().onEvent(new MatchEvent(100, 12, MatchEventType.GOAL, side, 9, -1, x, 0, 0),
                v.view().viewSeconds(), null);
    }

    private static CrowdPass[] passes(MatchWorld w) {
        return new CrowdPass[] { w.engine().getSystem(CrowdPass.class), w.engine().getSystem(CrowdPass.Near.class) };
    }

    /** Every figure still in the ground stands inside its outer bounds. */
    private static void assertInBounds(MatchViewer v, CrowdPass p) {
        double hl = v.view().pitch().halfLength();
        double hw = v.view().pitch().halfWidth();
        double maxX = hl + CrowdPass.END_M + CrowdMoments.LEAVE_M + 0.5;
        double maxY = hw + CrowdPass.FAR_BACK_M + CrowdMoments.LEAVE_M + 0.5;
        for (int i = 0; i < p.figures(); i++) {
            if (p.gone(i)) {
                continue;
            }
            assertTrue(Math.abs(p.shownX(i)) <= maxX && Math.abs(p.shownY(i)) <= maxY,
                    "figure " + i + " past the bounds: " + p.shownX(i) + "," + p.shownY(i));
            assertTrue(Math.hypot(p.shownX(i) - p.figureX(i), p.shownY(i) - p.figureY(i)) < 200, "no runaway");
        }
    }

    /** A hash of where every figure stood in the last frame (A/A check). */
    private static int hash(CrowdPass p) {
        int h = p.figures();
        for (int i = 0; i < p.figures(); i++) {
            h = 31 * h + Float.floatToIntBits(p.shownX(i));
            h = 31 * h + Float.floatToIntBits(p.shownY(i));
            h = 31 * h + (p.gone(i) ? 1 : 0);
        }
        return 31 * h + p.moodCount(CrowdPass.CHEER);
    }

    // ---- celebration ------------------------------------------------------------------------------------------------

    private static MatchViewer celebrate(String quality, long seed) {
        MatchViewer v = viewer(SpriteViewerTest.bodiesWorld());
        v.view().quality().select(quality);
        v.view().setCrowdSeed(seed);
        frames(v, 2);
        goal(v, Team.HOME, -v.view().pitch().halfLength());
        frames(v, 60);
        return v;
    }

    @Test
    void goalSurgesTheScorersCrowdToTheRopesAndThrowsHats() {
        MatchViewer v = celebrate("high", 7L);
        double hl = v.view().pitch().halfLength();
        double hw = v.view().pitch().halfWidth();
        CrowdPass far = farOf(v);
        assertTrue(far.moved() > 50, "the home crowd near the goal surges: " + far.moved());
        assertTrue(far.tossing() > 0, "hats in the air");
        for (int i = 0; i < far.figures(); i++) {
            if (far.stand(i) == CrowdMoments.END) {
                assertTrue(Math.abs(far.shownX(i)) >= hl + CrowdMoments.ROPE_GAP_M - 1e-4, "behind the goal line");
            } else {
                assertTrue(far.shownY(i) >= hw + CrowdMoments.ROPE_GAP_M - 1e-4, "never past the far rope");
                assertTrue(far.shownY(i) <= far.figureY(i) + 1e-4, "toward the pitch, not away");
            }
        }
        CrowdPass near = nearOf(v);
        for (int i = 0; i < near.figures(); i++) {
            assertTrue(near.shownY(i) <= -hw - CrowdMoments.ROPE_GAP_M + 1e-4, "never past the near rope");
        }
        assertInBounds(v, far);
        assertInBounds(v, near);

        MatchViewer low = celebrate("low", 7L);
        assertEquals(0, farOf(low).tossing(), "no hats at low quality");
        assertTrue(farOf(low).moved() > 50, "the surge still shows at low");

        assertEquals(hash(far), hash(farOf(celebrate("high", 7L))), "A/A: the same match, the same crowd");
        assertNotEquals(hash(far), hash(farOf(celebrate("high", 8L))), "another match, another crowd");
    }

    private static CrowdPass farOf(MatchViewer v) {
        return passOf(v, false);
    }

    private static CrowdPass nearOf(MatchViewer v) {
        return passOf(v, true);
    }

    private static CrowdPass passOf(MatchViewer v, boolean near) {
        return near ? v.world().engine().getSystem(CrowdPass.Near.class) : v.world().engine().getSystem(CrowdPass.class);
    }

    // ---- dejection --------------------------------------------------------------------------------------------------

    private static MatchViewer beaten(long seed) {
        MatchViewer v = viewer(SpriteViewerTest.bodiesWorld());
        v.view().setCrowdSeed(seed);
        v.view().setMatchState(0.5, 1, 0, 2, false);
        frames(v, 2);
        v.view().setMatchState(1.0, 2, 0, 2, true);
        frames(v, 1);
        v.view().setMatchState(1.0, 2, 0, 2, true);
        frames(v, 600);
        return v;
    }

    @Test
    void beatenHomeCrowdSlumpsAndAboutFifteenPerCentDriftAway() {
        MatchViewer early = viewer(SpriteViewerTest.bodiesWorld());
        early.view().setMatchState(0.5, 1, 0, 2, false);
        frames(early, 2);
        assertEquals(0, farOf(early).slumped(), "nobody slumps at half-way");
        assertEquals(0, farOf(early).left());

        MatchViewer v = beaten(3L);
        double hl = v.view().pitch().halfLength();
        for (CrowdPass p : passes(v.world())) {
            int home = 0;
            int gone = 0;
            for (int i = 0; i < p.figures(); i++) {
                if (CrowdLayout.homeShareAt(p.figureX(i), hl, false) >= 0.5) {
                    home++;
                    gone += p.gone(i) ? 1 : 0;
                } else {
                    assertFalse(p.gone(i), "the winners' supporters stay");
                }
            }
            double share = gone / (double) home;
            assertTrue(share > 0.08 && share < 0.22, "about 15% of the losers leave: " + share);
            assertTrue(p.slumped() > 0, "the rest slump");
            assertInBounds(v, p);
        }
        assertEquals(hash(farOf(v)), hash(farOf(beaten(3L))), "A/A");

        MatchViewer won = viewer(SpriteViewerTest.bodiesWorld());
        won.view().setMatchState(1.0, 2, 2, 0, true);
        frames(won, 60);
        CrowdPass wf = farOf(won);
        for (int i = 0; i < wf.figures(); i++) {
            if (CrowdLayout.homeShareAt(wf.figureX(i), hl, false) >= 0.5) {
                assertFalse(wf.gone(i), "a winning home crowd stays");
            }
        }
        assertTrue(wf.left() > 0, "the beaten away pocket thins");
    }

    @Test
    void fansWhoLeftStayGoneAfterALateEqualiser() {
        MatchViewer v = viewer(SpriteViewerTest.bodiesWorld());
        v.view().setMatchState(85 / 90.0, 2, 0, 1, false);
        frames(v, 30);
        CrowdPass far = farOf(v);
        int goneAt85 = far.left();
        assertTrue(goneAt85 > 0, "some have left by 85'");
        boolean[] was = new boolean[far.figures()];
        boolean[] walking = new boolean[far.figures()];
        for (int i = 0; i < was.length; i++) {
            was[i] = far.gone(i);
            walking[i] = !far.gone(i) && far.shownY(i) > far.figureY(i) + 1e-4
                    && far.stand(i) == CrowdMoments.FAR;
        }
        v.view().setMatchState(88 / 90.0, 2, 1, 1, false);
        frames(v, 30);
        for (int i = 0; i < was.length; i++) {
            if (was[i]) {
                assertTrue(far.gone(i), "figure " + i + " left at 85' and stays gone after the equaliser");
            }
            if (walking[i] && !far.gone(i)) {
                assertTrue(far.shownY(i) > far.figureY(i) + 1e-4, "a man on his way out does not walk back");
            }
        }
        assertTrue(far.left() >= goneAt85);
        assertEquals(0, far.slumped() - countWalking(far), "the staying crowd no longer slumps at 1-1");
        assertInBounds(v, far);
    }

    /** Figures still on their way out (shown away from their place, not gone). */
    private static int countWalking(CrowdPass p) {
        int n = 0;
        for (int i = 0; i < p.figures(); i++) {
            if (!p.gone(i) && (p.shownX(i) != p.figureX(i) || p.shownY(i) != p.figureY(i))) {
                n++;
            }
        }
        return n;
    }

    // ---- cup climax -------------------------------------------------------------------------------------------------

    private static MatchViewer climax(boolean cup, long seed) {
        MatchViewer v = viewer(SpriteViewerTest.bodiesWorld());
        v.view().setCrowdSeed(seed);
        v.view().setCrowdNeutral(true);
        v.view().setCupClimax(cup);
        v.view().setMatchState(0.99, 2, 2, 1, false);
        frames(v, 2);
        v.view().setMatchState(1.0, 2, 2, 1, true);
        for (int i = 0; i < 400; i++) { // 100 s of view time: every invader has arrived
            v.frame(0.25);
        }
        return v;
    }

    @Test
    void cupFinalWinnersWalkOntoThePitch() {
        MatchViewer v = climax(true, 5L);
        double hl = v.view().pitch().halfLength();
        double hw = v.view().pitch().halfWidth();
        int onPitch = 0;
        for (CrowdPass p : passes(v.world())) {
            for (int i = 0; i < p.figures(); i++) {
                boolean on = Math.abs(p.shownX(i)) < hl && Math.abs(p.shownY(i)) < hw;
                if (on) {
                    onPitch++;
                    assertTrue(p.figureX(i) <= 0, "only the winners' (home half) crowd runs on");
                    assertTrue(Math.abs(p.shownX(i)) <= hl - CrowdMoments.INVADE_MARGIN_M + 1e-3
                            && Math.abs(p.shownY(i)) <= hw - CrowdMoments.INVADE_MARGIN_M + 1e-3, "inside the margins");
                }
            }
            assertInBounds(v, p);
        }
        assertTrue(onPitch > 200, "the pitch floods: " + onPitch);
        assertEquals(hash(farOf(v)), hash(farOf(climax(true, 5L))), "A/A");

        MatchViewer league = climax(false, 5L);
        for (CrowdPass p : passes(league.world())) {
            for (int i = 0; i < p.figures(); i++) {
                assertFalse(Math.abs(p.shownX(i)) < hl && Math.abs(p.shownY(i)) < hw, "no invasion outside a big tie");
            }
        }
    }

    @Test
    void bigCupTieIsTheFinalOrSemiFinal() {
        assertTrue(CrowdMoments.bigCupTie(5, 5, false));
        assertTrue(CrowdMoments.bigCupTie(4, 5, false));
        assertFalse(CrowdMoments.bigCupTie(3, 5, true), "a quarter-final is not, even at a neutral ground");
        assertFalse(CrowdMoments.bigCupTie(null, 0, true), "a league match");
        assertTrue(CrowdMoments.bigCupTie(2, 0, true), "last round unknown: a neutral ground counts");
        assertFalse(CrowdMoments.bigCupTie(2, 0, false));
    }

    // ---- the match does not care ----------------------------------------------------------------------------------

    @Test
    void momentsNeverTouchTheSimulation() {
        MatchWorld headless = SpriteViewerTest.bodiesWorld();
        headless.runTicks(240);
        MatchWorld viewed = SpriteViewerTest.bodiesWorld();
        MatchViewer v = viewer(viewed);
        viewed.setDrawGuard(true);
        ArtGuard.forbid(true);
        v.view().setCupClimax(true);
        int frame = 0;
        while (viewed.tickCount() < 240) {
            if (frame == 20) {
                goal(v, Team.AWAY, v.view().pitch().halfLength());
            }
            boolean over = viewed.tickCount() > 200;
            v.view().setMatchState(viewed.tickCount() / 240.0, viewed.tickCount() > 120 ? 2 : 1, 0, 1, over);
            v.frame(DT);
            frame++;
        }
        assertEquals(headless.stateHash(), viewed.stateHash(), "crowd moments are drawing only");
        assertTrue(farOf(v).moved() > 0);
    }
}
