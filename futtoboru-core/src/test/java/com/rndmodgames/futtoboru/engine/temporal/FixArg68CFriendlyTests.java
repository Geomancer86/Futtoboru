package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;

/** FIX-ARG68-C ARG68-16: the friendly arranger never books an opponent met in the last 14 days. */
class FixArg68CFriendlyTests {

    private static Club club(long id) {
        Club c = new Club();
        c.setId(id);
        c.setName("Club" + id);
        c.setPlayedMatches(new ArrayList<>());
        c.setScheduledMatches(new ArrayList<>());
        return c;
    }

    @Test
    void arg6816AnOpponentMetThreeDaysAgoIsNotBooked() {
        Club a = club(1);
        Club b = club(2);
        Club c = club(3);
        Match league = new Match();
        league.setHomeClubId(1L);
        league.setAwayClubId(2L);
        league.setMatchDateTime(LocalDateTime.of(1968, 3, 13, 15, 30));
        league.setIsPlayed(true);
        a.getPlayedMatches().add(league);
        assertTrue(FriendlyReach.metRecently(a, b, LocalDate.of(1968, 3, 16)), "three days after a league match");
        assertFalse(FriendlyReach.metRecently(a, b, LocalDate.of(1968, 4, 20)), "five weeks on: free");
        assertFalse(FriendlyReach.metRecently(a, c, LocalDate.of(1968, 3, 16)), "another club");
        assertFalse(FriendlyReach.pairingAllowed(a, b, LocalDate.of(1968, 3, 16)), "the AI pairing refuses the rematch");
    }
}
