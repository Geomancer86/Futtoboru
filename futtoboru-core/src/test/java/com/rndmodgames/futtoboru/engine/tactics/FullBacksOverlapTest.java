package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * TAC65-11: the full-backs' Stay / Overlap step reaches the compiled tactic (instant multipliers, placeholder D30) from
 * 1958, plays as Stay before, and the book shows each era's steps and words ({@link TacticWords}).
 */
class FullBacksOverlapTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static TacticEffect compile(TeamShape shape, String fullBacks, int season) {
        Tactic t = new Tactic("t", null, shape, null);
        if (fullBacks != null) {
            t.setStep("fullBacks", fullBacks);
        }
        return TacticCompiler.compile(t, TacticContext.neutral(season), CAT);
    }

    @Test
    void theSettingIsInTheCatalogueWithAsShapeAsTheNeutralDefault() {
        TacticCatalogue.Setting s = CAT.setting("fullBacks");
        assertEquals("asShape", s.defaultId()); // TAC66-01
        assertEquals(Integer.valueOf(1958), s.fromSeason());
        TacticCatalogue.Instant stay = s.defaultStep().instant();
        assertEquals(1.0, stay.attack());
        assertEquals(1.0, stay.defence());
        assertEquals(Integer.valueOf(1958), s.step("overlap").fromSeason());
    }

    @Test
    void overlapReachesTheTacticIn1965() {
        TacticEffect base = compile(TeamShape.FOUR_TWO_FOUR, null, 1965);
        TacticEffect stay = compile(TeamShape.FOUR_TWO_FOUR, "stay", 1965);
        TacticEffect overlap = compile(TeamShape.FOUR_TWO_FOUR, "overlap", 1965);
        assertEquals("asShape", base.step("fullBacks")); // TAC66-01
        assertTrue(stay.attack() < base.attack() && stay.defence() > base.defence()); // FIX-INSTANT-STEPS65: stay is wired on the instant engine
        assertEquals("overlap", overlap.step("fullBacks"));
        assertTrue(overlap.plays("fullBacks:overlap"));
        assertTrue(overlap.attack() > base.attack(), "more attack");
        assertTrue(overlap.defence() < base.defence(), "more space behind");
        assertTrue(overlap.variance() > base.variance());
        assertTrue(overlap.fallbacks().isEmpty());
    }

    @Test
    void before1958OverlapPlaysTheDefault() {
        TacticEffect early = compile(TeamShape.W_M, "overlap", 1957);
        assertEquals("asShape", early.step("fullBacks")); // TAC66-01
        assertEquals(1, early.fallbacks().size());
        assertEquals(compile(TeamShape.W_M, null, 1957).attack(), early.attack(), 1e-12);
    }

    @Test
    void overlapStretchesAWinglessFourFourTwo() {
        TacticEffect overlap = compile(TeamShape.FOUR_TWO_FOUR, "overlap", 1966);
        TacticEffect stay = compile(TeamShape.FOUR_TWO_FOUR, null, 1966);
        TacticEffect fff = compile(TeamShape.FOUR_FOUR_TWO, null, 1966);
        assertTrue(overlap.against(fff).attack() > stay.against(fff).attack());
    }

    @Test
    void theBookShowsEachErasStepsAndSettings() {
        TacticCatalogue.Setting full = CAT.setting("fullBacks");
        assertFalse(TacticWords.shown(full, 1888, false, false), "no full-backs' setting in 1888");
        assertTrue(TacticWords.shown(full, 1888, false, true), "unless the tactic holds a step there");
        assertTrue(TacticWords.shown(full, 1888, true, false), "or the anachronism option is on");
        assertTrue(TacticWords.shown(full, 1958, false, false));

        TacticCatalogue.Step catenaccio = CAT.shapeStep(TeamShape.CATENACCIO);
        TacticCatalogue.Step always = CAT.step("rushKeeper", "always");
        TacticCatalogue.Step wm = CAT.shapeStep(TeamShape.W_M);
        assertFalse(TacticWords.shown(catenaccio, false, null, false, false), "no greyed catenaccio in 1888");
        assertTrue(TacticWords.shown(catenaccio, true, null, false, false), "greyed in 1965 with its reason");
        assertFalse(TacticWords.shown(always, true, null, false, false), "no 1891 step in 1965");
        assertTrue(TacticWords.shown(always, false, null, false, false));
        assertTrue(TacticWords.shown(wm, false, null, false, false), "a gate inside the old book stays shown");
        assertTrue(TacticWords.shown(catenaccio, false, null, false, true), "the held step is always shown");
    }

    @Test
    void theModernVariantIsReadOnlyInTheModernBook() {
        Set<String> has = Set.of("tac_set_winghalves_modern");
        assertEquals("tac_set_winghalves_modern", TacticWords.key("tac_set_winghalves", true, has::contains));
        assertEquals("tac_set_winghalves", TacticWords.key("tac_set_winghalves", false, has::contains));
        assertEquals("tac_set_effort", TacticWords.key("tac_set_effort", true, has::contains), "no variant: base");
        assertFalse(TacticWords.modern(1888, "england"));
        assertFalse(TacticWords.modern(1957, "england"));
        assertTrue(TacticWords.modern(1965, "england"));
    }
}
