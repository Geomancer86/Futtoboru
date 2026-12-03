package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.plan.FootballActions;
import com.rndmodgames.futtoboru.match.ecs.ai.plan.PlanBoard;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodySpawner;
import com.rndmodgames.futtoboru.match.ecs.body.KitParams;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.laws.Officials;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * B-06H stage 3 drills in a whole match world (S3-04 to S3-06, IQ-11): the men nearest the ball make short plans, the
 * one-two and the receive-turn-pass come off, wide men run the channel and cross or cut back, a side plans at most once
 * a tick, and a side of low Football sense never plans.
 */
@Tag("slow")
class GoapPlansTest {

    /** A world like {@code EcsMatchEngine.play}'s with both sides of one Football sense (3..23), combination style. */
    private static final class World {
        final MatchWorld w;
        final Entity[] players;
        final PlayStateComponent play;
        final PlanBoard[] boards = new PlanBoard[2];

        World(long seed, double iq, double halfMinutes) {
            this(seed, iq, halfMinutes, new PhysicsParams());
        }

        World(long seed, double iq, double halfMinutes, PhysicsParams params) {
            w = new MatchWorld(params, new UniformPitch(Surface.DRY, PitchConditions.DRY),
                    RandomSource.seeded(seed).fork("match:goap"));
            MatchSystems.installSimulation(w, AiSystemsTest.PITCH);
            MatchEnds ends = new MatchEnds(Team.HOME);
            players = BodySpawner.spawnTeams(w, AiSystemsTest.PITCH, sheet(iq), sheet(iq), KitParams.season1888(),
                    ends, Team.HOME);
            Entity be = w.spawn(SpawnRole.BALL);
            be.add(BallComponent.atRest(0, 0, params.ballDryMassKg));
            Officials.spawn(w, AiSystemsTest.PITCH, ends);
            play = PlayStateComponent.attach(be, ends, Team.HOME, halfMinutes, params.tickHz);
            AiSetup.install(w, new AiSetup.Side(Shape.TWO_THREE_FIVE, TeamStyle.COMBINATION),
                    new AiSetup.Side(Shape.TWO_THREE_FIVE, TeamStyle.COMBINATION), ends);
            ImmutableArray<Entity> teams = w.engine().getEntitiesFor(Family.all(TeamPhaseComponent.class).get());
            for (int t = 0; t < teams.size(); t++) {
                TeamPhaseComponent ph = teams.get(t).getComponent(TeamPhaseComponent.class);
                boards[ph.team] = ph.board;
            }
        }

        static TeamSheet sheet(double iq) {
            Traits avg = Traits.AVERAGE;
            double[] t = avg.toArray();
            t[Traits.COUNT - 1] = iq;
            Traits traits = Traits.of(t);
            List<AthleteInputs> list = new ArrayList<>();
            for (Shape.Slot s : Shape.TWO_THREE_FIVE.slots()) {
                list.add(AthleteInputs.stub(s.position()).withTraits(traits));
            }
            return new TeamSheet(Shape.TWO_THREE_FIVE, list);
        }

        long made() {
            return boards[0].made + boards[1].made;
        }

        long runs() {
            return boards[0].plans + boards[1].plans;
        }

        long done(int plan) {
            return boards[0].done[plan] + boards[1].done[plan];
        }

        String madeBy() {
            StringBuilder s = new StringBuilder();
            for (int k = 1; k < 5; k++) {
                s.append(k == 1 ? "" : "/").append(boards[0].madeBy[k] + boards[1].madeBy[k]);
            }
            return s.toString();
        }
    }

