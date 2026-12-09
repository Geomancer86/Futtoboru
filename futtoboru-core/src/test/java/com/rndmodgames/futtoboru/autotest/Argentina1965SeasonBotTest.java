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
 * LONG-65 (D79 gate): an Argentine 1965 career as Boca Juniors (the Argentine pack alone, the 1965 calendar-year
 * season) played day by day from its start through the 1966 rollover, with {@link Career1965}'s per-day checks.
 * Prints one LONG65 report line. Jenkins nightly only ({@code Jenkinsfile.long}): never run locally.
 */
@Tag("slow")
class Argentina1965SeasonBotTest extends BaseTest {

    static final LocalDate ROLLOVER = LocalDate.of(1966, 1, 31);
    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false);
        run.playTo(ROLLOVER);
        System.out.println(run.longReport("Argentina1965SeasonBot"));
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void theCalendarYearRunsThroughTheRolloverWithoutAnExceptionOrAStall() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(ROLLOVER.plusDays(1), run.today());
    }

    @Test
    void theLeagueResultsArePlausible() {
        assertFalse(run.playedByCompetition.isEmpty(), "matches were played");
        double goals = run.leagueGoalsPerGame();
        assertTrue(goals > 1.5 && goals < 5.0, "goals per game " + goals);
        assertFalse(run.finalTables().isEmpty(), "at least one league finished its table");
    }

    @Test
    void everyDatedFixtureIsPlayed() {
        assertEquals(List.of(), run.unplayedLeagueFixtures(ROLLOVER));
    }
}
