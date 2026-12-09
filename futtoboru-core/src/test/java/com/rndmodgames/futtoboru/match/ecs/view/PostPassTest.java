package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/** FUT-03 C-13 and D-10, headless: the grade table, the vignette piece, the passes' state and the goal replay plate. */
class PostPassTest {

    private static final LocalDateTime DECEMBER = LocalDateTime.of(1888, 12, 22, 15, 0);

    @Test
    void theGradeWarmsAtLowSunCoolsAtDuskAndGreysInRain() {
        PostGrade.Grade noon = PostGrade.of(45, ViewWeather.Kind.CLEAR, 0, 1);
        assertTrue(noon.neutral(), "high sun, clear: the picture is untouched");
        PostGrade.Grade golden = PostGrade.of(PostGrade.GOLDEN_ELEVATION, ViewWeather.Kind.CLEAR, 0, 1);
        assertFalse(golden.neutral());
        assertTrue(((golden.multiplyRgb() >> 16) & 0xFF) > (golden.multiplyRgb() & 0xFF), "golden hour is warm");
        PostGrade.Grade dusk = PostGrade.of(-6, ViewWeather.Kind.CLEAR, 0, 1);
        assertTrue((dusk.multiplyRgb() & 0xFF) > ((dusk.multiplyRgb() >> 16) & 0xFF), "dusk is cool");
        PostGrade.Grade rain = PostGrade.of(45, ViewWeather.Kind.HEAVY, 0.3, 1);
        assertNotEquals(noon, rain);
        assertTrue(rain.liftAlpha() > 0, "rain adds haze");
        assertTrue(PostGrade.of(10, ViewWeather.Kind.RAIN, 0, 0).neutral(), "strength 0 is no grade");
        assertTrue(PostGrade.of(Double.NaN, null, 0, 1).neutral(), "a scene with no date is plain noon");
    }

    @Test
    void theVignetteIsDeeperAtDuskAndCapped() {
        assertEquals(0.2f, PostGrade.vignetteAlpha(0.2, 0), 1e-6);
        assertTrue(PostGrade.vignetteAlpha(0.2, 1) > PostGrade.vignetteAlpha(0.2, 0));
        assertEquals(0.8f, PostGrade.vignetteAlpha(5, 1), 1e-6);
        assertEquals(0f, PostGrade.vignetteAlpha(0, 1), 1e-6);
    }

    @Test
    void theVignettePieceIsClearInTheMiddleAndOpaqueAtTheCorners() {
        int w = ViewArt.VIGNETTE_W;
        int h = ViewArt.VIGNETTE_H;
        int[] px = ViewArt.vignettePixels(w, h);
        assertEquals(w * h, px.length);
        assertEquals(0, px[(h / 2) * w + w / 2] >>> 24, "centre is clear");
        assertTrue((px[0] >>> 24) > 200, "corner is dark");
    }

    @Test
    void theGradePassReadsItsKnobsPerQualityLevel() {
        GraphicsQuality q = GraphicsQuality.load();
        ViewFrame view = new ViewFrame(q);
        view.setDaylight(DECEMBER, Double.NaN, Double.NaN);
        PostPass.Grade pass = new PostPass.Grade(view);
        view.begin(0.016, 0, 0);

        q.select(GraphicsQuality.LOW);
        pass.draw(null);
        assertTrue(pass.grade().neutral());
        assertEquals(0f, pass.vignette(), "low quality: no post");

        q.select(GraphicsQuality.HIGH);
        pass.draw(null);
        assertEquals(q.knob(PostPass.MODULE, PostPass.VIGNETTE_KNOB), pass.vignette(), 0.2f);
        assertTrue(pass.vignette() > 0);
        float noon = pass.vignette();

        view.begin(0.016, 0, (long) (90 * 60 / view.tickSeconds()));
        pass.draw(null);
        assertTrue(pass.vignette() > noon, "the vignette deepens as the light goes");

        q.switches().setModule(PostPass.MODULE, false);
        pass.draw(null);
        assertEquals(0f, pass.vignette());
        assertTrue(pass.grade().neutral());
    }

    @Test
    void thePlatePassIsOnlyForTheGoalReplayAndHonoursItsSwitch() {
        GraphicsQuality q = GraphicsQuality.load();
        q.select(GraphicsQuality.HIGH);
        ViewFrame view = new ViewFrame(q);
        PostPass.Plate pass = new PostPass.Plate(view);
        view.begin(0.016, 0, 0);
        pass.draw(null);
        assertFalse(pass.framed(), "live play: no plate");
        assertEquals(0f, pass.sepia());

        view.setPlate(true);
        pass.draw(null);
        assertTrue(pass.framed());
        assertEquals(q.knob(PostPass.PLATE_MODULE, PostPass.SEPIA_KNOB), pass.sepia());

        q.switches().setModule(PostPass.PLATE_MODULE, false);
        pass.draw(null);
        assertFalse(pass.framed(), "the player's switch turns the plate off");
    }

    @Test
    void theGoalReplayRunsAtHalfSpeedOverTheLastFourSecondsWithThePlate() {
        MatchWorld w = MatchViewerTest.kickedOff();
        ViewFrame frame = MatchViewerTest.frame();
        MatchViewer viewer = new MatchViewer(w, frame, MatchViewerTest.clock(w));
        long target = w.tickCount() + 300;
        while (w.tickCount() < target) {
            viewer.frame(1.0 / 30);
        }
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        clip.copyLast(viewer.recorder(), ReplayPlate.ticks(w.tickSeconds()));
        assertEquals(120, clip.size(), "four seconds at 30 Hz");
        long hash = w.stateHash();

        viewer.startGoalReplay(clip, ReplayPlate.speed(false));
        viewer.frame(1.0 / 30);
        assertTrue(frame.plate());
        long first = viewer.shownTick();
        for (int i = 0; i < 30; i++) {
            viewer.frame(1.0 / 30);
        }
        assertEquals(15, viewer.shownTick() - first, 1, "one second of screen time is half a second of play");
        int frames = 0;
        while (viewer.replaying()) {
            assertEquals(hash, w.stateHash(), "the replay never touches the simulation");
            viewer.frame(1.0 / 30);
            assertTrue(++frames < 400, "the replay ends");
        }
        assertFalse(frame.plate(), "back to live: no plate");
        assertEquals(1.0, ReplayPlate.speed(true), "Reduce motion skips the slow motion");
    }

    @Test
    void aLeadInClipNeverWearsThePlate() {
        MatchWorld w = MatchViewerTest.kickedOff();
        ViewFrame frame = MatchViewerTest.frame();
        MatchViewer viewer = new MatchViewer(w, frame, MatchViewerTest.clock(w));
        long target = w.tickCount() + 100;
        while (w.tickCount() < target) {
            viewer.frame(1.0 / 30);
        }
        ReplayBuffer clip = new ReplayBuffer(ReplayBuffer.DEFAULT_TICKS);
        clip.copyLast(viewer.recorder(), 40);
        viewer.startReplay(clip, true);
        viewer.frame(1.0 / 30);
        assertTrue(viewer.replaying());
        assertFalse(frame.plate());
    }
}
