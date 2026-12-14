package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * CAL-DRIFT (D45, D78): the ECS engine's goals on the 1965 leagues stay inside their CAL-66 bands with every side picked
 * as an AI club picks it in a career ({@code AiTactics.choose}: identity, era shapes, TAC66 roles, set pieces, marker,
 * captain's book), on a seeded stride sample of the real pairings (reference data in test code only, D17), and fouls
 * given (20-30 a match) and own goals (under 8 % of goals) stay in theirs. Before CAL-DRIFT the AI sides played 1.6-2.9
 * goals a game in England and 1.63 in Argentina (careers: Boca 1965 1.64, Lincoln 1965-66 league-wide 2.10). The
 * 1888-89 E-20 band is {@link MatchEngineCalibrationContractTest}'s. Bands placeholder (D30); England 2.85-3.45
 * (sourced 1965-66 2.95-3.15 per division, widened for the sample), Argentina 2.0-2.6 (sourced 1965 2.28).
 */
@Tag("slow")
class CalDriftBandsTest extends BaseTest {

    /** ECS fixtures per league (stride sample of the real season); placeholder (D30). */
    private static final int PER_LEAGUE = Integer.getInteger("caldrift.perLeague", 60);

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Map<String, List<int[]>> play(String startSeason, Map<String, String> leagues, int cap)
            throws Exception {
        StringBuilder out = new StringBuilder();
        Map<String, List<int[]>> scores = Cal65AdvisoryTest.phase(startSeason, leagues, out, new StringBuilder(),
                new Cal65AdvisoryTest.Run("", 0, cap, true, false));
        System.out.println(out);
        return scores;
    }

    private static void assertBands(String label, List<int[]> all, double lo, double hi) {
        double gpg = Cal65AdvisoryTest.stats(all)[0];
        double[] ev = Cal65AdvisoryTest.events(all);
        String line = String.format(Locale.ROOT, "CAL-DRIFT %s: %d matches, %.2f goals a game (band %.2f-%.2f), "
                + "fouls given %.1f a match, own goals %.1f%%", label, all.size(), gpg, lo, hi, ev[0], ev[1]);
        System.out.println(line);
        assertTrue(gpg >= lo && gpg <= hi, line);
        assertTrue(ev[0] >= 20 && ev[0] <= 30, line);
        assertTrue(ev[1] < 8, line);
    }

    @Test
    void england1965AiSidesScoreInsideTheBand() throws Exception {
        Map<String, String> uk = new LinkedHashMap<>();
        uk.put("England first", "results_1965-66_first.csv");
        uk.put("England second", "results_1965-66_second.csv");
        uk.put("England third", "results_1965-66_third.csv");
        uk.put("England fourth", "results_1965-66_fourth.csv");
        List<int[]> all = new ArrayList<>();
        play("1965-66", uk, PER_LEAGUE).values().forEach(all::addAll);
        assertBands("England 1965-66", all, 2.85, 3.45);
    }

    @Test
    void argentina1965AiSidesScoreInsideTheBand() throws Exception {
        List<int[]> all = new ArrayList<>();
        play("1965", Map.of("Argentina Primera", "results_1965_argentina.csv"), 2 * PER_LEAGUE).values()
                .forEach(all::addAll);
        assertBands("Argentina 1965", all, 2.0, 2.6);
    }
}
