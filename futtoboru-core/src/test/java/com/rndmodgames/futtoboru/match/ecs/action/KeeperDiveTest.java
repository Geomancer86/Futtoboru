package com.rndmodgames.futtoboru.match.ecs.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FUT-03 B-01 / B-02 in the body and action layers: the keeper's dive (launch by agility, committed flight, longer
 * reach, harder catch, no steps, getting up) and the placed shot being truer than the struck one.
 */
class KeeperDiveTest {

    private static MoveCommand move(Entity e) {
        return e.getComponent(MoveCommand.class);
    }

    /** A keeper of this agility (dexterity rating) launched along -y on a still world: his speed after one tick. */
    private static double launch(double dexterity) {
        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        AthleteInputs in = new AthleteInputs(Position.GOALKEEPER, 13, 13, dexterity, 13, 13, 13, 25, 1.0, null);
        Entity k = Actions.player(w, Team.HOME, in, -50, 0, 0);
        move(k).set(0, -1);
        move(k).dive = true;
        w.tick();
        BodyComponent b = Actions.body(k);
        assertTrue(b.diveTicks > 0, "in the air");
        assertFalse(move(k).dive, "the flag is spent");
        return b.speed();
    }

    @Test
    void aDiveLaunchesByAgilityFliesCommittedThenGetsUp() {
        PhysicsParams p = new PhysicsParams();
        assertEquals(p.body.diveSpeedMin, launch(3), 1e-9);
        assertEquals(p.body.diveSpeedMax, launch(23), 1e-9);

        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        Entity k = Actions.player(w, Team.HOME, Position.GOALKEEPER, -50, 0, 0);
        move(k).set(0, -1);
        move(k).dive = true;
        w.tick();
        BodyComponent b = Actions.body(k);
        double vy = b.vy;
        move(k).set(5, 5); // committed: he cannot change his mind in the air
        int flight = 0;
        while (b.diveTicks > 0) {
            assertEquals(vy, b.vy, 1e-12);
            w.tick();
            flight++;
        }
        assertEquals((int) Math.round(p.body.diveFlightS * p.tickHz), flight);
        assertTrue(b.onGround() && b.isDiving(), "landed, getting up");
        int down = 0;
        while (b.isDiving()) {
            w.tick();
            down++;
        }
        assertEquals((int) Math.round(p.body.diveRecoverS * p.tickHz), down);
        assertTrue(b.y < -1.5, "he went across: " + b.y);
        w.runTicks(30);
        assertTrue(b.speed() > 1, "on his feet and running again");
    }

    @Test
    void anOutfielderDoesNotDive() {
        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        Entity e = Actions.player(w, Team.HOME, Position.HALF_BACK, -30, 0, 0);
        move(e).set(0, -1);
        move(e).dive = true;
        w.tick();
        assertEquals(0, Actions.body(e).diveTicks);
        assertFalse(move(e).dive);
    }

