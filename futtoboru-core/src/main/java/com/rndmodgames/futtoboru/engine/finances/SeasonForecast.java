package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.FeeInstalment;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;

/**
 * GP-11 (Council FUT-05): the season's money forecast, from today to the season's end, in the club's own books. Each
 * line is a signed amount with the figures behind it ("11 home league games x average gate 18,400 x 4s 6d"); the total
 * leaves out the cup line ("if the run continues"); the projected end-of-season balance is the balance plus the total,
 * with a warning when it falls below zero. {@link #compute} is pure; {@link #of} reads the club's books and fixtures
 * and works for any club and era (AI clubs keep the same books, D31). Averages and the weekly rates are estimates of
 * what the club's own books already show (placeholders, D30).
 */
public final class SeasonForecast {

    /** the home league gates the average is taken over (placeholder) */
    public static final int RECENT_GATES = 5;
    /** the weekly books the dues and running costs are averaged over (placeholder) */
    public static final int RECENT_WEEKS = 8;

    /** Line ids; the screen reads the label from {@code finances_season_<id>} and the why from {@code ..._why}. */
    public static final String GATE = "gate";
    /** the gate of a club with no home league gate on its books yet: the sale model's own guess per match */
    public static final String GATE_GUESS = "gate_guess";
    public static final String WAGES = "wages";
    public static final String FEES = "fees";
    public static final String DUES = "dues";
    public static final String RUNNING = "running";
    public static final String CUP = "cup";
    /** MON-65a: transfer money already paid or taken this season; shown, never added (it is in the balance) */
    public static final String PAID = "paid";
    /** MONEY-EVENTS-b: a known future grant, loan or charge, and a loan repayment that falls due */
    public static final String MONEY_EVENT = "money_event";
    public static final String LOAN_DUE = "loan_due";

    /** MON-65a: where a line's rate comes from; the screen marks it quietly (D82) */
    public static final String BASIS_SOURCED = "sourced";
    public static final String BASIS_PLACEHOLDER = "placeholder";
    /** the club's own books or contracts, not a rate table */
    public static final String BASIS_BOOKS = "books";

    /**
     * One line: {@code amount} is signed (income plus, spending minus); {@code included} false lines are shown but
     * left out of the total; {@code args} are the why's figures, already in the club's money and format.
     */
    public record Line(String id, BigDecimal amount, boolean included, List<String> args, String basis) {

        public Line(String id, BigDecimal amount, boolean included, List<String> args) {
            this(id, amount, included, args, BASIS_BOOKS);
        }
    }

    /** The forecast: its lines, the total of the included ones, the balance today and at the season's end. */
    public record Forecast(List<Line> lines, BigDecimal total, BigDecimal balance, BigDecimal endBalance,
            int weeksLeft) {

        public boolean overdrawn() {
            return endBalance.signum() < 0;
        }
    }

