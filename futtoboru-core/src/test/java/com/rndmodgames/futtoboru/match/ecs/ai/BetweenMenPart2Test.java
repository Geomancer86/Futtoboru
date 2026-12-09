package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;

/**
 * FUT-03 wave "between men" part 2 (ENG-MEN2): B-14 every rating and the real condition reach the engine, A-07 one
 * ball ranking per side per think round, B-07 steering off team-mates.
 */
class BetweenMenPart2Test {

    @Test
    void theNineteenTraitsBecomeSkillShares() {
        double[] r = new double[Traits.COUNT];
        for (int k = 0; k < r.length; k++) {
            r[k] = 3 + k; // 3..21
        }
        AthleteInputs in = AthleteInputs.stub(Position.CENTRE_FORWARD).withTraits(Traits.of(r));
        SkillComponent s = SkillComponent.from(in, new BodyParams());
        assertEquals(0.0, s.jumping, 1e-12);
        assertEquals(0.05, s.courage, 1e-12);
        assertEquals(0.9, s.areaPositioning, 1e-12);
        assertEquals(0.5, SkillComponent.from(AthleteInputs.stub(Position.FULL_BACK), new BodyParams()).marking, 1e-12);
        assertEquals(Traits.of(r), Traits.of(Traits.of(r).toArray()));
    }

    @Test
    void conditionBelowTheFitLevelCostsReserve() {
        BodyParams p = new BodyParams();
        assertEquals(1.0, AthleteComponent.startReserve(1.0, p), 0);
        assertEquals(1.0, AthleteComponent.startReserve(p.conditionFitLevel, p), 0);
        assertEquals(1 - p.conditionReserveLoss * 0.5, AthleteComponent.startReserve(p.conditionFitLevel / 2, p), 1e-12);
        AthleteComponent tired = AthleteComponent.from(AthleteInputs.stub(Position.HALF_BACK).withCondition(0.4), p);
        assertTrue(tired.reserve < 1, "a man short of condition starts with less in reserve");
        assertTrue(tired.fragility > AthleteComponent.from(AthleteInputs.stub(Position.HALF_BACK), p).fragility,
                "and is more fragile");
    }

    @Test
    void concentrationFallsWithFatigueAndPerceptionSharpens() {
        AiParams p = new AiParams();
        assertEquals(1.0, p.perceptionScale(0.5, 0.5, 1.0), 1e-12);
        assertTrue(p.perceptionScale(0.5, 0.5, 0.4) > 1, "a tired man reads the game worse");
        assertTrue(p.perceptionScale(0.5, 0.9, 0.4) < p.perceptionScale(0.5, 0.2, 0.4), "concentration holds it");
        assertTrue(p.perceptionScale(1.0, 0.5, 1.0) < 1 && p.perceptionScale(0.0, 0.5, 1.0) > 1);
    }

    @Test
    void possessionRemembersWhoGaveHimTheBall() {
        PossessionComponent ps = new PossessionComponent();
        ps.touch(4, 0, ActionIntent.PASS, 10);
        ps.touch(7, 0, ActionIntent.DRIBBLE_TOUCH, 20);
        ps.touch(7, 0, ActionIntent.DRIBBLE_TOUCH, 25);
        assertEquals(4, ps.prevTouchIndex);
        assertEquals(ActionIntent.PASS.ordinal(), ps.prevTouchIntent);
        assertEquals(10, ps.prevTouchTick);
        ps.touch(4, 0, ActionIntent.PASS, 30);
        assertEquals(7, ps.prevTouchIndex);
    }

    @Test
    void oneSharedRankingPerRoundWithEachMansOwnMisjudgement() {
        AiSystemsTest.Match m = new AiSystemsTest.Match(1889, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 15);
        int think = m.w.params().thinkEveryTicks;
        int misjudged = 0;
        java.util.Set<Long> rounds = new java.util.HashSet<>();
        for (int t = 0; t < 30 * 60 * 3; t++) {
            m.w.tick();
            if (t < 60) {
                continue;
            }
            long round = m.w.tickCount() / think;
            for (Entity e : m.players) {
                BrainComponent br = e.getComponent(BrainComponent.class);
                assertTrue(br.rankRound <= round, "never a ranking from a later round");
                if (br.rankRound == round && e == m.players[0]) {
                    rounds.add(round);
                }
                if (br.rankTime < AiGeometry.INF && br.rankSelf != br.rankTime) {
                    misjudged++;
                }
            }
        }
        assertTrue(misjudged > 0, "each man misjudges his own time a little");
        assertTrue(rounds.size() > 30 * 60 * 3 / think / 2, "one ranking per round in play: " + rounds.size());
    }

    @Test
    void steeringKeepsTeamMatesApart() {
        int on = closeMates(new PhysicsParams());
        PhysicsParams off = new PhysicsParams();
        off.ai.separationWeight = 0;
        off.ai.avoidWeight = 0;
        int without = closeMates(off);
        assertTrue(on < without, "team-mates bunch less with B-07 steering: " + on + " vs " + without);
    }

    private static boolean near(BodyComponent b, AiSystemsTest.Match m) {
        double dx = b.x - m.ball.x;
        double dy = b.y - m.ball.y;
        return dx * dx + dy * dy < 12 * 12;
    }

    /** Ticks x pairs of team-mates closer than 1 m, both 12 m or more from the ball, over ten minutes. */
    private static int closeMates(PhysicsParams params) {
        AiSystemsTest.Match m = new AiSystemsTest.Match(1888, TeamStyle.DRIBBLING, TeamStyle.DRIBBLING, 15, params);
        int close = 0;
        for (int t = 0; t < 30 * 60 * 10 && !m.play.fullTime(); t++) {
            m.w.tick();
            for (int i = 0; i < m.players.length; i++) {
                BodyComponent a = m.players[i].getComponent(BodyComponent.class);
                for (int j = i + 1; j < m.players.length; j++) {
                    BodyComponent b = m.players[j].getComponent(BodyComponent.class);
                    if (a.team != b.team || near(a, m) || near(b, m)) {
                        continue; // B-07 steers only off the ball: near it the contest runs straight
                    }
                    double dx = a.x - b.x;
                    double dy = a.y - b.y;
                    if (dx * dx + dy * dy < 1.0) {
                        close++;
                    }
                }
            }
        }
        return close;
    }
}
