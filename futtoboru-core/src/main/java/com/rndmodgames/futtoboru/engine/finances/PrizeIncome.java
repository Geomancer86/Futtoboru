package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;

import com.rndmodgames.futtoboru.data.Club;

/** BUG-09: prize money is income: the balance, the season and month totals, and the season's prize row. */
public final class PrizeIncome {

    private PrizeIncome() {
    }

    /** Books a prize for the club (any club, D31); nothing for a null club or a non-positive amount. */
    public static void book(Club club, BigDecimal amount) {
        if (club == null || amount == null || amount.signum() <= 0) {
            return;
        }
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.add(amount));
        club.setSeasonIncome(club.getSeasonIncome().add(amount));
        club.setMonthIncome(club.getMonthIncome().add(amount));
        club.setSeasonPrizeIncome(club.getSeasonPrizeIncome().add(amount));
    }
}
