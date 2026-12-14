package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MGR65-DESK: the board's wage budget against the wage bill, one weekly pair in the club's own money. The budget is
 * what the committee may spend on its men a playing week ({@link StartingTerms#engagingMeans}); the bill is what the
 * engagements cost a playing week ({@link ContractTerms#wageBill}). No pair (null) when the board sets no budget.
 */
public record WageBudget(BigDecimal budget, BigDecimal bill, StartingTerms.MeansBasis basis) {

    public WageBudget(BigDecimal budget, BigDecimal bill) {
        this(budget, bill, null);
    }

    /** FIX-REV3-MONEY (REV3-01): the bundle key of the line saying what the budget is reckoned on, or null */
    public String basisKey() {
        return basis != null ? basis.key() : null;
    }

    /** @return true when the bill is over the budget */
    public boolean over() {
        return budget != null && bill.compareTo(budget) > 0;
    }

    /** FIX-REV88-09b: what the bill is over the budget by a week, zero when within or with no budget */
    public BigDecimal overBy() {
        return over() ? bill.subtract(budget) : BigDecimal.ZERO;
    }

    /** FIX-REV88-09b (D46): how the bill stands against the budget, 1 (far beyond) to 5 (within): budget over bill */
    static final String[] KEEPING_KEYS = { "wage_keeping_1", "wage_keeping_2", "wage_keeping_3", "wage_keeping_4",
            "wage_keeping_5" };
    static final double[] KEEPING_CUTS = { 0.4, 0.67, 0.9, 1.0 };

    /** the stars and word band (1..5) of how well the bill keeps to the budget */
    public int keeping() {
        if (budget == null || bill == null || bill.signum() <= 0) {
            return 5;
        }
        double ratio = budget.doubleValue() / bill.doubleValue();
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(ratio, KEEPING_CUTS);
    }

    /**
     * FIX-REV88-09b (D46): the one sentence on the bill against the budget, with words and stars: "over the
     * committee's budget by 12 pounds a week: well over (2 stars)", or that it is within. Null with no budget.
     */
    public String keepingLine(Club club) {
        if (budget == null) {
            return null;
        }
        int band = keeping();
        String word = LanguageModLoader.getValue(KEEPING_KEYS[band - 1]);
        String rated = com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.withText(word,
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(band));
        return over() ? LanguageModLoader.format("wage_over_by", BookMoney.text(club, overBy()), rated)
                : LanguageModLoader.format("wage_within", rated);
    }

    /**
     * FIX-REV3-MONEY (REV3-01): the playing season a wage budget is set for on {@code day}, on the club's own calendar:
     * the season being prepared or played (England's turns on 1 April, a calendar-year country's on 1 January). The
     * chairman's letter, Finances and the committee's means line all read this one, so the figure the letter names is
     * the figure the screens show. Before it the letter of a January Argentine start read the year before's season and
     * an April English start the season closing.
     */
    public static int budgetSeason(Club club, LocalDate day) {
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        return com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar.startYearOf(day, country);
    }

    /** @return the club's pair on the game's day, or null when the board sets no budget (or there is no club or day) */
    public static WageBudget of(SaveGame game, Club club) {
        if (game == null || club == null || game.getGameDate() == null) {
            return null;
        }
        LocalDate day = game.getGameDate().toLocalDate();
        BigDecimal budget;
        StartingTerms.MeansBasis basis;
        try {
            int season = budgetSeason(club, day); // FIX-REV3-MONEY (REV3-01)
            budget = StartingTerms.engagingMeans(game, club, season, day);
            basis = StartingTerms.meansBasis(game, club, season, day);
        } catch (RuntimeException e) {
            return null; // no ground or books to read a budget from
        }
        if (budget == null || budget.signum() <= 0) {
            // R88B-04 (D31): a club in debt whose books leave nothing for wages is not a club with no budget: the
            // committee holds every paid man to the least wage (placeholder, D30)
            BigDecimal floor = bareFloor(club);
            return floor == null ? null : new WageBudget(floor, ContractTerms.wageBill(club, false),
                    StartingTerms.MeansBasis.BOOKS);
        }
        return new WageBudget(budget, ContractTerms.wageBill(club, false), basis);
    }

    /**
     * R88B-04: the budget of an insolvent club (balance below zero) whose books carry no wages: the least wage
     * ({@link StartingTerms#minWageShillings}) for each man on professional terms, at least one; null when the club is
     * solvent. Any club, the player's and the AI's alike.
     */
    public static BigDecimal bareFloor(Club club) {
        if (club == null || BudgetManager.debt(club).signum() <= 0) {
            return null;
        }
        long pros = club.getPlayerContracts() == null ? 0 : club.getPlayerContracts().stream()
                .filter(c -> c != null && !c.isAmateur() && c.getWeeklyWage() != null).count();
        return com.rndmodgames.futtoboru.data.ContractBand.ofShillings(StartingTerms.minWageShillings(club))
                .multiply(BigDecimal.valueOf(Math.max(1, pros)));
    }
}
