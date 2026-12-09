package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.Shape.Duty;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC66-01 (D31 bug): the {@code fullBacks} setting reaches the ECS full backs. Its neutral default {@code asShape}
 * keeps the shape's own duty (the old behaviour, the neutral tactic), stay / push / overlap override it, and the instant
 * result and the ECS engine read the one compiled step. The play effect is {@link FullBacksDutyEcsTest}.
 */
class FullBacksDutyTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Tactic tactic(TeamShape shape, String fullBacks) {
        Tactic t = new Tactic("t", null, shape, null);
        if (fullBacks != null) {
            t.setStep("fullBacks", fullBacks);
        }
        return t;
    }

    private static TacticEffect compile(Tactic t, int season) {
        return TacticCompiler.compile(t, TacticContext.neutral(season), CAT);
    }

    private static TeamTacticsComponent side(Shape shape, List<TacticKnobs> knobs) {
        TeamTacticsComponent tc = new TeamTacticsComponent(Team.HOME, shape, TeamStyle.COMBINATION, new MatchEnds(Team.HOME));
        tc.setTactics(knobs.toArray(new TacticKnobs[0]));
        return tc;
    }

    @Test
    void asShapeIsTheOldBehaviour() {
        for (TeamShape ts : new TeamShape[] {TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE,
                TeamShape.FOUR_FOUR_TWO, TeamShape.CATENACCIO}) {
            for (String step : new String[] {null, "asShape"}) {
                Tactic t = tactic(ts, step);
                List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(t, compile(t, 1967), CAT);
                for (TacticKnobs k : knobs) {
                    assertSame(TacticKnobs.NEUTRAL, k, ts + " " + step);
                }
                Shape shape = EcsMatchEngineAdapter.shapeOf(ts);
                assertSame(shape.anchors(), side(shape, knobs).anchors(), "the shape's own anchors");
            }
        }
        assertSame(Shape.FOUR_FOUR_TWO.anchors(), Shape.FOUR_FOUR_TWO.anchors(null));
        assertNull(Shape.TWO_THREE_FIVE.anchors(Duty.OVERLAP), "no anchors on the old shapes");
    }

    @Test
    void explicitStepsOverrideTheFullBacksOnly() {
        Shape shape = Shape.FOUR_FOUR_TWO; // overlapping full backs of its own
        Tactic t = tactic(TeamShape.FOUR_FOUR_TWO, "stay");
        TeamTacticsComponent tc = side(shape, EcsMatchEngineAdapter.tacticsOf(t, compile(t, 1967), CAT));
        Shape.Anchors a = tc.anchors();
        for (int s = 1; s < 11; s++) {
            Duty expected = shape.slot(s).position() == com.rndmodgames.futtoboru.data.Position.FULL_BACK
                    ? Duty.STAY : shape.anchors().duty(s);
            assertEquals(expected, a.duty(s), "slot " + s);
        }
        assertNull(a.duty(0));
    }

    @Test
    void instantAndEcsReadTheSameStep() {
        TacticEffect base = compile(tactic(TeamShape.FOUR_TWO_FOUR, null), 1965);
        for (TacticCatalogue.Step step : CAT.setting("fullBacks").steps()) {
            Tactic t = tactic(TeamShape.FOUR_TWO_FOUR, step.id());
            TacticEffect effect = compile(t, 1965);
            assertEquals(step.id(), effect.step("fullBacks"));
            // instant: the step's own multipliers
            assertEquals(base.attack() * step.instant().attack(), effect.attack(), 1e-12, step.id());
            assertEquals(base.defence() * step.instant().defence(), effect.defence(), 1e-12, step.id());
            // ECS: the step's duty, the same step of the same compiled effect
            TacticKnobs k = EcsMatchEngineAdapter.tacticsOf(t, effect, CAT).get(0);
            Duty duty = Duty.fullBack(k.fullBackDuty());
            assertEquals("asShape".equals(step.id()) ? null : Duty.valueOf(step.id().toUpperCase()), duty, step.id());
            Shape shape = Shape.FOUR_TWO_FOUR;
            Duty own = shape.anchors().duty(1);
            assertEquals(duty == null ? own : duty, side(shape, List.of(k)).anchors().duty(1), step.id());
        }
    }

    @Test
    void before1958EveryStepPlaysTheDefault() {
        for (String step : new String[] {"stay", "push", "overlap"}) {
            Tactic t = tactic(TeamShape.TWO_THREE_FIVE, step);
            TacticEffect e = compile(t, 1888);
            assertEquals("asShape", e.step("fullBacks"), step);
            for (TacticKnobs k : EcsMatchEngineAdapter.tacticsOf(t, e, CAT)) {
                assertSame(TacticKnobs.NEUTRAL, k, step);
            }
        }
    }
}
