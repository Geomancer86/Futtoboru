package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;

/**
 * FIX-DEBT (D31): what a club's last year of books lets its committee pay its men next season. Every club (the
 * player's and the AI's) reads the same weekly snapshots ({@link FinancialSnapshots}) when it settles its retained
 * list and signs men: a year that lost money, or a debt to pay down, means smaller offers and cheaper men; a year
 * that paid its way leaves the wages alone. Before it nothing tied a club's wage bill to its books, so a club that
 * lost money kept losing it every season and the debt grew without end.
 *
 * <p>The year's books: the balance's change over the last {@link #YEAR_DAYS} days plus the men's pay booked in them
 * is what the year left to pay the men with; less {@link #REPAY_SHARE} of the debt (an overdraft paid down over a
 * couple of seasons, the guarantors' wish). Its share of the pay booked is the share of last season's playing bill
 * the committee can carry. Placeholder rule and numbers (D30), listed for review.
 */
public final class ClubBooks {

    /** The share of a debt a committee means to pay off in a season (placeholder, D30) */
    public static final BigDecimal REPAY_SHARE = new BigDecimal("0.5");
    /** The year looked back on */
    public static final int YEAR_DAYS = 364;
    /** The weeks of books a committee needs before they count (a game's first months have none) */
    public static final int MIN_WEEKS = 40;
    /**
     * FIX-REV88-09c (D31): the books must open within this many days of the year's start: a part year never counts. Before
     * it 40 weeks were enough, so on 31 Dec 1888 Preston's committee read April to December (the whole unpaid close
     * season, half the gates) as a year and cut its wage budget from £18 6s to £5 4s against a bill of £19 12s.
     */
    public static final int YEAR_GRACE_DAYS = 14;

    private ClubBooks() {
    }

    /**
     * @return the share of last season's pay the club's books carry next season (above 1 after a year with money to
     *         spare), or null when there are not {@link #MIN_WEEKS} weeks of books up to {@code day}
     */
    public static Double carriedShare(Club club, LocalDate day) {
        Year y = year(club, day);
        if (y == null || y.paid.signum() <= 0) {
            return null;
        }
        BigDecimal carried = y.result.add(y.paid).subtract(BudgetManager.debt(club).multiply(REPAY_SHARE));
        double share = carried.doubleValue() / y.paid.doubleValue();
        return Math.max(0, share);
    }

    /**
     * @return what the club may pay its men a playing week next season by its books (wages and expenses, as
     *         {@code ContractTerms.wageBill}, in the club's book money, ECO-11): last year's mean playing-week pay times
     *         {@link #carriedShare}; null without a year of books
     */
    public static BigDecimal means(Club club, LocalDate day) {
        Double share = carriedShare(club, day);
        Year y = share != null ? year(club, day) : null;
        if (y == null || y.playingWeeks == 0) {
            return null;
        }
        // ECO-11: the books and the wage bill they are weighed against are both in the club's own money
        return y.playingPay.multiply(BigDecimal.valueOf(share))
                .divide(BigDecimal.valueOf(y.playingWeeks), 2, RoundingMode.HALF_UP).setScale(2, RoundingMode.HALF_UP);
    }

    /** The year to {@code day}: the balance's change, the pay booked, and the playing weeks' pay. */
    private record Year(BigDecimal result, BigDecimal paid, BigDecimal playingPay, int playingWeeks) {
    }

    private static Year year(Club club, LocalDate day) {
        if (club == null || day == null) {
            return null;
        }
        List<FinancialSnapshot> history = club.getFinancialHistory();
        LocalDate from = day.minusDays(YEAR_DAYS);
        BigDecimal opening = null;
        BigDecimal closing = null;
        BigDecimal paid = BigDecimal.ZERO;
        BigDecimal playingPay = BigDecimal.ZERO;
        int weeks = 0;
        int playing = 0;
        LocalDate first = null;
        for (FinancialSnapshot s : history) {
            if (s == null || s.getSnapshotDate() == null || s.getBalance() == null) {
                continue;
            }
            LocalDate d = s.getSnapshotDate().toLocalDate();
            if (d.isAfter(day)) {
                break;
            }
            if (d.isBefore(from)) {
                opening = s.getBalance(); // the balance the window opens on
                continue;
            }
            if (opening == null) {
                opening = openingOf(s);
                first = d;
            }
            closing = s.getBalance();
            BigDecimal pay = s.getPlayerWages() != null ? s.getPlayerWages() : BigDecimal.ZERO;
            paid = paid.add(pay);
            weeks++;
            if (!ContractCalendar.isCloseSeason(d)) {
                playingPay = playingPay.add(pay);
                playing++;
            }
        }
        if (weeks < MIN_WEEKS || opening == null) {
            return null;
        }
        if (first != null && first.isAfter(from.plusDays(YEAR_GRACE_DAYS))) {
            return null; // FIX-REV88-09c: the books start inside the year (a new game's first year): not a year yet
        }
        // one-off income (the guarantors, retaining fees repaid) is not there next season
        BigDecimal oneOff = BigDecimal.ZERO;
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e != null && Guarantors.ONE_OFF.equals(e.getPeriodType()) && e.getPeriodStart() != null
                    && e.getOtherIncome() != null && !e.getPeriodStart().toLocalDate().isBefore(from)
                    && !e.getPeriodStart().toLocalDate().isAfter(day)) {
                oneOff = oneOff.add(e.getOtherIncome());
            }
        }
        return new Year(closing.subtract(opening).subtract(oneOff), paid, playingPay, playing);
    }

    /** The balance before a snapshot's week was booked */
    private static BigDecimal openingOf(FinancialSnapshot s) {
        BigDecimal income = s.getIncome() != null ? s.getIncome() : BigDecimal.ZERO;
        BigDecimal spent = s.getExpenditure() != null ? s.getExpenditure() : BigDecimal.ZERO;
        return s.getBalance().subtract(income).add(spent);
    }
}
