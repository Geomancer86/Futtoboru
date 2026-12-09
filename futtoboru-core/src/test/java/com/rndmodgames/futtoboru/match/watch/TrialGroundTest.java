package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.grounds.GroundPitches;
import com.rndmodgames.futtoboru.engine.grounds.Turf;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneInput;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParams;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneParticipant;
import com.rndmodgames.futtoboru.match.ecs.scene.SceneType;
import com.rndmodgames.futtoboru.match.ecs.scene.TrialScenes;
import com.rndmodgames.futtoboru.match.ecs.view.EraLook;
import com.rndmodgames.futtoboru.match.ecs.view.MatchViewer;
import com.rndmodgames.futtoboru.match.ecs.view.PitchStyles;
import com.rndmodgames.futtoboru.match.ecs.view.ViewFrame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.ui.gfx.GraphicsQuality;

/**
 * TS-03: a trial day is drawn on the club's own ground (its pitch, stands, turf, light, the day's weather and the era
 * look) or, on a hired field or with no ground, on a plain field; the scenes' results never change.
 */
class TrialGroundTest {

    static final EraProfile ERA = EraProfile.loadDefault();
    static final LocalDateTime DAY = LocalDateTime.of(1888, 8, 14, 18, 0);

    static Club club(String ground) {
        Club c = new Club("Preston");
        c.setDataId("preston-north-end");
        if (ground != null) {
            Stadium s = new Stadium();
            s.setDataId(ground);
            s.setName(ground);
            c.setStadium(s);
        }
        return c;
    }

    @Test
    void anOwnGroundGivesItsPitchStandsAndTurfTint() {
        TrialGround g = TrialGround.of(club("deepdale"), DAY, RandomSource.seeded(1), ERA);
        assertTrue(g.own());
        assertSame(GroundPitches.shared().pitch("deepdale"), g.pitch());
        assertEquals(108, g.pitch().lengthYd());
        assertNotNull(g.stands(), "deepdale has its stands");
        assertEquals(PitchStyles.of(g.pitch()), g.style());
        assertEquals(g.pitch().geometry().halfLength(), g.geometry().halfLength(), 1e-9);
    }

    @Test
    void theGroundsWornTurfIsDrawnAndAFreshOneIsNot() {
        Club c = club("deepdale");
        assertNull(TrialGround.of(c, DAY, RandomSource.seeded(1), ERA).turf(), "fresh turf");
        float[] worn = new float[Turf.CELLS];
        worn[3] = 0.9f;
        c.getStadium().setTurf(worn);
        float[] drawn = TrialGround.of(c, DAY, RandomSource.seeded(1), ERA).turf();
        assertNotNull(drawn);
        assertEquals(0.9f, drawn[3], 1e-6);
    }

    @Test
    void aHiredFieldIsPlain() {
        TrialGround g = TrialGround.of(club("deepdale"), DAY, TrialGround.Where.HIRED_FIELD, RandomSource.seeded(1), ERA);
        assertFalse(g.own());
        assertSame(GroundPitches.Pitch.DEFAULT, g.pitch());
        assertNull(g.stands(), "no stands");
        assertNull(g.turf(), "flat unworn turf");
        assertFalse(g.floodlit());
        assertNull(g.ground());
        assertEquals(new PitchStyles_Plain().style(), g.style());
        assertEquals(PitchParams.defaults1888().lengthM(), g.geometry().halfLength() * 2, 1e-9);
    }

    @Test
    void aClubWithNoGroundHasOnlyAHiredField() {
        Club none = club(null);
        assertEquals(TrialGround.Where.HIRED_FIELD, TrialGround.Where.of(none));
        assertEquals(TrialGround.Where.OWN_GROUND, TrialGround.Where.of(club("deepdale")));
        TrialGround g = TrialGround.of(none, DAY, TrialGround.Where.OWN_GROUND, RandomSource.seeded(1), ERA);
        assertFalse(g.own(), "asking for its own ground gives it the plain field");
        assertNull(g.stands());
    }

    @Test
    void theDaysWeatherIsTheOneAMatchAtThatGroundHasAndFallsOnAHiredFieldToo() {
        RandomSource root = RandomSource.seeded(7);
        Club c = club("deepdale");
        MatchWeather expected = MatchWeather.of(root, DAY.toLocalDate(), "deepdale");
        assertEquals(expected, TrialGround.of(c, DAY, root, ERA).weather());
        MatchWeather field = TrialGround.of(c, DAY, TrialGround.Where.HIRED_FIELD, root, ERA).weather();
        assertEquals(MatchWeather.of(root, DAY.toLocalDate(), MatchWeather.groundOf(c)), field);
        // some day in the year is wet: the weather is not a constant
        boolean varies = false;
        for (int d = 0; d < 60 && !varies; d++) {
            varies = !TrialGround.of(c, DAY.plusDays(d), root, ERA).weather().equals(expected);
        }
        assertTrue(varies);
    }

