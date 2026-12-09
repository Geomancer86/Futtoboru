package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** F-02: the camera director, the shake, the goal moment, the name labels and the pixel font, all headless. */
class MatchLifeTest {

    private static final double HALF = 55;

    private static MatchEvent goal(Team side, int actor, double x, boolean own) {
        return new MatchEvent(100, 12, MatchEventType.GOAL, side, actor, -1, x, 0, own ? 1 : 0);
    }

    // ---- camera -----------------------------------------------------------------------------------------------------

    @Test
    void cameraLeadsTheBallInItsDirectionAndSettlesWhenItStops() {
        CameraDirector d = new CameraDirector();
        d.update(0, 0, 0.016, HALF);
        double target = 0;
        for (int i = 0; i < 120; i++) {
            target = d.update(10, 9, 1.0 / 60, HALF);
        }
        assertTrue(target > 10 + 0.8 * CameraDirector.LEAD_M, "leads ahead of a ball running east: " + target);
        for (int i = 0; i < 240; i++) {
            target = d.update(10, -9, 1.0 / 60, HALF);
        }
        assertTrue(target < 10 - 0.8 * CameraDirector.LEAD_M, "and west when it turns: " + target);
        for (int i = 0; i < 600; i++) {
            target = d.update(10, 0, 1.0 / 60, HALF);
        }
        assertEquals(10, target, 0.1, "a ball at rest is looked at, not ahead of");
    }

    @Test
    void zoomEasesInNearAGoalAndNotInMidfield() {
        assertEquals(1.0, CameraDirector.zoomFor(0, HALF), 1e-12);
        assertEquals(1.0, CameraDirector.zoomFor(HALF - CameraDirector.GOAL_ZONE_M, HALF), 1e-12);
        assertEquals(CameraDirector.GOAL_ZOOM, CameraDirector.zoomFor(HALF, HALF), 1e-12);
        assertEquals(CameraDirector.GOAL_ZOOM, CameraDirector.zoomFor(-HALF, HALF), 1e-12, "either end");
        assertTrue(CameraDirector.zoomFor(HALF - 15, HALF) > 1 && CameraDirector.zoomFor(HALF - 15, HALF) < CameraDirector.GOAL_ZOOM);
        CameraDirector d = new CameraDirector();
        d.update(50, 0, 0.016, HALF);
        for (int i = 0; i < 300; i++) {
            d.update(52, 0, 1.0 / 60, HALF);
        }
        assertEquals(CameraDirector.GOAL_ZOOM, d.zoom(), 0.005, "eased in");
    }

    @Test
    void aRestartSnapsBackLeadAndZoom() {
        CameraDirector d = new CameraDirector();
        d.update(50, 0, 0.016, HALF);
        for (int i = 0; i < 300; i++) {
            d.update(52, 9, 1.0 / 60, HALF);
        }
        assertTrue(d.zoom() > 1.03 && d.direction() > 0.5);
        double target = d.update(0, 0, 1.0 / 60, HALF); // kick-off spot: the ball jumped
        assertTrue(d.restarted());
        assertEquals(0, target, 1e-12);
        assertEquals(1.0, d.zoom(), 1e-12);
        assertEquals(0, d.direction(), 1e-12);
        d.update(0.2, 0, 1.0 / 60, HALF);
        assertFalse(d.restarted());
    }

    @Test
    void cameraZoomIsALensFactorThatNeverMovesTheBaseScale() {
        ViewCamera cam = new ViewCamera(new PitchGeometry(PitchParams.defaults1888()));
        cam.resize(1280, 720);
        double base = cam.scale(0);
        cam.setLens(1.07);
        assertEquals(base * 1.07, cam.scale(0), 1e-9);
        assertEquals(ViewCamera.PIXELS_PER_METRE, cam.pixelsPerMetre(), 0);
        cam.setLens(9);
        assertEquals(ViewCamera.MAX_LENS, cam.lens(), 0);
        cam.setLens(1);
        assertEquals(base, cam.scale(0), 1e-9);
    }

    @Test
    void shakeDiesAwayAndRepeatsFromItsSeed() {
        CameraShake a = new CameraShake(7);
        CameraShake b = new CameraShake(7);
        a.kick(3, 0.8);
        b.kick(3, 0.8);
        assertTrue(a.active());
        int nonZero = 0;
        for (int i = 0; i < 20; i++) {
            a.update(0.02);
            b.update(0.02);
            assertEquals(a.pixelX(), b.pixelX());
            assertEquals(a.pixelY(), b.pixelY());
            assertTrue(Math.abs(a.pixelX()) <= 3 && Math.abs(a.pixelY()) <= 3);
            nonZero += a.pixelX() != 0 || a.pixelY() != 0 ? 1 : 0;
        }
        assertTrue(nonZero > 3, "it moves the view");
        a.update(1.0);
        a.update(0.1);
        assertFalse(a.active());
        assertEquals(0, a.pixelX());
        a.kick(3, 0.8);
        a.kick(1, 0.1); // a weaker shake never cuts a stronger one
        assertTrue(a.strength() > 2.9);
    }

    // ---- goal moment ------------------------------------------------------------------------------------------------

