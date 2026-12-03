package com.rndmodgames.futtoboru.match.ecs.body;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;

/** E-21-PUSH: a man on the ground is not shoved; the runner who meets him is stopped and the man down stays put. */
class LyingBodyTest {

    /** Locomotion and contacts, no AI: the runner's command drives him straight at the man down. */
    static MatchWorld runWorld(PitchGeometry pitch) {
        MatchWorld w = Bodies.world(ContactSystemTest.noInjuries(), Surface.DRY, 0, 7);
        LocomotionSystem loco = w.addSimulation(new LocomotionSystem(w));
        if (pitch != null) {
            loco.setPitch(pitch);
        }
        w.addSimulation(new ContactSystem(w));
        return w;
    }

    static void assertNeverShoved(MatchWorld w, Entity runner, Entity down, double x0, double y0, int ticks) {
        BodyComponent d = Bodies.body(down);
        BodyComponent r = Bodies.body(runner);
        double minGap = 1e9;
        for (int t = 0; t < ticks; t++) {
            w.tick();
            assertEquals(x0, d.x, 0, "the man down is not pushed (tick " + t + ")");
            assertEquals(y0, d.y, 0, "the man down is not pushed (tick " + t + ")");
            double gap = Math.hypot(r.x - d.x, r.y - d.y) - (r.radius + d.radius);
            minGap = Math.min(minGap, gap);
            assertTrue(gap > -1e-9, "the runner never ends a tick inside him: " + gap);
        }
        assertTrue(minGap < 0.05, "the runner did reach him: " + minGap);
    }

    @Test
    void aRunnerGoesRoundAKnockedDownManWhoStaysPut() {
        MatchWorld w = runWorld(null);
        Entity down = Bodies.add(w, 0, 0);
        Entity runner = Bodies.add(w, -4, 0.1);
        Bodies.body(down).downTicks = 10_000;
        Bodies.cmd(runner).set(7, 0);
        Bodies.cmd(runner).charge = true; // not even a charge moves him
        assertNeverShoved(w, runner, down, 0, 0, 150);
        assertTrue(Bodies.body(runner).x > 0.5, "off-centre, he slides round him and goes on");
        assertEquals(0, w.engine().getSystem(ContactSystem.class).totalContacts(), "no impact, no fall, no injury");
        assertEquals(0, Bodies.body(runner).downTicks, "the runner does not go down over him");
    }

    @Test
    void aManInjuredOffLiesStillUntilHelpedOffBeyondTheTouchline() {
        PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());
        MatchWorld w = runWorld(pitch);
        Entity down = Bodies.add(w, 0, 3);
        Entity runner = Bodies.add(w, -4, 3); // dead centre: blocked
        InjuryComponent inj = down.getComponent(InjuryComponent.class);
        inj.state = InjuryComponent.OFF;
        Bodies.cmd(runner).set(7, 0);
        int carry = (int) Math.ceil(w.params().body.carryOffSeconds / w.tickSeconds());
        assertNeverShoved(w, runner, down, 0, 3, carry - 1);
        assertTrue(Bodies.body(runner).x < 0, "head-on, the runner is held up behind him");
        assertTrue(inj.liesOnField());
        w.tick();
        assertTrue(inj.carriedOff, "helped off after the carry-off time");
        BodyComponent d = Bodies.body(down);
        assertEquals(pitch.halfWidth() + w.params().body.carryOffBeyondTouchlineM, d.y, 1e-12, "beyond the near line");
        assertEquals(0, d.x, 0);
        // gone from the field: the runner now passes where he lay
        w.runTicks(60);
        assertTrue(Bodies.body(runner).x > 1, "the way is clear once he is off");
    }

    @Test
    void aManInjuredOffWithNoPitchGeometryLiesWhereHeFellAndNothingCrashes() {
        MatchWorld w = runWorld(null);
        Entity down = Bodies.add(w, 0, 3);
        InjuryComponent inj = down.getComponent(InjuryComponent.class);
        inj.state = InjuryComponent.OFF;
        int carry = (int) Math.ceil(w.params().body.carryOffSeconds / w.tickSeconds());
        w.runTicks(carry + 30);
        assertTrue(!inj.carriedOff, "no pitch, no carry-off");
        assertEquals(3, Bodies.body(down).y, 0, "he lies where he fell");
    }

    @Test
    void aSlidingFallerStopsWhenHeMeetsAStandingManAndDoesNotShoveHim() {
        MatchWorld w = runWorld(null);
        Entity faller = Bodies.add(w, -1.0, 0);
        Entity stander = Bodies.add(w, 0, 0);
        BodyComponent f = Bodies.body(faller);
        f.downTicks = 10_000;
        f.vx = 5;
        w.runTicks(30);
        BodyComponent s = Bodies.body(stander);
        assertEquals(0, s.vx, 1e-12, "the man down gives no impulse");
        assertTrue(f.vx == 0 && f.vy == 0, "his slide stops against the man");
        assertTrue(Math.hypot(s.x - f.x, s.y - f.y) >= s.radius + f.radius - 1e-9);
    }
}
