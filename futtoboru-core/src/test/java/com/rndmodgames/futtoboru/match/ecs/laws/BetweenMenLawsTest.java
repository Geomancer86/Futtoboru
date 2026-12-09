package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FUT-03 B-16 under the 1888 laws: a tackle's lunge into the man is a trip, a man upset from behind in the play for
 * the ball a push, an outfielder's instinctive handball a handball; each a free kick on appeal (no officials in these
 * worlds: the truth decides).
 */
class BetweenMenLawsTest {

    private static PhysicsParams params() {
        PhysicsParams p = Laws.params(1888);
        p.laws.appealTrip = 1;
        p.laws.appealPush = 1;
        p.laws.appealHandball = 1;
        return p;
    }

    /** A home man at (-1, 0) running at 6 m/s into an away man at (0, 0) facing {@code facing}; ball at (bx, by). */
    private static MatchWorld scene(Team other, double facing, boolean lunging, double bx, double by, Entity[] out) {
        MatchWorld w = Laws.world(params(), 11);
        Entity a = Laws.player(w, Team.HOME, Position.HALF_BACK, -1.0, 0, 0);
        Entity b = Laws.player(w, other, Position.CENTRE_FORWARD, 0, 0, facing);
        Entity ball = Laws.ball(w, bx, by, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        Laws.place(ball, bx, by); // off the kick-off spot
        Laws.body(a).vx = 6;
        a.getComponent(MoveCommand.class).set(6, 0);
        if (lunging) {
            Laws.body(a).lungeTicks = 9;
        }
        out[0] = a;
        out[1] = b;
        out[2] = ball;
        return w;
    }

    private static LawRecord runToFoul(MatchWorld w) {
        for (int t = 0; t < 30; t++) {
            w.tick();
            LawRecord r = Laws.find(w, LawRecord.FOUL);
            if (r != null) {
                return r;
            }
        }
        return null;
    }

    @Test
    void aLungeIntoTheManIsATripAndAFreeKick() {
        Entity[] e = new Entity[3];
        MatchWorld w = scene(Team.AWAY, StrictMath.PI, true, 20, 20, e);
        LawRecord r = runToFoul(w);
        assertNotNull(r);
        assertEquals(LawRecord.FOUL_TRIP, r.foulKind);
        assertTrue(r.given);
        assertEquals(Laws.index(e[0]), r.offender);
        assertEquals(Laws.index(e[1]), r.victim);
        assertEquals(Team.AWAY.ordinal(), r.restartTeam);
        assertEquals(RestartType.FREE_KICK.ordinal(), r.restartType);
        assertTrue(Laws.body(e[1]).isDown(), "his legs taken");
        assertEquals(0, Laws.body(e[0]).lungeTicks, "the lunge is over");
        assertEquals(1, Laws.laws(w).tripsGiven());
    }

    @Test
    void aLungeIntoATeamMateIsNoFoulAndARunWithoutALungeNoTrip() {
        Entity[] e = new Entity[3];
        assertNull(runToFoul(scene(Team.HOME, StrictMath.PI, true, 20, 20, e)), "his own man: no trip");
        assertNull(runToFoul(scene(Team.AWAY, StrictMath.PI, false, 20, 20, e)), "a fair collision face on");
    }

    @Test
    void upsetFromBehindNearTheBallIsAPushAwayFromItPlayOn() {
        Entity[] e = new Entity[3];
        MatchWorld w = scene(Team.AWAY, 0, false, 1.5, 0, e);
        LawRecord r = runToFoul(w);
        assertNotNull(r);
        assertEquals(LawRecord.FOUL_PUSH, r.foulKind);
        assertTrue(r.given);
        assertEquals(Laws.index(e[1]), r.victim);
        assertEquals(1, Laws.laws(w).pushesGiven());

        assertNull(runToFoul(scene(Team.AWAY, 0, false, 30, 20, e)), "nowhere near the ball: no appeal");
    }

    @Test
    void anOutfieldHandballIsAFreeKick() {
        PhysicsParams p = params();
        p.action.handballChanceMax = 1;
        p.action.handballChanceMin = 1;
        MatchWorld w = Laws.world(p, 11);
        Entity man = Laws.player(w, Team.AWAY, Position.HALF_BACK, 10, 0, StrictMath.PI);
        Entity ball = Laws.ball(w, 30, 20, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        BallComponent b = Laws.ballOf(ball);
        b.x = 9.3;
        b.y = 0;
        b.z = 1.1;
        b.vx = 6;
        b.vy = 0;
        b.vz = 0;
        b.state = BallComponent.AIR;
        Laws.cmd(man).set(ActionIntent.DRIBBLE_TOUCH, 15, 0, 0, 0.2, 15);
        w.tick();
        LawRecord r = Laws.find(w, LawRecord.HANDBALL);
        assertNotNull(r);
        assertTrue(r.given);
        assertEquals(Laws.index(man), r.offender);
        assertEquals(Team.HOME.ordinal(), r.restartTeam);
        assertEquals(1, Laws.laws(w).handballsGiven());
    }
}
