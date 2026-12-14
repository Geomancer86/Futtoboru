package com.rndmodgames.futtoboru.engine.finances;

import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * G-12: the season budget and the debt of every club (D31: the player's club and the AI's run on the same rules).
 *
 * <p>Each weekly count ({@code FuttoboruGameEngine}) calls {@link #beforeBooking} (plans the season's budget the first
 * time, charges interest on an overdraft) and, once the week's expenses are taken from the balance,
 * {@link #afterBooking} (tallies actual against budget, works out the debt level, warns the player's inbox).
 *
 * <p><b>Design estimates, none of these figures is sourced.</b> What is historical: 1888-89 clubs lived on gate money
 * and subscriptions, owed their wages and ground rent to guarantors and directors, and an overdraft with the local
 * bank, secured by a committee member's guarantee, was the usual way to carry a bad month; there was no insolvency
 * game over in this model.
 * <ul>
 *   <li>Expected spend: the engagements' wage bill week by week (playing weeks at the weekly wage and expenses,
 *       close-season weeks at the summer pay), plus the ground (rent and upkeep) and the other running costs at what
 *       that first week cost, for every week left of the season.</li>
 *   <li>Expected gates: what the club took in last season; in a club's first season the committee budgets to break
 *       even (gates = expected spend); the same when last season was a stub of under 26 weeks.</li>
 *   <li>Overdraft (FIN-OD, {@link Overdraft}): any negative balance. Interest at Bank Rate ({@link BankRate}, a
 *       dated series) plus a margin a year, charged weekly on the balance the week opened with; a letter when the
 *       rate changes while the club owes.</li>
 *   <li>Facility (FIN-OD): the bank lets the club overdraw a share of an owned ground's value plus what its
 *       guarantors' names stand for; a letter when the debt nears it; past it the guarantors are called at once
 *       ({@link Guarantors}), what is left is lent by the patrons (same interest) and the committee takes alarm.</li>
 *   <li>Levels: 1 in overdraft, 2 at half the facility, 3 over the facility (committee concern, hook for G-05).</li>
 *   <li>Budget warnings: spend 10% over the budget to date after 8 weeks; gates under 75% of the budget to date
 *       after 20 playing weeks.</li>
 * </ul>
 */
public class BudgetManager {

    public static final int MIN_WEEKS_FOR_LAST_GATES = 26;
    public static final int WARN_SPEND_AFTER_WEEKS = 8;
    public static final BigDecimal WARN_SPEND_OVER = new BigDecimal("1.10");
    public static final int WARN_GATES_AFTER_WEEKS = 20;
    public static final BigDecimal WARN_GATES_UNDER = new BigDecimal("0.75");

    private static final String[] DEBT_TITLE = { null, "finances_msg_debt1_title", "finances_msg_debt2_title",
            "finances_msg_debt3_title" };
    private static final String[] DEBT_BODY = { null, "finances_msg_debt1_body", "finances_msg_debt2_body",
            "finances_msg_debt3_body" };

    public static final String MESSAGE_DEBT = "FINANCE_DEBT_";
    public static final String MESSAGE_WAGE_BARE = "FINANCE_WAGE_BARE";
    public static final String MESSAGE_SPEND = "FINANCE_BUDGET_SPEND";
    public static final String MESSAGE_GATES = "FINANCE_BUDGET_GATES";
    public static final String MESSAGE_GUARANTORS = "FINANCE_GUARANTORS";
    /** FIN-OD: the bank writes that the overdraft limit is near */
    public static final String MESSAGE_LIMIT_NEAR = "FINANCE_OVERDRAFT_NEAR";
    /**
     * R88B-04 (D31): once a season, a club in debt whose books carry no wages ({@link WageBudget#bareFloor}) hears from
     * its committee what the wage budget is: the least wage a man (the player's club; every club has the budget)
     */
    private void warnWageBare(Club club, Budget b, LocalDateTime now) {
        if (b.isWageBareWarned() || messages == null || !mine(club) || debt(club).signum() <= 0) {
            return;
        }
        SaveGame g = game != null ? game.get() : null;
        if (g == null || g.getGameDate() == null) {
            return;
        }
        int season = WageBudget.budgetSeason(club, now.toLocalDate());
        java.math.BigDecimal means = com.rndmodgames.futtoboru.engine.contracts.StartingTerms.engagingMeans(g, club, season,
                now.toLocalDate());
        if (means != null && means.signum() > 0) {
            return;
        }
        WageBudget wages = WageBudget.of(g, club);
        if (wages == null) {
            return;
        }
        b.setWageBareWarned(true);
        Object[] args = { MessageManager.formatDay(now.getDayOfMonth(), now.getMonthValue(), now.getYear()),
                BookMoney.text(club, debt(club)), BookMoney.text(club, wages.budget()), BookMoney.text(club, wages.bill()) };
        send(MESSAGE_WAGE_BARE, MessagePriority.NORMAL, LanguageModLoader.format("finances_msg_wage_bare_title", args),
                LanguageModLoader.format("finances_msg_wage_bare_body", args), now);
    }

