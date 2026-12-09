package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.system.SaveGame;

/** TAC66-03: a step's era gate follows the career's Living History through EraRules.matchAt. */
class TacticLivingHistoryGateTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    private static final Step THIRD_BACK = CAT.step("centreHalf", "thirdBack");

    private static SaveGame career(Map<String, String> schedule) {
        SaveGame g = new SaveGame();
        g.setEraSchedule(new HashMap<>(schedule));
        return g;
    }

    @Test
    void aMovedEventMovesTheMatchingGate() {
        int from = THIRD_BACK.fromSeason();
        assertTrue(THIRD_BACK.allowedIn(from) && !THIRD_BACK.allowedIn(from - 1), "shipped dates: the data season");
        SaveGame g = career(Map.of(THIRD_BACK.eraFrom(), LocalDate.of(from + 8, 9, 1).toString()));
        EraRules.useGame(g);
        try {
            assertFalse(THIRD_BACK.allowedIn(from + 7), "the career has the law later: still closed");
            assertTrue(THIRD_BACK.allowedIn(from + 8), "open the season it comes into force");
            TacticEra.Check c = TacticEra.checkStep(CAT.setting("centreHalf"), "thirdBack", THIRD_BACK, from, false);
            assertEquals(TacticEra.Verdict.TOO_EARLY, c.verdict());
            assertEquals(from + 8, c.gateSeason(), "the reason names the career's own season");
        } finally {
            EraRules.useGame(null);
        }
    }

    @Test
    void aHeldBackEventKeepsTheGateShut() {
        EraRules.useGame(career(Map.of(THIRD_BACK.eraFrom(), "pending")));
        try {
            assertFalse(THIRD_BACK.allowedIn(THIRD_BACK.fromSeason() + 40));
        } finally {
            EraRules.useGame(null);
        }
    }

    @Test
    void shippedDatesOpenEveryGateExactlyAsTheSeasonNumbersDid() {
        EraRules.useGame(null);
        for (var setting : CAT.settings()) {
            for (Step s : setting.steps()) {
                for (int season = 1888; season <= 1975; season++) {
                    boolean legacy = (s.fromSeason() == null || season >= s.fromSeason())
                            && (s.untilSeason() == null || season <= s.untilSeason());
                    assertEquals(legacy, s.allowedIn(season), s.ref() + " " + season);
                }
            }
        }
        Tactic t = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        TacticEffect a = TacticCompiler.compile(t, TacticContext.neutral(1888));
        EraRules.useGame(career(Map.of()));
        try {
            TacticEffect b = TacticCompiler.compile(t, TacticContext.neutral(1888));
            assertEquals(a, b);
            assertEquals(a.hashCode(), b.hashCode());
        } finally {
            EraRules.useGame(null);
        }
    }

    @Test
    void aRowWithNoEraFromUsesFromSeason() {
        Step s = THIRD_BACK;
        Step plain = new Step(s.setting(), s.id(), s.labelKey(), s.doesKey(), s.counterKey(), s.source(),
                s.fromSeason(), s.untilSeason(), s.shape(), s.legacyStyle(), s.instruction(), s.instant(), s.ecs(),
                null, null, s.gateKey(), s.needsEngine(), s.countryFrom());
        EraRules.useGame(career(Map.of(s.eraFrom(), "pending")));
        try {
            assertTrue(plain.allowedIn(s.fromSeason()), "no event named: the season number decides");
            assertFalse(plain.allowedIn(s.fromSeason() - 1));
        } finally {
            EraRules.useGame(null);
        }
    }
}
