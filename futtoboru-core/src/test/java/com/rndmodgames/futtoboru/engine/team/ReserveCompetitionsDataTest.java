package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Edition;
import com.rndmodgames.futtoboru.engine.team.ReserveCompetitions.Fixture;

/** RES-03b: the edition file and the fixtures (no game needed). */
class ReserveCompetitionsDataTest {

    @Test
    void theEditionsOfASeasonLoadFromTheDataFile() {
        List<Edition> s = ReserveCompetitions.editionsOf("1891-92");
        assertEquals(3, s.size(), "Lancashire Combination, The Combination, NE Lancashire");
        Edition lc = s.stream().filter(e -> e.competition().equals("lancashire-combination")).findFirst().orElseThrow();
        assertEquals(9, lc.participants().size());
        assertTrue(lc.participants().contains("blackburn-rovers:reserves"));
        assertTrue(lc.participants().contains("hindley"));
        assertEquals(4, ReserveCompetitions.editionsOf("1892-93").size());
        assertTrue(ReserveCompetitions.editionsOf("1888-89").isEmpty(), "no reserve competition in the start season");
        assertEquals("Lancashire Combination", ReserveCompetitions.competitionName(lc));
    }

    @Test
    void namesComeFromTheIds() {
        assertEquals("Peel Bank Rovers", ReserveCompetitions.titleOf("peel-bank-rovers"));
        assertEquals("Chirk AAA", ReserveCompetitions.titleOf("chirk-aaa"));
        assertEquals("Colne and District", ReserveCompetitions.titleOf("colne-and-district"));
    }

    private static Edition edition(int teams) {
        List<String> ids = new java.util.ArrayList<>();
        for (int i = 0; i < teams; i++) {
            ids.add("t" + i);
        }
        return new Edition("e", "1891-92", "c", "E", ids);
    }

    @Test
    void aDoubleRoundRobinMeetsEveryPairHomeAndAway() {
        for (int n : new int[] { 9, 12 }) {
            Edition e = edition(n);
            List<Fixture> all = ReserveCompetitions.roundRobin(e, LocalDate.of(1891, 9, 5));
            assertEquals(n * (n - 1), all.size(), n + " teams: every ordered pair once");
            Set<String> pairs = new HashSet<>();
            for (Fixture f : all) {
                assertTrue(pairs.add(f.home() + ">" + f.away()), "no pair twice with the same ground");
                assertFalse(f.home().equals(f.away()));
            }
            for (int round = 1; round <= 2 * (n % 2 == 0 ? n - 1 : n); round++) {
                Set<String> inRound = new HashSet<>();
                for (Fixture f : all) {
                    if (f.round() == round) {
                        assertTrue(inRound.add(f.home()) && inRound.add(f.away()), "a side plays once a round");
                        assertEquals(DayOfWeek.SATURDAY, f.day().getDayOfWeek());
                    }
                }
            }
        }
    }

    @Test
    void theSeasonsFixturesNeverPutASideInTwoMatchesOnADay() {
        for (String season : new String[] { "1890-91", "1891-92", "1892-93" }) {
            List<Edition> editions = ReserveCompetitions.editionsOf(season);
            List<Fixture> all = ReserveCompetitions.schedule(null, season, editions);
            Set<String> seen = new HashSet<>();
            for (Fixture f : all) {
                assertEquals(DayOfWeek.SATURDAY, f.day().getDayOfWeek());
                assertTrue(f.day().getMonthValue() >= 9 || f.day().getMonthValue() <= 4, "inside the season: " + f.day());
                String h = f.day() + "/" + (f.home().endsWith(":reserves") ? f.home() : f.editionId() + f.home());
                String a = f.day() + "/" + (f.away().endsWith(":reserves") ? f.away() : f.editionId() + f.away());
                assertTrue(seen.add(h), season + ": " + h + " plays twice");
                assertTrue(seen.add(a), season + ": " + a + " plays twice");
            }
            int expected = 0;
            for (Edition e : editions) {
                expected += e.participants().size() * (e.participants().size() - 1);
            }
            assertEquals(expected, all.size());
        }
    }
}