    /** FIN-OD: the bank's rate changed while the club owes it */
    public static final String MESSAGE_BANK_RATE = "FINANCE_BANK_RATE";

    /** A club's debt level changed (G-05 listens for level 3: the committee's concern) */
    public interface DebtListener {
        void onDebtLevel(Club club, int from, int to);
    }

    private final Supplier<SaveGame> game;
    private final MessageManager messages;
    private final List<DebtListener> listeners = new ArrayList<>();
    private BiFunction<Club, LocalDateTime, ClubExpenses> weekSampler;
    private Supplier<Map<String, BigDecimal>> rules = FinanceRules::rules;
    /** ECO-16: the series a club borrows at (its country's own, else the Bank of England's) and that series' country */
    private java.util.function.Function<Club, List<BankRate.Change>> rates = BankRate::forClub;
    private java.util.function.Function<Club, String> ownSeries = BankRate::ownSeriesOf;

    /** @param messages the inbox for the player's club's warnings (null: no letters) */
    public BudgetManager(Supplier<SaveGame> game, MessageManager messages) {
        this.game = game;
        this.messages = messages;
    }

    /** FIN-OD: the finance rules and the Bank Rate series to use (tests; the loaded data by default) */
    public void setData(Supplier<Map<String, BigDecimal>> rules, Supplier<List<BankRate.Change>> rates) {
        this.rules = rules;
        this.rates = club -> rates.get();
        this.ownSeries = club -> null;
    }

    /** ECO-16: the finance rules, with each club borrowing at its own country's series on the loaded data (tests) */
    public void setRules(Supplier<Map<String, BigDecimal>> rules) {
        this.rules = rules;
        this.rates = BankRate::forClub;
        this.ownSeries = BankRate::ownSeriesOf;
    }

    public void addListener(DebtListener listener) {
        listeners.add(listener);
    }

    /**
     * FIX-ECO: how a playing week would cost a club (the engine's {@link ExpenseCalculator}), for a budget planned in
     * the close season; without one every week is priced like the week booked.
     */
    public void setWeekSampler(BiFunction<Club, LocalDateTime, ClubExpenses> weekSampler) {
        this.weekSampler = weekSampler;
    }

    // -------------------------------------------------------------------------------------------- the week

    /** Before the week's expenses are taken: plan a new season's budget, charge interest on an overdraft */
    public void beforeBooking(Club club, ClubExpenses week, LocalDateTime now) {
        if (club == null || week == null || now == null) {
            return;
        }
        int season = ContractCalendar.seasonOf(now.toLocalDate());
        Budget budget = club.getBudget();
        if (budget == null || budget.getSeason() == null || budget.getSeason() != season) {
            budget = plan(club, week, now.toLocalDate(), season, budget);
            club.setBudget(budget);
        }
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        if (balance.signum() < 0) {
            // FIN-OD: Bank Rate on the day plus the margin, a week's worth on the debt the week opened with;
            // ECO-16: the club's own country's series (Argentina's banks), the Bank of England's elsewhere
            BigDecimal interest = Overdraft.weeklyInterest(balance.negate(),
                    Overdraft.annualRate(rates.apply(club), rules.get(), now.toLocalDate()));
            week.setInterestExpenses(interest);
            week.calculateTotal();
        }
    }

