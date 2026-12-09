package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;

/** BUG-09: one snapshot a week with the week's expenses; income is what the balance gained plus the spending. */
class FinancialSnapshotTests {

    private static ClubExpenses week(String wages, String subs) {
        ClubExpenses e = new ClubExpenses();
        e.setPlayerWages(new BigDecimal(wages));
        e.setSubscriptions(new BigDecimal(subs));
        e.setTotalExpenses(new BigDecimal(wages));
        return e;
    }

    @Test
    void weeklySnapshotsFillTheHistory() {
        Club club = new Club();
        club.setId(7L);
        club.setClubBalance(new BigDecimal("90"));
        LocalDateTime d = LocalDateTime.of(1888, 9, 8, 0, 0);
        FinancialSnapshot first = FinancialSnapshots.weekly(club, week("10", "5"), d);
        assertEquals(0, new BigDecimal("5").compareTo(first.getIncome()));
        assertEquals(0, new BigDecimal("10").compareTo(first.getExpenditure()));
        // a prize of 500 lands, then the next week costs 10
        club.setClubBalance(new BigDecimal("580"));
        FinancialSnapshot second = FinancialSnapshots.weekly(club, week("10", "0"), d.plusDays(7));
        assertEquals(0, new BigDecimal("500").compareTo(second.getIncome()));
        assertEquals(2, club.getFinancialHistory().size());
        assertEquals("WEEKLY", second.getPeriodType());
        assertEquals(0, new BigDecimal("580").compareTo(second.getBalance()));
    }

    /** FIX-LEDGER: one-off costs and incomes since last week's books are split out, not netted into the income */
    @Test
    void oneOffsSinceLastWeekCountInTheWeek() {
        Club club = new Club();
        club.setId(8L);
        club.setClubBalance(new BigDecimal("100"));
        LocalDateTime d = LocalDateTime.of(1888, 9, 8, 0, 0);
        ClubExpenses w1 = week("10", "0");
        club.addExpense(w1);
        FinancialSnapshots.weekly(club, w1, d);
        // during the week: an advert of 3 (a ONE_OFF cost) and a fine of 0.50 (a ONE_OFF income)
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.book(club, 720, d.plusDays(2));
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receive(club, new BigDecimal("0.50"), d.plusDays(3));
        ClubExpenses w2 = week("10", "0");
        club.addExpense(w2);
        club.setClubBalance(club.getClubBalance().subtract(new BigDecimal("10")));
        FinancialSnapshot s = FinancialSnapshots.weekly(club, w2, d.plusDays(7));
        assertEquals(0, new BigDecimal("13").compareTo(s.getExpenditure()));
        assertEquals(0, new BigDecimal("0.50").compareTo(s.getIncome()));
        assertEquals(0, new BigDecimal("0.50").compareTo(s.getOtherIncome()));
        assertEquals(0, new BigDecimal("3").compareTo(s.getOtherExpenditure()));
    }
}
