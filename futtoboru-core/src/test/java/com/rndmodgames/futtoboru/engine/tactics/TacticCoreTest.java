package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Factors;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.localization.BundleFragments;

/** TAC-01 / TAC-02: the catalogue, the model, the ordinal map and the compiler. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TacticCoreTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Tactic plain() {
        return new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
    }

    // ---------------------------------------------------------------------------------------------- catalogue

    @Test
    void everyStepHasAnEffectACounterAndASource() {
        assertTrue(CAT.settings().size() >= 12, "about 15 settings");
        for (Setting s : CAT.settings()) {
            int most = TacticCatalogue.SHAPE.equals(s.id()) ? 10 : "corners".equals(s.id()) ? 5 : 4; // TAC66-27: five corner routines; // TAC-03: shapes are formations (TAC65-03: nine)
            assertTrue(s.steps().size() >= 2 && s.steps().size() <= most, s.id());
            for (Step p : s.steps()) {
                assertNotNull(p.instant(), p.ref());
                assertNotNull(p.ecs(), p.ref());
                assertNotNull(p.counterKey(), p.ref());
                assertNotNull(p.source(), p.ref());
                assertTrue(List.of("H", "M", "L").contains(p.source().tag()), p.ref());
                boolean neutral = p.instant().attack() == 1.0 && p.instant().defence() == 1.0
                        && p.instant().variance() == 0.0 && p.instant().conditions().isEmpty()
                        && p.ecs().knobs().isEmpty() && p.ecs().plans() == null;
                if (p.id().equals(s.defaultId())) {
                    assertTrue(neutral, "a default is today's behaviour: " + p.ref());
                }
            }
        }
    }

    @Test
    void everyTextKeyIsInAllFourLanguages() {
        List<String> keys = new ArrayList<>(List.of(TacticCompiler.REASON_UNTIL, TacticCompiler.REASON_FROM,
                TacticCompiler.REASON_UNKNOWN, "tac_default_name"));
        CAT.groups().forEach(g -> keys.add(g.labelKey()));
        for (Setting s : CAT.settings()) {
            keys.add(s.labelKey());
            for (Step p : s.steps()) {
                keys.add(p.labelKey());
                keys.add(p.doesKey());
                keys.add(p.counterKey());
            }
        }
        CAT.placeNotes().forEach(n -> {
            keys.add(n.labelKey());
            keys.add(n.doesKey());
        });
        for (String lang : BundleFragments.BUILT_IN) {
            Properties p = BundleFragments.builtIn(lang);
            for (String k : keys) {
                String v = p.getProperty(k);
                assertTrue(v != null && !v.isBlank(), lang + " lacks " + k);
            }
        }
    }

    @Test
    void theModelsOldStyleAgreesWithTheCatalogue() {
        for (Step p : CAT.setting(Tactic.PASSING).steps()) {
            Tactic t = plain();
            t.setStep(Tactic.PASSING, p.id());
            assertEquals(p.legacyStyle(), t.legacyStyle(), p.ref());
        }
        for (TeamShape shape : TeamShape.values()) {
            assertNotNull(CAT.shapeStep(shape), shape.label());
        }
        assertEquals("combination", CAT.setting(Tactic.PASSING).defaultId());
    }

    // ------------------------------------------------------------------------------------------- the model

    @Test
    void theSheetDerivesShapeAndStyleFromItsTactic() {
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        assertFalse(sheet.hasTactic());
        assertEquals(Tactic.fromLegacy(Tactic.DEFAULT_ID, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION, null),
                sheet.getTactic());
        Tactic t = plain();
        t.setShape(TeamShape.ONE_TWO_SEVEN);
        t.setStep(Tactic.PASSING, "longRushes");
        sheet.applyTactic(t);
        assertEquals(TeamShape.ONE_TWO_SEVEN, sheet.getShape());
        assertEquals(ClubStyle.DRIBBLING, sheet.getStyle());
        // old code paths that set the shape or the style keep the tactic in step
        sheet.reshape(TeamShape.TWO_TWO_SIX);
        assertEquals(TeamShape.TWO_TWO_SIX, sheet.getTactic().getShape());
        sheet.setStyle(ClubStyle.DRIBBLING);
        assertEquals("longRushes", sheet.getTactic().getStep(Tactic.PASSING), "a dribbling passing game stays");
        sheet.setStyle(ClubStyle.COMBINATION);
        assertNull(sheet.getTactic().getStep(Tactic.PASSING), "back to the default combination");
        TeamSheet frozen = sheet.copy();
        assertEquals(sheet.getTactic(), frozen.getTactic());
        frozen.getTactic().setStep("backs", "playUp");
        assertNull(sheet.getTactic().getStep("backs"), "the frozen copy is its own");
    }

    // ------------------------------------------------------------------------------------------ ordinal map

    @Test
    void theOrdinalMapAgreesWithTheCatalogueAndSavedOrdersReplay() {
        for (TeamInstruction i : TeamInstruction.values()) {
            String ref = TacticInstructions.step(i);
            if (i == TeamInstruction.NONE) {
                assertNull(ref);
                continue;
            }
            Step step = CAT.step(ref);
            assertNotNull(step, i + " -> " + ref);
            assertEquals(i, step.instruction(), "the catalogue names the same instruction: " + ref);
            // an order saved by ordinal (MatchCommand.arg) decodes to the same step
            MatchCommand saved = MatchCommand.instruction(120, Team.HOME, i);
            MatchCommand replayed = MatchCommand.decode(saved.encode()).get(0);
            assertEquals(ref, TacticInstructions.stepOfOrdinal(replayed.arg()));
            assertEquals(i, TacticInstructions.instruction(step.setting(), step.id()));
            Tactic t = TacticInstructions.withInstruction(plain(), i);
            assertEquals(List.of(i), TacticInstructions.instructions(t));
        }
        // the brief's table, pinned
        assertEquals("backs:playUp", TacticInstructions.step(TeamInstruction.BACKS_UP));
        assertEquals("backs:stayHome", TacticInstructions.step(TeamInstruction.STAY_HOME));
        assertEquals("passing:longRushes", TacticInstructions.step(TeamInstruction.LONG_KICKS));
        assertEquals("defence:combined", TacticInstructions.step(TeamInstruction.MAN_FOR_MAN));
        assertEquals("wings:toWings", TacticInstructions.step(TeamInstruction.WINGS));
        assertEquals("wings:centre", TacticInstructions.step(TeamInstruction.KEEP_TIGHT));
        assertEquals("closing:goToMan", TacticInstructions.step(TeamInstruction.PRESS));
        assertNull(TacticInstructions.stepOfOrdinal(99));
    }

    // ----------------------------------------------------------------------------------------- the compiler

    @Test
    void everyOldShapeAndStyleCompilesNeutralAndNoCounterFires() {
        List<TacticEffect> effects = new ArrayList<>();
        for (TeamShape shape : TeamShape.values()) {
            if (!shape.usualPick()) {
                continue; // TAC-03: the one-back 1-3-6 is new (an old sheet never had it) and not neutral
            }
            for (ClubStyle style : ClubStyle.values()) {
                TacticEffect e = TacticCompiler.compile(Tactic.fromLegacy("d", shape, style, null),
                        TacticContext.neutral(1888));
                assertTrue(e.instantNeutral(), shape + " " + style + ": " + e);
                assertTrue(e.ecsKnobs().isEmpty(), e.toString());
                assertTrue(e.fallbacks().isEmpty());
                effects.add(e);
            }
        }
        for (TacticEffect a : effects) {
            for (TacticEffect b : effects) {
                assertTrue(a.against(b).neutral(), "no counter between old sides");
            }
            for (int half = 1; half <= 2; half++) {
                Factors f = a.instant(half, true, true, true);
                assertEquals(1.0, f.attack());
                assertEquals(1.0, f.defence());
            }
        }
    }

    @Test
    void theCompilerIsDeterministicAndSumsTheSteps() {
        Tactic t = plain();
        t.setStep("backs", "playUp");
        t.setStep("height", "lofted");
        t.setStep("closing", "goToMan");
        t.setNote(Position.RIGHT_WING, "middleEarly");
        TacticEffect a = TacticCompiler.compile(t, TacticContext.neutral(1888));
        TacticEffect b = TacticCompiler.compile(t.copy(), TacticContext.neutral(1888));
        assertEquals(a, b);
        assertEquals(13.0, a.ecsKnob("lineBiasM"), 1e-12); // CAL-TAC66: goToMan adds its higher line (5 m)
        assertEquals(1.0, a.ecsKnob("extraChasers"), 1e-12);
        assertEquals(0.2 + 0.3, a.ecsKnob("crossEarly"), 1e-12, "lofted + the outside right's note");
        assertEquals(0.03 + 0.06, a.variance(), 1e-12);
        assertEquals(1.01 * 1.02, a.attack(), 1e-12);
        assertEquals(1.01 * 1.02, a.defence(), 1e-12);
        assertEquals("playUp", a.step("backs"));
        assertEquals("atCorners", a.step("rushKeeper"), "unchosen settings play the default");
        assertTrue(a.instant(2, false, false, false).defence() < a.defence(), "closing down tires late");
        assertTrue(a.instant(1, false, false, true).attack() < a.attack(), "lofted fails in a high wind");
    }

    @Test
    void anEraGatedOrUnknownStepFallsBackToTheDefaultWithAReason() {
        Tactic t = plain();
        t.setStep("rushKeeper", "always");
        t.setStep("passing", "catenaccio");
        t.setNote(Position.GOALKEEPER, "middleEarly");
        TacticEffect early = TacticCompiler.compile(t, TacticContext.neutral(1888));
        assertEquals("always", early.step("rushKeeper"));
        TacticEffect late = TacticCompiler.compile(t, TacticContext.neutral(1894));
        assertEquals("atCorners", late.step("rushKeeper"), "the keeper is protected");
        assertEquals("combination", late.step("passing"));
        Map<String, String> reasons = new java.util.TreeMap<>();
        late.fallbacks().forEach(f -> reasons.put(f.setting(), f.reasonKey()));
        assertEquals(TacticCompiler.REASON_UNTIL, reasons.get("rushKeeper"));
        assertEquals(TacticCompiler.REASON_UNKNOWN, reasons.get("passing"));
        assertEquals(TacticCompiler.REASON_UNKNOWN, reasons.get("note:GOALKEEPER"), "a note for the wrong place");
        assertEquals(0.0, late.ecsKnob("crossEarly"));
    }

    @Test
    void theHooksPlugIn() {
        Tactic t = plain();
        t.setStep("backs", "stayHome");
        TacticContext ctx = TacticContext.neutral(1888).withFamiliarity(x -> 0.4).withCohesion(x -> 0.7)
                .withAdherence(x -> 0.0);
        TacticEffect e = TacticCompiler.compile(t, ctx);
        assertEquals(0.4, e.familiarity());
        assertEquals(0.7, e.cohesion());
        // a captain who ignores the orders plays the default steps; TAC-08: the readings still move the numbers
        assertEquals(e.understood().attack(), e.attack(), 1e-12, "a captain who ignores the orders plays the default");
        assertEquals(e.understood().defence(), e.defence(), 1e-12);
        assertTrue(e.understood().defence() < 1.0, "familiarity 0.4, under the neutral point, costs a little");
        TacticEffect half = TacticCompiler.compile(t, TacticContext.neutral(1888).withAdherence(x -> 0.5));
        assertEquals(1.0 + 0.03 * 0.5, half.defence(), 1e-12);
        TacticEffect full = TacticCompiler.compile(t, TacticContext.neutral(1888));
        assertEquals(1.03, full.defence(), 1e-12);
        assertEquals(1888, TacticContext.seasonOf(java.time.LocalDateTime.of(1889, 3, 2, 15, 0)));
        assertEquals(1889, TacticContext.seasonOf(java.time.LocalDateTime.of(1889, 9, 2, 15, 0)));
    }

    @Test
    void theTotalsStayWithinTheCap() {
        Tactic t = plain();
        t.setStep("effort", "allOut");
        t.setStep("wingHalves", "pushUp");
        t.setStep("height", "lofted");
        t.setStep("forwards", "hustle");
        t.setStep("wings", "switchPlay");
        t.setStep("rushKeeper", "always");
        TacticEffect e = TacticCompiler.compile(t, TacticContext.neutral(1888));
        assertEquals(1 + CAT.instantCap(), e.attack(), 1e-12);
    }

    @Test
    void theCounterTableFires() {
        Tactic rushes = plain();
        rushes.setStep("passing", "longRushes");
        Tactic up = plain();
        up.setStep("backs", "playUp");
        TacticEffect r = TacticCompiler.compile(rushes, TacticContext.neutral(1888));
        TacticEffect u = TacticCompiler.compile(up, TacticContext.neutral(1888));
        assertEquals(1.03, r.against(u).attack(), 1e-12);
        assertTrue(u.against(r).neutral());
        TacticEffect plainEffect = TacticCompiler.compile(plain(), TacticContext.neutral(1888));
        assertEquals(1.02, plainEffect.against(u).attack(), 1e-12, "combination beats the offside trap");
    }
}
