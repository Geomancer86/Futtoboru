package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;
import com.rndmodgames.futtoboru.match.ecs.ai.StepOrders;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;

/**
 * TAC66-14: which in-match orders a side gets. The 1888 sheet keeps the seven classic orders (no step table); the
 * 1965 sheet gets the steps its era offers, never one still flagged needsEngine, never the shape, the passing game or
 * the toss; each step's knobs are its deltas against the step the sheet holds; codes are stable and unique.
 */
class StepOrdersOfferTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static TacticEffect compiled(Tactic t, int season) {
        return TacticCompiler.compile(t, TacticContext.neutral(season), CAT);
    }

    @Test
    void everyStepHasAStableUniqueCode() {
        Set<Integer> seen = new HashSet<>();
        for (TacticCatalogue.Setting s : CAT.settings()) {
            for (TacticCatalogue.Step st : s.steps()) {
                int code = TacticSteps.code(st);
                assertTrue(code >= 0);
                assertTrue(seen.add(code), "two steps share code " + code + ": " + st.ref());
                assertSame(st, TacticSteps.stepOf(CAT, code));
            }
        }
        assertEquals("backs:playUp".hashCode() & Integer.MAX_VALUE, TacticSteps.code("backs:playUp"),
                "the code is the id's: it never moves when rows are added");
        assertNull(TacticSteps.stepOf(CAT, -5));
    }

    @Test
    void the1888SheetKeepsTheSevenOldOrders() {
        Tactic t = Tactic.fromLegacy("x", TeamShape.TWO_THREE_FIVE, null, null);
        assertFalse(TacticSteps.modernOrders(1888, null));
        assertSame(StepOrders.NONE, EcsMatchEngineAdapter.stepsOf(compiled(t, 1888), 1888, null, false));
        assertEquals(8, TeamInstruction.values().length, "the seven orders and none, ordinals unchanged");
    }

    @Test
    void the1965SheetGetsTheEraStepsAgainstTheTacticItHolds() {
        Tactic t = Tactic.fromLegacy("x", TeamShape.FOUR_TWO_FOUR, null, null);
        t.setStep("backs", "stayHome");
        assertTrue(TacticSteps.modernOrders(1965, null));
        List<TacticSteps.Offer> offers = TacticSteps.offered(CAT, 1965, null, false);
        Set<String> settings = new HashSet<>();
        for (TacticSteps.Offer o : offers) {
            settings.add(o.setting().id());
            assertTrue(o.steps().size() >= 2, o.setting().id());
            for (TacticCatalogue.Step st : o.steps()) {
                assertFalse(st.needsEngine(), "a step the engine cannot play yet is hidden: " + st.ref());
            }
        }
        assertTrue(settings.containsAll(Set.of("backs", "fullBacks", "wings", "closing", "effort")), "" + settings);
        assertFalse(settings.contains("shape") || settings.contains("passing") || settings.contains("toss"),
                "those have their own orders or none in play: " + settings);
        assertTrue(settings.contains("tempo"), "TAC66-05 plays tempo on ECS: " + settings);

        StepOrders table = EcsMatchEngineAdapter.stepsOf(compiled(t, 1965), 1965, null, false);
        StepOrders.Entry up = table.get(TacticSteps.code("backs:playUp"));
        assertNotNull(up);
        assertEquals("backs", up.setting());
        assertEquals(14.0, up.delta()[TacticKnobs.Knob.LINE_BIAS_M.ordinal()], 1e-9, "8 m up from 6 m back");
        assertEquals(0.0, table.get(TacticSteps.code("backs:stayHome")).delta()[TacticKnobs.Knob.LINE_BIAS_M
                .ordinal()], 1e-9, "the step it holds: no change");
        assertNotNull(table.get(TacticSteps.code("closing:pressHigh")), "TAC66-06 plays the press zone on ECS");
        assertNotNull(table.get(TacticSteps.code("defence:mixed")), "TAC-NE plays mixed marking on ECS");
        StepOrders.Entry overlap = table.get(TacticSteps.code("fullBacks:overlap"));
        assertEquals(3.0, overlap.delta()[TacticKnobs.Knob.FULL_BACK_DUTY.ordinal()], 1e-9);
    }
}
