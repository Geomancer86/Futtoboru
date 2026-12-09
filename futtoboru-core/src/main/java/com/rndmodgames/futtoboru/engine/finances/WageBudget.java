package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * MGR65-DESK: the board's wage budget against the wage bill, one weekly pair in the club's own money. The budget is
 * what the committee may spend on its men a playing week ({@link StartingTerms#engagingMeans}); the bill is what the
 * engagements cost a playing week ({@link ContractTerms#wageBill}). No pair (null) when the board sets no budget.
 */
public record WageBudget(BigDecimal budget, BigDecimal bill) {

    /** @return true when the bill is over the budget */
    public boolean over() {
        return budget != null && bill.compareTo(budget) > 0;
    }

    /** @return the club's pair on the game's day, or null when the board sets no budget (or there is no club or day) */
    public static WageBudget of(SaveGame game, Club club) {
        if (game == null || club == null || game.getGameDate() == null) {
            return null;
        }
        LocalDate day = game.getGameDate().toLocalDate();
        BigDecimal budget;
        try {
            budget = StartingTerms.engagingMeans(game, club, SeasonCalendar.defaultStartYearOf(day), day);
        } catch (RuntimeException e) {
            return null; // no ground or books to read a budget from
        }
        if (budget == null || budget.signum() <= 0) {
            return null;
        }
        return new WageBudget(budget, ContractTerms.wageBill(club, false));
    }
}
