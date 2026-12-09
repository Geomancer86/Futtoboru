package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveGame;

/** ASM-13: the five axes' indicators move with their ledger words, carry a trend and a why, and read the same for an AI president. */
class VisionIndicatorsTests {

    private static void ledger(SaveGame g, String word, String values) {
        g.getPressureLedger().put(word, values);
    }

    @Test
    void fiveAxesReadAsUsualOnAnEmptyLedger() {
        SaveGame g = new SaveGame();
        List<VisionIndicators.Reading> all = VisionIndicators.all(g);
        assertEquals(5, all.size());
        for (VisionIndicators.Reading r : all) {
            assertEquals(3, r.stars(), r.axis());
            assertEquals(VisionIndicators.Trend.STEADY, r.trend());
        }
        assertNull(VisionIndicators.of(g, "nonsense"));
    }

    @Test
    void anIndicatorMovesWithItsLedger() {
        SaveGame g = new SaveGame();
        ledger(g, PressureLedger.SOLVENCY, "10");
        ledger(g, PressureLedger.WAGES, "10");
        VisionIndicators.Reading good = VisionIndicators.of(g, "earning");
        assertEquals(5, good.stars(), "few clubs in the red, wages low: clubs earning more");
        assertTrue(good.good());
        assertEquals("solvency", good.whyWord());
        ledger(g, PressureLedger.SOLVENCY, "95");
        ledger(g, PressureLedger.WAGES, "90");
        VisionIndicators.Reading bad = VisionIndicators.of(g, "earning");
        assertEquals(1, bad.stars());
        assertTrue(!bad.good());
        assertNotNull(bad.why());
        assertEquals("indicator_why_solvency_bad", bad.whyKey());
    }

    @Test
    void theTrendComparesWithAYearEarlier() {
        SaveGame g = new SaveGame();
        StringBuilder rising = new StringBuilder("90");
        for (int i = 0; i < 12; i++) {
            rising.append(i < 11 ? ",90" : ",20");
        }
        ledger(g, PressureLedger.SOLVENCY, rising.toString()); // 13 readings: the newest far better than 12 before
        assertEquals(VisionIndicators.Trend.RISING, VisionIndicators.of(g, "lower").trend());
        StringBuilder falling = new StringBuilder("20");
        for (int i = 0; i < 12; i++) {
            falling.append(i < 11 ? ",20" : ",90");
        }
        ledger(g, PressureLedger.SOLVENCY, falling.toString());
        assertEquals(VisionIndicators.Trend.FALLING, VisionIndicators.of(g, "lower").trend());
    }

    @Test
    void anAiPresidentsStatedAxesReadFromTheSameWorld() {
        SaveGame g = new SaveGame();
        ledger(g, PressureLedger.COMPETITIVENESS, "80");
        PoliticsState.of(g).visions().put("assoc/" + PoliticsState.AI_PREFIX + "Smith", "fair,competitive");
        List<String> axes = VisionQuiz.aiVision(g, "assoc", "Smith");
        assertEquals(List.of("fair", "competitive"), axes);
        for (String a : axes) {
            assertEquals(VisionIndicators.of(g, a), VisionIndicators.all(g).stream()
                    .filter(r -> r.axis().equals(a)).findFirst().orElseThrow());
        }
        assertEquals(2, VisionIndicators.of(g, "fair").stars(), "a wide gap at the top is unfair");
    }

    @Test
    void inHistoricalAnIndicatorMovesWhenItsLedgerMoves() {
        SaveGame g = new SaveGame();
        g.setAllClubs(new java.util.ArrayList<>());
        g.setGameDate(java.time.LocalDateTime.of(1970, 3, 1, 0, 0));
        com.rndmodgames.futtoboru.system.newgame.WorldOptions.recordWorldMode(g,
                com.rndmodgames.futtoboru.system.newgame.WorldMode.HISTORICAL);
        for (long i = 1; i <= 4; i++) {
            com.rndmodgames.futtoboru.data.Club c = new com.rndmodgames.futtoboru.data.Club();
            c.setId(i);
            c.setClubBalance(new java.math.BigDecimal("100"));
            g.getAllClubs().add(c);
        }
        int rich = VisionIndicators.of(g, "earning").stars();
        for (com.rndmodgames.futtoboru.data.Club c : g.getAllClubs()) {
            c.setClubBalance(new java.math.BigDecimal("-100"));
        }
        int broke = VisionIndicators.of(g, "earning").stars();
        assertTrue(rich > broke, rich + " vs " + broke);
        assertTrue(g.getPressureLedger().isEmpty(), "nothing is recorded outside Living History");
    }
}