    /** After the week's expenses are taken: tally, level, warnings */
    public void afterBooking(Club club, ClubExpenses week, LocalDateTime now) {
        Budget budget = club != null ? club.getBudget() : null;
        if (budget == null || week == null || now == null) {
            return;
        }
        LocalDate day = now.toLocalDate();
        budget.setWeeksDone(budget.getWeeksDone() + 1);
        if (!ContractCalendar.isCloseSeason(club, day)) {
            budget.setPlayingWeeksDone(budget.getPlayingWeeksDone() + 1);
        }
        BigDecimal ground = week.getStadiumRent().add(week.getStadiumMaintenance()).add(week.getPitchMaintenance());
        BigDecimal interest = week.getInterestExpenses();
        budget.setActualWages(budget.getActualWages().add(week.getPlayerWages()));
        budget.setActualGround(budget.getActualGround().add(ground));
        budget.setActualInterest(budget.getActualInterest().add(interest));
        budget.setActualOther(budget.getActualOther()
                .add(week.getTotalExpenses().subtract(week.getPlayerWages()).subtract(ground).subtract(interest)));
        budget.setActualGates(club.getSeasonIncome());
        callGuarantors(club, budget, now);

        int previous = budget.getLastLevel();
        int to = debtLevel(club);
        budget.setCommitteeConcern(to >= 3);
        if (to > budget.getWarnedLevel()) {
            warnDebt(club, to, now);
            budget.setWarnedLevel(to);
        } else if (to == 0) {
            budget.setWarnedLevel(0);
        }
        warnLimitNear(club, budget, now);
        warnBankRate(club, now);
        warnWageBare(club, budget, now);
        if (to != previous) {
            for (DebtListener l : listeners) {
                l.onDebtLevel(club, previous, to);
            }
            Log.info(Log.ENGINE_GAME, "BudgetManager", club.getName() + " debt level " + previous + " -> " + to
                    + " (balance " + BookMoney.text(club, club.getClubBalance()) + ")");
        }
        budget.setLastLevel(to);
        warnBudget(club, budget, now);
    }

    /**
     * FIX-DEBT (D31): once a season, from the day the retained list opens, a club in debt calls on its guarantors
     * ({@link Guarantors}); the player's club reads what they paid in a letter.
     */
    private void callGuarantors(Club club, Budget budget, LocalDateTime now) {
        if (budget.isGuarantorsCalled() || debt(club).signum() <= 0) {
            return;
        }
        // FIN-OD: past the bank's limit the guarantors are called at once, not at the season's end
        boolean pastLimit = budget.getFacilityLimit() != null && budget.getFacilityLimit().signum() > 0
                && debt(club).compareTo(budget.getFacilityLimit()) > 0;
        if (!pastLimit && !Guarantors.due(now.toLocalDate())) {
            return;
        }
        budget.setGuarantorsCalled(true);
        SaveGame g = game != null ? game.get() : null;
        String standing = g != null ? com.rndmodgames.futtoboru.engine.contracts.ContractManager.standingOf(g, club,
                budget.getSeason()) : null;
        BigDecimal paid = Guarantors.amount(club, standing, level(g, now.toLocalDate()));
        if (paid.signum() <= 0) {
            return;
        }
        BigDecimal owed = debt(club);
        Guarantors.book(club, paid, now);
        Log.info(Log.ENGINE_GAME, "BudgetManager", club.getName() + "'s guarantors paid in " + BookMoney.text(club, paid)
                + " of a debt of " + BookMoney.text(club, owed));
        if (messages != null && mine(club)) {
            Object[] args = { MessageManager.formatDay(now.getDayOfMonth(), now.getMonthValue(), now.getYear()),
                    BookMoney.text(club, paid), BookMoney.text(club, owed), BookMoney.text(club, debt(club)) };
            send(MESSAGE_GUARANTORS, MessagePriority.NORMAL,
                    LanguageModLoader.format("finances_msg_guarantors_title", args),
                    LanguageModLoader.format(pastLimit ? "finances_msg_guarantors_limit_body"
                            : "finances_msg_guarantors_body", args), now);
        }
    }

    // ------------------------------------------------------------------------------------------- planning

