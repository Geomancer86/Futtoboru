package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra.Check;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra.Verdict;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** TAC-13: the era gates of the tactic steps, the anachronism option, the later-era placeholders. */
class TacticEraTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Tactic plain() {
        return new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
    }

    private static Check of(List<Check> checks, String setting) {
        return checks.stream().filter(c -> c.setting().equals(setting)).findFirst().orElseThrow();
    }

    @Test
    void theDefaultTacticPlaysEveryEraUnchangedAndNeverFallsBack() {
        for (int season = 1888; season <= 1892; season++) {
            TacticEffect e = TacticCompiler.compile(plain(), TacticContext.neutral(season));
            assertTrue(e.fallbacks().isEmpty(), "season " + season);
            assertTrue(e.anachronisms().isEmpty());
            assertTrue(e.instantNeutral());
        }
    }

    @Test
    void everyGatedStepHasAReasonAndNoDefaultIsGated() {
        int gated = 0;
        for (Setting s : CAT.settings()) {
            assertFalse(s.defaultStep().eraGated() || s.defaultStep().needsEngine(), s.id() + " default");
            for (Step st : s.steps()) {
                if (st.eraGated() || st.needsEngine()) {
                    gated++;
                    assertNotNull(st.gateKey(), st.ref() + " needs a gateKey");
                    if (st.fromSeason() != null && st.untilSeason() != null) {
                        assertTrue(st.fromSeason() <= st.untilSeason(), st.ref());
                    }
                }
            }
        }
        assertTrue(gated >= 5, "the keeper rush plus the four later-era steps");
    }

    @Test
    void eachGatedStepDefaultsOutsideItsWindowWithTheRightReason() {
        for (Setting s : CAT.settings()) {
            for (Step st : s.steps()) {
                if (!st.eraGated() || st.needsEngine() || TacticCatalogue.SHAPE.equals(s.id())) {
                    continue;
                }
                if (st.untilSeason() != null) {
                    Tactic t = plain();
                    t.setStep(s.id(), st.id());
                    TacticEffect inside = TacticCompiler.compile(t, TacticContext.neutral(st.untilSeason()));
                    assertEquals(st.id(), inside.step(s.id()), st.ref() + " in its last season");
                    TacticEffect after = TacticCompiler.compile(t, TacticContext.neutral(st.untilSeason() + 1));
                    assertEquals(s.defaultId(), after.step(s.id()), st.ref());
                    TacticEffect.Fallback f = after.fallbacks().get(0);
                    assertEquals(TacticCompiler.REASON_UNTIL, f.reasonKey());
                    assertEquals(st.untilSeason(), f.gateSeason());
                    assertEquals(st.gateKey(), f.whyKey());
                }
                if (st.fromSeason() != null) {
                    Tactic t = plain();
                    t.setStep(s.id(), st.id());
                    TacticEffect before = TacticCompiler.compile(t, TacticContext.neutral(st.fromSeason() - 1));
                    assertEquals(s.defaultId(), before.step(s.id()), st.ref());
                    assertEquals(TacticCompiler.REASON_FROM, before.fallbacks().get(0).reasonKey());
                    assertEquals(st.fromSeason(), before.fallbacks().get(0).gateSeason());
                    TacticEffect from = TacticCompiler.compile(t, TacticContext.neutral(st.fromSeason()));
                    assertEquals(st.id(), from.step(s.id()), st.ref() + " in its first season");
                }
            }
        }
    }

    @Test
    void theKeeperRushFollowsTheEraTimeline() {
        // era/events.json: ifab-1892-keeper-charge, effective 1892-09-01 -> the 1892-93 season is protected
        assertEquals(1891, CAT.step("rushKeeper", "always").untilSeason());
        Tactic t = plain();
        t.setStep("rushKeeper", "always");
        assertEquals("always", TacticCompiler.compile(t, TacticContext.neutral(1891)).step("rushKeeper"));
        assertEquals("atCorners", TacticCompiler.compile(t, TacticContext.neutral(1892)).step("rushKeeper"));
    }

    @Test
    void laterEraStepsAreEraGatedAndNeedTheEngine() {
        assertEquals(1925, CAT.step("centreHalf", "thirdBack").fromSeason());
        assertEquals(1907, CAT.step("backs", "offsideTrap").fromSeason());
        assertEquals(1903, CAT.step("setPieces", "freeKickSpecialist").fromSeason());
        assertEquals(1926, CAT.step("shape", "wm").fromSeason());
        // ERA-25: the third back, the W-M and the free-kick specialist are played by the engine now
        assertFalse(CAT.step("centreHalf", "thirdBack").needsEngine());
        assertFalse(CAT.step("shape", "wm").needsEngine());
        assertFalse(CAT.step("setPieces", "freeKickSpecialist").needsEngine());
        assertFalse(CAT.step("backs", "offsideTrap").needsEngine(), "it moves knobs that exist");

        Tactic t = plain();
        t.setStep("centreHalf", "thirdBack");
        TacticEffect early = TacticCompiler.compile(t, TacticContext.neutral(1888));
        assertEquals("feeder", early.step("centreHalf"));
        assertEquals(TacticCompiler.REASON_FROM, early.fallbacks().get(0).reasonKey());
        TacticEffect late = TacticCompiler.compile(t, TacticContext.neutral(1925));
        assertEquals("thirdBack", late.step("centreHalf"), "ERA-25: in its era the engine plays it");
        assertTrue(late.fallbacks().isEmpty());
    }

    @Test
    void anachronismLiftsTheEraGate() {
        Tactic t = plain();
        t.setStep("backs", "offsideTrap");
        TacticEffect law = TacticCompiler.compile(t, TacticContext.neutral(1888));
        assertEquals("usual", law.step("backs"));
        TacticEffect lifted = TacticCompiler.compile(t, TacticContext.neutral(1888).withAnachronism(true));
        assertEquals("offsideTrap", lifted.step("backs"));
        assertTrue(lifted.fallbacks().isEmpty());
        assertEquals(List.of("backs:offsideTrap"), lifted.anachronisms(), "labelled as an anachronism");

        Tactic third = plain();
        third.setStep("centreHalf", "thirdBack");
        TacticEffect lifted3 = TacticCompiler.compile(third, TacticContext.neutral(1888).withAnachronism(true));
        assertEquals("thirdBack", lifted3.step("centreHalf"), "ERA-25: playable, so the option lifts its gate too");
        assertEquals(1, lifted3.anachronisms().size());
    }

    @Test
    void eraCheckAnswersPerStepWithTheReason() {
        Tactic t = plain();
        t.setStep("rushKeeper", "always");
        t.setStep("backs", "offsideTrap");
        List<Check> checks = TacticEra.check(t, 1892, false);
        assertEquals(CAT.settings().size(), checks.size());
        Check rush = of(checks, "rushKeeper");
        assertEquals(Verdict.TOO_LATE, rush.verdict());
        assertFalse(rush.allowed());
        assertEquals(TacticCompiler.REASON_UNTIL, rush.reasonKey());
        assertEquals("tac_why_rushkeeper_always", rush.whyKey());
        assertEquals("atCorners", rush.playedAs());
        Check trap = of(checks, "backs");
        assertEquals(Verdict.TOO_EARLY, trap.verdict());
        assertEquals(1907, trap.gateSeason());
        assertTrue(of(checks, "passing").allowed());

        List<Check> anach = TacticEra.check(t, 1892, true);
        assertEquals(Verdict.ANACHRONISM, of(anach, "backs").verdict());
        assertTrue(of(anach, "backs").allowed() && of(anach, "backs").anachronism());
        // the keeper rush is lifted too: allowed (era) as an anachronism
        assertEquals(Verdict.ANACHRONISM, of(anach, "rushKeeper").verdict());
        assertEquals(Verdict.ALLOWED, of(TacticEra.check(plain(), 1888, false), "backs").verdict());
        assertEquals(Verdict.UNKNOWN, of(unknown(), "passing").verdict());
    }

    private static List<Check> unknown() {
        Tactic t = plain();
        t.setStep("passing", "catenaccio");
        return TacticEra.check(t, 1888, false);
    }

    @Test
    void theAnachronismOptionSurvivesTheSaveAndIsBadgedWhenOn() {
        SaveGame game = new SaveGame();
        game.setSeed(7L);
        assertFalse(WorldOptions.anachronism(game));
        assertFalse(WorldOptions.nonDefault(game).containsKey(WorldOptions.ANACHRONISM));
        WorldOptions.recordAnachronism(game, true);
        assertTrue(WorldOptions.anachronism(game));
        assertEquals("true", WorldOptions.nonDefault(game).get(WorldOptions.ANACHRONISM));
        assertTrue(TacticEra.check(plain(), 1888, game).stream().allMatch(Check::allowed));

        String text = SaveCodec.encode(game, "World", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult result = SaveCodec.decode(text);
        assertNotNull(result.getGame(), String.valueOf(result.getMessage()));
        assertTrue(WorldOptions.anachronism(result.getGame()));

        WorldOptions.recordAnachronism(game, false);
        assertFalse(WorldOptions.anachronism(game));
        assertFalse(game.getWorld().containsKey(WorldOptions.ANACHRONISM));
        assertFalse(WorldOptions.anachronism(null));
    }
}
