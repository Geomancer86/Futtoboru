package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;

/** FU-LEVYTAG: the levy share has its own ledger tag; the pools/TV forecast leaves it out. */
class LevyTagTests {

    private static final LocalDateTime END = LocalDateTime.of(1965, 5, 1, 12, 0);

    private static League league(int clubs) {
        League l = new League();
        l.setDataId("football-league");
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

    private static Club paidClub() {
        League l = league(2);
        MatchIncome mi = new MatchIncome(1L, 1L, BigDecimal.TEN, 100, LocalDateTime.of(1964, 9, 5, 15, 0),
                Match.LEAGUE_MATCH);
        mi.setLeagueLevy(new BigDecimal("40"));
        l.getLeagueClubs().get(0).getMatchIncomes().add(mi);
        LeagueDistributions.pay(l, 1964, LocalDateTime.of(1964, 8, 1, 0, 0), END, LeagueDistributions.defaults(),
                true);
        return l.getLeagueClubs().get(0);
    }

    private static BigDecimal income(Club c, String tag) {
        BigDecimal s = BigDecimal.ZERO;
        for (ClubExpenses e : c.getExpensesHistory()) {
            if (tag.equals(e.getTag())) {
                s = s.add(e.getOtherIncome());
            }
        }
        return s;
    }

    @Test
    void payBooksTwoTags() {
        Club c = paidClub();
        assertEquals(3, c.getExpensesHistory().size()); // pools, tv, levy
        assertEquals(0, new BigDecimal("20").compareTo(income(c, LeagueDistributions.LEVY_TAG)));
        assertEquals(2, c.getExpensesHistory().stream().filter(e -> LeagueDistributions.TAG.equals(e.getTag()))
                .count());
    }

    @Test
    void forecastExcludesTheLevy() {
        Club c = paidClub();
        BigDecimal poolsTv = income(c, LeagueDistributions.TAG);
        DistributionForecast.Forecast f = DistributionForecast.of(c, "football-league", 1965,
                LocalDateTime.of(1965, 8, 1, 0, 0), LocalDate.of(1966, 6, 4), LeagueDistributions.defaults(), 2);
        assertNotNull(f);
        assertTrue(f.lastYear());
        assertEquals(0, poolsTv.compareTo(f.books()));
    }

    @Test
    void totalIncomeReaderCountsBoth() {
        Club c = paidClub();
        BigDecimal total = BigDecimal.ZERO;
        for (ClubExpenses e : c.getExpensesHistory()) {
            if (LeagueDistributions.isLeagueIncome(e.getTag())) {
                total = total.add(e.getOtherIncome());
            }
        }
        assertEquals(0, total.compareTo(c.getSeasonIncome()));
        assertFalse(LeagueDistributions.isLeagueIncome("FINE"));
        assertFalse(LeagueDistributions.isLeagueIncome(null));
    }

    @Test
    void oldSaveRecordStaysAndForecastReadsIt() {
        Club c = new Club();
        c.setId(1L);
        c.setClubBalance(new BigDecimal("1000"));
        // an old save: pools, TV and levy all under the old tag, one record
        Shortlists.receiveBooks(c, new BigDecimal("1500"), END, "LEAGUE_DISTRIBUTION");
        assertTrue(LeagueDistributions.isLeagueIncome(c.getExpensesHistory().get(0).getTag()));
        DistributionForecast.Forecast f = DistributionForecast.of(c, "football-league", 1965,
                LocalDateTime.of(1965, 8, 1, 0, 0), null, LeagueDistributions.defaults(), 2);
        assertNotNull(f);
        assertEquals(0, new BigDecimal("1500").compareTo(f.books()));
    }
}
