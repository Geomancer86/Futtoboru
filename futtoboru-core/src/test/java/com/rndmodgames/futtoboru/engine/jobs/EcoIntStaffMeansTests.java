package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * ECO-INT (D31): an AI club of a book money agrees no staff wage above its players' average week (1967 interior clubs
 * paid five staff men m$n 2.2M a year on a squad bill of 2.3M). A club in pounds is untouched.
 */
class EcoIntStaffMeansTests extends BaseTest {

    @AfterEach
    void reset() {
        BookMoney.useDay(null);
    }

    private static void pay(Club club, String weekly) {
        PlayerContract c = new PlayerContract();
        c.setIsActive(true);
        c.setWeeklyWage(new BigDecimal(weekly));
        c.setSummerWage(new BigDecimal(weekly));
        club.getPlayerContracts().add(c);
    }

    @Test
    void anAiBookMoneyClubPaysItsStaffNoMoreThanItsPlayersAverage() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(LocalDateTime.of(1967, 1, 15, 12, 0));
        BookMoney.useDay(LocalDate.of(1967, 1, 15));
        Club ai = world.club(1);
        ai.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        ai.setBookCurrency("ars-mn");
        pay(ai, "2000");
        pay(ai, "4000"); // an average week of m$n 3,000
        BigDecimal rate = BookMoney.rate(ai);
        int ask = 100 * 240; // a trainer's £100 a week
        int agreed = TrainerHiring.meansCap(world.game, ai, ask);
        assertTrue(agreed < ask, "capped: " + agreed);
        BigDecimal agreedBooks = BookMoney.toBooks(ai, new BigDecimal(agreed).divide(BigDecimal.valueOf(240), 4,
                java.math.RoundingMode.HALF_UP));
        assertTrue(agreedBooks.compareTo(new BigDecimal("3000")) <= 0, "no more than m$n 3,000: " + agreedBooks);
        assertTrue(agreedBooks.compareTo(new BigDecimal("2900")) > 0 || rate.signum() == 0, "and about it: " + agreedBooks);
        assertEquals(6, TrainerHiring.meansCap(world.game, ai, 6), "a cheap ask stays");
    }

    @Test
    void aPoundClubIsUntouched() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club ai = world.club(1);
        pay(ai, "2");
        assertEquals(24000, TrainerHiring.meansCap(world.game, ai, 24000));
    }
}
