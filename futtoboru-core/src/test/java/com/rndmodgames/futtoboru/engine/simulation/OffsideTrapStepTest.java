package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;

/**
 * TAC66-07 (D84 Q-4): the offside trap's step-up is the {@code offsideTrap} step's back-four form. It plays only for a
 * flat back four under its dated law, both engines read the one compiled decision (INST-PAR), the old shapes keep the
 * static line, and a sheet without the step stays neutral. The play effect is {@link OffsideTrapStepEcsTest}.
 */
class OffsideTrapStepTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Tactic tactic(TeamShape shape, String backs) {
        Tactic t = new Tactic("t", null, shape, null);
        if (backs != null) {
            t.setStep("backs", backs);
        }
        return t;
    }

    private static TacticEffect compile(Tactic t, int season) {
        return TacticCompiler.compile(t, TacticContext.neutral(season), CAT);
    }

    @Test
    void onlyAFlatBackFour() {
        assertTrue(TeamShape.FOUR_TWO_FOUR.backFour());
        assertTrue(TeamShape.FOUR_THREE_THREE.backFour());
        assertTrue(TeamShape.FOUR_FOUR_TWO.backFour());
        assertFalse(TeamShape.CATENACCIO.backFour(), "the libero plays everyone on");
        for (TeamShape old : new TeamShape[] {TeamShape.TWO_THREE_FIVE, TeamShape.TWO_TWO_SIX, TeamShape.ONE_TWO_SEVEN,
                TeamShape.ONE_THREE_SIX, TeamShape.W_M}) {
            assertFalse(old.backFour(), old.label());
        }
    }

    @Test
    void theBackFourFormIsDatedData() {
        TacticCatalogue.Setting backs = CAT.setting("backs");
        TacticCatalogue.Step four = backs.step("offsideTrap").backFour();
        assertNotNull(four, "offsideTrap has a back-four form");
        assertFalse(four.needsEngine(), "the ECS engine plays it");
        assertEquals("ifab-1925-offside-two", four.eraFrom());
        assertFalse(TacticEra.checkStep(backs, four.id(), four, 1924, false).allowed(), "three-opponent offside");
        assertTrue(TacticEra.checkStep(backs, four.id(), four, 1925, false).allowed(), "two-opponent offside");
    }

    @Test
    void instantAndEcsReadTheSameStep() {
        TacticCatalogue.Step trap = CAT.step("backs", "offsideTrap");
        for (TeamShape shape : new TeamShape[] {TeamShape.FOUR_TWO_FOUR, TeamShape.FOUR_THREE_THREE,
                TeamShape.FOUR_FOUR_TWO}) {
            TacticEffect none = compile(tactic(shape, null), 1967);
            Tactic t = tactic(shape, "offsideTrap");
            TacticEffect effect = compile(t, 1967);
            assertTrue(effect.backFour("backs"), shape.label());
            TacticCatalogue.Instant four = trap.backFour().instant();
            assertEquals(none.defence() * trap.instant().defence() * four.defence(), effect.defence(), 1e-12);
            assertEquals(none.attack() * trap.instant().attack() * four.attack(), effect.attack(), 1e-12);
            assertEquals(none.variance() + trap.instant().variance() + four.variance(), effect.variance(), 1e-12);
            TacticKnobs k = EcsMatchEngineAdapter.tacticsOf(t, effect, CAT).get(0);
            assertEquals(1.0, k.trapStep(), shape.label());
        }
    }

    @Test
    void theOldShapesKeepTheStaticLine() {
        for (TeamShape shape : new TeamShape[] {TeamShape.TWO_THREE_FIVE, TeamShape.W_M, TeamShape.CATENACCIO}) {
            Tactic t = tactic(shape, "offsideTrap");
            TacticEffect effect = compile(t, 1967);
            assertEquals("offsideTrap", effect.step("backs"), shape.label());
            assertFalse(effect.backFour("backs"), shape.label());
            assertEquals(0.0, effect.ecsKnob("trapStep"), shape.label());
            for (TacticKnobs k : EcsMatchEngineAdapter.tacticsOf(t, effect, CAT)) {
                assertEquals(0.0, k.trapStep(), shape.label());
            }
        }
        // a 4-4-2 before its own season plays the 2-3-5, and so the static line
        TacticEffect early = compile(tactic(TeamShape.FOUR_FOUR_TWO, "offsideTrap"), 1930);
        assertFalse(early.backFour("backs"));
    }

    @Test
    void neutralWithoutTheStep() {
        for (String backs : new String[] {null, "playUp"}) {
            Tactic t = tactic(TeamShape.FOUR_FOUR_TWO, backs);
            TacticEffect effect = compile(t, 1967);
            assertFalse(effect.backFour("backs"));
            List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(t, effect, CAT);
            for (TacticKnobs k : knobs) {
                assertEquals(0.0, k.trapStep());
            }
            if (backs == null) {
                for (TacticKnobs k : knobs) {
                    assertSame(TacticKnobs.NEUTRAL, k);
                }
            }
        }
    }
}
