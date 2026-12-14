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
        assertEquals(0, MemberClubs.works(world.game, ai, m, day, null).signum(), "the first month only sets the base");
        ai.setClubBalance(new BigDecimal("1100000"));
        BigDecimal spent = MemberClubs.works(world.game, ai, m, day.plusMonths(1), null);
        assertEquals(0, new BigDecimal("80000.00").compareTo(spent), "80% of the 100,000 gain: " + spent);
        assertEquals(0, new BigDecimal("1020000.00").compareTo(ai.getClubBalance()));
        ai.setClubBalance(new BigDecimal("900000"));
        assertEquals(0, MemberClubs.works(world.game, ai, m, day.plusMonths(2), null).signum(), "a loss month takes nothing back");
        // JUJ-01: base is a high-water mark: a dip and a recovery below it is not skimmed; only a new high is
        ai.setClubBalance(new BigDecimal("100000"));
        MemberClubs.works(world.game, ai, m, day.plusMonths(3), null);
        ai.setClubBalance(new BigDecimal("1000000"));
        assertEquals(0, MemberClubs.works(world.game, ai, m, day.plusMonths(4), null).signum(), "mending a dip takes nothing");
        ai.setClubBalance(new BigDecimal("1200000"));
        BigDecimal high = MemberClubs.works(world.game, ai, m, day.plusMonths(5), null);
        assertEquals(0, new BigDecimal("144000.00").compareTo(high), "80% of the 180,000 above the old high: " + high);
    }

    @Test
    void aFeeWindfallOnAClubInDebtIsDrawnDownOnTheNextFirstDownToItsReserve() {
        // FIX-ARG68-E: a sale booked after the month's works (a 5M fee on a balance of -527k) is no rule gap: the next
        // first of the month spends 80% of the gain, never below the reserve
        Club[] c = new Club[1];
        EngineTestWorld world = argentine(c);
        Club ai = c[0];
        LocalDate day = LocalDate.of(1967, 12, 1);
        ClubMembership m = new ClubMembership();
        ai.setMembership(m);
        ai.setClubBalance(new BigDecimal("-527000"));
        MemberClubs.works(world.game, ai, m, day, null);
        ai.setClubBalance(new BigDecimal("4500000"));
        BigDecimal spent = MemberClubs.works(world.game, ai, m, day.plusMonths(1), null);
        assertEquals(0, new BigDecimal("4021600.00").compareTo(spent), "80% of the 5,027,000 gain: " + spent);
        assertEquals(0, new BigDecimal("478400.00").compareTo(ai.getClubBalance()));
    }

    @Test
    void aPoundClubSpendsNothingOnWorks() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club pounds = world.club(1);
        ClubMembership m = new ClubMembership();
        pounds.setClubBalance(new BigDecimal("100"));
        MemberClubs.works(world.game, pounds, m, LocalDate.of(1967, 2, 1), null);
        pounds.setClubBalance(new BigDecimal("500"));
        assertEquals(0, MemberClubs.works(world.game, pounds, m, LocalDate.of(1967, 3, 1), null).signum());
    }

    @Test
    void thePlayersClubSpendsNothingUntilTheSecretaryAcceptsAndMayKeepOrHalveIt() {
        Club[] c = new Club[1];
        EngineTestWorld world = argentine(c);
        Club mine = c[0];
        com.rndmodgames.futtoboru.data.Person me = new com.rndmodgames.futtoboru.data.Person();
        me.setCurrentClubId(mine.getId());
        world.game.setOwner(me);
        LocalDate day = LocalDate.of(1967, 2, 1);
        ClubMembership m = new ClubMembership();
        mine.setMembership(m);
        mine.setClubBalance(new BigDecimal("1000000"));
        MemberClubs.works(world.game, mine, m, day, null);
        mine.setClubBalance(new BigDecimal("1100000"));
        assertEquals(0, MemberClubs.works(world.game, mine, m, day.plusMonths(1), null).signum(), "nothing booked yet");
        assertEquals(0, new BigDecimal("1100000").compareTo(mine.getClubBalance()), "the balance is untouched");
        assertEquals(0, new BigDecimal("80000.00").compareTo(m.getWorksOffer()), "the offer is held");
        int before = mine.getExpensesHistory().size();
        assertEquals(0, new BigDecimal("40000.00").compareTo(
                WorksProposals.answer(mine, WorksProposals.SMALLER, LocalDateTime.of(1967, 3, 2, 0, 0))));
        assertEquals(before + 1, mine.getExpensesHistory().size(), "booked once on answer");
        assertEquals(0, new BigDecimal("1060000.00").compareTo(mine.getClubBalance()));
        assertEquals(null, WorksProposals.answer(mine, WorksProposals.ACCEPT, LocalDateTime.of(1967, 3, 2, 0, 0)), "no open offer");
        // a second month: accept in full; and keeping it books nothing but dips the mood
        mine.setClubBalance(new BigDecimal("1200000"));
        MemberClubs.works(world.game, mine, m, day.plusMonths(2), null);
        assertEquals(0, new BigDecimal("112000.00").compareTo(m.getWorksOffer()));
        assertEquals(0, new BigDecimal("112000.00").compareTo(
                WorksProposals.answer(mine, WorksProposals.ACCEPT, LocalDateTime.of(1967, 4, 2, 0, 0))));
        mine.setClubBalance(new BigDecimal("1400000"));
        MemberClubs.works(world.game, mine, m, day.plusMonths(3), null);
        int mood = com.rndmodgames.futtoboru.engine.fans.Supporters.of(mine).getMood();
        assertEquals(0, WorksProposals.answer(mine, WorksProposals.KEEP, LocalDateTime.of(1967, 5, 2, 0, 0)).signum());
        assertTrue(com.rndmodgames.futtoboru.engine.fans.Supporters.of(mine).getMood() <= mood, "the socios grumble");
        assertEquals(0, new BigDecimal("1400000").compareTo(mine.getClubBalance()));
    }

    @Test
    void thePlayersClubWellAboveItsReserveIsOfferedWorksEvenInAMonthWithNoGain() {
        // JUJ-02: Jujuy sat on 2.7-3.8M with one letter in fifteen months: the gain rule stayed silent
        Club[] c = new Club[1];
        EngineTestWorld world = argentine(c);
        Club mine = c[0];
        com.rndmodgames.futtoboru.data.Person me = new com.rndmodgames.futtoboru.data.Person();
        me.setCurrentClubId(mine.getId());
        world.game.setOwner(me);
        LocalDate day = LocalDate.of(1967, 2, 1);
        ClubMembership m = new ClubMembership();
        mine.setMembership(m);
        mine.setClubBalance(new BigDecimal("3000000")); // reserve 156,000; above two of them
        MemberClubs.works(world.game, mine, m, day, null);
        assertTrue(m.getWorksOffer() != null && m.getWorksOffer().signum() > 0, "offered with no gain: " + m.getWorksOffer());
        WorksProposals.answer(mine, WorksProposals.KEEP, day.atStartOfDay());
        mine.setClubBalance(new BigDecimal("200000")); // near the reserve: silent
        MemberClubs.works(world.game, mine, m, day.plusMonths(1), null);
        assertEquals(null, m.getWorksOffer());
    }

    @Test
    void eachMonthsWorksLetterHasItsOwnTitleSoTheInboxKeepsEveryOne() {
        // FIX-JUJ-B (JUJ-02): MessageManager drops a letter whose type and title repeat; only the first ever arrived
        Club[] c = new Club[1];
        EngineTestWorld world = argentine(c);
        Club mine = c[0];
        java.util.List<com.rndmodgames.futtoboru.data.Message> sent = new java.util.ArrayList<>();
        com.rndmodgames.futtoboru.engine.messages.MessageManager inbox = new com.rndmodgames.futtoboru.engine.messages.MessageManager(null) {
            @Override
            public void deliverMessage(com.rndmodgames.futtoboru.data.Message message) {
                sent.add(message);
            }
        };
        mine.setMembership(new ClubMembership());
        WorksProposals.propose(mine, new BigDecimal("1000"), LocalDate.of(1967, 2, 1).atStartOfDay(), inbox);
        WorksProposals.propose(mine, new BigDecimal("1000"), LocalDate.of(1967, 3, 1).atStartOfDay(), inbox);
        assertEquals(2, sent.size());
        assertTrue(!sent.get(0).getTitle().equals(sent.get(1).getTitle()), sent.get(0).getTitle());
    }
}
