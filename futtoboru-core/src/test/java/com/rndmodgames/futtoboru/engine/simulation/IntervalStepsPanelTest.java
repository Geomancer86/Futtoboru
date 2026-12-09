package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.tables.match.result.IntervalStepsPanel;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;

/**
 * TAC66-13b: the half-time step orders. The steps offered are those the era offers in play, a step ordered changes
 * the second half's tactic effect (the instant result's multipliers) and is a step the ECS command table accepts.
 * (The panel's layout and flow: IntervalPanelFlowTest.)
 */
class IntervalStepsPanelTest {

    private static final java.time.LocalDateTime DAY = java.time.LocalDateTime.of(1965, 9, 4, 15, 0);

    @Test
    void anOldBookOffersNoSteps() {
        assertNull(IntervalStepsPanel.of(new Tactic(), 1890, "england", false, 400));
        assertNull(IntervalStepsPanel.of(null, 1965, "england", false, 400));
    }

    @Test
    void aStepOrderedAtHalfTimeChangesTheSecondHalfAndTheEngineAcceptsIt() {
        TacticCatalogue catalogue = TacticCatalogue.loadDefault();
        int season = TacticContext.seasonOf(DAY);
        List<TacticSteps.Offer> offered = TacticSteps.offered(catalogue, season, "england", false);
        assertTrue(offered.stream().noneMatch(o -> o.steps().stream().anyMatch(s -> s.needsEngine())),
                "no step an engine does not play yet");
        Tactic sheet = new Tactic();
        int stayHome = TacticSteps.code("backs:stayHome");
        Tactic second = TacticSteps.withSteps(sheet, catalogue, List.of(stayHome));
        assertNotEquals("stayHome", sheet.getStep("backs"), "the sheet is not changed");
        assertEquals("stayHome", second.getStep("backs"));
        TacticContext ctx = TacticContext.of(DAY);
        TacticEffect before = TacticCompiler.compile(sheet, ctx);
        TacticEffect after = TacticCompiler.compile(second, ctx);
        assertEquals("stayHome", after.step("backs"));
        TacticCatalogue.Factors a = InstantMatchEngine.tactic(after, 2, false, false, false,
                TacticCatalogue.Factors.NEUTRAL);
        TacticCatalogue.Factors b = InstantMatchEngine.tactic(before, 2, false, false, false,
                TacticCatalogue.Factors.NEUTRAL);
        assertNotEquals(b, a, "the second half's multipliers follow the step");
        assertNotNull(TacticSteps.orders(before, catalogue, offered).get(stayHome),
                "the ECS command check has the step: a STEP order of its code is played");
    }
}
