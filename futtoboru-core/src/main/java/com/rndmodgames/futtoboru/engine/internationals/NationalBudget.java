package com.rndmodgames.futtoboru.engine.internationals;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.engine.finances.Amount;
import com.rndmodgames.futtoboru.engine.finances.FxRates;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-17 NAT-BUDGET (D88, NATIONAL_SIDES 4.3, Q-NAT-6 option A): the Association's money for its national side. The
 * budget is the {@code budget} of the body's {@code posts.json} row on the day (currency, a sum a year, the cost of an
 * away trip), a placeholder (D30) until researched. Everything the side costs is a row of the yearly ledger kept on
 * {@link NationalSideState} (the Association's, never a club's books): staff wages ({@link NationalStaff}, charged to
 * the year's end when a man is engaged and again for the whole year on 1 January), the away trip of a friendly or tour
 * ({@link NationalFriendlies}) and the match fee of the selection row for each man of the XI ({@link InternationalPlay}).
 * <p>
 * The overspend rule (Q-NAT-6 A, a hard cap): a row with a budget refuses a hire or a trip that would take the year's
 * ledger past it; a match already played and the fee of its XI are always booked, so a year can end in the red and the
 * body then refuses everything until 1 January. A row with no budget caps nothing and the ledger still records.
 * AI sides follow the same rule for their hires; the friendlies they arrange come from the dated windows, not from the
 * ledger, and are not charged. The year is the calendar year (placeholder). Gate shares have no data yet and are not
 * booked.
 */
public final class NationalBudget {

    public static final String WAGE = "wage";
    public static final String TRAVEL = "travel";
    public static final String FEE = "fee";

    /** years of ledger kept (this one and the last) */
    private static final int KEEP_YEARS = 2;

    private NationalBudget() {
    }

    /** One ledger row: the day, what it was ({@code kind}), a detail (a post, or the opposing side) and the sum. Saved. */
    public static final class Entry implements Serializable {

        private static final long serialVersionUID = 1L;

        private String day;
        private String kind;
        private String detail;
        private double amount;
        private String currency;

        /** For the save codec. */
        public Entry() {
        }

        Entry(LocalDate day, String kind, String detail, double amount, String currency) {
            this.day = day.toString();
            this.kind = kind;
            this.detail = detail;
            this.amount = amount;
            this.currency = currency;
        }

        public LocalDate day() {
            return LocalDate.parse(day);
        }

        public String kind() {
            return kind;
        }

        /** @return a post id for a wage, the opposing side's country id for a trip or a fee */
        public String detail() {
            return detail;
        }

        /** @return the sum in {@link #currency()} */
        public double amount() {
            return amount;
        }

        public String currency() {
            return currency;
        }
    }

    /** The money position of a side on a day. {@code budget} is null when the body sets none. */
    public record Position(String currency, Double budget, double spent, double left) {

        /** @return the share of the year's budget still left, 0..1 (1 when nothing caps it) */
        public double share() {
            return budget == null || budget <= 0 ? 1 : Math.max(0, Math.min(1, left / budget));
        }
    }

    /** @return the posts row of the side's body on the day, or null */
    public static NationalData.Posts row(String country, LocalDate day) {
        return NationalStaff.rowToday(country, day);
    }

    /** @return true when the row sets a budget that caps spending */
    public static boolean capped(NationalData.Posts row) {
        return row != null && row.currency() != null && row.perYear() > 0;
    }

    /** @return the money the row's ledger is kept in (pounds without a budget) */
    public static String currency(NationalData.Posts row) {
        return row == null || row.currency() == null ? Amount.GBP : row.currency();
    }

    /** @return {@code value} of {@code from} in {@code to} at the dated rate (unchanged without a rate) */
    public static double convert(double value, String from, String to, LocalDate day) {
        if (from == null || to == null || from.equals(to)) {
            return value;
        }
        BigDecimal out = null;
        try {
            FxRates.Table table = FxRates.table();
            out = table == null ? null : table.convert(BigDecimal.valueOf(value), from, to, day);
        } catch (RuntimeException e) {
            out = null; // no exchange data loaded: the sum stands as it is
        }
        return out == null ? value : out.doubleValue();
    }

    /** @return engine pounds in the row's money */
    public static double fromPounds(NationalData.Posts row, double pounds, LocalDate day) {
        return convert(pounds, Amount.GBP, currency(row), day);
    }

    /** @return the weeks a wage runs from {@code day} to the year's end (1 to 52) */
    public static int weeksLeft(LocalDate day) {
        long days = java.time.temporal.ChronoUnit.DAYS.between(day, LocalDate.of(day.getYear(), 12, 31)) + 1;
        return (int) Math.max(1, Math.min(NationalStaff.WEEKS, (days + 6) / 7));
    }

    /** @return the ledger rows of {@code country}'s side in {@code year}, newest first */
    public static List<Entry> ledger(SaveGame game, String country, int year) {
        List<Entry> out = new ArrayList<>();
        NationalSideState s = NationalSideState.peek(game, country);
        if (s != null) {
            for (Entry e : s.ledger()) {
                if (e.day().getYear() == year) {
                    out.add(e);
                }
            }
        }
        out.sort((a, b) -> b.day().compareTo(a.day()));
        return out;
    }

    /** @return the year's money for the side on {@code day}: the budget, what the ledger holds and what is left */
    public static Position position(SaveGame game, String country, LocalDate day) {
        NationalData.Posts row = row(country, day);
        String cur = currency(row);
        double spent = 0;
        for (Entry e : ledger(game, country, day.getYear())) {
            spent += convert(e.amount(), e.currency(), cur, day);
        }
        Double budget = capped(row) ? row.perYear() : null;
        return new Position(cur, budget, spent, budget == null ? 0 : budget - spent);
    }

    /** @return true when the row's budget (if any) leaves room for {@code units} of its money this year */
    public static boolean canAfford(SaveGame game, NationalData.Posts row, String country, LocalDate day, double units) {
        if (!capped(row)) {
            return true;
        }
        return position(game, country, day).left() >= units;
    }

    /** Books {@code units} of the row's money to the side's ledger (always, whatever is left). */
    public static void charge(SaveGame game, NationalData.Posts row, String country, LocalDate day, String kind,
            String detail, double units) {
        if (game == null || country == null || day == null || units <= 0) {
            return;
        }
        NationalSideState s = NationalSideState.of(game, country);
        s.ledger().add(new Entry(day, kind, detail, units, currency(row)));
        s.ledger().removeIf(e -> e.day().getYear() <= day.getYear() - KEEP_YEARS);
    }

    /** @return the sum as text in the money of the row on the day */
    public static String format(NationalData.Posts row, double units, LocalDate day) {
        return Money.format(Amount.of(BigDecimal.valueOf(units).setScale(2, RoundingMode.HALF_UP), currency(row)), day);
    }
}
