package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.Match;

/** FIX-ARG67R-D (ARG67R-01): a club with no match within a week of the day is idle; the lever is off by default. */
class IdleFriendlyTests {

    @Test
    void aClubWithAFixtureInTheWeekIsNotIdle() {
        Club club = new Club();
        club.setId(7L);
        LocalDate day = LocalDate.of(1967, 4, 15);
        assertTrue(FriendlyArranger.isIdle(club, day), "no match at all: idle");
        Match fixture = new Match();
        fixture.setId(1L);
        fixture.setMatchType(Match.LEAGUE_MATCH);
        fixture.setHomeClubId(7L);
        fixture.setAwayClubId(8L);
        fixture.setMatchDateTime(day.plusDays(FriendlyArranger.IDLE_DAYS).atTime(15, 0));
        club.getScheduledMatches().add(fixture);
        assertFalse(FriendlyArranger.isIdle(club, day), "a league match at the edge of the week");
        fixture.setMatchDateTime(day.plusDays(FriendlyArranger.IDLE_DAYS + 1).atTime(15, 0));
        assertTrue(FriendlyArranger.isIdle(club, day), "a match a week and a day away leaves the day empty");
    }

    @Test
    void theIdleChanceIsOffUnlessTheDataSetsIt() {
        assertEquals(0.0, ClubEconomy.defaults("other").getIdleFriendlyChance());
    }
}
