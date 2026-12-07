package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * LONG-65 (D79 gate): England 1965-66 and 1966-67 in one career (Liverpool, England and Scotland), day by day from
 * 1 April 1965 through the 1967 rollover. Prints one LONG65 report line. Jenkins nightly only
 * ({@code Jenkinsfile.long}): never run locally.
 */
@Tag("slow")
class Season1965TwoSeasonBotTest extends BaseTest {

    static final LocalDate ROLLOVER = LocalDate.of(1967, 6, 1);
    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start("1965-66", "england", "liverpool", List.of("england", "scotland"), false);
        run.playTo(ROLLOVER);
        System.out.println(run.longReport("Season1965TwoSeasonBot"));
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void twoSeasonsRunToThe1967RolloverWithoutAnExceptionOrAStall() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(ROLLOVER.plusDays(1), run.today());
    }

    @Test
    void theLeagueResultsArePlausibleAndEveryDatedFixtureIsPlayed() {
        double goals = run.leagueGoalsPerGame();
        assertTrue(goals > 1.5 && goals < 5.0, "goals per game " + goals);
        assertFalse(run.finalTables().isEmpty(), "the leagues finished their tables");
        assertEquals(List.of(), run.unplayedLeagueFixtures(ROLLOVER));
    }

    @Test
    void theFaCupWasPlayedInTheFirstSeasonToo() {
        assertTrue(run.played("fa-cup") > 0, String.valueOf(run.playedByCompetition.get("fa-cup")));
        assertTrue(run.firstPlayed.get("fa-cup").isBefore(LocalDate.of(1966, 12, 1)), "the 1965-66 cup");
    }

    /**
     * FIX-ROLL-TABLE (D31): the First Division's 1966-67 season finishes with its own final table and champion (a
     * league game re-fixed for an April continental tie went to September 1967, so the table never completed and
     * the report showed 1965-66's table again).
     */
    @Test
    void theFirstDivisionFinished1966_67WithItsOwnTableAndChampion() {
        League fl = Leagues.topOf(run.game, Leagues.ENGLAND_FL);
        CompetitionEdition first = Career1965.edition(fl, 1965);
        CompetitionEdition second = Career1965.edition(fl, 1966);
        assertNotNull(second, "the 1966-67 edition");
        assertFalse(second.getFinalStandings().isEmpty(), "the 1966-67 First Division has a final table");
        assertEquals(second.getFinalStandings().get(0).getClubId(), second.getChampionsId(), "its champion is recorded");
        assertNotEquals(rows(first.getFinalStandings()), rows(second.getFinalStandings()), "a new season's table");
    }

    private static List<String> rows(List<LeagueStandingRow> table) {
        return table.stream().map(r -> r.getClubId() + ":" + r.getPoints()).toList();
    }
}