    /**
     * Everything the lines need, in the club's books. {@code avgAttendance} null: no gate on the books, so
     * {@code guessPerMatch} stands for a home match's gate. {@code cupTies} counts the home ties still to play (or the
     * one more of a run that goes on); {@code cupGate} is one tie's gate.
     */
    public record Inputs(BigDecimal balance, int weeksLeft, int homeLeft, BigDecimal avgAttendance,
            BigDecimal ticketPrice, BigDecimal guessPerMatch, BigDecimal weeklyWages, BigDecimal weeklyDues,
            BigDecimal weeklyRunning, BigDecimal feesOut, int feesOutCount, BigDecimal feesIn, int feesInCount,
            int cupTies, BigDecimal cupGate, String rateBasis, BigDecimal paidSoFar, int paidCount,
            BigDecimal avgTakings) {

        /** the inputs without the average takings: the gate is then the average crowd at the price */
        public Inputs(BigDecimal balance, int weeksLeft, int homeLeft, BigDecimal avgAttendance,
                BigDecimal ticketPrice, BigDecimal guessPerMatch, BigDecimal weeklyWages, BigDecimal weeklyDues,
                BigDecimal weeklyRunning, BigDecimal feesOut, int feesOutCount, BigDecimal feesIn, int feesInCount,
                int cupTies, BigDecimal cupGate, String rateBasis, BigDecimal paidSoFar, int paidCount) {
            this(balance, weeksLeft, homeLeft, avgAttendance, ticketPrice, guessPerMatch, weeklyWages, weeklyDues,
                    weeklyRunning, feesOut, feesOutCount, feesIn, feesInCount, cupTies, cupGate, rateBasis,
                    paidSoFar, paidCount, null);
        }

        public Inputs(BigDecimal balance, int weeksLeft, int homeLeft, BigDecimal avgAttendance, BigDecimal ticketPrice,
                BigDecimal guessPerMatch, BigDecimal weeklyWages, BigDecimal weeklyDues, BigDecimal weeklyRunning,
                BigDecimal feesOut, int feesOutCount, BigDecimal feesIn, int feesInCount, int cupTies,
                BigDecimal cupGate) {
            this(balance, weeksLeft, homeLeft, avgAttendance, ticketPrice, guessPerMatch, weeklyWages, weeklyDues,
                    weeklyRunning, feesOut, feesOutCount, feesIn, feesInCount, cupTies, cupGate, BASIS_PLACEHOLDER,
                    BigDecimal.ZERO, 0);
        }
    }

