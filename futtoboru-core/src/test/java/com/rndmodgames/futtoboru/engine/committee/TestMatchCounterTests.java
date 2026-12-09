package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.training.Training;

/**
 * LG-1892g (D31): a test match is cup-typed but not a cup tie. The committee's cup-ties tally and the training
 * calendar's "next cup tie" must not count it; a real cup tie still counts.
 */
class TestMatchCounterTests {

    private static Match match(long id, boolean test, boolean played, LocalDate day) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.CUP_MATCH);
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(day.atTime(15, 0));
        m.setIsPlayed(played);
        if (played) {
            m.setHomeGoals(2);
            m.setAwayGoals(0);
        }
        m.setTestMatch(test ? Boolean.TRUE : null);
        return m;
    }

    private static Club club() {
        Club c = new Club();
        c.setId(1L);
        return c;
    }

    @Test
    void theCommitteesCupTiesTallyLeavesTheTestMatchesOut() {
        Club c = club();
        c.getPlayedMatches().add(match(10, false, true, LocalDate.of(1893, 2, 4)));
        c.getPlayedMatches().add(match(11, true, true, LocalDate.of(1893, 4, 22)));
        c.getPlayedMatches().add(match(12, true, true, LocalDate.of(1893, 4, 27))); // the replay
        int[] tally = CommitteeManager.cupTally(c, LocalDateTime.of(1892, 4, 1, 0, 0), LocalDateTime.of(1893, 5, 1, 0, 0));
        assertArrayEquals(new int[] { 1, 1 }, tally, "one cup tie played and won; the two test matches do not count");
    }

    @Test
    void theTrainingCalendarsNextCupTieIsNotATestMatch() {
        Club c = club();
        c.getScheduledMatches().add(match(20, true, false, LocalDate.of(1893, 4, 22)));
        assertNull(Training.nextCupTie(c, LocalDate.of(1893, 4, 20), 7), "a test match does not start a cup week");
        c.getScheduledMatches().add(match(21, false, false, LocalDate.of(1893, 4, 23)));
        assertNotNull(Training.nextCupTie(c, LocalDate.of(1893, 4, 20), 7), "a real cup tie does");
    }
}
