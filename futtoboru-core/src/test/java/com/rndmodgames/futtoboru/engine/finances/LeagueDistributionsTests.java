package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/** ECO-13: the League's pools (1959-60 on) and TV (1964-65 on) money, equal shares to every member club. */
class LeagueDistributionsTests {

    private static final LocalDateTime END = LocalDateTime.of(1965, 5, 1, 12, 0);

    private static League league(String id, int clubs) {
        League l = new League();
        l.setDataId(id);
        List<Club> list = new ArrayList<>();
        for (int i = 0; i < clubs; i++) {
            Club c = new Club();
            c.setId((long) (i + 1));
            c.setClubBalance(new BigDecimal("1000"));
            list.add(c);
        }
        l.setLeagueClubs(list);
        return l;
    }

    @Test
    void nothingBefore1959() {
        League l = league("football-league", 22);
        List<LeagueDistributions.Payment> paid = LeagueDistributions.pay(l, 1958, END,
                LeagueDistributions.defaults());
        assertTrue(paid.isEmpty());
        for (Club c : l.getLeagueClubs()) {
            assertEquals(0, new BigDecimal("1000").compareTo(c.getClubBalance()));
            assertTrue(c.getExpensesHistory().isEmpty());
        }
        assertTrue(LeagueDistributions.pay(league("football-league", 12), 1888, END,
                LeagueDistributions.defaults()).isEmpty());
    }

    @Test
    void poolsFrom1959InEqualShares() {
        League l = league("football-league-second", 22);
        List<LeagueDistributions.Payment> paid = LeagueDistributions.pay(l, 1959, END,
                LeagueDistributions.defaults());
        assertEquals(22, paid.size(), "every member club, AI ones too");
        BigDecimal share = new BigDecimal("245000").divide(new BigDecimal("92"), 2, java.math.RoundingMode.HALF_UP);
        for (Club c : l.getLeagueClubs()) {
            assertEquals(0, new BigDecimal("1000").add(share).compareTo(c.getClubBalance()));
        }
        assertTrue(paid.stream().allMatch(p -> LeagueDistributions.POOLS.equals(p.distribution().kind())),
                "no TV money before 1964-65");
    }

    @Test
    void tvFrom1964AddsItsShare() {
        assertEquals(1, LeagueDistributions.inForce(LeagueDistributions.defaults(), "football-league", 1963).size());
        List<LeagueDistributions.Distribution> d = LeagueDistributions.inForce(LeagueDistributions.defaults(),
                "football-league", 1964);
        assertEquals(2, d.size());
        assertTrue(d.stream().anyMatch(x -> LeagueDistributions.TV.equals(x.kind())));
        // a record holds until a later one: 1970 still pays both
        assertEquals(2, LeagueDistributions.inForce(LeagueDistributions.defaults(), "football-league", 1970).size());
        // Scotland: pools only
        assertEquals(1, LeagueDistributions.inForce(LeagueDistributions.defaults(), "scottish-league", 1965).size());
    }

    @Test
    void bookedAsIncomeRecordInBookMoney() {
        League l = league("football-league", 2);
        Club c = l.getLeagueClubs().get(0);
        LeagueDistributions.pay(l, 1964, END, LeagueDistributions.defaults());
        BigDecimal pools = new BigDecimal("2663.04");
        BigDecimal tv = new BigDecimal("54.35");
        BigDecimal sum = pools.add(tv);
        assertEquals(0, sum.compareTo(c.getSeasonIncome()));
        assertEquals(0, sum.compareTo(c.getMonthIncome()));
        assertEquals(0, new BigDecimal("1000").add(sum).compareTo(c.getClubBalance()));
        assertEquals(2, c.getExpensesHistory().size());
        for (ClubExpenses e : c.getExpensesHistory()) {
            assertEquals(LeagueDistributions.TAG, e.getTag());
            assertTrue(e.getOtherIncome().signum() > 0);
        }
    }

    @Test
    void equalShareFallsBackToClubsFoundWithoutMembers() {
        LeagueDistributions.Distribution d = new LeagueDistributions.Distribution("x", "b", "pools", 1959,
                new BigDecimal("1000"), 0, List.of("b"));
        assertEquals(0, new BigDecimal("100.00").compareTo(d.share(10)));
    }

    @Test
    void letterOnlyForThePlayersClubWithWhyLine() throws java.io.IOException {
        League l = league("football-league", 3);
        List<LeagueDistributions.Payment> paid = LeagueDistributions.pay(l, 1964, END,
                LeagueDistributions.defaults());
        Club own = l.getLeagueClubs().get(1);
        Message m = LeagueDistributions.letter(own, paid, "1964-65", END,
                (key, args) -> key + ":" + (args.length > 0 ? args[0] : ""));
        assertNotNull(m);
        assertTrue(m.getPlainTextMessage().contains("league_dist_why_pools"));
        assertTrue(m.getPlainTextMessage().contains("league_dist_why_tv"));
        assertTrue(m.getTitle().contains("1964-65"));
        assertNull(LeagueDistributions.letter(new Club(), paid, "1964-65", END, (k, a) -> k));
        for (String key : List.of("league_dist_title", "league_dist_line_pools", "league_dist_why_pools",
                "league_dist_line_tv", "league_dist_why_tv", "league_dist_total")) {
            LanguageBundleKeysTest.assertKeyInAllBundles(key);
        }
    }
}
