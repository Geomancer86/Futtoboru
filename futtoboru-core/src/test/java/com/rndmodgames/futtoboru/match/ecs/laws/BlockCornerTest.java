package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * FIX-CORNERS: the ECS world gave almost no corners because a ball nobody played went through every body and a parry
 * always came straight back. Home defends west. An away shot going wide of the west goal: glancing off a home defender
 * it is his side's touch and a corner; with nobody in the way, or only an away team-mate, a goal kick.
 */
class BlockCornerTest {

    private static final double SHOT_Y = 6;

    /** Runs an away shot along y = 6 toward the west goal line, a player of {@code blocker} (null: none) in its path. */
    private static LawRecord shotWide(Team blocker, double offsetY) {
        PhysicsParams p = Laws.params(1888);
        MatchWorld w = Laws.world(p, 7);
        if (blocker == Team.HOME) {
            Laws.player(w, Team.HOME, Position.FULL_BACK, -44, SHOT_Y + offsetY, 0);
        }
        Entity shooter = Laws.player(w, Team.AWAY, Position.CENTRE_FORWARD, -30, SHOT_Y, Math.PI);
        if (blocker == Team.AWAY) {
            Laws.player(w, Team.AWAY, Position.FULL_BACK, -44, SHOT_Y + offsetY, 0);
        }
        Entity ball = Laws.ball(w, -40, SHOT_Y, 45);
        w.tick(); // the action system gives the ball its possession component
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        PossessionComponent poss = ball.getComponent(PossessionComponent.class);
        assertNotNull(poss);
        poss.touch(Laws.index(shooter), Team.AWAY.ordinal(), ActionIntent.SHOT, w.tickCount());
        BallComponent b = Laws.ballOf(ball);
        b.x = -40;
        b.y = SHOT_Y;
        b.z = 0;
        b.vx = -24;
        b.vy = 0;
        b.vz = 0;
        b.state = BallComponent.ROLLING;
        for (int t = 0; t < 120; t++) {
            w.tick();
            LawRecord r = Laws.find(w, LawRecord.OUT_OF_PLAY);
            if (r != null) {
                return r;
            }
        }
        return null;
    }

    @Test
    void aShotGlancingOffADefenderOverHisOwnGoalLineIsACorner() {
        LawRecord r = shotWide(Team.HOME, -0.6);
        assertNotNull(r, "the ball went out over the goal line");
        assertEquals(RestartType.CORNER_KICK.ordinal(), r.restartType, "the defender's touch");
        assertEquals(Team.AWAY.ordinal(), r.restartTeam, "the attackers take it");
    }

    @Test
    void theSameShotWithNobodyInTheWayIsAGoalKick() {
        LawRecord r = shotWide(null, 0);
        assertNotNull(r);
        assertEquals(RestartType.GOAL_KICK.ordinal(), r.restartType, "the attacker's touch");
        assertEquals(Team.HOME.ordinal(), r.restartTeam);
    }

    @Test
    void aTeamMateInThePathLetsItRunAndItIsStillAGoalKick() {
        LawRecord r = shotWide(Team.AWAY, -0.6);
        assertNotNull(r);
        assertEquals(RestartType.GOAL_KICK.ordinal(), r.restartType);
    }

    @Test
    void aFastBallMetToTheKeepersSideIsParriedWideNotStraightBack() {
        PhysicsParams p = Laws.params(1888);
        MatchWorld w = Laws.world(p, 9);
        Entity keeper = Laws.player(w, Team.HOME, Position.GOALKEEPER, -48, 0, 0);
        Entity shooter = Laws.player(w, Team.AWAY, Position.CENTRE_FORWARD, -30, 0, Math.PI);
        Entity ball = Laws.ball(w, -40, 0.6, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        ball.getComponent(PossessionComponent.class).touch(Laws.index(shooter), Team.AWAY.ordinal(), ActionIntent.SHOT,
                w.tickCount());
        BallComponent b = Laws.ballOf(ball);
        b.x = -40;
        b.y = 0.6;
        b.z = 0.5;
        b.vx = -30;
        b.vy = 0;
        b.vz = 0;
        b.state = BallComponent.AIR;
        Laws.cmd(keeper).set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 30);
        ActionSystem actions = w.engine().getSystem(ActionSystem.class);
        boolean parried = false;
        for (int t = 0; t < 30 && !parried; t++) {
            w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                if (actions.record(k).outcome == com.rndmodgames.futtoboru.match.ecs.action.ActionRecord.PARRIED) {
                    parried = true;
                    double vx = actions.record(k).afterVx;
                    double vy = actions.record(k).afterVy;
                    assertTrue(vy > 2, "pushed to the side it was met on: vy " + vy);
                    assertTrue(Math.abs(vy) > Math.abs(vx) * 0.5, "wide, not straight back: " + vx + ", " + vy);
                }
            }
        }
        assertTrue(parried, "too fast to hold: parried");
    }

    @Test
    void aSlowBallIsNotABlock() {
        PhysicsParams p = Laws.params(1888);
        MatchWorld w = Laws.world(p, 5);
        Laws.player(w, Team.HOME, Position.FULL_BACK, -42, 0, 0);
        Entity shooter = Laws.player(w, Team.AWAY, Position.CENTRE_FORWARD, -30, 0, Math.PI);
        Entity ball = Laws.ball(w, -40, 0, 45);
        w.tick();
        Laws.state(ball).phase = PlayStateComponent.IN_PLAY;
        ball.getComponent(PossessionComponent.class).touch(Laws.index(shooter), Team.AWAY.ordinal(), ActionIntent.PASS,
                w.tickCount());
        BallComponent b = Laws.ballOf(ball);
        b.vx = -p.action.blockMinSpeedMps * 0.5;
        b.state = BallComponent.ROLLING;
        ActionSystem actions = w.engine().getSystem(ActionSystem.class);
        w.runTicks(30);
        assertEquals(0, actions.blocks(), "a slow ball is his to play, not one that hits him");
    }
}
