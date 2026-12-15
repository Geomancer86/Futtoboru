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
 * ledger, and are not charged. The year is the calendar year (placeholder). A home international and a hosted tournament match book a placeholder gate share as income (NAT66B-10, D30).
 */
public final class NationalBudget {

    public static final String WAGE = "wage";
    public static final String TRAVEL = "travel";
    public static final String FEE = "fee";
    /** NATARG-04: the camp of a match (the squad's days together), booked for every international played */
    public static final String CAMP = "camp";
    /** NAT66B-10: the authority's share of the gate of a home international or a hosted tournament match (income) */
    public static final String GATE = "gate";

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

    /** NATARG-17 placeholders (D30): the officials, doctors and trainers who travel with the squad. */
    static final int OFFICIALS = 6;
    /** NATARG-17 placeholder: the party the row's trip rate was written for (the rate is per this many travellers). */
    static final int RATE_PARTY = 4;
    /** NATARG-17 placeholder: a trip inside the continent but to another region costs this much more than a near one. */
    static final double REGION_BAND = 1.5;

    /**
     * NATARG-17: what {@code country}'s trip to {@code other} costs on {@code f}'s day: the dated row's near or far rate
     * (far when the continents differ), raised a band for another region of the same continent and scaled by the party
     * (squad size plus {@link #OFFICIALS}) over {@link #RATE_PARTY}. Placeholder numbers (D30).
     */
    public static double tripCost(NationalData.Posts row, String country, String other, CallUps.Fixture f) {
        if (row == null) {
            return 0;
        }
        boolean far = !String.valueOf(NationalFriendlies.continent(country))
                .equals(String.valueOf(NationalFriendlies.continent(other)));
        double band = far ? 1 : sameRegion(country, other, f.date()) ? 1 : REGION_BAND;
        return (far ? row.travelFar() : row.travelNear()) * band * party(country, f) / RATE_PARTY;
    }

    /** NATARG-17: what the camp of {@code f} costs {@code country}: a share of the near rate a day for the party. */
    public static double campCost(NationalData.Posts row, String country, CallUps.Fixture f, double share) {
        if (row == null) {
            return 0;
        }
        AwayWindows.Span span = AwayWindows.current().span(f, country);
        long days = Math.max(1, java.time.temporal.ChronoUnit.DAYS.between(span.assemble(), span.release()) + 1);
        return row.travelNear() * share * days * party(country, f) / RATE_PARTY;
    }

    static int party(String country, CallUps.Fixture f) {
        return NationalPool.squadSize(country, f, f.date()) + OFFICIALS;
    }

