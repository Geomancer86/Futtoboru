package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.finances.Budget;

/** FIX-APRIL-WINDOW: an April day of the running season is not the close season of the next one. */
class AprilWindowTests {

    @Test
    void theOpeningOfAnAprilDayIsTheRunningSeasonsNotTheNext() {
        LocalDate opening1888 = SeasonCalendar.forSeason(1888).leagueOpening();
        LocalDate opening1889 = SeasonCalendar.forSeason(1889).leagueOpening();
        assertEquals(opening1888, CommitteeManager.openingOfPlayedSeason(LocalDateTime.of(1889, 4, 20, 15, 0)));
        assertEquals(opening1889, CommitteeManager.openingOfPlayedSeason(LocalDateTime.of(1889, 5, 2, 15, 0)));
    }

    @Test
    void anAprilOverdraftCountsInFullButJuneIsStillTheCloseSeason() {
        Club club = new Club("Preston");
        Budget b = new Budget();
        b.setFacilityLimit(BigDecimal.valueOf(1000));
        club.setBudget(b);
        club.setClubBalance(BigDecimal.valueOf(-600)); // debt level 2: weight 1 in season, 0 in the close season
        ClubCommittee c = new ClubCommittee();
        c.setKeepBalancePositive(true);
        assertEquals(1, CommitteeManager.balanceWeight(club, c, LocalDateTime.of(1889, 4, 20, 12, 0)),
                "April is still the season");
        assertEquals(0, CommitteeManager.balanceWeight(club, c, LocalDateTime.of(1889, 6, 20, 12, 0)),
                "June is the close season");
    }
}
