package com.rndmodgames.futtoboru.match.ecs.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PatchPitch;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallPhysics;
import com.rndmodgames.futtoboru.match.ecs.ball.BallSystem;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;

/** FUT-03 A-10 (lane ENG-TEAM2): the wind's gusts, kicks aimed through the wind, and the ground's patches. */
class WindAndPatchesTest {

    private static final PhysicsParams P = new PhysicsParams();

    /** Where a ball launched at (vx, 0, vz) from the spot lands, flown through the air (wx, 0). */
    private static double landingX(double vx, double vz, double wx) {
        BallPhysics physics = new BallPhysics(P);
        physics.setWind(wx, 0);
        BallComponent b = BallComponent.atRest(0, 0, P.ballDryMassKg);
        b.vx = vx;
        b.vz = vz;
        b.state = BallComponent.AIR;
        double dt = 1.0 / 60;
        for (int k = 0; k < 600 && b.groundContacts == 0; k++) {
            physics.step(b, P.dry, dt);
        }
        return b.contactX;
    }

    @Test
    void aKickerAimsThroughTheDaysWind() {
        double head = -8; // the air blows toward him
        LaunchSolver still = new LaunchSolver(P, 1.0 / 60);
        LaunchSolver windy = new LaunchSolver(P, 1.0 / 60);
        windy.setWind(head, 0);
        still.air(0, 0, 0, 40, 0, 0, still.loftTime(40, 0, 0, 0.6), 0, P.ballDryMassKg, P.dry);
        windy.air(0, 0, 0, 40, 0, 0, windy.loftTime(40, 0, 0, 0.6), 0, P.ballDryMassKg, P.dry);
        double naive = landingX(still.vx, still.vz, head);
        double aimed = landingX(windy.vx, windy.vz, head);
        assertTrue(40 - naive > 1, "aimed for a still day, the headwind holds it up: " + naive);
        assertEquals(40, aimed, 0.5, "aimed into the wind, it lands on the spot");
        assertTrue(windy.vx > still.vx, "he hits it harder into the wind");
    }

    @Test
    void gustsAreSlowBoundedAndOffOnAStillDay() {
        MatchWorld w = new MatchWorld(P, new UniformPitch(Surface.DRY, PitchConditions.DRY),
                RandomSource.seeded(3).fork("match:wind"));
        MatchSystems.installSimulation(w, new PitchGeometry(PitchParams.defaults1888()));
        BallSystem ball = w.engine().getSystem(BallSystem.class);
        assertEquals(1, ball.gustFactor(30), "a still day");
        ball.setWind(5, 0, 0.3, 1.7);
        double lo = 9;
        double hi = -9;
        for (int s = 0; s < 5400; s++) {
            double f = ball.gustFactor(s);
            lo = Math.min(lo, f);
            hi = Math.max(hi, f);
            assertTrue(Math.abs(ball.gustFactor(s + 1) - f) < 0.12, "a gust builds over seconds");
        }
        assertTrue(lo >= 1 - P.windGustShare && hi <= 1 + P.windGustShare, lo + " .. " + hi);
        assertTrue(hi - lo > P.windGustShare, "it does gust: " + lo + " .. " + hi);
        assertEquals(5, ball.baseWindX());
        w.tick();
        assertEquals(5 * ball.gustFactor(0), ball.physics().windX(), 1e-12, "the ball flies this tick's air");
    }

    @Test
    void aGroundKeepsItsPatches() {
        PatchPitch.Patch[] a = PatchPitch.layout(42);
        assertTrue(Arrays.equals(a, PatchPitch.layout(42)), "same ground, same patches");
        assertNotEquals(Arrays.asList(a), Arrays.asList(PatchPitch.layout(43)), "another ground, other patches");
        long hollows = Arrays.stream(a).filter(p -> p == PatchPitch.Patch.HOLLOW).count();
        assertTrue(hollows > 0 && hollows < a.length / 3, "a few hollows: " + hollows);
        PitchConditions wet = PatchPitch.of(new UniformPitch(Surface.WET, PitchConditions.RAIN), 42, 50, 32);
        assertSame(PatchPitch.Patch.WORN, ((PatchPitch) wet).patchAt(-49, 0), "the goalmouth is worn");
        assertSame(Surface.MUDDY, wet.surfaceAt(-49, 0), "and churned to mud in the rain");
        assertSame(Surface.MUDDY, wet.surfaceAt(0, 0), "so is the centre");
        assertEquals(PitchConditions.RAIN, wet.wetness());
        assertSame(expected(42, 0, 0, Surface.WET), wet.surfaceAt(-49, -31), "the corner cell's own patch");
        assertSame(expected(42, 10, 6, Surface.WET), wet.surfaceAt(80, 80), "off the pitch: the nearest cell");
    }

    private static Surface expected(long seed, int c, int r, Surface base) {
        return PatchPitch.surface(base, PatchPitch.layout(seed)[r * PatchPitch.COLS + c]);
    }

    @Test
    void aFirmOrFrozenDayIsOneSurface() {
        UniformPitch dry = new UniformPitch(Surface.DRY, PitchConditions.DRY);
        UniformPitch frozen = new UniformPitch(Surface.FROZEN, PitchConditions.DRY);
        assertSame(dry, PatchPitch.of(dry, 7, 50, 32), "the uniform fast paths stay");
        assertSame(frozen, PatchPitch.of(frozen, 7, 50, 32));
        assertSame(Surface.DRY, PatchPitch.surface(Surface.WET, PatchPitch.Patch.CROWN), "a crown drains");
        assertSame(Surface.WET, PatchPitch.surface(Surface.MUDDY, PatchPitch.Patch.CROWN));
        assertSame(Surface.MUDDY, PatchPitch.surface(Surface.MUDDY, PatchPitch.Patch.FIRM));
    }
}
