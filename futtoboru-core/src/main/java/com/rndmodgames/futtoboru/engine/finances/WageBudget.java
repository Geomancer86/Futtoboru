package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.system.SaveGame;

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
            return null;
        }
        return new WageBudget(budget, ContractTerms.wageBill(club, false), basis);
    }
}
