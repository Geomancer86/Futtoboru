package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.Month;
import java.util.Set;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.match.ecs.Surface;

/**
 * ARG-PLAY-2b: the climate follows the country's hemisphere. England reads its own months (winter December to
 * February, the windy half November to March, the dear turf November to February), unchanged; Argentina, in the
 * south, has the same weather six months on: its frost comes in July, never in January.
 */
class ClimateTests {

    private static final String AR = "argentina";
    private static final String EN = "england";

    @BeforeEach
    void install() {
        Climate.install(Set.of(AR));
    }

    @AfterEach
    void restore() {
        ContractCalendar.useEngland();
    }

    @Test
    void englandReadsItsOwnMonths() {
        for (int m = 1; m <= 12; m++) {
            LocalDate day = LocalDate.of(1893, m, 10);
            assertEquals(day.getMonth(), Climate.month(day, EN));
            assertEquals(day.getMonth(), Climate.month(day), "no career country = England");
            assertEquals(m == 12 || m <= 2, Climate.isDeepWinter(day, EN), day.toString());
            assertEquals(m >= 11 || m <= 3, Climate.isWindyHalf(day), day.toString());
            assertEquals(m >= 11 || m <= 2, Climate.isColdMonths(day, EN), day.toString());
            double upkeep = m >= 11 || m <= 2 ? 1.2 : (m >= 3 && m <= 4) || (m >= 9 && m <= 10) ? 1.1 : 1.0;
            assertEquals(upkeep, Climate.upkeepFactor(day, EN), day.toString());
        }
        assertEquals(Climate.WINTER, Climate.seasonWord(LocalDate.of(1893, 12, 1), EN));
        assertEquals(Climate.SUMMER, Climate.seasonWord(LocalDate.of(1893, 6, 1), EN));
    }

    @Test
    void argentinaHasItsWinterInJuneToAugust() {
        assertTrue(Climate.isSouthern(AR));
        assertFalse(Climate.isSouthern(EN));
        for (int m = 1; m <= 12; m++) {
            LocalDate day = LocalDate.of(1893, m, 10);
            assertEquals(m >= 6 && m <= 8, Climate.isDeepWinter(day, AR), day.toString());
            assertEquals(m >= 5 && m <= 8, Climate.isColdMonths(day, AR), day.toString());
        }
        assertEquals(1.2, Climate.upkeepFactor(LocalDate.of(1893, 7, 1), AR));
        assertEquals(1.0, Climate.upkeepFactor(LocalDate.of(1893, 1, 1), AR));
        assertEquals(Climate.SUMMER, Climate.seasonWord(LocalDate.of(1893, 12, 1), AR));
        assertEquals(Climate.WINTER, Climate.seasonWord(LocalDate.of(1893, 6, 1), AR));
        assertEquals(LocalDate.of(1892, 12, 1), Climate.quarterStart(LocalDate.of(1893, 2, 10)));
    }

    @Test
    void anArgentineCareerFreezesItsGroundsInJulyNotJanuary() {
        RandomSource root = RandomSource.seeded(1893);
        int englandJuly = frozen(root, Month.JULY);
        int englandJanuary = frozen(root, Month.JANUARY);
        ContractCalendar.useCalendarYear(AR, Month.APRIL, Month.AUGUST);
        assertTrue(Climate.isDeepWinter(LocalDate.of(1893, 7, 15)), "the career's country is Argentina");
        int argentinaJuly = frozen(root, Month.JULY);
        int argentinaJanuary = frozen(root, Month.JANUARY);
        assertEquals(0, englandJuly, "no July frost in England");
        assertTrue(englandJanuary > 0, "England freezes in January");
        assertTrue(argentinaJuly > 0, "Argentina freezes in July");
        assertEquals(0, argentinaJanuary, "no January frost in Buenos Aires");
    }

    private static int frozen(RandomSource root, Month month) {
        int n = 0;
        for (int d = 1; d <= 28; d++) {
            for (int g = 0; g < 10; g++) {
                if (MatchWeather.of(root, LocalDate.of(1893, month, d), "ground-" + g).surface() == Surface.FROZEN) {
                    n++;
                }
            }
        }
        return n;
    }
}
