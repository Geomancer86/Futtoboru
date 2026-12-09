package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.season.ReElectionBallot;

/** DC-04a (D80): the era date constants are dated rows of core/era/events.json, per country. */
class DatedCountryRowsTests {

    @Test
    void modernPointsFrom1981ForTheDatedCountries() {
        assertFalse(TableRules.modern(LocalDate.of(1981, 6, 30), "football-league"));
        assertTrue(TableRules.modern(LocalDate.of(1981, 9, 1), "football-league"));
        assertFalse(TableRules.modern(LocalDate.of(1990, 1, 1), "argentine-primera-division"));
        assertFalse(TableRules.modern(LocalDate.of(1990, 1, 1), "scottish-league"));
        assertTrue(TableRules.modern(LocalDate.of(1995, 9, 1), "scottish-league"));
        assertTrue(TableRules.modern(LocalDate.of(1995, 9, 1), "argentine-primera-division"));
        assertEquals(3, TableRules.at(LocalDate.of(1981, 9, 1), "football-league").points()[0]);
        assertEquals(2, ScriptsManagerPoints.winFor(LocalDate.of(1990, 1, 1), "argentine-primera-division"));
        assertEquals(3, ScriptsManagerPoints.winFor(LocalDate.of(1981, 9, 1), "football-league"));
    }

    /** The league rules a new career gets for a competition on a day (TableRules.leagueRules, as ScriptsManager asks). */
    private static final class ScriptsManagerPoints {
        static int winFor(LocalDate day, String competition) {
            com.rndmodgames.futtoboru.data.CompetitionRules fallback = com.rndmodgames.futtoboru.data.CompetitionRules
                    .fromEra(EraRules.at(day, competition));
            return TableRules.leagueRules(day, competition, fallback).getPointsForWin();
        }
    }

    @Test
    void argentinaGoverningBodiesResolveByDate() {
        assertEquals(java.util.List.of("federacion-argentina-de-football", "argentine-association-football-league"),
                GoverningBodies.inForce("argentina", LocalDate.of(1913, 5, 1)));
        assertTrue(GoverningBodies.inForce("argentina", LocalDate.of(1920, 5, 1))
                .contains("asociacion-amateurs-de-football"));
        assertEquals("asociacion-amateurs-argentina-de-football",
                GoverningBodies.inForce("argentina", LocalDate.of(1928, 5, 1)).get(0));
        assertEquals("liga-argentina-de-football", GoverningBodies.inForce("argentina", LocalDate.of(1932, 5, 1)).get(0));
        assertEquals("asociacion-del-football-argentino",
                GoverningBodies.inForce("argentina", LocalDate.of(1935, 5, 1)).get(0));
        assertEquals("Liga Argentina de Football", GoverningBodies.name("liga-argentina-de-football"));
        assertTrue(GoverningBodies.inForce("testland", LocalDate.of(1932, 5, 1)).isEmpty());
    }

    @Test
    void ballotAndProfessionalLeagueAreCountryScoped() {
        assertFalse(ReElectionBallot.sent(1945, "england"));
        assertTrue(ReElectionBallot.sent(1946, "england"));
        assertFalse(ReElectionBallot.sent(1950, "testland"));
        assertFalse(EraRules.on(LocalDate.of(1930, 6, 1), "argentina", "league.professionalLeague"));
        assertTrue(EraRules.on(LocalDate.of(1931, 1, 1), "argentina", "league.professionalLeague"));
        assertFalse(EraRules.on(LocalDate.of(1935, 1, 1), "england", "league.professionalLeague"));
    }

    @Test
    void internationalRowsAreUnscopedAndDated() {
        assertFalse(EraRules.on(LocalDate.of(1904, 5, 20), "england", "league.fifaMembers"));
        assertTrue(EraRules.on(LocalDate.of(1904, 5, 21), "england", "league.fifaMembers"));
        assertTrue(EraRules.on(LocalDate.of(1971, 2, 15), null, "league.decimalPounds"));
        assertFalse(EraRules.on(LocalDate.of(1971, 2, 14), null, "league.decimalPounds"));
        assertTrue(EraRules.on(LocalDate.of(1970, 7, 1), "england", LawsPage.CARDS_FLAG));
    }

    @Test
    void penaltyVoteDaysComeFromRows() {
        assertEquals(LocalDate.of(1891, 3, 2), PenaltyVote.letter());
        assertEquals(LocalDate.of(1891, 3, 31), PenaltyVote.replyBy());
        assertEquals(LocalDate.of(1891, 4, 1), PenaltyVote.special());
        assertEquals(LocalDate.of(1891, 6, 2), EraRules.eventAnnounced(PenaltyVote.BOARD_ROW));
    }
}
