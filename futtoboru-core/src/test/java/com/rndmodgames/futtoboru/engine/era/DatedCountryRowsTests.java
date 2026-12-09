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
        assertFalse(EraRules.on(LocalDate.of(1980, 12, 31), "england", TableRules.MODERN_POINTS));
        assertTrue(EraRules.on(LocalDate.of(1981, 1, 1), "england", TableRules.MODERN_POINTS));
        assertTrue(EraRules.on(LocalDate.of(1990, 1, 1), "argentina", TableRules.MODERN_POINTS));
        assertFalse(EraRules.on(LocalDate.of(1990, 1, 1), "testland", TableRules.MODERN_POINTS));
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
