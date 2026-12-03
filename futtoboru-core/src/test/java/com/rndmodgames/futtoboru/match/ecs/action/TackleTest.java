package com.rndmodgames.futtoboru.match.ecs.action;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FUT-03 "between men" in the body and action layers: B-04 the lunging tackle (reach only while lunging, the poke by
 * tackling, a miss wrong-foots him), B-03 the pass weight (power sets the arrival speed) and B-16 the instinctive
 * outfield handball (once per armed action, by concentration).
 */
class TackleTest {

    private static MoveCommand move(Entity e) {
        return e.getComponent(MoveCommand.class);
    }

    private static ActionRecord find(ActionSystem s, int outcome) {
        for (int k = 0; k < s.recordCount(); k++) {
            if (s.record(k).outcome == outcome) {
                return s.record(k);
            }
        }
        return null;
    }

    /** A tackler of {@code tackling} 1.6 m from a still ball, lunging at it with a tackle armed toward +y. */
    private static ActionRecord lungeAndPoke(double tackling, boolean lunge, long[] counts, BodyComponent[] out) {
        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        AthleteInputs in = AthleteInputs.stub(Position.HALF_BACK).withDefending(tackling, 13);
        Entity t = Actions.player(w, Team.HOME, in, -1.6, 0, 0);
        Actions.ball(w, 0, 0);
        move(t).set(1, 0);
        move(t).lunge = lunge;
        Actions.cmd(t).set(ActionIntent.TACKLE, 0, 10, 0, 0.5, 10);
        ActionSystem s = Actions.system(w);
        ActionRecord hit = null;
        for (int k = 0; k < 14 && hit == null; k++) {
            w.tick();
            ActionRecord r = find(s, ActionRecord.TACKLED);
            if (r != null) {
                hit = new ActionRecord();
                hit.actor = r.actor;
                hit.afterVx = r.afterVx;
                hit.afterVy = r.afterVy;
                hit.outcome = r.outcome;
            }
        }
        counts[0] = s.tackles();
        counts[1] = s.tackleMisses();
        out[0] = Actions.body(t);
        return hit;
    }

    @Test
    void aLungePokesTheBallAwayByTacklingAndEndsWhenItWinsIt() {
        PhysicsParams p = new PhysicsParams();
        long[] counts = new long[2];
        BodyComponent[] b = new BodyComponent[1];
        ActionRecord best = lungeAndPoke(23, true, counts, b);
        assertTrue(best != null, "the lunging foot reaches the ball");
        assertEquals(1, counts[0]);
        assertEquals(0, b[0].lungeTicks, "won the ball: the lunge is over");
        assertEquals(p.action.tacklePokeMax, Math.hypot(best.afterVx, best.afterVy), 1e-9);
        assertTrue(best.afterVy > 0 && Math.abs(best.afterVx) < 1e-9, "poked toward the target");
        ActionRecord worst = lungeAndPoke(3, true, counts, b);
        assertTrue(worst != null);
        assertEquals(p.action.tacklePokeMin, Math.hypot(worst.afterVx, worst.afterVy), 1e-9);
    }

    @Test
    void aTackleReachesOnlyWhileLungingAndAMissWrongFootsHim() {
        long[] counts = new long[2];
        BodyComponent[] b = new BodyComponent[1];
        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        Entity t = Actions.player(w, Team.HOME, Position.HALF_BACK, -1.1, 0, 0);
        Actions.ball(w, 0, 0);
        Actions.cmd(t).set(ActionIntent.TACKLE, 0, 10, 0, 0.5, 3); // standing, no lunge: out of foot reach
        ActionSystem s = Actions.system(w);
        for (int k = 0; k < 3; k++) {
            w.tick();
            assertTrue(find(s, ActionRecord.TACKLED) == null, "no lunge, no tackle");
        }
        assertFalse(Actions.cmd(t).armed());
        assertEquals(ActionCommand.RESULT_EXPIRED, Actions.cmd(t).result);
        assertEquals(1, s.tackleMisses());
        assertTrue(Actions.body(t).stumbleTicks > 0, "wrong-footed");
        assertEquals(0, Actions.body(t).lungeTicks);
        // the same stand-off lunging: the ball is his
        assertTrue(lungeAndPoke(13, true, counts, b) != null);
    }

