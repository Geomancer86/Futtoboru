package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-07 (D73, ECONOMY_1965 §4.3): {@code price_index.json} loads; straight lines between records in fractional
 * years; rebasing across the 1960 new franc and the 1970 peso ley; the UK stand-in for an unstaged country; and the
 * today's-value hover reading the UK series gives exactly what the old hard-coded table gave.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class PriceIndexTests {

    /** The old TodayValue table (FIN-WORDS), kept here as the identity reference. */
    private static final int[][] OLD = {
            { 1888, 100 }, { 1892, 101 }, { 1900, 103 }, { 1914, 112 }, { 1920, 280 }, { 1923, 195 },
            { 1933, 158 }, { 1938, 175 }, { 1950, 340 }, { 1970, 740 }, { 1980, 2700 }, { 1990, 5000 },
            { 2000, 6800 }, { 2025, 15000 } };

    private static GameData data;
    private static PriceIndex.Table pi;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        pi = PriceIndex.table(data);
    }

    private static double oldIndex(int year) {
        if (year <= OLD[0][0]) {
            return OLD[0][1];
        }
        for (int i = 1; i < OLD.length; i++) {
            if (year <= OLD[i][0]) {
                int[] a = OLD[i - 1];
                int[] b = OLD[i];
                return a[1] + (double) (year - a[0]) / (b[0] - a[0]) * (b[1] - a[1]);
            }
        }
        return OLD[OLD.length - 1][1];
    }

    private static double oldMultiplier(int year) {
        return OLD[OLD.length - 1][1] / oldIndex(year);
    }

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    private static void near(String expected, BigDecimal actual) {
        assertEquals(new BigDecimal(expected).setScale(2, RoundingMode.HALF_UP),
                actual.setScale(2, RoundingMode.HALF_UP));
    }

    @Test
    void theShippedFileLoadsClean() {
        assertEquals("", data.getReport().errorsText());
        assertTrue(pi.has("england"));
        assertTrue(pi.has("argentina"));
        assertTrue(pi.has("france"));
        assertEquals(83, pi.points("argentina").size(), "Argentina yearly 1888-1970");
        assertEquals(d("2025-01-01"), pi.lastDay("england"));
    }

    @Test
    void todaysValueIsIdenticalToTheOldTable() {
        PriceIndex.Table shipped = PriceIndex.table(null);
        BigDecimal[] sums = { new BigDecimal("1"), new BigDecimal("7.5"), new BigDecimal("123.45"),
                new BigDecimal("98765.4321"), new BigDecimal("-250") };
        for (int year = 1870; year <= 2040; year++) {
            assertEquals(oldIndex(year), TodayValue.index(year), 0.0, "index " + year);
            assertEquals(oldIndex(year), pi.level("england", year), 0.0, "loaded data " + year);
            assertEquals(oldIndex(year), shipped.level("england", year), 0.0, "classpath file " + year);
            assertEquals(oldMultiplier(year), TodayValue.multiplier(year), 0.0, "multiplier " + year);
            for (BigDecimal s : sums) {
                BigDecimal old = s.multiply(BigDecimal.valueOf(oldMultiplier(year))).setScale(0, RoundingMode.HALF_UP);
                assertEquals(old, TodayValue.of(s, year), s + " in " + year);
            }
        }
    }

    @Test
    void straightLinesBetweenRecordsInFractionalYears() {
        assertEquals(100.5, pi.level("england", 1890), 1e-9, "half way 1888-1892");
        // 1 July 1890 is 181/365 of the way through the year: (2 + 181/365) / 4 of the step 100 -> 101
        double t = (2 + 181 / 365.0) / 4;
        assertEquals(100 + t, pi.level("england", d("1890-07-01"), "gbp"), 1e-9);
        assertEquals(100, pi.level("england", d("1850-06-01"), null), 0.0, "the first record holds before it");
        assertEquals(15000, pi.level("england", d("2040-06-01"), null), 0.0, "the last holds after it");
        assertEquals(1890.0, PriceIndex.fractionalYear(d("1890-01-01")), 0.0);
    }

    @Test
    void rebasingAcrossTheNewFranc() {
        // records: 21,000 old francs in 1959, 218 new francs in 1960 (one new franc = 100 old)
        assertEquals(21800, pi.level("france", d("1960-01-01"), "frf-old"), 1e-6);
        assertEquals(210, pi.level("france", d("1959-01-01"), "frf"), 1e-9);
        assertEquals(213.99, pi.level("france", d("1959-07-02"), "frf"), 0.01, "a straight line through the seam");
        // 100 old francs of 1959 buy what 1.04 new francs buy in 1960
        near("1.04", pi.value("france", new BigDecimal("100"), "frf-old", d("1959-01-01"), "frf", d("1960-01-01")));
        assertEquals(218, pi.level("france", 1960), 0.0, "own money of the day by default");
    }

    @Test
    void rebasingAcrossThePesoLey() {
        double mn1969 = pi.level("argentina", 1969);
        double ley1970 = pi.level("argentina", 1970);
        double mn1970 = pi.level("argentina", d("1970-01-01"), "ars-mn");
        assertEquals(ley1970 * 100, mn1970, 1e-6, "100 m$n = 1 peso ley");
        assertTrue(mn1970 > mn1969 && mn1970 < mn1969 * 1.2, "the series stays continuous through 1970");
        // 1,000 m$n of 1969 in pesos ley of 1970: about 11.40
        BigDecimal ley = pi.value("argentina", new BigDecimal("1000"), "ars-mn", d("1969-01-01"), "ars-ley",
                d("1970-01-01"));
        near(new BigDecimal(1000 * ley1970 / mn1969).setScale(2, RoundingMode.HALF_UP).toPlainString(), ley);
        assertTrue(ley.compareTo(BigDecimal.TEN) > 0 && ley.compareTo(new BigDecimal("12")) < 0, ley.toPlainString());
        assertTrue(pi.level("argentina", 1965) / pi.level("argentina", 1888) > 100, "m$n lost two zeros by 1965");
    }

    @Test
    void anUnstagedCountryUsesTheUkLevelThroughTheRate() {
        assertFalse(pi.has("scotland"));
        assertEquals(pi.level("england", 1965), pi.level("scotland", 1965), 0.0, "same money, same level");
        LocalDate day = d("1965-08-21");
        double uk = pi.level("england", day, null);
        assertEquals(uk * 1750, pi.level("italy", day, "itl"), 1e-6, "UK level x 1,750 lire a pound");
        double ratio = pi.level("italy", d("1966-01-01"), "itl") / pi.level("italy", d("1965-01-01"), "itl");
        assertEquals(pi.level("england", 1966) / pi.level("england", 1965), ratio, 1e-9, "a fixed parity moves nothing");
        assertTrue(Double.isNaN(pi.level("italy", day, "no-such-money")));
    }
}
