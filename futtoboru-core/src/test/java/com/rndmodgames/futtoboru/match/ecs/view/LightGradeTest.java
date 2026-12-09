package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;

/** E-21i: the daylight grade by date, kick-off and match clock; the pass is view-only and has a switch. */
class LightGradeTest {

    static final LocalDateTime DECEMBER = LocalDateTime.of(1888, 12, 22, 15, 0);
    static final LocalDateTime SEPTEMBER = LocalDateTime.of(1888, 9, 15, 15, 30);
    static final double FULL_TIME = 90 * 60;

    private static double clear(LocalDateTime kickOff, double seconds) {
        return LightGrade.alpha(kickOff, seconds, Double.NaN, Double.NaN, 0);
    }

    @Test
    void decemberDarkensThroughTheSecondHalf() {
        double start = clear(DECEMBER, 0);
        double half = clear(DECEMBER, 45 * 60);
        double end = clear(DECEMBER, FULL_TIME);
        assertTrue(start < 0.2, "a little dim at a December kick-off: " + start);
        assertTrue(half > start && end > half, "darker as the match goes on: " + start + " " + half + " " + end);
        assertTrue(end > 0.5, "the match ends in the gloom: " + end);
        assertEquals(LightGrade.MAX_ALPHA, end, 1e-9, "dusk by full time");
    }

    @Test
    void aSeptemberAfternoonBarelyChanges() {
        assertEquals(0, clear(SEPTEMBER, 0), 1e-9);
        assertTrue(clear(SEPTEMBER, FULL_TIME) < 0.05, "still daylight at full time");
    }

    @Test
    void weatherBringsTheDuskForwardAndNoDateMeansDaylight() {
        double dim = LightGrade.weatherDim(ViewWeather.Kind.HEAVY, 0.4);
        assertTrue(dim > 0);
        assertTrue(LightGrade.alpha(DECEMBER, 0, Double.NaN, Double.NaN, dim) > clear(DECEMBER, 0));
        assertEquals(0, LightGrade.alpha(null, FULL_TIME, Double.NaN, Double.NaN, dim));
        assertEquals(0, LightGrade.weatherDim(ViewWeather.Kind.CLEAR, 0));
        // further north the winter sun sets sooner
        assertTrue(LightGrade.alpha(DECEMBER, 0, 57.5, -4, 0) > LightGrade.alpha(DECEMBER, 0, 51.5, -0.1, 0));
        // a date-only fixture kicks off at 3 pm
        assertEquals(clear(DECEMBER, 0), clear(DECEMBER.withHour(0), 0), 1e-12);
        // half-time is ten minutes of sun with the match clock stopped
        assertEquals(45, LightGrade.wallMinutes(45 * 60), 1e-9);
        assertEquals(56, LightGrade.wallMinutes(46 * 60), 1e-9);
    }

    @Test
    void sunElevationIsSane() {
        // midsummer noon in Preston: about 60 degrees; midwinter midnight: well below the horizon
        assertEquals(59.7, LightGrade.sunElevation(172, 12.2, 53.75, -2.6), 1.0);
        assertTrue(LightGrade.sunElevation(356, 0, 53.75, -2.6) < -50);
    }

    private static MatchWorld world() {
        MatchWorld w = new MatchWorld(new PhysicsParams(), new UniformPitch(Surface.DRY, 0),
                RandomSource.seeded(1888L).fork("match:view"));
        MatchSystems.installSimulation(w);
        w.spawn(SpawnRole.BALL).add(BallComponent.atRest(0, 0, w.params().ballDryMassKg));
        return w;
    }

    @Test
    void thePassGradesLiveAndTheSwitchTurnsItOff() {
        MatchWorld headless = world();
        headless.runTicks(120);

        MatchWorld lit = world();
        MatchViewer v = ViewPassesTest.viewer(lit);
        v.view().setDaylight(LocalDateTime.of(1888, 12, 22, 16, 0), Double.NaN, Double.NaN);
        lit.setDrawGuard(true);
        while (lit.tickCount() < 120) {
            v.frame(1.0 / 60);
        }
        LightPass pass = lit.engine().getSystem(LightPass.class);
        assertTrue(pass.alpha() > 0.3f, "a 4 pm December match is gloomy: " + pass.alpha());
        assertEquals(headless.stateHash(), lit.stateHash(), "the light is drawing only");

        v.view().quality().switches().setModule(LightPass.MODULE, false);
        v.frame(1.0 / 60);
        assertEquals(0f, pass.alpha(), "the light switch turns the grade off");

        MatchWorld undated = world();
        MatchViewer u = ViewPassesTest.viewer(undated);
        u.frame(1.0 / 60);
        assertEquals(0f, undated.engine().getSystem(LightPass.class).alpha(), "no date, no grade");
    }
}