    @Test
    void theEraLookFollowsTheDayAndAPracticeMatchIsAFriendly() {
        Club c = club("deepdale");
        assertEquals(EraLook.VICTORIAN, TrialGround.of(c, DAY, RandomSource.seeded(1), ERA).look());
        LocalDateTime y1955 = LocalDateTime.of(1955, 10, 8, 18, 0);
        EraLook look = TrialGround.of(c, y1955, RandomSource.seeded(1), ERA).look();
        assertEquals(EraLook.of(LocalDate.of(1955, 10, 8), ERA, true), look);
        assertNotEquals(EraLook.VICTORIAN, look);
        assertTrue(look.whiteBall());
        assertFalse(look.shirtNumbers(), "a friendly wears no league numbers");
        assertEquals(EraLook.VICTORIAN, TrialGround.of(c, DAY, RandomSource.seeded(1), null).look(), "no era rules");
    }

    @Test
    void theFrameTakesTheGroundsSettingAndTheViewerTheDaysWeather() {
        Club c = club("deepdale");
        // a day that is not dry, found by the draw itself
        RandomSource root = RandomSource.seeded(3);
        LocalDateTime wet = DAY;
        for (int d = 0; d < 200 && TrialGround.of(c, wet, root, ERA).weather().wetness() < PitchConditions.RAIN; d++) {
            wet = DAY.plusDays(d + 1);
        }
        TrialGround g = TrialGround.of(c, wet, root, ERA);
        assertTrue(g.weather().wetness() >= PitchConditions.RAIN, "a wet day exists in the draw");
        SceneInput in = new SceneInput(SceneType.SPRINT, "scene:ts03", new UniformPitch(Surface.DRY, PitchConditions.DRY),
                List.of(new SceneParticipant(1, "A", AthleteInputs.stub(Position.CENTRE_FORWARD),
                        SceneParticipant.Side.B, SceneParticipant.Role.TRIALIST)),
                SceneParams.defaults(SceneType.SPRINT, 30), 0);
        TrialScenes.Live live = TrialScenes.start(in, RandomSource.seeded(1));
        ViewFrame frame = SceneWatchView.sceneFrame(GraphicsQuality.load(), live, "preston-north-end", null, g);
        assertEquals(g.look(), frame.eraLook());
        assertEquals(g.geometry().halfLength(), frame.pitch().halfLength(), 1e-9);
        assertSame(g.stands(), frame.stands());
        assertEquals(g.weather().wetness(), frame.wetness(), 1e-12);
        assertEquals(g.weather().surface(), frame.surface());
        assertEquals(g.when(), frame.kickOff());
        assertEquals("preston-north-end", frame.place());
        assertFalse(frame.pitchMap().identity(), "deepdale is not the default size: the men are mapped onto it");
        MatchViewer viewer = new MatchViewer(live.world(), frame,
                new com.rndmodgames.futtoboru.match.ecs.view.ViewerClock(live.world().tickSeconds()), live::tick);
        frame.setWetness(-1);
        viewer.setPaused(true);
        viewer.setWeather(g.weather().surface(), g.weather().wetness());
        try {
            viewer.frame(0.0);
        } catch (RuntimeException noGl) {
            // headless: drawing needs a batch; the weather is copied before any pass draws
        }
        assertEquals(g.weather().wetness(), frame.wetness(), 1e-12, "the scene's own pitch is DRY: the day's weather wins");
        assertEquals(g.weather().surface(), frame.surface());
        // the plain field keeps the old scene frame
        ViewFrame plain = SceneWatchView.sceneFrame(GraphicsQuality.load(), live, "preston-north-end", null);
        assertNull(plain.stands());
        assertTrue(plain.pitchMap().identity());
    }

    @Test
    void drawingItNeverChangesAScenesResult() {
        SceneInput in = new SceneInput(SceneType.SPRINT, "scene:ts03:same", new UniformPitch(Surface.DRY,
                PitchConditions.DAMP), List.of(
                        new SceneParticipant(1, "A", AthleteInputs.stub(Position.CENTRE_FORWARD),
                                SceneParticipant.Side.B, SceneParticipant.Role.TRIALIST)),
                SceneParams.defaults(SceneType.SPRINT, 30), 0);
        long plain = TrialScenes.play(in, RandomSource.seeded(5)).finalStateHash();
        TrialScenes.Live live = TrialScenes.start(in, RandomSource.seeded(5));
        TrialGround g = TrialGround.of(club("deepdale"), DAY, RandomSource.seeded(5), ERA);
        ViewFrame frame = SceneWatchView.sceneFrame(GraphicsQuality.load(), live, "preston-north-end", null, g);
        assertNotNull(frame);
        while (!live.finished()) {
            live.tick();
        }
        assertEquals(plain, live.result().finalStateHash());
    }

    /** The plain field's look, as every trial scene drew it before TS-03. */
    private record PitchStyles_Plain() {
        com.rndmodgames.futtoboru.match.ecs.view.PitchArt.Style style() {
            return com.rndmodgames.futtoboru.match.ecs.view.PitchArt.Style.of1888();
        }
    }
}