    @Test
    void goalMomentTimesTheCelebrationBannerAndCheer() {
        GoalMoment m = new GoalMoment();
        CameraShake shake = new CameraShake(1);
        assertFalse(m.celebrating(Team.HOME, 9, 0));
        assertEquals(0, m.bannerAlpha(0), 0);
        int scorer = MatchEvent.ref(Team.HOME.ordinal(), 9);
        assertTrue(m.onEvent(goal(Team.HOME, scorer, 55, false), 10.0, shake));
        assertTrue(shake.active(), "a goal shakes the camera");

        assertTrue(m.celebrating(Team.HOME, 9, 10.0), "the scorer");
        assertTrue(m.celebrating(Team.HOME, 4, 11.9), "a team-mate");
        assertFalse(m.celebrating(Team.HOME, 0, 10.5), "his keeper stays home");
        assertFalse(m.celebrating(Team.AWAY, 9, 10.5), "the other side does not");
        assertFalse(m.celebrating(Team.HOME, 9, 12.0), "about 2 s");
        assertFalse(m.celebrating(Team.HOME, 9, 9.9), "not before the goal");

        assertTrue(m.bannerAlpha(10.0) < 0.05, "fades in");
        assertEquals(1.0, m.bannerAlpha(11.0), 1e-12);
        assertTrue(m.bannerAlpha(12.5) < 0.5, "and out");
        assertEquals(0, m.bannerAlpha(12.7), 0);

        assertTrue(m.cheer(50, 11.0) > m.cheer(10, 11.0), "loudest at that goal");
        assertEquals(0, m.cheer(-50, 11.0), 0, "silent at the far end");
        assertEquals(0, m.cheer(50, 14.5), 0, "and over in a few seconds");
    }

    @Test
    void ownGoalCelebratesWithoutAScorerAndChargesShakeALittle() {
        GoalMoment m = new GoalMoment();
        CameraShake shake = new CameraShake(1);
        m.onEvent(goal(Team.AWAY, MatchEvent.ref(Team.HOME.ordinal(), 3), -55, true), 0, shake);
        assertEquals(-1, m.scorerRef());
        assertTrue(m.celebrating(Team.AWAY, 5, 1.0));
        assertFalse(m.celebrating(Team.HOME, 3, 1.0), "the man who put it in does not");

        CameraShake small = new CameraShake(1);
        MatchEvent rough = new MatchEvent(5, 3, MatchEventType.FOUL, Team.HOME, 4, 20, 0, 0,
                MatchEvent.appeal(1, 1, false, -1, true, 3));
        assertFalse(new GoalMoment().onEvent(rough, 0, small));
        assertTrue(small.active() && small.strength() < 2);
        CameraShake none = new CameraShake(1);
        new GoalMoment().onEvent(new MatchEvent(5, 3, MatchEventType.SHOT, Team.HOME, 4, -1, 0, 0, 0), 0, none);
        assertFalse(none.active());
    }

    // ---- labels -----------------------------------------------------------------------------------------------------

    @Test
    void theNearestMenToTheBallOnTheGroundCarriesIt() {
        double[] x = { 0, 1.0, 5 };
        double[] y = { 0, 0.5, 5 };
        assertEquals(0, ActorLabels.carrier(x, y, 3, 0.2, 0, 0));
        assertEquals(1, ActorLabels.carrier(x, y, 3, 1.2, 0.4, 0));
        assertEquals(-1, ActorLabels.carrier(x, y, 3, 3, 3, 0), "loose ball");
        assertEquals(-1, ActorLabels.carrier(x, y, 3, 0.2, 0, 5), "in the air");
    }

    @Test
    void hoverPicksTheManUnderThePointerAndTheTextHasNameAndPosition() {
        double[] sx = { 100, 104 };
        double[] sy = { 50, 50 };
        double[] hw = { 4, 4 };
        double[] h = { 18, 18 };
        assertEquals(0, ActorLabels.hover(sx, sy, hw, h, 2, 98, 60));
        assertEquals(1, ActorLabels.hover(sx, sy, hw, h, 2, 107, 60));
        assertEquals(-1, ActorLabels.hover(sx, sy, hw, h, 2, 200, 60));
        assertEquals(-1, ActorLabels.hover(sx, sy, hw, h, 2, Double.NaN, Double.NaN));

        ActorLabels.Names names = new ActorLabels.Names() {
            @Override
            public String surname(int team, int slot) {
                return slot == 9 ? "Goodall" : null;
            }

            @Override
            public String position(int team, int slot) {
                return "Centre Forward";
            }
        };
        assertEquals("Goodall", ActorLabels.text(names, 0, 9, false), "the carrier: surname only");
        assertEquals("Goodall, Centre Forward", ActorLabels.text(names, 0, 9, true), "hover: name and position");
        assertNull(ActorLabels.text(names, 0, 4, true), "unknown man, no label");
        assertNull(ActorLabels.text(null, 0, 9, true));
    }

    @Test
    void pixelFontKnowsItsLettersAndDropsAccents() {
        assertEquals("MUNOZ 9", PixelFont.normalise("Muñoz 9"));
        assertEquals("A B", PixelFont.normalise("a*b").replace('*', ' '));
        assertEquals(0, PixelFont.width(null));
        assertEquals(3 * PixelFont.ADVANCE - 1, PixelFont.width("abc"));
        assertTrue(PixelFont.pixel('I', 0, 0) && PixelFont.pixel('I', 1, 2) && !PixelFont.pixel('I', 0, 2));
        assertTrue(PixelFont.pixel('L', 0, 4) && PixelFont.pixel('L', 2, 4) && !PixelFont.pixel('L', 2, 0));
        for (char c = 'A'; c <= 'Z'; c++) {
            boolean lit = false;
            for (int row = 0; row < PixelFont.GLYPH_H; row++) {
                for (int col = 0; col < PixelFont.GLYPH_W; col++) {
                    lit |= PixelFont.pixel(c, col, row);
                }
            }
            assertTrue(lit, "glyph " + c);
        }
    }
}
