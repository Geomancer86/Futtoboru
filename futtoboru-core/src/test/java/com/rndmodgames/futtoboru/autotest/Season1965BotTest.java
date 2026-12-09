package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * PLAY65-01: the whole 1965-66 season of a Liverpool career (seed 1965, {@link Career1965}) from 1 April 1965 to the
 * 1 June 1966 rollover, every day checked as in {@link Play1965SliceTest}: no exception or stall, every dated
 * fixture played, the tables adding up, the cups finished, and the rollover gives each league its next edition.
 * Jenkins nightly only (a season of 129 League clubs): never run locally (CLAUDE.md, tests rule 3).
 */
@Tag("slow")
class Season1965BotTest extends BaseTest {

    static final LocalDate ROLLOVER = LocalDate.of(1966, 6, 1);
    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start();
        run.playTo(ROLLOVER);
        System.out.println(run.report());
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void theSeasonRunsToTheRolloverWithoutAnExceptionOrAStall() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(ROLLOVER.plusDays(1), run.today());
    }

    @Test
    void everyDatedFixtureIsPlayed() {
        assertEquals(List.of(), run.unplayedLeagueFixtures(ROLLOVER));
    }

    @Test
    void theCupsReachTheirFinals() {
        for (String cup : List.of("fa-charity-shield", "football-league-cup", "fa-cup", "scottish-league-cup",
                "scottish-cup")) {
            assertTrue(run.played(cup) > 0, cup + ": " + run.playedByCompetition.get(cup));
        }
    }

    @Test
    void everyLeagueHasItsNextEditionAfterTheRollover() {
        List<String> stale = new ArrayList<>();
        for (League league : Leagues.all(run.game)) {
            if (league.getLeagueClubs() == null || league.getLeagueClubs().isEmpty() || league.getEditions().isEmpty()) {
                continue;
            }
            CompetitionEdition last = league.getEditions().get(league.getEditions().size() - 1);
            if (last.getStartDate() == null || last.getStartDate().toLocalDate().isBefore(LocalDate.of(1966, 1, 1))) {
                stale.add(league.getName() + " " + last.getDataId() + " " + last.getStartDate());
            }
        }
        assertEquals(List.of(), stale, "1966-67 editions");
    }

    @Test
    void aiClubsMoveInTheMarket() {
        assertFalse(run.aiContractMoves().isEmpty(), "AI clubs sign men and renew (D31)");
    }
}