    private Budget plan(Club club, ClubExpenses week, LocalDate from, int season, Budget last) {
        Budget b = new Budget();
        b.setSeason(season);
        int weeks = 0;
        int playing = 0;
        BigDecimal wages = BigDecimal.ZERO;
        // ECO-06: the wage bill is contract terms (engine pounds), the budget is books (the club's money)
        BigDecimal season35 = ContractTerms.wageBill(club, false);
        BigDecimal summer = ContractTerms.wageBill(club, true);
        // FIX-REV88-09b: the wage row is the committee's own weekly wage budget (WageBudget.of, the figure its letter
        // and the Finances line name), not the bill the club happens to have engaged; the bill is judged against it
        WageBudget committee = WageBudget.of(game != null ? game.get() : null, club);
        if (committee != null) {
            season35 = committee.budget();
            summer = summer.min(committee.budget());
        }
        // FIX-ECO: the close season's running costs are lower than a playing week's; a budget planned in the close
        // season prices its playing weeks on a sampled October week (ARG-PLAY-2: the league's second month, May 1893)
        ClubExpenses playingWeek = week;
        if (ContractCalendar.isCloseSeason(from) && weekSampler != null) {
            ClubExpenses sample = weekSampler.apply(club, SeasonWindow.leagueMonthsStart(season).plusMonths(1).atStartOfDay());
            if (sample != null) {
                playingWeek = sample;
            }
        }
        BigDecimal ground = BigDecimal.ZERO;
        BigDecimal other = BigDecimal.ZERO;
        LocalDate end = ContractCalendar.seasonEnd(season).toLocalDate();
        for (LocalDate d = from; !d.isAfter(end); d = d.plusWeeks(1)) {
            weeks++;
            ClubExpenses like = week;
            if (ContractCalendar.isCloseSeason(d)) {
                wages = wages.add(summer);
            } else {
                playing++;
                wages = wages.add(season35);
                like = playingWeek;
            }
            ground = ground.add(groundOf(like));
            other = other.add(otherOf(like));
        }
        b.setWeeksPlanned(weeks);
        b.setPlayingWeeksPlanned(playing);
        b.setExpectedWages(wages);
        b.setExpectedGround(ground);
        b.setExpectedOther(other);
        BigDecimal spend = b.expectedSpend();
        // last season's gates count when a good part of it was played (a game starting in April has a 4-week stub)
        BigDecimal lastGates = last != null && last.getWeeksDone() >= MIN_WEEKS_FOR_LAST_GATES ? last.getActualGates()
                : BigDecimal.ZERO;
        b.setExpectedGates(lastGates != null && lastGates.signum() > 0 ? lastGates : spend);
        // FIN-OD: the facility is what secures it, an owned ground's share and the guarantors' names
        SaveGame g = game != null ? game.get() : null;
        String standing = g != null ? com.rndmodgames.futtoboru.engine.contracts.ContractManager.standingOf(g, club,
                season) : null;
        b.setFacilityLimit(com.rndmodgames.futtoboru.engine.era.Consequences.creditEnded(g, club)
                ? BigDecimal.ZERO // ASM-23b: a club in administration has lost its bank's facility
                : Overdraft.limit(club, standing, rules.get(), level(g, from)));
        if (last != null) {
            b.setNearWarned(last.isNearWarned());
            b.setWageBareWarned(last.isWageBareWarned());
            b.setWarnedLevel(last.getWarnedLevel());
            b.setCommitteeConcern(last.isCommitteeConcern());
            b.setLastLevel(last.getLastLevel());
        }
        return b;
    }

    /** ECO65-WALK: the price level of {@code day} for the overdraft's figures (pounds of 1888, like the running costs) */
    private static BigDecimal level(SaveGame g, LocalDate day) {
        FinanceRules.Base base = FinanceRules.base(FinanceRules.OVERDRAFT_GUARANTEE_LEAGUE);
        return com.rndmodgames.futtoboru.system.newgame.Inflation.costFactor(g, day, base.baseYear(), base.currency());
    }

    /** A week's ground: rent and upkeep */
    private static BigDecimal groundOf(ClubExpenses week) {
        return week.getStadiumRent().add(week.getStadiumMaintenance()).add(week.getPitchMaintenance());
    }

    /** A week's running costs other than wages, ground and interest */
    private static BigDecimal otherOf(ClubExpenses week) {
        return week.getTotalExpenses().subtract(week.getPlayerWages()).subtract(groundOf(week))
                .subtract(week.getInterestExpenses());
    }

    // ----------------------------------------------------------------------------------------------- debt

