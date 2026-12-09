package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.MatchIncome;

/** FIN-CHART: the weekly series holds exactly what the books and the gate hold, week by week. */
class WeeklyLedgerTest {

    private static final LocalDateTime FROM = LocalDateTime.of(1888, 9, 3, 0, 0);

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    private static MatchIncome gate(LocalDateTime at, String tickets, String guarantee) {
        MatchIncome m = new MatchIncome();
        m.setMatchDate(at);
        m.setTicketRevenue(d(tickets));
        m.setGuarantee(d(guarantee));
        return m;
    }

    private static void same(String expected, BigDecimal actual, String what) {
        assertEquals(0, d(expected).compareTo(actual), what + ": " + actual);
    }

    @Test
    void theWeeksSumToWhatWentIn() {
        Club club = new Club();
        for (int w = 0; w < 3; w++) {
            LocalDateTime at = FROM.plusWeeks(w);
            ClubExpenses e = new ClubExpenses(1L, at, at.plusWeeks(1), "WEEKLY");
            e.setPlayerWages(d("20"));
            e.setStadiumRent(d("5"));
            e.setSubscriptions(d("2"));
            e.setOtherIncome(d("1"));
            club.getExpensesHistory().add(e);
        }
        club.getMatchIncomes().add(gate(FROM.plusDays(5), "10", "0")); // week 0
        club.getMatchIncomes().add(gate(FROM.plusDays(15), "7", "3")); // week 2, guarantee received
        club.getMatchIncomes().add(gate(FROM.plusDays(16), "4", "-2")); // week 2, guarantee paid
        club.getMatchIncomes().add(gate(FROM.plusDays(40), "99", "0")); // sold ahead, after the range
        club.getMatchIncomes().add(gate(FROM.minusDays(3), "50", "0")); // last season
        club.setSeasonIncome(d("40"));
        club.setSeasonExpenditure(d("80"));

        WeeklyLedger.Series s = WeeklyLedger.of(club, FROM, FROM.plusDays(17));

        assertEquals(3, s.weeks().size());
        same("13", s.weeks().get(0).income(), "week 0 income: books 3 + gate 10");
        same("3", s.weeks().get(1).income(), "week 1 income");
        same("17", s.weeks().get(2).income(), "week 2 income: books 3 + gates 7 and 4 + guarantee 3");
        same("25", s.weeks().get(0).expenditure(), "week 0 expenditure");
        same("27", s.weeks().get(2).expenditure(), "week 2 expenditure: books 25 + guarantee paid 2");
        same("33", s.totalIncome(), "total income");
        same("77", s.totalExpenditure(), "total expenditure");
        same("7", s.incomeGap(), "the season total holds 7 more income than the chart");
        same("3", s.expenditureGap(), "and 3 more expenditure");
        same("27", s.peak(), "peak");
        assertTrue(s.weeks().get(1).net().signum() < 0);
    }

    @Test
    void anEmptyRangeHasNoWeeks() {
        assertTrue(WeeklyLedger.of(new Club(), FROM, FROM.minusDays(1)).weeks().isEmpty());
    }
}
