package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * ECO-ARG-B (D31): books level, one test per cause. A club of its own money pays its secretary and (AI) its staff no
 * more than its squad's bill allows, and a member club spends most of a month's surplus on its institution above a
 * reserve, a loss month taking nothing back; a club in pounds is untouched.
 */
class EcoArgBBooksTests extends BaseTest {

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

    private EngineTestWorld argentine(Club[] out) {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(LocalDateTime.of(1967, 1, 15, 12, 0));
        BookMoney.useDay(LocalDate.of(1967, 1, 15));
        Club ai = world.club(1);
        ai.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        ai.setBookCurrency("ars-mn");
        pay(ai, "2000");
        pay(ai, "4000"); // an average week of m$n 3,000
        out[0] = ai;
        return world;
    }

    @Test
    void theSecretaryOfASmallClubIsPaidHalfAnAveragePlayerWeekAtMost() {
        Club[] c = new Club[1];
        argentine(c);
        BigDecimal base = new BigDecimal("2000"); // far above half of m$n 3,000 once in pounds
        BigDecimal paid = ExpenseCalculator.secretaryCap(c[0], base);
        BigDecimal inBooks = BookMoney.toBooks(c[0], paid);
        assertTrue(inBooks.compareTo(new BigDecimal("1501")) < 0, "half of m$n 3,000: " + inBooks);
        assertEquals(0, new BigDecimal("0.01").compareTo(ExpenseCalculator.secretaryCap(c[0], new BigDecimal("0.01"))),
                "a cheap secretary stays");
    }

    @Test
    void aPoundClubPaysTheBaseSecretaryAndStaff() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club pounds = world.club(1);
        pay(pounds, "2");
        assertEquals(0, new BigDecimal("1.50").compareTo(ExpenseCalculator.secretaryCap(pounds, new BigDecimal("1.50"))));
        assertEquals(0, new BigDecimal("9.00").compareTo(
                ExpenseCalculator.staffCap(world.game, pounds, new BigDecimal("9.00"))));
    }

    @Test
    void anAiClubStaffWeekIsAQuarterOfItsPlayersBillAtMostButThePlayersClubIsFree() {
        Club[] c = new Club[1];
        EngineTestWorld world = argentine(c);
        Club ai = c[0];
        BigDecimal bigStaff = new BigDecimal("5000");
        BigDecimal capped = ExpenseCalculator.staffCap(world.game, ai, bigStaff);
        // the squad's week is m$n 6,000: a quarter is m$n 1,500
        assertTrue(BookMoney.toBooks(ai, capped).compareTo(new BigDecimal("1501")) < 0, "capped: " + capped);
        com.rndmodgames.futtoboru.data.Person me = new com.rndmodgames.futtoboru.data.Person();
        me.setCurrentClubId(ai.getId());
        world.game.setOwner(me);
        assertEquals(0, bigStaff.compareTo(ExpenseCalculator.staffCap(world.game, ai, bigStaff)), "the player's club is free");
    }

    @Test
    void aMemberClubSpendsMostOfAMonthsGainAboveItsReserveAndNothingInALossMonth() {
        Club[] c = new Club[1];
        EngineTestWorld world = argentine(c);
        Club ai = c[0];
        LocalDate day = LocalDate.of(1967, 2, 1);
        ClubMembership m = new ClubMembership();
        ai.setMembership(m);
        // the squad bill is m$n 6,000 a week: 312,000 a year, a reserve of 156,000
        ai.setClubBalance(new BigDecimal("1000000"));
        assertEquals(0, MemberClubs.works(world.game, ai, m, day).signum(), "the first month only sets the base");
        ai.setClubBalance(new BigDecimal("1100000"));
        BigDecimal spent = MemberClubs.works(world.game, ai, m, day.plusMonths(1));
        assertEquals(0, new BigDecimal("80000.00").compareTo(spent), "80% of the 100,000 gain: " + spent);
        assertEquals(0, new BigDecimal("1020000.00").compareTo(ai.getClubBalance()));
        ai.setClubBalance(new BigDecimal("900000"));
        assertEquals(0, MemberClubs.works(world.game, ai, m, day.plusMonths(2)).signum(), "a loss month takes nothing back");
        // below the reserve nothing is spent: a gain of 100,000 on a balance of 200,000 leaves the 156,000 standing
        ai.setClubBalance(new BigDecimal("100000"));
        MemberClubs.works(world.game, ai, m, day.plusMonths(3));
        ai.setClubBalance(new BigDecimal("200000"));
        BigDecimal limited = MemberClubs.works(world.game, ai, m, day.plusMonths(4));
        assertEquals(0, new BigDecimal("44000.00").compareTo(limited), "only what stands above the reserve: " + limited);
    }

    @Test
    void aPoundClubSpendsNothingOnWorks() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club pounds = world.club(1);
        ClubMembership m = new ClubMembership();
        pounds.setClubBalance(new BigDecimal("100"));
        MemberClubs.works(world.game, pounds, m, LocalDate.of(1967, 2, 1));
        pounds.setClubBalance(new BigDecimal("500"));
        assertEquals(0, MemberClubs.works(world.game, pounds, m, LocalDate.of(1967, 3, 1)).signum());
    }
}
