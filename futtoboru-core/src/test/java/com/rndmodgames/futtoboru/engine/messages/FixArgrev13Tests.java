package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.finances.GoldPremium;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/** FIX-ARGREV-13: ARGREV-11 (papers differ), ARGREV-14 (era-gated gold and price lines). */
class FixArgrev13Tests {

    private static Press.Paper paper(String id, String country) {
        return new Press.Paper(id, id, "", List.of(), Press.SOBER, "newsprint", "heavy", "heading", "center", 1, "plain",
                List.of(), List.of(), 0, List.of(), List.of(), List.of(), List.of(), List.of(), country);
    }

    @Test
    void papersOfACountryChooseDifferentSectionsAndEnglishPrintsAll() {
        String[] sections = { "gates", "transfers", "authority", "abroad" };
        for (String s : sections) {
            assertTrue(WeeklyPaper.prints(paper("english", null), s), s);
        }
        boolean differ = false;
        for (String s : sections) {
            boolean first = WeeklyPaper.prints(paper("el-grafico", "argentina"), s);
            for (String other : new String[] { "clarin", "la-nacion", "cronica" }) {
                differ |= first != WeeklyPaper.prints(paper(other, "argentina"), s);
            }
        }
        assertTrue(differ, "four papers of one country do not all print the same sections");
    }

    @Test
    void goldLineEndsWithTheSeries() {
        List<GoldPremium.Change> series = List.of(
                new GoldPremium.Change("x", LocalDate.of(1899, 11, 1), new BigDecimal("2.2727")),
                new GoldPremium.Change("x", LocalDate.of(1927, 8, 25), new BigDecimal("2.2727")));
        assertNotNull(GoldPremium.shownOn(series, LocalDate.of(1910, 1, 1)));
        assertNull(GoldPremium.shownOn(series, LocalDate.of(1965, 6, 1)));
        assertNull(GoldPremium.shownOn((List<GoldPremium.Change>) null, LocalDate.of(1910, 1, 1)));
    }

    @Test
    void noPricesLineInTheStartSeasonWhilePricesDrift() {
        SaveGame game = new SaveGame();
        game.setGameStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        game.getWorld().put(WorldOptions.INFLATION, Inflation.HISTORICAL);
        assertNull(PriceLine.sinceOrNull(game, LocalDate.of(1888, 10, 6), k -> k));
        assertNotNull(PriceLine.sinceOrNull(game, LocalDate.of(1889, 10, 5), k -> k));
        SaveGame held = new SaveGame();
        held.setGameStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        assertFalse(PriceLine.sinceOrNull(held, LocalDate.of(1888, 10, 6), k -> k) == null, "a held line stays");
        assertEquals(PriceLine.since(held, LocalDate.of(1888, 10, 6), k -> k),
                PriceLine.sinceOrNull(held, LocalDate.of(1888, 10, 6), k -> k));
    }
}
