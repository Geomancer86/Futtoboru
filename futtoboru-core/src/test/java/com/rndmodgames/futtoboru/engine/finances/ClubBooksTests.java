package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;

/**
 * FIX-DEBT (D31): a club's last year of books sets what its committee may pay its men next season: the balance's
 * change plus the pay booked is what the year left for the men, less half of any debt.
 */
public class ClubBooksTests {

    public static final LocalDate MAY_DAY = LocalDate.of(1889, 5, 1);

    /**
     * A year of weekly snapshots to {@code MAY_DAY}: the men cost {@code playing} a playing week and {@code summer} a
     * close-season week; the balance moves from {@code opening} by {@code result} over the year, evenly.
     */
    public static Club booked(Club club, double opening, double result, double playing, double summer) {
        LocalDateTime first = MAY_DAY.minusWeeks(52).plusDays(1).atStartOfDay();
        BigDecimal balance = BigDecimal.valueOf(opening);
        BigDecimal step = BigDecimal.valueOf(result / 52);
        for (int i = 0; i < 52; i++) {
            LocalDateTime day = first.plusWeeks(i);
            int month = day.getMonthValue();
            BigDecimal pay = BigDecimal.valueOf(month >= 5 && month <= 8 ? summer : playing);
            BigDecimal spent = pay.add(BigDecimal.TEN);
            balance = balance.add(step);
            FinancialSnapshot s = new FinancialSnapshot(club.getId(), day, balance);
            s.setPlayerWages(pay);
            s.setExpenditure(spent);
            s.setIncome(step.add(spent));
            club.addFinancialSnapshot(s);
        }
        return club;
    }

    static Club club() {
        Club c = new Club();
        c.setId(7L);
        return c;
    }

    /** the pay booked over the year of {@link #booked} */
    public static double paid(double playing, double summer) {
        int playingWeeks = 0;
        LocalDateTime first = MAY_DAY.minusWeeks(52).plusDays(1).atStartOfDay();
        for (int i = 0; i < 52; i++) {
            int month = first.plusWeeks(i).getMonthValue();
            playingWeeks += month >= 5 && month <= 8 ? 0 : 1;
        }
        return playingWeeks * playing + (52 - playingWeeks) * summer;
    }

    @Test
    void withoutAYearOfBooksNothingIsSet() {
        Club c = club();
        assertNull(ClubBooks.carriedShare(c, MAY_DAY));
        assertNull(ClubBooks.means(c, MAY_DAY));
        booked(c, 50, 0, 4, 1);
        assertNull(ClubBooks.means(c, MAY_DAY.minusWeeks(20)), "half a year of books does not count");
    }

    /** FIX-REV88-09c: 40+ weeks of books that start inside the year (a new game's first year) are not a year */
    @Test
    void aPartYearOfBooksDoesNotCount() {
        Club c = booked(club(), 50, -40, 4, 1);
        assertNull(ClubBooks.means(c, MAY_DAY.minusWeeks(10)), "42 weeks from the game's start are not a year");
        assertNotNull(ClubBooks.means(c, MAY_DAY), "the whole year counts");
    }

    @Test
    void aYearThatPaidItsWayKeepsTheBill() {
        Club c = booked(club(), 50, 0, 4, 1);
        c.setClubBalance(BigDecimal.valueOf(50));
        assertEquals(1.0, ClubBooks.carriedShare(c, MAY_DAY), 1e-6);
        assertEquals(0, new BigDecimal("4.00").compareTo(ClubBooks.means(c, MAY_DAY)));
    }

    @Test
    void aYearThatLostMoneyCutsTheBillByTheLoss() {
        double paid = paid(4, 1);
        Club c = booked(club(), 200, -paid / 2, 4, 1); // still in credit: no debt to pay down
        c.setClubBalance(BigDecimal.valueOf(200 - paid / 2));
        assertTrue(c.getClubBalance().signum() > 0);
        assertEquals(0.5, ClubBooks.carriedShare(c, MAY_DAY), 1e-3);
        assertEquals(0, new BigDecimal("2.00").compareTo(ClubBooks.means(c, MAY_DAY)));
    }

    @Test
    void aDebtIsPaidDownByHalfInASeason() {
        double paid = paid(4, 1);
        Club c = booked(club(), -40, 0, 4, 1);
        c.setClubBalance(BigDecimal.valueOf(-40));
        assertEquals((paid - 20) / paid, ClubBooks.carriedShare(c, MAY_DAY), 1e-3);
        assertTrue(ClubBooks.means(c, MAY_DAY).compareTo(new BigDecimal("4.00")) < 0);
    }

    @Test
    void aClubDeepInDebtCanPayNothingMore() {
        Club c = booked(club(), 0, -500, 4, 1);
        c.setClubBalance(BigDecimal.valueOf(-500));
        assertEquals(0.0, ClubBooks.carriedShare(c, MAY_DAY), 1e-9);
        assertEquals(0, BigDecimal.ZERO.compareTo(ClubBooks.means(c, MAY_DAY)));
    }

    @Test
    void aYearWithMoneyToSpareAllowsMore() {
        double paid = paid(4, 1);
        Club c = booked(club(), 0, paid, 4, 1);
        c.setClubBalance(BigDecimal.valueOf(paid));
        assertEquals(2.0, ClubBooks.carriedShare(c, MAY_DAY), 1e-3);
        assertEquals(0, new BigDecimal("8.00").compareTo(ClubBooks.means(c, MAY_DAY)));
    }
}