    @Test
    void theLungeLaunchesByAgilityAndIsCommitted() {
        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        Entity t = Actions.player(w, Team.HOME, Position.HALF_BACK, -20, 0, 0);
        move(t).set(0, 1);
        move(t).lunge = true;
        w.tick();
        BodyComponent b = Actions.body(t);
        assertTrue(b.lungeTicks > 0, "lunging");
        assertFalse(move(t).lunge, "the flag is spent");
        double vy = b.vy;
        PhysicsParams p = new PhysicsParams();
        assertTrue(vy >= p.body.lungeSpeedMin - 1e-9 && vy <= p.body.lungeSpeedMax + 1e-9, "launch " + vy);
        move(t).set(-5, 0); // committed: he cannot turn in the lunge
        while (b.lungeTicks > 0) {
            assertEquals(vy, b.vy, 1e-12);
            w.tick();
        }
    }

    @Test
    void thePassPowerSetsItsWeight() {
        ActionParams a = new ActionParams();
        assertEquals(a.passArrivalSoftMps, a.groundArrival(0), 1e-12);
        assertEquals(a.passArrivalMps, a.groundArrival(0.5), 1e-12);
        assertEquals(a.passArrivalFirmMps, a.groundArrival(1), 1e-12);
        for (double v = 1.5; v <= 9; v += 0.25) {
            assertEquals(v, a.groundArrival(a.groundPower(v)), 1e-9);
        }
        assertEquals(0, a.groundPower(0.1), 0);
        assertEquals(1, a.groundPower(20), 0);
        // a firm pass leaves faster than a normal one over the same 20 m
        assertTrue(passLaunch(1.0) > passLaunch(0.5) + 1);
        assertTrue(passLaunch(0.5) > passLaunch(0.0));
    }

    private static double passLaunch(double power) {
        MatchWorld w = Actions.world(Actions.params(0), Surface.DRY, 0, 1);
        Entity p = Actions.player(w, Team.HOME, Position.HALF_BACK, -0.6, 0, 0);
        BallComponent ball = Actions.ball(w, 0, 0);
        Actions.cmd(p).set(ActionIntent.PASS, 20, 0, 0, power, 15);
        for (int k = 0; k < 5 && ball.vx == 0; k++) {
            w.tick();
        }
        return Math.hypot(ball.vx, ball.vy);
    }

    /** An outfielder going for a ball that comes at him at chest height, with this handball chance. */
    private static ActionSystem chestBall(double chance, Entity[] out) {
        PhysicsParams p = Actions.params(0);
        p.action.handballChanceMax = chance;
        p.action.handballChanceMin = chance;
        MatchWorld w = Actions.world(p, Surface.DRY, 0, 1);
        Entity man = Actions.player(w, Team.HOME, Position.HALF_BACK, 0, 0, StrictMath.PI);
        BallComponent ball = Actions.ball(w, 0.7, 0);
        Actions.place(ball, 0.7, 0, 1.1, -6, 0, 0);
        Actions.cmd(man).set(ActionIntent.DRIBBLE_TOUCH, -5, 0, 0, 0.2, 15);
        out[0] = man;
        w.tick();
        return Actions.system(w);
    }

    @Test
    void anOutfielderMayHandleAChestBallOncePerAction() {
        Entity[] e = new Entity[1];
        ActionSystem s = chestBall(1, e);
        ActionRecord r = find(s, ActionRecord.HANDLED);
        assertTrue(r != null, "handled by instinct");
        assertTrue(r.handled);
        assertEquals(1, s.handballs());
        assertEquals(ActionCommand.RESULT_DONE, Actions.cmd(e[0]).result);

        ActionSystem clean = chestBall(0, e);
        assertTrue(find(clean, ActionRecord.HANDLED) == null);
        assertTrue(Actions.cmd(e[0]).handChecked, "checked once for this action");
        assertEquals(0, clean.handballs());
    }
}
