package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/** BUG-09: a prize is season income as well as balance, so season profit equals the balance change. */
class PrizeIncomeTests {

    @Test
    void prizeIsIncomeAndBalance() {
        Club club = new Club();
        club.setClubBalance(new BigDecimal("100"));
        PrizeIncome.book(club, new BigDecimal("500"));
        PrizeIncome.book(club, new BigDecimal("250"));
        assertEquals(0, new BigDecimal("850").compareTo(club.getClubBalance()));
        assertEquals(0, new BigDecimal("750").compareTo(club.getSeasonIncome()));
        assertEquals(0, new BigDecimal("750").compareTo(club.getMonthIncome()));
        assertEquals(0, new BigDecimal("750").compareTo(club.getSeasonPrizeIncome()));
        assertEquals(0, club.getClubBalance().subtract(new BigDecimal("100"))
                .compareTo(club.getSeasonIncome().subtract(club.getSeasonExpenditure())), "profit = balance change");
    }

    @Test
    void nullClubOrAmountBooksNothing() throws java.io.IOException {
        PrizeIncome.book(null, BigDecimal.TEN);
        Club club = new Club();
        PrizeIncome.book(club, null);
        assertEquals(0, club.getSeasonPrizeIncome().signum());
        LanguageBundleKeysTest.assertKeyInAllBundles("finances_income_prize");
        LanguageBundleKeysTest.assertKeyInAllBundles("finances_income_subscriptions");
    }
}