    /** What the club owes: its overdraft (a negative balance), else nothing */
    public static BigDecimal debt(Club club) {
        BigDecimal balance = club != null ? club.getClubBalance() : null;
        return balance != null && balance.signum() < 0 ? balance.negate() : BigDecimal.ZERO;
    }

    /** The part of the debt the bank carries (up to the facility) */
    public static BigDecimal bankDebt(Club club) {
        Budget b = club != null ? club.getBudget() : null;
        BigDecimal debt = debt(club);
        return b == null ? debt : debt.min(b.getFacilityLimit());
    }

    /** The part of the debt above the facility: the patrons' loans */
    public static BigDecimal patronDebt(Club club) {
        return debt(club).subtract(bankDebt(club));
    }

    /** 0 no debt, 1 in overdraft, 2 at half the facility, 3 over the facility */
    public static int debtLevel(Club club) {
        BigDecimal debt = debt(club);
        if (debt.signum() <= 0) {
            return 0;
        }
        Budget b = club.getBudget();
        BigDecimal limit = b != null ? b.getFacilityLimit() : BigDecimal.ZERO;
        if (limit.signum() <= 0) {
            return 1;
        }
        if (debt.compareTo(limit) > 0) {
            return 3;
        }
        return debt.compareTo(limit.divide(BigDecimal.valueOf(2), 2, RoundingMode.HALF_UP)) >= 0 ? 2 : 1;
    }

    // ------------------------------------------------------------------------------------------- warnings

    private boolean mine(Club club) {
        SaveGame g = game != null ? game.get() : null;
        return g != null && g.getCurrentClub() != null && g.getCurrentClub().getId() != null
                && g.getCurrentClub().getId().equals(club.getId());
    }

    private void warnDebt(Club club, int level, LocalDateTime now) {
        if (messages == null || !mine(club)) {
            return;
        }
        Budget b = club.getBudget();
        Object[] args = { MessageManager.formatDay(now.getDayOfMonth(), now.getMonthValue(), now.getYear()),
                BookMoney.text(club, debt(club)), BookMoney.text(club, b.getFacilityLimit()) };
        send(MESSAGE_DEBT + level, level >= 3 ? MessagePriority.URGENT : MessagePriority.NORMAL,
                LanguageModLoader.format(DEBT_TITLE[level], args), LanguageModLoader.format(DEBT_BODY[level], args), now);
    }

    /** FIN-OD: once until the club is out of debt, the bank writes when the debt nears the limit (player's club) */
    private void warnLimitNear(Club club, Budget b, LocalDateTime now) {
        BigDecimal debt = debt(club);
        if (debt.signum() <= 0) {
            b.setNearWarned(false);
            return;
        }
        if (b.isNearWarned() || !Overdraft.near(debt, b.getFacilityLimit(), rules.get())) {
            return;
        }
        b.setNearWarned(true);
        if (messages == null || !mine(club)) {
            return;
        }
        Object[] args = { MessageManager.formatDay(now.getDayOfMonth(), now.getMonthValue(), now.getYear()),
                BookMoney.text(club, debt), BookMoney.text(club, b.getFacilityLimit()),
                BookMoney.text(club, b.getFacilityLimit().subtract(debt)) };
        send(MESSAGE_LIMIT_NEAR, MessagePriority.NORMAL, LanguageModLoader.format("finances_msg_limit_near_title", args),
                LanguageModLoader.format("finances_msg_limit_near_body", args), now);
    }

    /** FIN-OD: the bank's rate changed in the week to {@code now} while the player's club owes it: a letter */
    private void warnBankRate(Club club, LocalDateTime now) {
        if (messages == null || !mine(club) || debt(club).signum() <= 0) {
            return;
        }
        List<BankRate.Change> series = rates.apply(club);
        LocalDate day = now.toLocalDate();
        BankRate.Change changed = BankRate.changedBetween(series, day.minusDays(7), day);
        if (changed == null) {
            return;
        }
        BigDecimal rate = Overdraft.annualRate(series, rules.get(), day);
        Object[] args = { MessageManager.formatDay(now.getDayOfMonth(), now.getMonthValue(), now.getYear()),
                Overdraft.percent(changed.rate()), Overdraft.percent(rate), BookMoney.text(club, debt(club)),
                BookMoney.text(club, Overdraft.weeklyInterest(debt(club), rate)) };
        String why = LanguageModLoader.format(Overdraft.whyKey(series, day, ownSeries.apply(club)),
                Overdraft.percent(changed.rate()));
        send(MESSAGE_BANK_RATE, MessagePriority.NORMAL, LanguageModLoader.format("finances_msg_bank_rate_title", args),
                why + " " + LanguageModLoader.format("finances_msg_bank_rate_body", args), now);
    }

