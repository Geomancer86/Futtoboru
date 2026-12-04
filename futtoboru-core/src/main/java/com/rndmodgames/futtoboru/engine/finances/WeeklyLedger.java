package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.MatchIncome;

/**
 * FIN-CHART: a club's income and expenditure week by week over a range, for the Finances screen's chart. Pure: it
 * reads the club's books and draws nothing, so a later range or item filter only changes the arguments. Weeks are
 * counted from {@code from}, the first week starting on it.
 * <p>
 * Income is the members' subscriptions and one-off income of the weekly books, the gate money of the matches played
 * (by match date; tickets sold ahead for a match after {@code to} are not yet income) and the friendly guarantees
 * received. Expenditure is the weekly books' total (wages, upkeep, travel, interest and the one-off bills) and the
 * friendly guarantees paid. Anything booked straight to the club's balance and not to a book is not here, so the
 * totals can fall short of the season totals: {@link Series#incomeGap} and {@link Series#expenditureGap} tell by how
 * much.
 */
public final class WeeklyLedger {

    private WeeklyLedger() {
    }

    /** One week: it starts at {@code start}; the net is income less expenditure. */
    public record Week(LocalDateTime start, BigDecimal income, BigDecimal expenditure) {
        public BigDecimal net() {
            return income.subtract(expenditure);
        }
    }

    /** The weeks from the first to the one holding {@code to}, and the club's own season totals to compare. */
    public record Series(List<Week> weeks, BigDecimal incomeGap, BigDecimal expenditureGap) {
        public BigDecimal totalIncome() {
            return weeks.stream().map(Week::income).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        public BigDecimal totalExpenditure() {
            return weeks.stream().map(Week::expenditure).reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        /** the tallest single income or expenditure bar */
        public BigDecimal peak() {
            BigDecimal peak = BigDecimal.ZERO;
            for (Week w : weeks) {
                peak = peak.max(w.income()).max(w.expenditure());
            }
            return peak;
        }
    }

    /**
     * @param club the club
     * @param from the first day of the range (the season's start)
     * @param to   the last moment of the range (now); entries after it are left out
     * @return the weeks, empty when the range is empty
     */
    public static Series of(Club club, LocalDateTime from, LocalDateTime to) {
        if (club == null || from == null || to == null || to.isBefore(from)) {
            return new Series(List.of(), BigDecimal.ZERO, BigDecimal.ZERO);
        }
        int count = (int) (ChronoUnit.DAYS.between(from.toLocalDate(), to.toLocalDate()) / 7) + 1;
        BigDecimal[] income = zeros(count);
        BigDecimal[] spend = zeros(count);
        if (club.getExpensesHistory() != null) {
            for (ClubExpenses e : club.getExpensesHistory()) {
                int i = e == null ? -1 : index(from, to, e.getPeriodStart(), count);
                if (i >= 0) {
                    income[i] = income[i].add(e.getSubscriptions()).add(e.getOtherIncome());
                    spend[i] = spend[i].add(e.getTotalExpenses());
                }
            }
        }
        if (club.getMatchIncomes() != null) {
            for (MatchIncome m : club.getMatchIncomes()) {
                int i = m == null ? -1 : index(from, to, m.getMatchDate(), count);
                if (i < 0) {
                    continue;
                }
                if (m.getTicketRevenue() != null) {
                    income[i] = income[i].add(m.getTicketRevenue());
                }
                BigDecimal g = m.getGuarantee();
                if (g != null && g.signum() > 0) {
                    income[i] = income[i].add(g);
                } else if (g != null && g.signum() < 0) {
                    spend[i] = spend[i].add(g.negate());
                }
            }
        }
        List<Week> weeks = new ArrayList<>(count);
        BigDecimal in = BigDecimal.ZERO;
        BigDecimal out = BigDecimal.ZERO;
        for (int i = 0; i < count; i++) {
            weeks.add(new Week(from.plusWeeks(i), income[i], spend[i]));
            in = in.add(income[i]);
            out = out.add(spend[i]);
        }
        return new Series(weeks, club.getSeasonIncome().subtract(in), club.getSeasonExpenditure().subtract(out));
    }

    private static BigDecimal[] zeros(int n) {
        BigDecimal[] a = new BigDecimal[n];
        java.util.Arrays.fill(a, BigDecimal.ZERO);
        return a;
    }

    /** the week of {@code at} inside the range, or -1 when it is outside */
    private static int index(LocalDateTime from, LocalDateTime to, LocalDateTime at, int count) {
        if (at == null || at.isBefore(from) || at.isAfter(to)) {
            return -1;
        }
        LocalDate day = at.toLocalDate();
        int i = (int) (ChronoUnit.DAYS.between(from.toLocalDate(), day) / 7);
        return i < count ? i : -1;
    }
}
