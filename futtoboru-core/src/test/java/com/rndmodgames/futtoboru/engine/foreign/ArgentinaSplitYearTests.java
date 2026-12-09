package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/**
 * ER66-06 (Q-ER66-7): from 1967 the AI-only Argentine league plays two competitions a year, the Metropolitano and the
 * Nacional, each with its own table and champion; 1966 stays one league; the background rolls 1966 to 1968.
 */
class ArgentinaSplitYearTests {

    private static final long SEED = 1965L;
    private static final String A = ForeignLeagues.ARGENTINA;

    /** ARG67-01: the split block of the manifest gives the openings the Java tables held (Sundays on or after the day). */
    @Test
    void splitOpeningsComeFromTheManifest() {
        ForeignLeagues.Split s = ForeignLeagues.split(A, 1967);
        assertEquals(16, s.secondClubs());
        int[][] metro = { { 1967, 3, 3 }, { 1968, 3, 1 }, { 1969, 2, 21 }, { 1970, 3, 20 }, { 1971, 3, 5 }, { 1972, 2, 25 },
                { 1973, 3, 3 } };
        int[][] nac = { { 1967, 9, 8 }, { 1968, 9, 6 }, { 1969, 9, 5 }, { 1970, 9, 4 }, { 1971, 10, 8 }, { 1972, 10, 13 },
                { 1973, 9, 8 } };
        for (int[] m : metro) {
            assertEquals(LocalDate.of(m[0], m[1], m[2]).with(java.time.temporal.TemporalAdjusters.nextOrSame(
                    java.time.DayOfWeek.SUNDAY)), s.firstOpening(m[0]));
        }
        for (int[] m : nac) {
            assertEquals(LocalDate.of(m[0], m[1], m[2]).with(java.time.temporal.TemporalAdjusters.nextOrSame(
                    java.time.DayOfWeek.SUNDAY)), s.secondOpening(m[0]));
        }
    }

    @Test
    void nineteenSixtySixIsOneLeague() {
        assertNull(ForeignLeagues.split(A, 1966));
        List<ForeignLeagues.Edition> eds = ForeignLeagues.editions(A, SEED, 1966);
        assertEquals(1, eds.size());
        assertEquals(A, eds.get(0).competition());
    }

    @Test
    void nineteenSixtySevenCrownsTwoChampions() {
        List<ForeignLeagues.Edition> eds = ForeignLeagues.editions(A, SEED, 1967);
        assertEquals(2, eds.size());
        ForeignLeagues.Edition metro = eds.get(0);
        ForeignLeagues.Edition nacional = eds.get(1);
        assertEquals("argentine-metropolitano", metro.competition());
        assertEquals("argentine-nacional", nacional.competition());
        assertNotNull(metro.champion(), "Metropolitano champion");
        assertNotNull(nacional.champion(), "Nacional champion");
        assertTrue(metro.season().generated() && nacional.season().generated(), "simulated, never read (D17)");

        assertEquals(16, nacional.season().clubs().size(), "16 clubs in the Nacional");
        assertEquals(16 * 15 / 2, nacional.season().results().size(), "one round, all against all");
        assertTrue(nacional.season().clubs().stream().filter(metro.season().clubs()::contains).count() >= 12,
                "the Nacional's 12 direct places from the year's league (the rest are the Regional's winners, ARG67-06)");

        assertEquals(LocalDate.of(1967, 3, 5), metro.season().opening(), "first Sunday on or after 3 March");
        assertEquals(LocalDate.of(1967, 9, 10), nacional.season().opening(), "first Sunday on or after 8 September");
        assertTrue(metro.season().closing().isBefore(nacional.season().opening()), "the Metropolitano ends first");
        assertEquals(1967, nacional.season().closing().getYear(), "the Nacional ends in the year");
        assertTrue(metro.season() == ForeignLeagues.season(A, SEED, 1967), "the year's season is the Metropolitano");
        // every club plays every other once in the Nacional
        Set<String> pairs = new HashSet<>();
        for (ForeignLeagues.Result r : nacional.season().results()) {
            String key = r.home().compareTo(r.away()) < 0 ? r.home() + "|" + r.away() : r.away() + "|" + r.home();
            assertTrue(pairs.add(key), "pair once: " + key);
        }
    }

    @Test
    void sameSeedSameNacional() {
        String c1 = ForeignLeagues.editions(A, 77L, 1968).get(1).champion();
        ForeignLeagues.useManifest(null); // drop the cache: rebuilt from the seed alone
        String c2 = ForeignLeagues.editions(A, 77L, 1968).get(1).champion();
        assertEquals(c1, c2);
    }

    @Test
    void theBackgroundRollsFrom1966To1968() {
        List<String> lines = new ArrayList<>();
        int nationalChampions = 0;
        for (LocalDate d = LocalDate.of(1966, 1, 2); d.isBefore(LocalDate.of(1969, 1, 1)); d = d.plusWeeks(1)) {
            List<String> week = ForeignLeagues.weekLines(List.of(A), SEED, d, d.plusWeeks(1), k -> k + "{0}|{1}|{2}");
            for (String l : week) {
                if (l.startsWith("paper_abroad_champions")) {
                    nationalChampions++;
                }
            }
            lines.addAll(week);
        }
        assertFalse(lines.isEmpty());
        // 1966 one champion, 1967 and 1968 two each
        assertEquals(5, nationalChampions, "champions lines 1966-68");
        for (int y = 1967; y <= 1968; y++) {
            for (ForeignLeagues.Edition e : ForeignLeagues.editions(A, SEED, y)) {
                assertNotNull(e.champion(), e.competition() + " " + y);
            }
        }
    }

    @Test
    void bothCompetitionsAreDataRecords() throws IOException {
        String json;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("gamedata/season-1893/competitions.json")) {
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(json.contains("\"id\": \"argentine-metropolitano\""));
        assertTrue(json.contains("\"id\": \"argentine-nacional\""));
    }
}
