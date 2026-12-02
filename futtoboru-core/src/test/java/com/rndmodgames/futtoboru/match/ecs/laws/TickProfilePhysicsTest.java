package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.TickProfile;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * E-19d: the low-rate tick profile (15 Hz bodies, ball still 60 Hz) moves the same physics as the 30 Hz one within a
 * tolerance: a scripted kick flies the same path, a scripted run covers the same ground, tick counts keep their time,
 * and neither a block nor a man's reach lets a fast ball tunnel through him between two coarse ticks.
 */
class TickProfilePhysicsTest {

    static final TickProfile LOW = new TickProfile(15, 4, 2);

    private static PhysicsParams params(TickProfile profile) {
        return Laws.params(1888).withTicks(profile);
    }

    private static int ticks(MatchWorld w, double seconds) {
        return (int) Math.round(seconds * w.params().tickHz);
    }

    /** A lofted kick with curl, no laws, no players: where the ball is after {@code seconds}. */
    private static double[] kick(TickProfile profile, double seconds) {
        MatchWorld w = Laws.world(params(profile), 3);
        Entity e = w.spawn(SpawnRole.BALL);
        BallComponent b = BallComponent.atRest(-30, -10, w.params().ballDryMassKg);
        b.vx = 22;
        b.vy = 6;
        b.vz = 9;
        b.spin = 4;
        b.state = BallComponent.AIR;
        e.add(b);
        w.runTicks(ticks(w, seconds));
        return new double[] { b.x, b.y, b.z, b.vx, b.vy, b.vz };
    }

    @Test
    void aScriptedKickFliesTheSamePathAtTheLowRate() {
        for (double s : new double[] { 0.4, 1.0, 2.0, 4.0 }) {
            double[] full = kick(TickProfile.FULL, s);
            double[] low = kick(LOW, s);
            for (int k = 0; k < 3; k++) {
                assertEquals(full[k], low[k], 0.01, "position " + k + " after " + s + " s");
                assertEquals(full[k + 3], low[k + 3], 0.01, "velocity " + k + " after " + s + " s");
            }
        }
    }

    /** A man runs along +x, then is told to cut toward +y at 1.6 s (whole ticks at both rates): where he is and how fast at {@code seconds}. */
    private static double[] run(TickProfile profile, double seconds) {
        MatchWorld w = Laws.world(params(profile), 4);
        Entity man = Laws.player(w, Team.HOME, Position.HALF_BACK, -20, 0, 0);
        MoveCommand cmd = man.getComponent(MoveCommand.class);
        BodyComponent b = Laws.body(man);
        cmd.set(9, 0);
        w.runTicks(ticks(w, 1.6));
        cmd.set(2, 8);
        w.runTicks(ticks(w, seconds - 1.6));
        return new double[] { b.x, b.y, b.speed() };
    }

    @Test
    void aScriptedRunCoversTheSameGroundAtTheLowRate() {
        for (double s : new double[] { 1.6, 3.0, 5.0 }) {
            double[] full = run(TickProfile.FULL, s);
            double[] low = run(LOW, s);
            assertEquals(full[0], low[0], 0.35, "x after " + s + " s");
            assertEquals(full[1], low[1], 0.35, "y after " + s + " s");
            assertEquals(full[2], low[2], 0.25, "speed after " + s + " s");
        }
    }

    @Test
    void tickCountsKeepTheirTime() {
        PhysicsParams full = params(TickProfile.FULL);
        PhysicsParams low = params(LOW);
        assertEquals(full.action.armTicks, full.ticks(full.action.armTicks), "unchanged at 30 Hz");
        assertEquals(full.ai.runStartChance, full.perThink(full.ai.runStartChance), 0, "unchanged at 10 Hz AI");
        assertEquals(full.action.armTicks / 30.0, low.ticks(low.action.armTicks) / 15.0, 0.04, "arm window, s");
        assertEquals(full.ai.reactionTicks / 30.0, low.ticks(low.ai.reactionTicks) / 15.0, 1e-9, "reaction, s");
        assertEquals(full.body.knockTicks / 30.0, low.ticks(low.body.knockTicks) / 15.0, 1e-9, "a knock, s");
        // a run started at 7.5 Hz thinks has the same chance per second as one at 10 Hz
        double perSecond10 = 1 - Math.pow(1 - full.ai.runStartChance, 10);
        double perSecond75 = 1 - Math.pow(1 - low.perThink(low.ai.runStartChance), 7.5);
        assertEquals(perSecond10, perSecond75, 1e-9);
        assertEquals(1, full.reachSamples());
        assertEquals(2, low.reachSamples());
    }

