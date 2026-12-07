package com.rndmodgames.futtoboru.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

/** ECO65-PH2: a club's own members' money (squad {@code subscriptions}) replaces its standing's one figure. */
class ClubEconomyForClubTests {

    private static ClubEconomy league() {
        ClubEconomy e = new ClubEconomy();
        e.setStanding("league");
        e.setSubscriptions(BigDecimal.valueOf(500));
        e.setLeagueAdmissionPence(48);
        e.setFriendlyGuarantee(500);
        e.setAdmissionSteps(new double[] { 30, 36, 48 });
        return e;
    }

    @Test
    void aClubWithoutItsOwnFigureReadsTheRow() {
        ClubEconomy row = league();
        assertSame(row, row.forClub(new Club()));
        assertSame(row, row.forClub(null));
    }

    @Test
    void aClubWithItsOwnFigureReadsItAndTheRowStays() {
        ClubEconomy row = league();
        Club everton = new Club();
        everton.setSubscriptions(BigDecimal.valueOf(78572));
        ClubEconomy mine = row.forClub(everton);
        assertNotSame(row, mine);
        assertEquals(0, BigDecimal.valueOf(78572).compareTo(mine.getSubscriptions()));
        assertEquals(0, BigDecimal.valueOf(500).compareTo(row.getSubscriptions()));
        assertEquals(48, mine.getLeagueAdmissionPence());
        assertEquals(500, mine.getFriendlyGuarantee());
        assertEquals(3, mine.getAdmissionSteps().length);
        assertEquals(0, new BigDecimal("1511.00").compareTo(mine.weeklySubscriptions()));
    }
}
