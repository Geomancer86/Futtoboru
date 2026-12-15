package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Factors;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;

/** TAC66-04: the modern rows of the one catalogue: hidden in 1888, listed in 1965, needsEngine, instant steps. */
class ModernCatalogueRowsTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    private static final List<String> NEW_SETTINGS =
            List.of("tempo", "transition", "leadPlay", "corners", "freeKicks", "throwIns", "cornerDefence");
    /** TAC66-05: the new rows the ECS engine plays (no longer needsEngine); TAC66-08 leadPlay. */
    private static final List<String> PLAYED = List.of("tempo", "transition", "leadPlay");
    /** TAC66-12: the routines play on ECS now (their knob picks the restart tree): no longer needsEngine. */
    private static final List<String> ROUTINES = List.of("corners", "freeKicks", "throwIns", "cornerDefence"); // TAC66-27 cornerDefence

    @Test
    void anOldSheetNeverSeesTheNewRowsAndPlaysAsBefore() {
        for (String id : NEW_SETTINGS) {
            assertFalse(TacticWords.shown(CAT.setting(id), 1888, false, false), id + " hidden in 1888");
            assertEquals(1958, CAT.setting(id).fromSeason());
        }
        Tactic t = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        TacticEffect e = TacticCompiler.compile(t, TacticContext.neutral(1888));
        assertTrue(e.instantNeutral());
        assertTrue(e.ecsKnobs().isEmpty());
        assertEquals(1.0, e.ahead().attack());
        for (String id : NEW_SETTINGS) {
            assertEquals(CAT.setting(id).defaultId(), e.steps().get(id));
        }
        // the old knobs keep their numbers: the new ones come after the last old one
        assertEquals(TacticKnobs.Knob.FULL_BACK_DUTY.ordinal() + 1, TacticKnobs.Knob.PRESS_FROM_M.ordinal());
        for (String k : CAT.knobs()) {
            assertNotNull(TacticKnobs.Knob.of(k), k);
        }
    }

    @Test
    void a1965SheetListsTheNewRowsAndTheirSteps() {
        for (String id : NEW_SETTINGS) {
            Setting s = CAT.setting(id);
            assertTrue(TacticWords.shown(s, 1965, false, false), id);
            assertTrue(s.defaultStep().instant().conditions().isEmpty() && !s.defaultStep().needsEngine());
            for (var step : s.steps()) {
                if (step != s.defaultStep()) {
                    TacticEra.Check c = TacticEra.checkStep(s, step.id(), step, 1965, null, false);
                    assertNotNull(step.gateKey());
                    if (PLAYED.contains(id) || ROUTINES.contains(id)) {
                        // TAC66-05/12: the ECS engine plays tempo, transition and the set-piece routines, so a 1965 sheet may pick them
                        assertTrue(!step.needsEngine(), step.ref() + " is played");
                        assertEquals(TacticEra.Verdict.ALLOWED, c.verdict(), step.ref());
                        continue;
                    }
                    assertTrue(step.needsEngine(), step.ref() + " waits for its ECS card");
                    assertEquals(TacticEra.Verdict.NEEDS_ENGINE, c.verdict(), step.ref());
                }
            }
        }
        assertFalse(CAT.step("closing:pressHigh").needsEngine(), "TAC66-06: the ECS plays the press zone");
        assertFalse(CAT.step("defence:mixed").needsEngine(), "TAC-NE: the ECS plays mixed marking");
    }

    @Test
    void theInstantMultipliersAreInTheRowsAndTheAheadFactorsApplyOnlyToTheSideThatLed() {
        var keep = CAT.step("leadPlay:keepBall").instant();
        assertEquals(0.97, keep.conditions().get(TacticCatalogue.AHEAD).attack(), 1e-9);
        assertEquals(1.02, CAT.step("transition:counter").instant().attack(), 1e-9);
        assertEquals(0.99, CAT.step("tempo:patient").instant().attack(), 1e-9);
        assertTrue(CAT.counters().stream().anyMatch(c -> c.id().equals("counterBeatsHighLine")));

        TacticEffect e = new TacticEffect("t", Map.of(), List.of(), 1.0, 1.0, 0.0,
                Map.of(TacticCatalogue.AHEAD, new Factors(0.97, 1.01)), Map.of(), null, List.of(), 1.0, 1.0, 1.0,
                List.of(), null, List.of(), List.of());
        Factors base = new Factors(1.1, 0.9);
        Factors led = e.withAhead(base, true);
        assertEquals(1.1 * 0.97, led.attack(), 1e-9);
        assertEquals(0.9 * 1.01, led.defence(), 1e-9);
        assertEquals(base, e.withAhead(base, false));
        assertEquals(1.0, e.instant(1, false, false, false).attack(), "ahead is not a first-half factor");
        assertEquals(1.0, e.instant(2, false, false, false).attack(), "nor a plain second-half factor");
    }
}
