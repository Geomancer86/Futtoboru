package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;

/**
 * FIX-AIMONEY: Aston Villa dismissed its secretary in April 1890 with £2,139 in hand (from £1,208 at the season's
 * start): only bad money news moved the committee. Money in hand and growing now pleases it a little each week, as a
 * debt displeases it; a balance below the season's start or in the red earns nothing.
 */
class MoneyInHandTests extends BaseTest {

    private static final LocalDateTime FROM = LocalDateTime.of(1889, 11, 4, 12, 0);

    private static Club club(String balance, String start) {
        Club club = new Club();
        club.setId(41L);
        club.setClubBalance(new BigDecimal(balance));
        ClubCommittee c = new ClubCommittee();
        c.setStartBalance(new BigDecimal(start));
        c.setKeepBalancePositive(new BigDecimal(start).signum() >= 0);
        c.setConfidence(50);
        club.setCommittee(c);
        return club;
    }

    private static List<CommitteeMover> week(Club club, int[] delta) {
        List<CommitteeMover> movers = new ArrayList<>();
        delta[0] = CommitteeManager.weeklyDelta(club, null, club.getCommittee(), FROM, FROM.plusDays(7),
                new HashMap<>(), movers);
        return movers;
    }

    @Test
    void aBalanceAboveTheSeasonsStartPleasesTheCommittee() {
        int[] delta = new int[1];
        List<CommitteeMover> movers = week(club("2139", "1208"), delta);
        assertEquals(1, movers.size(), movers.toString());
        assertEquals(CommitteeMover.MONEY_IN_HAND, movers.get(0).getCause());
        assertTrue(movers.get(0).isUp());
        assertEquals(CommitteeManager.MONEY_IN_HAND_WEIGHT, delta[0]);
    }

    @Test
    void aBalanceBelowItsStartOrInTheRedEarnsNothing() {
        int[] delta = new int[1];
        assertTrue(week(club("900", "1208"), delta).isEmpty(), "spending the money down: no praise");
        assertEquals(0, delta[0]);
        assertFalse(CommitteeManager.moneyInHand(club("-20", "-50"), club("-20", "-50").getCommittee()),
                "less debt is not money in hand");
        List<CommitteeMover> red = week(club("-10", "40"), delta);
        assertFalse(red.stream().anyMatch(m -> CommitteeMover.MONEY_IN_HAND.equals(m.getCause())));
    }
}