    @Test
    void inTheAirHisHandsReachFurtherAndAFastBallGoesOffThemMoreOften() {
        // a ball 1.4 m to his side: beyond his standing reach (0.37 + 0.75 m), inside his reach in a dive
        for (boolean diving : new boolean[] { false, true }) {
            MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
            Entity k = Actions.player(w, Team.HOME, Position.GOALKEEPER, -50, 0, 0);
            BallComponent ball = Actions.ball(w, -50, -1.4);
            Actions.place(ball, -50, -1.4, 0.5, 0, 0, 0);
            Actions.body(k).diveTicks = diving ? 10 : 0;
            Actions.cmd(k).set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 1);
            w.tick();
            assertEquals(diving ? ActionCommand.RESULT_DONE : ActionCommand.RESULT_EXPIRED, Actions.cmd(k).result,
                    diving ? "reached in the dive" : "out of reach standing");
        }
        // 15 m/s: an average keeper (holds up to 17 m/s) catches it standing, parries it in a dive (x 0.75)
        for (boolean diving : new boolean[] { false, true }) {
            MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
            Entity k = Actions.player(w, Team.HOME, Position.GOALKEEPER, -50, 0, 0);
            BallComponent ball = Actions.ball(w, -49.5, 0);
            Actions.place(ball, -49.5, 0, 1.0, -15, 0, 0);
            Actions.body(k).diveTicks = diving ? 10 : 0;
            Actions.cmd(k).set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 1);
            w.tick();
            assertEquals(diving ? ActionRecord.PARRIED : ActionRecord.CAUGHT, Actions.system(w).record(0).outcome);
        }
    }

    @Test
    void caughtInADiveHeSlidesWithTheBallWithoutTakingStepsAndCannotPlayWhileDown() {
        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        Entity k = Actions.player(w, Team.HOME, Position.GOALKEEPER, -50, 0, 0);
        BallComponent ball = Actions.ball(w, -50, -1.8);
        Actions.place(ball, -50, -1.8, 0.5, 0, 0, 0);
        move(k).set(0, -1);
        move(k).dive = true;
        Actions.cmd(k).set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 20);
        PossessionComponent poss = null;
        for (int t = 0; t < 20 && (poss == null || !poss.held); t++) {
            w.tick();
            poss = Actions.possession(w);
        }
        assertTrue(poss != null && poss.held, "caught in the dive");
        BodyComponent b = Actions.body(k);
        assertTrue(b.isDiving());
        while (b.isDiving()) {
            w.tick();
        }
        assertTrue(poss.held, "still in his hands after the slide");
        assertEquals(0, poss.carryLimitReleases, "a dive is no steps");

        // down after a dive he cannot play a loose ball at his feet
        MatchWorld w2 = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        Entity k2 = Actions.player(w2, Team.HOME, Position.GOALKEEPER, -50, 0, 0);
        BallComponent b2 = Actions.ball(w2, -49.6, 0);
        Actions.place(b2, -49.6, 0, 0.3, 0, 0, 0);
        Actions.body(k2).diveRecoverTicks = 10;
        Actions.cmd(k2).set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 1);
        w2.tick();
        assertEquals(ActionCommand.RESULT_EXPIRED, Actions.cmd(k2).result);
    }

    /** RMS direction error (rad) of {@code n} shots at this power against the noise-free one. */
    private static double scatter(double power, int n) {
        double[] ref = shots(0, power, 1)[0];
        double sum = 0;
        for (double[] v : shots(1, power, n)) {
            double dot = v[0] * ref[0] + v[1] * ref[1] + v[2] * ref[2];
            double cx = v[1] * ref[2] - v[2] * ref[1];
            double cy = v[2] * ref[0] - v[0] * ref[2];
            double cz = v[0] * ref[1] - v[1] * ref[0];
            double angle = Math.sqrt(cx * cx + cy * cy + cz * cz) / dot;
            sum += angle * angle;
        }
        return Math.sqrt(sum / n);
    }

    private static double[][] shots(double noise, double power, int n) {
        MatchWorld w = Actions.world(Actions.params(noise), Surface.DRY, 0, 7);
        Entity p = Actions.player(w, Team.HOME, Actions.skilled(Position.CENTRE_FORWARD, 13), 30, 0, 0);
        BallComponent ball = Actions.ball(w, 30.6, 0);
        BodyComponent b = Actions.body(p);
        double[][] out = new double[n][];
        for (int k = 0; k < n; k++) {
            Actions.place(ball, 30.6, 0, 0, 0, 0, 0);
            b.x = 30;
            b.y = 0;
            b.vx = 0;
            b.vy = 0;
            Actions.cmd(p).set(ActionIntent.SHOT, 50.3, 2.0, 0.3, power, ActionSystemTest.ARM);
            w.tick();
            ActionRecord r = Actions.system(w).record(0);
            out[k] = new double[] { r.afterVx, r.afterVy, r.afterVz };
        }
        return out;
    }

    @Test
    void aPlacedShotIsTruerAndSlowerThanAStruckOne() {
        ActionParams a = new ActionParams();
        double placed = scatter(0.6, 300);
        double struck = scatter(1.0, 300);
        double want = a.shotNoiseAtSoft + (1 - a.shotNoiseAtSoft) * 0.6;
        assertTrue(placed < struck * (want + 0.08) && placed > struck * (want - 0.08),
                "placed " + placed + " vs struck " + struck + ", want x" + want);
        double[] slow = shots(0, 0.6, 1)[0];
        double[] fast = shots(0, 1.0, 1)[0];
        assertTrue(slow[0] < fast[0], "placed is slower: " + slow[0] + " vs " + fast[0]);
    }
}
