package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;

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
}