    private SeasonForecast() {
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    /**
     * R88B-03 (D31): the two clauses of the gate line's why, built from the season's rules on {@code day}: whether a
     * gate rule gives the visitors a share (else the home club keeps it all) and whether season tickets were sold.
     */
    public static List<String> gateBasis(Club club, java.time.LocalDate day) {
        AdmissionTables.Share rule = AdmissionTables.shareOn(club, day);
        boolean share = rule != null && rule.visitorsShare() != null && rule.visitorsShare().signum() > 0;
        boolean holders = SeasonTickets.holdersFor(club, day) > 0;
        return List.of(
                com.rndmodgames.localization.LanguageModLoader.getValue(share ? "gate_basis_share" : "gate_basis_keeps_all"),
                holders ? com.rndmodgames.localization.LanguageModLoader.getValue("gate_basis_holders") : "");
    }

    /** the gate price's basis: the dated economy row's label, a placeholder unless it says otherwise */
    private static String basisOf(Inputs in) {
        return BASIS_SOURCED.equals(in.rateBasis()) ? BASIS_SOURCED : BASIS_PLACEHOLDER;
    }

    /** Pure: the lines and totals from the inputs, money written by {@code fmt} (the club's own format). */
    public static Forecast compute(Inputs in, Function<BigDecimal, String> fmt) {
        return compute(in, fmt, null);
    }

    /** {@link #compute(Inputs, Function)} with the club's known money events and repayments to come (may be null) */
    public static Forecast compute(Inputs in, Function<BigDecimal, String> fmt, MoneyEvents.Ahead ahead) {
        List<Line> lines = new ArrayList<>();
        int weeks = Math.max(0, in.weeksLeft());
        if (in.homeLeft() > 0) {
            if (in.avgAttendance() != null && in.ticketPrice() != null) {
                // FIX-REV88-09b: the gate is what the books took per match (gross; season tickets were paid beforehand,
                // so heads x price does not multiply out to it), the crowd and the price are shown beside it
                BigDecimal perMatch = in.avgTakings() != null ? in.avgTakings()
                        : in.avgAttendance().multiply(in.ticketPrice());
                List<String> args = new ArrayList<>(List.of(GameFormat.integer(in.homeLeft()),
                        GameFormat.integer(in.avgAttendance().intValue()), fmt.apply(in.ticketPrice())));
                args.add(fmt.apply(perMatch));
                lines.add(new Line(GATE, perMatch.multiply(BigDecimal.valueOf(in.homeLeft())), true, args,
                        basisOf(in)));
            } else {
                BigDecimal perMatch = nz(in.guessPerMatch());
                lines.add(new Line(GATE_GUESS, perMatch.multiply(BigDecimal.valueOf(in.homeLeft())), true,
                        List.of(GameFormat.integer(in.homeLeft()), fmt.apply(perMatch)),
                        BASIS_PLACEHOLDER));
            }
        }
        if (nz(in.weeklyDues()).signum() > 0) {
            lines.add(new Line(DUES, in.weeklyDues().multiply(BigDecimal.valueOf(weeks)), true,
                    List.of(fmt.apply(in.weeklyDues()), GameFormat.integer(weeks))));
        }
        if (nz(in.weeklyWages()).signum() > 0) {
            lines.add(new Line(WAGES, in.weeklyWages().multiply(BigDecimal.valueOf(weeks)).negate(), true,
                    List.of(fmt.apply(in.weeklyWages()), GameFormat.integer(weeks))));
        }
        if (nz(in.weeklyRunning()).signum() > 0) {
            lines.add(new Line(RUNNING, in.weeklyRunning().multiply(BigDecimal.valueOf(weeks)).negate(), true,
                    List.of(fmt.apply(in.weeklyRunning()), GameFormat.integer(weeks))));
        }
        BigDecimal fees = nz(in.feesIn()).subtract(nz(in.feesOut()));
        if (in.feesInCount() + in.feesOutCount() > 0) {
            lines.add(new Line(FEES, fees, true, List.of(GameFormat.integer(in.feesOutCount()),
                    fmt.apply(nz(in.feesOut())), GameFormat.integer(in.feesInCount()), fmt.apply(nz(in.feesIn())))));
        }
        if (ahead != null && ahead.eventCount() > 0) {
            lines.add(new Line(MONEY_EVENT, ahead.events(), true,
                    List.of(GameFormat.integer(ahead.eventCount()), fmt.apply(ahead.events().abs()))));
        }
        if (ahead != null && ahead.repaymentCount() > 0) {
            lines.add(new Line(LOAN_DUE, ahead.repayments().negate(), true,
                    List.of(GameFormat.integer(ahead.repaymentCount()), fmt.apply(ahead.repayments()))));
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Line l : lines) {
            total = total.add(l.amount());
        }
        if (in.cupTies() > 0 && in.cupGate() != null) { // never in the total: the run may end tomorrow
            lines.add(new Line(CUP, in.cupGate().multiply(BigDecimal.valueOf(in.cupTies())), false,
                    List.of(GameFormat.integer(in.cupTies()), fmt.apply(in.cupGate())), basisOf(in)));
        }
        if (in.paidCount() > 0) {
            lines.add(new Line(PAID, nz(in.paidSoFar()), false,
                    List.of(GameFormat.integer(in.paidCount()), fmt.apply(nz(in.paidSoFar()).abs()))));
        }
        BigDecimal balance = nz(in.balance());
        return new Forecast(lines, total, balance, balance.add(total), weeks);
    }

    /**
     * FIX-REV3-MONEY (REV3-08): a member club's socios' dues a week ({@code MemberClubs}: a month's dues x 12 / 52, at
     * its socios today), zero for a club that is not a member club. Before it the forecast of an Argentine club left out
     * its main income and ended "in debt" beside books that read Sound.
     */
    static BigDecimal sociosWeekly(SaveGame game, Club club, LocalDate today) {
        MemberClubs.Row r = game != null && club != null && today != null ? MemberClubs.memberRow(game, club, today) : null;
        if (r == null) {
            return BigDecimal.ZERO;
        }
        int socios = club.getMembership() != null && club.getMembership().getSocios() > 0
                ? club.getMembership().getSocios() : MemberClubs.target(club, r);
        return MemberClubs.dues(game, club, r, socios, today).multiply(BigDecimal.valueOf(12))
                .divide(BigDecimal.valueOf(52), 2, RoundingMode.HALF_UP);
    }

    /** The forecast of {@code club} on {@code today} from its books, fixtures and engagements. */
    public static Forecast of(SaveGame game, Club club, LocalDate today, Function<BigDecimal, String> fmt) {
        int season = ContractCalendar.seasonOf(club, today);
        LocalDateTime end = ContractCalendar.seasonEnd(club, season);
        LocalDate start = ContractCalendar.seasonEnd(club, season - 1).toLocalDate();
        long days = Math.max(0, ChronoUnit.DAYS.between(today, end.toLocalDate()));
        int weeks = (int) ((days + 6) / 7);

        List<Match> home = new ArrayList<>();
        List<Match> cup = new ArrayList<>();
        if (club.getScheduledMatches() != null) {
            for (Match m : club.getScheduledMatches()) {
                if (m == null || m.getMatchDateTime() == null || Boolean.TRUE.equals(m.getIsPlayed())
                        || m.getMatchDateTime().toLocalDate().isBefore(today) || m.getMatchDateTime().isAfter(end)
                        || !club.getId().equals(m.getHomeClubId()) || m.getVenue() != null
                        || m.getMatchType() == null) {
                    continue;
                }
                if (m.getMatchType() == Match.LEAGUE_MATCH) {
                    home.add(m);
                } else if (m.getMatchType() == Match.CUP_MATCH) {
                    cup.add(m);
                }
            }
        }
        home.sort(Comparator.comparing(Match::getMatchDateTime));

        // the home league gates on the books, the newest few
        List<MatchIncome> gates = new ArrayList<>();
        List<MatchIncome> cupGates = new ArrayList<>();
        if (club.getMatchIncomes() != null) {
            for (MatchIncome i : club.getMatchIncomes()) {
                if (i == null || i.getMatchDate() == null || i.getTicketRevenue() == null
                        || i.getMatchDate().toLocalDate().isAfter(today) || i.getMatchType() == null
                        || i.getClubId() != null && !i.getClubId().equals(club.getId())) {
                    continue;
                }
                if (i.getMatchType() == Match.LEAGUE_MATCH && i.getCompetitionName() == null) {
                    gates.add(i);
                } else if (i.getMatchType() == Match.CUP_MATCH && i.getCompetitionName() == null
                        && i.getMatchDate().toLocalDate().isAfter(start)) {
                    cupGates.add(i);
                }
            }
        }
        gates.sort(Comparator.comparing(MatchIncome::getMatchDate).reversed());
        BigDecimal attendance = null;
        BigDecimal revenue = null;
        int counted = 0;
        long people = 0;
        BigDecimal taken = BigDecimal.ZERO;
        for (MatchIncome i : gates) {
            if (counted >= RECENT_GATES) {
                break;
            }
            if (i.getAttendance() != null && i.getAttendance() > 0) {
                people += i.getAttendance();
                taken = taken.add(i.getTicketRevenue());
                counted++;
            }
        }
        if (counted > 0) {
            attendance = BigDecimal.valueOf(people).divide(BigDecimal.valueOf(counted), 0, RoundingMode.HALF_UP);
            revenue = taken.divide(BigDecimal.valueOf(counted), 2, RoundingMode.HALF_UP);
        }

        BigDecimal price = null;
        BigDecimal guess = null;
        String basis = BASIS_PLACEHOLDER;
        if (!home.isEmpty()) {
            Match next = home.get(0);
            LocalDate day = next.getMatchDateTime().toLocalDate();
            try {
                com.rndmodgames.futtoboru.data.ClubEconomy economy = ClubEconomies.of(game, club, day);
                String label = economy != null ? economy.getConfidence() : null;
                basis = label != null && !"placeholder".equalsIgnoreCase(label) ? BASIS_SOURCED : BASIS_PLACEHOLDER;
                BigDecimal pounds = GatePrice.salePounds(club, economy, next, day);
                price = BookMoney.toBooks(club, pounds, day);
            } catch (RuntimeException e) {
                price = null; // no table for the day: the price the books show
            }
            if (attendance != null && (price == null || price.signum() <= 0)) {
                price = revenue.divide(attendance, 4, RoundingMode.HALF_UP);
            }
            if (attendance == null) {
                try {
                    ExpectedGate g = GateBook.forecast(game, next, day.minusDays(GateBook.SELLING_DAYS - 1L));
                    if (g != null) {
                        guess = BookMoney.toBooks(club,
                                g.getLow().add(g.getHigh()).divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP), day);
                    }
                } catch (RuntimeException e) {
                    guess = null;
                }
            }
        }

        BigDecimal dues = BigDecimal.ZERO;
        BigDecimal running = BigDecimal.ZERO;
        int n = 0;
        List<ClubExpenses> history = club.getExpensesHistory();
        if (history != null) {
            for (int i = history.size() - 1; i >= 0 && n < RECENT_WEEKS; i--) {
                ClubExpenses e = history.get(i);
                if (e != null && "WEEKLY".equals(e.getPeriodType())) {
                    dues = dues.add(nz(e.getSubscriptions())).add(nz(e.getOtherIncome()));
                    running = running.add(nz(e.calculateTotal()).subtract(nz(e.getPlayerWages())).max(BigDecimal.ZERO));
                    n++;
                }
            }
        }
        if (n > 0) {
            dues = dues.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
            running = running.divide(BigDecimal.valueOf(n), 2, RoundingMode.HALF_UP);
        }
        // FIX-REV3-MONEY (REV3-08): a member club's socios pay monthly, straight to the balance (not the weekly books)
        dues = dues.add(sociosWeekly(game, club, today));

        BigDecimal feesOut = BigDecimal.ZERO;
        BigDecimal feesIn = BigDecimal.ZERO;
        BigDecimal paidSoFar = BigDecimal.ZERO;
        int paidCount = 0;
        int outCount = 0;
        int inCount = 0;
        if (game != null && game.getApproaches() != null) {
            for (Approach a : game.getApproaches()) {
                for (FeeInstalment x : a.getFeeInstalments()) {
                    if (x.isPaid() && x.getPaidOn() != null && !x.getPaidOn().toLocalDate().isBefore(start)
                            && !x.getPaidOn().toLocalDate().isAfter(today)) {
                        if (club.getId().equals(a.getClub())) {
                            paidSoFar = paidSoFar.subtract(nz(x.getBuyerPaid()));
                            paidCount++;
                        } else if (club.getId().equals(a.getOwnClub())) {
                            paidSoFar = paidSoFar.add(nz(x.getSellerGot()));
                            paidCount++;
                        }
                    }
                    if (x.isPaid() || x.getDue() == null || x.getDue().isAfter(end)) {
                        continue;
                    }
                    if (club.getId().equals(a.getClub())) {
                        feesOut = feesOut.add(nz(x.getBuyerQuoted()));
                        outCount++;
                    } else if (club.getId().equals(a.getOwnClub())) {
                        feesIn = feesIn.add(nz(x.getSellerQuoted()));
                        inCount++;
                    }
                }
            }
        }

        // the cup: ties already drawn at home, else one more tie if the club has played cup ties this season
        int cupTies = cup.isEmpty() ? (cupGates.isEmpty() ? 0 : 1) : cup.size();
        BigDecimal cupGate = null;
        if (cupTies > 0) {
            if (!cupGates.isEmpty()) {
                BigDecimal sum = BigDecimal.ZERO;
                for (MatchIncome i : cupGates) {
                    sum = sum.add(i.getTicketRevenue());
                }
                cupGate = sum.divide(BigDecimal.valueOf(cupGates.size()), 2, RoundingMode.HALF_UP);
            } else if (revenue != null) {
                cupGate = revenue;
            } else {
                cupGate = guess;
            }
        }

        Inputs in = new Inputs(club.getClubBalance(), weeks, home.size(), attendance, attendance != null ? price : null,
                guess, ContractTerms.wageBill(club, false), dues, running, feesOut, outCount, feesIn, inCount,
                cupTies, cupGate, basis, paidSoFar, paidCount, revenue);
        return compute(in, fmt, MoneyEvents.ahead(club, MoneyEvents.rows(), today, end.toLocalDate()));
    }
}
