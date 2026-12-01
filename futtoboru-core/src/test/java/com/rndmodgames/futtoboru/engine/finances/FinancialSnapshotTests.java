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
}