    // ------------------------------------------------------------------------------------- for the screen

    /** FIN-OD: what an overdraft costs a year on {@code day} on the loaded data, in per cent */
    public static BigDecimal annualRate(LocalDate day) {
        return Overdraft.annualRate(BankRate.series(), FinanceRules.rules(), day);
    }

    /** ECO-16: what {@code club}'s overdraft costs a year on {@code day}: its country's series plus the margin */
    public static BigDecimal annualRate(Club club, LocalDate day) {
        return Overdraft.annualRate(BankRate.forClub(club), FinanceRules.rules(), day);
    }

    /** FIN-OD: this week's interest on the club's debt at the rate of {@code day} (book money; none out of debt) */
    public static BigDecimal weeklyInterest(Club club, LocalDate day) {
        return Overdraft.weeklyInterest(debt(club), annualRate(club, day));
    }

    /** FIN-OD: the why line of the bank's rate on {@code day}: "The Bank has raised its rate to 6 per cent..." */
    public static String bankRateWhy(LocalDate day) {
        return bankRateWhy(null, day);
    }

    /** ECO-16: the why line of the rate {@code club} borrows at on {@code day} (its country's bank, else the Bank's) */
    public static String bankRateWhy(Club club, LocalDate day) {
        List<BankRate.Change> series = BankRate.forClub(club);
        String key = Overdraft.whyKey(series, day, BankRate.ownSeriesOf(club));
        return key == null ? "" : LanguageModLoader.format(key, Overdraft.percent(BankRate.on(series, day)));
    }

    /** ECO-16: the screen's rate line for {@code club} on {@code day}: the base rate and what the overdraft costs */
    public static String bankRateLine(Club club, LocalDate day) {
        List<BankRate.Change> series = BankRate.forClub(club);
        return LanguageModLoader.format(Overdraft.rateLineKey(BankRate.ownSeriesOf(club)),
                Overdraft.percent(BankRate.on(series, day)), Overdraft.percent(annualRate(club, day)));
    }

    private void warnBudget(Club club, Budget b, LocalDateTime now) {
        if (messages == null || !mine(club)) {
            return;
        }
        String season = ContractCalendar.seasonName(b.getSeason());
        if (!b.isSpendWarned() && b.getWeeksDone() >= WARN_SPEND_AFTER_WEEKS && b.spendToDate().signum() > 0
                && b.actualSpend().compareTo(b.spendToDate().multiply(WARN_SPEND_OVER)) > 0) {
            b.setSpendWarned(true);
            Object[] args = { season, BookMoney.text(club, b.actualSpend()), BookMoney.text(club, b.spendToDate()) };
            send(MESSAGE_SPEND, MessagePriority.NORMAL, LanguageModLoader.format("finances_msg_spend_title", args),
                    LanguageModLoader.format("finances_msg_spend_body", args), now);
        }
        if (!b.isGatesWarned() && b.getPlayingWeeksDone() >= WARN_GATES_AFTER_WEEKS && b.gatesToDate().signum() > 0
                && b.getActualGates().compareTo(b.gatesToDate().multiply(WARN_GATES_UNDER)) < 0) {
            b.setGatesWarned(true);
            Object[] args = { season, BookMoney.text(club, b.getActualGates()), BookMoney.text(club, b.gatesToDate()) };
            send(MESSAGE_GATES, MessagePriority.NORMAL, LanguageModLoader.format("finances_msg_gates_title", args),
                    LanguageModLoader.format("finances_msg_gates_body", args), now);
        }
    }

    private void send(String type, MessagePriority priority, String title, String body, LocalDateTime now) {
        Message m = new Message();
        m.setCategory(MessageCategory.SYSTEM);
        m.setMessageType(type);
        m.setPriority(priority);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setMessageTime(now);
        m.setActionScreen(GameScreenId.FINANCES);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        messages.deliverMessage(m);
    }
}