    /** An away shot at {@code speed} along y = 6 toward the west goal line past a home back. */
    private static LawRecord shotPastADefender(TickProfile profile, double speed, double offsetY) {
        MatchWorld w = Laws.world(params(profile), 7);
        Laws.player(w, Team.HOME, Position.FULL_BACK, -44, 6 + offsetY, 0);
        Entity shooter = Laws.player(w, Team.AWAY, Position.CENTRE_FORWARD, -30, 6, Math.PI);
        Entity ball = Laws.ball(w, -40, 6, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        PossessionComponent poss = ball.getComponent(PossessionComponent.class);
        poss.touch(Laws.index(shooter), Team.AWAY.ordinal(), ActionIntent.SHOT, w.tickCount());
        BallComponent b = Laws.ballOf(ball);
        b.x = -40;
        b.y = 6;
        b.z = 0;
        b.vx = -speed;
        b.vy = 0;
        b.vz = 0;
        b.state = BallComponent.ROLLING;
        for (int t = 0; t < ticks(w, 4); t++) {
            w.tick();
            LawRecord r = Laws.find(w, LawRecord.OUT_OF_PLAY);
            if (r != null) {
                return r;
            }
        }
        return null;
    }

    @Test
    void aFastShotCannotTunnelThroughABlockAtTheLowRate() {
        for (double speed : new double[] { 15, 24, 35 }) {
            for (TickProfile p : new TickProfile[] { TickProfile.FULL, LOW }) {
                LawRecord r = shotPastADefender(p, speed, -0.6);
                assertNotNull(r, p + " " + speed + " m/s: out");
                assertEquals(RestartType.CORNER_KICK.ordinal(), r.restartType,
                        p + " " + speed + " m/s: it hit the defender (a corner), it did not pass through him");
            }
        }
    }

    /**
     * A team-mate waits with a touch armed, 0.6 m off the line of a 30 m/s pass that is 1 m short of him at a tick and
     * 1 m past him at the next 15 Hz tick: true if he played it.
     */
    private static boolean receives(int reachSamples) {
        PhysicsParams p = params(LOW);
        p.reachSamplesPerTick = reachSamples;
        MatchWorld w = Laws.world(p, 8);
        Entity passer = Laws.player(w, Team.HOME, Position.HALF_BACK, -20, 0, 0);
        Entity mate = Laws.player(w, Team.HOME, Position.INSIDE_RIGHT, 10, 0.6, Math.PI);
        Entity ball = Laws.ball(w, 0, 0, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        ball.getComponent(PossessionComponent.class).touch(Laws.index(passer), Team.HOME.ordinal(), ActionIntent.PASS,
                w.tickCount());
        BallComponent b = Laws.ballOf(ball);
        BodyComponent m = Laws.body(mate);
        b.x = m.x - 1.0;
        b.y = 0;
        b.z = 0;
        b.vx = 30;
        b.vy = 0;
        b.vz = 0;
        b.state = BallComponent.ROLLING;
        Laws.cmd(mate).set(ActionIntent.DRIBBLE_TOUCH, 30, 0, 0, 0.2, 30);
        ActionSystem actions = w.engine().getSystem(ActionSystem.class);
        for (int t = 0; t < 3; t++) {
            w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (r.actor == Laws.index(mate) && r.outcome == ActionRecord.TOUCHED) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void aFastBallCannotSkipThroughAMansReachBetweenTwoCoarseTicks() {
        assertTrue(!receives(1), "the set-up: one reach test a tick, the ball skips past him");
        assertTrue(receives(0), "E-19d: the 30 Hz instant inside the tick offers it to him");
    }
}
