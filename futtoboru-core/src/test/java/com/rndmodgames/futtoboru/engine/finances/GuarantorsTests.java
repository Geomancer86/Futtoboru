package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.ContractBand;

/**
 * FIX-DEBT (D31): a club in debt calls on its guarantors once a season, from the day the retained list opens; they pay
 * their generosity's worth, never more than the debt, booked once as a one-off income the next year's books leave out.
 */
class GuarantorsTests {

    static Club club(String balance, double... generosity) {
        Club c = new Club();
        c.setId(3L);
        c.setName("Test");
        c.setClubBalance(new BigDecimal(balance));
        ClubCommittee committee = new ClubCommittee();
        for (double g : generosity) {
            CommitteeMember m = new CommitteeMember();
            m.setGenerosity(g);
            committee.getMembers().add(m);
        }
        c.setCommittee(committee);
        return c;
    }

    static ClubExpenses week() {
        ClubExpenses e = new ClubExpenses();
        e.setPlayerWages(new BigDecimal("2"));
        e.calculateTotal();
        return e;
    }

    @Test
    void dueFromTheRetainedListToTheSeasonsEnd() {
        assertFalse(Guarantors.due(LocalDate.of(1889, 4, 15)));
        assertTrue(Guarantors.due(LocalDate.of(1889, 4, 16)));
        assertTrue(Guarantors.due(LocalDate.of(1889, 4, 30)));
        assertFalse(Guarantors.due(LocalDate.of(1889, 5, 1)));
        assertFalse(Guarantors.due(LocalDate.of(1888, 12, 1)));
    }

    @Test
    void theyPayTheirGenerositysWorthUpToTheDebt() {
        assertEquals(0, new BigDecimal("12.00").compareTo(Guarantors.amount(club("-100", 0.5, 1.0), null)));
        assertEquals(0, new BigDecimal("22.50").compareTo(
                Guarantors.amount(club("-100", 0.5, 1.0), ContractBand.LEAGUE)));
        assertEquals(0, new BigDecimal("5").compareTo(Guarantors.amount(club("-5", 0.5, 1.0), null)));
        assertEquals(0, BigDecimal.ZERO.compareTo(Guarantors.amount(club("20", 1.0), null)), "no debt, no call");
        Club none = club("-50");
        none.setCommittee(null);
        assertEquals(0, BigDecimal.ZERO.compareTo(Guarantors.amount(none, null)), "no committee, no guarantors");
    }

    @Test
    void theWeeklyCountCallsThemOnceASeasonAndBooksIt() {
        BudgetManager budgets = new BudgetManager(() -> null, null);
        Club c = club("-30", 1.0, 1.0);
        LocalDateTime march = LocalDateTime.of(1889, 3, 30, 4, 0);
        budgets.beforeBooking(c, week(), march);
        budgets.afterBooking(c, week(), march);
        assertEquals(0, new BigDecimal("-30").compareTo(c.getClubBalance()), "not before the retained list");
        LocalDateTime april = LocalDateTime.of(1889, 4, 20, 4, 0);
        budgets.beforeBooking(c, week(), april);
        budgets.afterBooking(c, week(), april);
        assertEquals(0, new BigDecimal("-14").compareTo(c.getClubBalance()), "two men at 8 each: " + c.getClubBalance());
        ClubExpenses booked = c.getExpensesHistory().get(c.getExpensesHistory().size() - 1);
        assertEquals(Guarantors.ONE_OFF, booked.getPeriodType());
        assertEquals(0, new BigDecimal("16").compareTo(booked.getOtherIncome()));
        assertEquals(0, BigDecimal.ZERO.compareTo(booked.getTotalExpenses()));
        LocalDateTime later = LocalDateTime.of(1889, 4, 27, 4, 0);
        budgets.beforeBooking(c, week(), later);
        budgets.afterBooking(c, week(), later);
        assertEquals(1, c.getExpensesHistory().stream().filter(e -> Guarantors.ONE_OFF.equals(e.getPeriodType()))
                .count(), "once a season");
    }

    @Test
    void nextYearsBooksLeaveTheGuarantorsOut() {
        Club c = ClubBooksTests.booked(ClubBooksTests.club(), 0, -40, 4, 1);
        c.setClubBalance(new BigDecimal("-40"));
        double without = ClubBooks.carriedShare(c, ClubBooksTests.MAY_DAY);
        Guarantors.book(c, new BigDecimal("20"), ClubBooksTests.MAY_DAY.minusDays(10).atStartOfDay());
        // the one-off is taken out of the year's result; the smaller debt asks a smaller repayment (half of 20 less)
        double with = ClubBooks.carriedShare(c, ClubBooksTests.MAY_DAY);
        assertEquals(without + (-20 + 10) / ClubBooksTests.paid(4, 1), with, 1e-6);
    }
}
