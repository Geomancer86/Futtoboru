package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Result;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Row;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Season;

/**
 * W65-08 (D73): generated seasons take their calendar, opening, points and tie-break from the manifest, and AM/SJ
 * seasons are keyed by their start year, so a 1965 world runs a 1965-66 league beside a 1966 calendar-year one.
 */
class ForeignLeagueCalendarTests {

    private static final long SEED = 1965L;
    private static final String AM = "am-league";
    private static final String SJ = "sj-league";
    private static final String CY = "cy-league";
    private static final String THREE = "three-league";
    private static final Function<String, String> TEXT = key -> switch (key) {
    case "paper_abroad_row" -> "{0}: {1} {2}-{3} {4}";
    case "paper_abroad_champions" -> "{0} champions of {1} {2}";
    case "paper_abroad_sim" -> " (sim)";
    default -> key;
    };

    @BeforeEach
    void testManifest() {
        ForeignLeagues.useManifest(ForeignLeagueManifest.load("foreign-test/calendars.json"));
    }

    @AfterEach
    void gameManifest() {
        ForeignLeagues.useManifest(null);
    }

    @Test
    void manifestReadsRulesAndCalendarDefaults() {
        ForeignLeagueManifest.Rules am = ForeignLeagues.entry(AM).rules();
        assertEquals(new ForeignLeagueManifest.Rules(8, 20, DayOfWeek.SUNDAY, 2, 1, ForeignLeagueManifest.Rules.GOAL_AVERAGE), am);
        ForeignLeagueManifest.Rules sj = ForeignLeagues.entry(SJ).rules();
        assertEquals(new ForeignLeagueManifest.Rules(9, 5, DayOfWeek.SATURDAY, 2, 1, ForeignLeagueManifest.Rules.GOAL_DIFFERENCE), sj);
        assertEquals(ForeignLeagueManifest.Rules.defaults("CY"), ForeignLeagues.entry(CY).rules(), "ARG-AI's rule");
        assertEquals("CY", ForeignLeagues.entry(THREE).calendar(), "no calendar: the country's (soviet-union, CY)");
        assertEquals(3, ForeignLeagues.entry(THREE).rules().pointsWin());
        assertEquals("1965-66", ForeignLeagues.entry(AM).seasonLabel(1965));
        assertEquals("1999-00", ForeignLeagues.entry(SJ).seasonLabel(1999));
        assertEquals("1966", ForeignLeagues.entry(CY).seasonLabel(1966));
    }

    @Test
    void amSeasonOpensInAugustOfItsStartYear() {
        Season s = ForeignLeagues.season(AM, SEED, 1965);
        assertTrue(s.generated());
        assertEquals(LocalDate.of(1965, 8, 22), s.opening(), "the Sunday on or after 20 August");
        assertEquals(DayOfWeek.SUNDAY, s.results().get(s.results().size() - 1).date().getDayOfWeek());
        assertPoints(s, 2);
        assertOrdered(s.finalRows(), false);
    }

    @Test
    void sjSeasonOpensOnItsOwnRuleAndSplitsOnGoalDifference() {
        Season s = ForeignLeagues.season(SJ, SEED, 1965);
        assertEquals(LocalDate.of(1965, 9, 11), s.opening(), "the Saturday on or after 5 September");
        for (Result r : s.results()) {
            assertEquals(DayOfWeek.SATURDAY, r.date().getDayOfWeek());
        }
        assertPoints(s, 2);
        assertOrdered(s.finalRows(), true);
    }

    @Test
    void cySeasonKeepsArgentinasRuleAndThreePointsComeFromTheManifest() {
        assertEquals(LocalDate.of(1966, 4, 24), ForeignLeagues.season(CY, SEED, 1966).opening(), "Sunday on or after 23 April");
        assertPoints(ForeignLeagues.season(THREE, SEED, 1966), 3);
    }

    @Test
    void aSeasonIsKeyedByItsStartYear() {
        LocalDate may1966 = LocalDate.of(1966, 5, 1);
        assertEquals(List.of(1964, 1965), ForeignLeagues.yearsOn(AM, may1966, SEED), "1965-66 is on, 1966-67 not yet");
        assertEquals(List.of(1964, 1965, 1966), ForeignLeagues.yearsOn(CY, may1966, SEED), "1966 has opened");
        assertFalse(ForeignLeagues.yearsOn(AM, LocalDate.of(1965, 8, 21), SEED).contains(1965));
        assertTrue(ForeignLeagues.yearsOn(AM, LocalDate.of(1965, 8, 22), SEED).contains(1965));
    }

    @Test
    void springMatchesBelongToTheSeasonThatStartedTheAutumnBefore() {
        // the real 1964-65 season's March 1965 matches: not the (generated) 1965-66 season's
        List<String> lines = ForeignLeagues.weekLines(List.of(AM), SEED, LocalDate.of(1965, 3, 8),
                LocalDate.of(1965, 3, 15), TEXT);
        assertEquals(2, lines.size(), lines.toString());
        for (String l : lines) {
            assertFalse(l.endsWith("(sim)"), l);
        }
        List<String> end = ForeignLeagues.weekLines(List.of(AM), SEED, LocalDate.of(1965, 3, 15),
                LocalDate.of(1965, 3, 22), TEXT);
        assertEquals("Cal Alpha champions of foreign_england_name 1964-65", end.get(end.size() - 1));
    }

    @Test
    void tableTieBreakFollowsTheRules() {
        List<String> clubs = List.of("a", "b", "c");
        LocalDate d = LocalDate.of(1965, 9, 1);
        List<Result> results = List.of(new Result(d, "a", "c", 1, 0), new Result(d.plusDays(7), "b", "c", 5, 3));
        // a: 1-0 (average infinite, difference +1); b: 5-3 (average 1.67, difference +2)
        List<Row> average = ForeignLeagues.table(clubs, results, LocalDate.MAX, ForeignLeagues.entry(AM).rules());
        List<Row> difference = ForeignLeagues.table(clubs, results, LocalDate.MAX, ForeignLeagues.entry(SJ).rules());
        assertEquals("a", average.get(0).club());
        assertEquals("b", difference.get(0).club());
        assertEquals(2, difference.get(0).points(), "2 points a win");
        assertEquals(average, ForeignLeagues.table(clubs, results, LocalDate.MAX), "the old table is goal average");
        List<Row> three = ForeignLeagues.table(clubs, results, LocalDate.MAX, ForeignLeagues.entry(THREE).rules());
        assertEquals(3, three.get(0).points());
    }

    private static void assertPoints(Season s, int win) {
        assertFalse(s.finalRows().isEmpty());
        for (Row r : s.finalRows()) {
            assertEquals(win * r.won() + r.drawn(), r.points(), r.toString());
        }
    }

    private static void assertOrdered(List<Row> rows, boolean goalDifference) {
        for (int i = 1; i < rows.size(); i++) {
            Row a = rows.get(i - 1);
            Row b = rows.get(i);
            assertTrue(a.points() >= b.points());
            if (a.points() == b.points()) {
                double ka = goalDifference ? a.goalsFor() - a.goalsAgainst() : ratio(a);
                double kb = goalDifference ? b.goalsFor() - b.goalsAgainst() : ratio(b);
                assertTrue(ka >= kb, rows.toString());
            }
        }
    }

    private static double ratio(Row r) {
        return r.goalsAgainst() == 0 ? r.goalsFor() * 1000.0 : (double) r.goalsFor() / r.goalsAgainst();
    }
}