    private static boolean sameRegion(String a, String b, LocalDate day) {
        String ra = AwayWindows.current().region(a, day);
        String rb = AwayWindows.current().region(b, day);
        return ra == null || rb == null || ra.equals(rb);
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
        long days = java.time.temporal.ChronoUnit.DAYS.between(day, LocalDate.of(day.getYear(), 12, 31)) + 1; // SEASON-WINDOW-OK: the national budget runs to the calendar year end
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
        double granted = 0;
        for (Entry e : ledger(game, country, day.getYear())) {
            double v = convert(e.amount(), e.currency(), cur, day);
            if (GRANT.equals(e.kind()) || GATE.equals(e.kind())) { // income raises what is left
                granted += v;
            } else {
                spent += v;
            }
        }
        Double budget = capped(row) ? row.perYear() + granted : null;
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

    // ------------------------------------------------------------------------------------------ the request letter

    /** a grant the body gave this year (raises the year's cap; a ledger row, never spending) */
    public static final String GRANT = "grant";
    public static final String R_ASKED = "asked";
    public static final String R_NO_BUDGET = "no_budget";
    public static final String R_PENDING = "pending";
    public static final String R_ONCE = "once";
    public static final String GRANTED = "granted";
    public static final String PART = "part";
    public static final String REFUSED = "refused";
    /** Placeholders (D30): days the body takes to answer; the asks, as shares of the year's budget. */
    static final int ANSWER_DAYS = 5;
    public static final double[] STEPS = { 0.25, 0.5, 1.0 };
    static final double GRANT_SCORE = 0.6;
    static final double PART_SCORE = 0.35;
    /** the body is strained (it refuses) once the year is this far over its budget, as a share of it */
    static final double STRAIN = 0.5;

    /** @return why the side may not ask today (an {@code R_*} reason), or {@link #R_ASKED} when it may */
    public static String mayAsk(SaveGame game, String country, LocalDate day) {
        NationalData.Posts row = row(country, day);
        if (!capped(row)) {
            return R_NO_BUDGET;
        }
        NationalSideState s = NationalSideState.peek(game, country);
        if (s != null && s.askDay() != null) {
            return R_PENDING;
        }
        return s != null && s.askYear() == day.getYear() ? R_ONCE : R_ASKED;
    }

    /** The side asks the Association for {@code share} of the year's budget more; the answer comes by letter. */
    public static String ask(SaveGame game, String country, LocalDate day, double share) {
        String may = mayAsk(game, country, day);
        if (!R_ASKED.equals(may)) {
            return may;
        }
        NationalData.Posts row = row(country, day);
        NationalSideState.of(game, country).ask(day.toString(), row.perYear() * share, day.getYear());
        return R_ASKED;
    }

    /** Answers the asks that are {@link #ANSWER_DAYS} old; an AI side short of money asks first and is answered at once. */
    static void daily(SaveGame game, String country, LocalDate day, boolean player) {
        NationalData.Posts row = row(country, day);
        if (!capped(row)) {
            return;
        }
        if (!player && R_ASKED.equals(mayAsk(game, country, day)) && position(game, country, day).share() < 0.1) {
            ask(game, country, day, STEPS[0]);
            answer(game, country, day, row);
            return;
        }
        NationalSideState s = NationalSideState.peek(game, country);
        if (s != null && s.askDay() != null && !LocalDate.parse(s.askDay()).plusDays(ANSWER_DAYS).isAfter(day)) {
            answer(game, country, day, row);
        }
    }

    private static void answer(SaveGame game, String country, LocalDate day, NationalData.Posts row) {
        NationalSideState s = NationalSideState.of(game, country);
        double asked = s.askUnits();
        Position pos = position(game, country, day);
        NationalManagers.Post post = NationalManagers.post(game, country);
        double confidence = post == null ? 0.5 : Math.min(1, Math.max(0, post.confidence() / 100.0));
        double score = 0.5 * confidence + 0.5 * results(game, country, day);
        boolean strained = pos.left() < -STRAIN * row.perYear();
        String how = strained || score < PART_SCORE ? REFUSED : score >= GRANT_SCORE ? GRANTED : PART;
        double given = GRANTED.equals(how) ? asked : PART.equals(how) ? asked / 2 : 0;
        if (given > 0) {
            charge(game, row, country, day, GRANT, country, given);
        }
        s.answered(how, given, day.toString());
    }

    /** @return the share of the side's last five results that were wins (draws half), 0.5 with none */
    private static double results(SaveGame game, String country, LocalDate day) {
        double pts = 0;
        int n = 0;
        List<NationalRecord.Entry> all = NationalRecord.all(game);
        for (int i = all.size() - 1; i >= 0 && n < 5; i--) {
            NationalRecord.Entry e = all.get(i);
            boolean home = country.equals(e.home());
            if (!home && !country.equals(e.away()) || e.day().isAfter(day)) {
                continue;
            }
            int mine = home ? e.homeGoals() : e.awayGoals();
            int theirs = home ? e.awayGoals() : e.homeGoals();
            pts += mine > theirs ? 1 : mine == theirs ? 0.5 : 0;
            n++;
        }
        return n == 0 ? 0.5 : pts / n;
    }

    /** @return the sum as text in the money of the row on the day */
    public static String format(NationalData.Posts row, double units, LocalDate day) {
        return Money.format(Amount.of(BigDecimal.valueOf(units).setScale(2, RoundingMode.HALF_UP), currency(row)), day);
    }
}