    @Test
    void theMenNearestTheBallPlanAndTheMovesComeOff() {
        World m = new World(1888, 20, 20);
        int maxPlanners = 0;
        long lastTick = -1;
        while (!m.play.fullTime()) {
            m.w.tick();
            int planners = 0;
            for (Entity e : m.players) {
                BrainComponent br = e.getComponent(BrainComponent.class);
                if (br.planId != 0) {
                    planners++;
                    assertTrue(br.planLen >= 2 && br.planLen <= 3 && br.planStep < br.planLen, "a 2-3 step plan");
                }
            }
            maxPlanners = Math.max(maxPlanners, planners);
            for (PlanBoard b : m.boards) {
                assertTrue(b.tokenTick <= m.w.tickCount());
            }
            lastTick = m.w.tickCount();
        }
        String counts = "runs " + m.runs() + ", made " + m.made() + " (" + m.madeBy() + "), done: turn-pass "
                + m.done(FootballActions.PLAN_RECEIVE_TURN_PASS) + ", one-two " + m.done(FootballActions.PLAN_ONE_TWO)
                + ", channel-cross " + m.done(FootballActions.PLAN_CHANNEL_CROSS) + ", cut-back "
                + m.done(FootballActions.PLAN_CARRY_CUTBACK) + ", most planners at once " + maxPlanners;
        System.out.println("GOAP " + counts + " over " + lastTick + " ticks");
        assertTrue(m.made() > 20, counts);
        assertTrue(m.runs() <= lastTick * 2, "at most one planner run a side a tick: " + counts);
        assertTrue(m.done(FootballActions.PLAN_ONE_TWO) > 0, "a one-two comes off: " + counts);
        assertTrue(m.done(FootballActions.PLAN_RECEIVE_TURN_PASS) > 0, "a receive-turn-pass comes off: " + counts);
        assertTrue(m.done(FootballActions.PLAN_CHANNEL_CROSS) + m.done(FootballActions.PLAN_CARRY_CUTBACK) > 0,
                "a channel run ends in a cross or a cut-back: " + counts);
        assertTrue(maxPlanners <= 8, "only the men nearest the ball plan: " + counts);
    }

    /**
     * ENG-FIX1: at high Football sense the one-two comes off (the partner returns the ball into the giver's run) and
     * the carry to the line ends in a cut-back. CAL-C found one-twos planned ~7 a match and never returned, and no
     * cut-back plan ever made: the giver's own review dropped every one-two while he waited on the return, the board
     * slot expired mid-move, the return was aimed at a giver still behind the partner, the dribble hold overrode it,
     * and the cut-back mate had to be behind the ball's line while the carrier was still up the channel.
     */
    @Test
    void atHighFootballSenseOneTwosAreReturnedAndCutBacksPlayed() {
        long oneTwos = 0;
        long cutBacksMade = 0;
        long cutBacks = 0;
        StringBuilder per = new StringBuilder();
        for (long seed : new long[] { 1888, 1889, 1890 }) {
            World m = new World(seed, 20, 20);
            while (!m.play.fullTime()) {
                m.w.tick();
            }
            oneTwos += m.done(FootballActions.PLAN_ONE_TWO);
            cutBacksMade += m.boards[0].madeBy[FootballActions.PLAN_CARRY_CUTBACK]
                    + m.boards[1].madeBy[FootballActions.PLAN_CARRY_CUTBACK];
            cutBacks += m.done(FootballActions.PLAN_CARRY_CUTBACK);
            per.append(" seed ").append(seed).append(": made ").append(m.madeBy()).append(" one-twos ")
                    .append(m.done(FootballActions.PLAN_ONE_TWO)).append(" cut-backs ")
                    .append(m.done(FootballActions.PLAN_CARRY_CUTBACK)).append(';');
        }
        String counts = "one-twos returned " + oneTwos + ", cut-back plans " + cutBacksMade + ", cut-backs played "
                + cutBacks + " over 3 matches:" + per;
        System.out.println("ENG-FIX1 " + counts);
        assertTrue(oneTwos >= 6, "one-twos come off: " + counts);
        assertTrue(cutBacksMade >= 20, "carries to the line are planned to end in a cut-back: " + counts);
        assertTrue(cutBacks > 0, "a cut-back is played: " + counts);
    }

    @Test
    void aSideOfLowFootballSenseNeverPlans() {
        World m = new World(1888, 4, 10);
        while (!m.play.fullTime()) {
            m.w.tick();
        }
        assertEquals(0, m.made(), "a low-sense man never plans");
        assertEquals(0, m.runs(), "and never runs the planner");
    }

    @Test
    void plansOffPlaysWithoutThePlanner() {
        PhysicsParams params = new PhysicsParams();
        params.ai.plans = false;
        World m = new World(1888, 20, 5, params);
        while (!m.play.fullTime()) {
            m.w.tick();
        }
        assertEquals(0, m.runs());
    }
}
