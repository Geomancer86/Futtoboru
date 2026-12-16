package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Result;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Season;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ARG-AI: the Argentine league in the background of another country's career (no screen, no save state). */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class ForeignLeaguesTests {

    private static final long SEED = 42L;

    @Test
    void theLeagueOpensWithItsFirstMatchDay() {
        assertTrue(ForeignLeagues.yearsOn(LocalDate.of(1893, 4, 22), SEED).isEmpty());
        assertEquals(List.of(1893), ForeignLeagues.yearsOn(LocalDate.of(1893, 4, 23), SEED));
        assertEquals(8, ForeignLeagues.yearsOn(LocalDate.of(1900, 12, 31), SEED).size());
        assertEquals(13, ForeignLeagues.yearsOn(LocalDate.of(1905, 12, 31), SEED).size());
    }

    @Test
    void theTableUpdatesThroughTheYearAndLomasWinTheFirstSeason() {
        Season s = ForeignLeagues.season(SEED, 1893);
        assertFalse(s.generated());
        assertEquals("lomas-athletic", s.champion());
        // after the first match day: two results, the winners on 2 points
        List<ForeignLeagues.Row> day1 = ForeignLeagues.tableOn(s, LocalDate.of(1893, 4, 23));
        assertEquals(2, ForeignLeagues.playedOn(s, LocalDate.of(1893, 4, 23)).size());
        assertEquals(2, day1.get(0).points());
        assertFalse(ForeignLeagues.over(s, LocalDate.of(1893, 6, 1)));
        // once it is over, the printed table (Lomas 15 points)
        assertTrue(ForeignLeagues.over(s, LocalDate.of(1893, 12, 31)));
        ForeignLeagues.Row top = ForeignLeagues.tableOn(s, LocalDate.of(1893, 12, 31)).get(0);
        assertEquals("lomas-athletic", top.club());
        assertEquals(15, top.points());
    }

    @Test
    void thePlayOffOfAYearOfEqualPointsIsNotInTheTable() {
        Season s1898 = ForeignLeagues.season(SEED, 1898);
        assertFalse(s1898.playoffs().isEmpty());
        int played = ForeignLeagues.table(s1898.clubs(), s1898.results(), LocalDate.of(1898, 12, 31)).stream()
                .mapToInt(r -> r.played()).sum();
        assertEquals(s1898.results().size() * 2, played);
        assertEquals("lomas-athletic", s1898.champion());
        assertEquals("belgrano-athletic-club", ForeignLeagues.season(SEED, 1899).champion());
    }

    @Test
    void from1967TheSameClubsPlaySimulatedSeasonsBySeed() {
        Season real = ForeignLeagues.season(SEED, 1966);
        Season a = ForeignLeagues.season(SEED, 1967);
        assertTrue(a.generated());
        // C2-18d, ER66-06c: the 1966 link of argentina-afa takes Primera B's first two up (Union and Deportivo Espanol
        // went up; the game's table order picks the second: placeholder), nobody goes down
        assertEquals(real.clubs(), a.clubs().subList(0, real.clubs().size()));
        assertEquals(List.of("club-atletico-union-santa-fe", "argentino-de-quilmes"),
                a.clubs().subList(real.clubs().size(), a.clubs().size()));
        int n = a.clubs().size();
        assertEquals(n * (n - 1), a.results().size());
        Set<String> pairs = new HashSet<>();
        for (Result r : a.results()) {
            assertTrue(pairs.add(r.home() + ">" + r.away()), "each ordered pair once");
            // ER66-06: the 1967 Metropolitano plays twice a week (Sunday, Wednesday) from March, inside the year
            assertTrue(r.date().getDayOfWeek() == DayOfWeek.SUNDAY || r.date().getDayOfWeek() == DayOfWeek.WEDNESDAY);
            assertEquals(1967, r.date().getYear(), "the Metropolitano ends before the Nacional");
        }
        assertEquals(LocalDate.of(1967, 3, 5), a.opening());
        // same seed, same season; another seed, another one
        assertEquals(a.results(), ForeignLeagues.season(SEED, 1967).results());
        boolean differs = false;
        for (long other = 1; other < 6 && !differs; other++) {
            differs = !a.results().equals(ForeignLeagues.season(other, 1967).results());
        }
        assertTrue(differs);
        // it keeps going
        assertTrue(ForeignLeagues.season(SEED, 1968).generated());
        // ER66-06c: after 1967 two go down and two come up (the printed counts): 22 again, 20 of them stay
        List<String> y68 = ForeignLeagues.season(SEED, 1968).clubs();
        assertEquals(a.clubs().size(), y68.size());
        assertEquals(a.clubs().size() - 2, a.clubs().stream().filter(y68::contains).count());
        assertNotNull(ForeignLeagues.season(SEED, 1968).champion());
    }

    @Test
    void theResearchedSeasons1901To1966AreRealAndAlumniWinThem() {
        // re-pin: research staged Argentina 1931-1966 (R-850..R-883, RP-08), so the real seasons now run to 1966
        assertEquals(1966, ForeignLeagues.lastRealYear());
        for (int y = 1901; y <= 1966; y++) {
            Season s = ForeignLeagues.season(SEED, y);
            assertFalse(s.generated(), "year " + y);
            assertFalse(s.results().isEmpty(), "year " + y);
        }
        assertEquals("buenos-aires-english-high-school", ForeignLeagues.season(SEED, 1901).champion());
        assertEquals("belgrano-athletic-club", ForeignLeagues.season(SEED, 1904).champion());
        assertTrue(ForeignLeagues.season(SEED, 1967).generated());
    }

    @Test
    void aClubShowsTheNameItBoreThatSeason() {
        String id = "buenos-aires-english-high-school";
        assertEquals("Buenos Aires English High School", ForeignLeagues.clubName(id, 1893));
        assertEquals("English High School Athletic Club", ForeignLeagues.clubName(id, 1900));
        assertEquals("Alumni Athletic Club", ForeignLeagues.clubName(id, 1901));
        assertEquals("Alumni Athletic Club", ForeignLeagues.clubName(id, 1905));
        assertEquals("Lomas Athletic", ForeignLeagues.clubName("lomas-athletic", 1901));
    }

    @Test
    void thePaperHasTheWeeksResultsAndTheChampions() {
        java.util.function.Function<String, String> text = key -> switch (key) {
        case "foreign_argentina_name" -> "Argentine";
        case "paper_abroad_row" -> "{0}: {1} {2}-{3} {4}";
        case "paper_abroad_sim" -> " (simulated)";
        default -> "{0} champions {1} {2}";
        };
        List<String> week = ForeignLeagues.weekLines(SEED, LocalDate.of(1893, 4, 17), LocalDate.of(1893, 4, 24), text);
        assertEquals(2, week.size());
        assertTrue(week.contains("Argentine: Flores Athletic 2-4 Quilmes Club"), week.toString());
        assertTrue(ForeignLeagues.weekLines(SEED, LocalDate.of(1893, 4, 24), LocalDate.of(1893, 4, 27), text).isEmpty());
        // the week its first season ended names the champions
        LocalDate end = ForeignLeagues.season(SEED, 1893).closing();
        List<String> last = ForeignLeagues.weekLines(SEED, end.minusDays(6), end.plusDays(1), text); // [from, to)
        assertTrue(last.get(last.size() - 1).startsWith("Lomas Athletic champions"), last.toString());
        // a simulated season's lines say so
        Season sim = ForeignLeagues.season(SEED, 1967);
        List<String> simWeek = ForeignLeagues.weekLines(SEED, sim.opening(), sim.opening().plusDays(1), text);
        assertFalse(simWeek.isEmpty());
        assertTrue(simWeek.get(0).endsWith("(simulated)"));
        assertNull(ForeignLeagues.endedBetween(SEED, LocalDate.of(1893, 4, 1), LocalDate.of(1893, 4, 30)));
    }

    @Test
    void onlyACareerWithoutTheLeagueShowsIt() {
        SaveGame game = new SaveGame();
        assertFalse(ForeignLeagues.runs(game), "no date");
        game.setGameDate(LocalDate.of(1892, 12, 31).atTime(9, 0));
        assertFalse(ForeignLeagues.runs(game), "before 1893");
        game.setGameDate(LocalDate.of(1893, 6, 1).atTime(9, 0));
        assertTrue(ForeignLeagues.runs(game));
    }

    @Test
    void thePapersWeekRunsFromLastMondayUpToButNotIncludingThisMonday() {
        // the same window as WeeklyPaper's other sections: a match on the paper's own Monday goes in next week's paper
        Season s = ForeignLeagues.season(SEED, 1893);
        ForeignLeagues.Result first = s.matches().get(0);
        LocalDate day = first.date();
        assertTrue(ForeignLeagues.between(SEED, day, day.plusDays(7)).contains(first), "its own Monday opens the week");
        assertFalse(ForeignLeagues.between(SEED, day.minusDays(7), day).contains(first), "not in the paper of that Monday");
    }

    @Test
    void theDigestNacionalReadsTheQualificationRows() {
        // ARG67-06: 12 of the Metropolitano (6 of each of 2 zones) + the 4 interior clubs the 1967 row names, by data id
        Season metro = ForeignLeagues.season(SEED, 1967);
        Season nac = ForeignLeagues.editions("argentine-primera-division", SEED, 1967).get(1).season();
        assertEquals(16, nac.clubs().size());
        List<String> interior = List.of("club-atletico-central-cordoba-santiago-del-estero", "chaco-for-ever",
                "san-lorenzo-mar-del-plata-1965", "club-atletico-san-martin-mendoza");
        assertTrue(nac.clubs().containsAll(interior));
        assertEquals(12, nac.clubs().stream().filter(metro.clubs()::contains).count());
        assertEquals(nac.results(), ForeignLeagues.editions("argentine-primera-division", SEED, 1967).get(1).season().results());
        assertEquals(16 * 15 / 2, nac.results().size());
    }
}
