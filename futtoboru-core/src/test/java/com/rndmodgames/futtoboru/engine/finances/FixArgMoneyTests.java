package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubMembership;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.committee.FamousFriendlies;
import com.rndmodgames.futtoboru.engine.season.SplitYear;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** FIX-ARGMONEY (BIG67-04..06): the national stage charges the occasion step, a works letter debits once, AI outgo fits its means. */
class FixArgMoneyTests extends BaseTest {

    @AfterEach
    void reset() {
        BookMoney.useDay(null);
    }

    @Test
    void aNationalStageTieOfALeagueMatchChargesTheOccasionStepButAnOrdinaryLeagueMatchDoesNot() {
        Match ordinary = new Match();
        ordinary.setMatchType(Match.LEAGUE_MATCH);
        ordinary.setMatchDateTime(LocalDateTime.of(1967, 6, 11, 15, 0));
        assertFalse(GatePrice.isOccasion(ordinary));
        Match national = new Match();
        national.setMatchType(Match.LEAGUE_MATCH);
        national.setBracketPath(SplitYear.NAC);
        national.setMatchDateTime(LocalDateTime.of(1967, 9, 10, 15, 0));
        assertTrue(GatePrice.isOccasion(national));
    }

    @Test
    void anAcceptedWorksLetterDebitsTheBalanceOnceAndTheNextMonthWithoutNewGainOffersNothing() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        BookMoney.useDay(LocalDate.of(1967, 1, 15));
        Club mine = world.club(1);
        mine.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        mine.setBookCurrency("ars-mn");
        com.rndmodgames.futtoboru.data.Person me = new com.rndmodgames.futtoboru.data.Person();
        me.setCurrentClubId(mine.getId());
        world.game.setOwner(me);
        ClubMembership m = new ClubMembership();
        mine.setMembership(m);
        mine.setClubBalance(new BigDecimal("1000000"));
        LocalDate day = LocalDate.of(1967, 2, 1);
        MemberClubs.works(world.game, mine, m, day, null);
        mine.setClubBalance(new BigDecimal("1100000"));
        MemberClubs.works(world.game, mine, m, day.plusMonths(1), null);
        BigDecimal offer = m.getWorksOffer();
        BigDecimal paid = WorksProposals.answer(mine, WorksProposals.ACCEPT, day.plusMonths(1).atStartOfDay());
        assertEquals(0, offer.compareTo(paid));
        assertEquals(0, new BigDecimal("1100000").subtract(paid).compareTo(mine.getClubBalance()), "debited once");
        assertEquals(0, mine.getClubBalance().compareTo(m.getDividendBase()), "the base is the balance after the debit");
        MemberClubs.works(world.game, mine, m, day.plusMonths(2), null);
        // no new gain: only the standing JUJ-02 slice of the excess may come, never the gain rule's 80% again
        assertTrue(m.getWorksOffer() == null
                || m.getWorksOffer().compareTo(mine.getClubBalance().multiply(MemberClubs.WORKS_EXCESS_SHARE)) <= 0,
                "no second offer of the same surplus: " + m.getWorksOffer());
    }

    @Test
    void anAiClubAsksAFamousSideOnlyWhenTheGuaranteeIsAtMostATenthOfItsBalance() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club ai = world.club(1);
        BigDecimal balance = new BigDecimal("100000");
        assertTrue(FamousFriendlies.affordable(world.game, ai, balance, new BigDecimal("10000")));
        assertFalse(FamousFriendlies.affordable(world.game, ai, balance, new BigDecimal("10001")));
    }

    @Test
    void anAiClubsFareIsCutToItsMeansButNeverBelowAQuarter() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club ai = world.club(1);
        ai.setClubBalance(new BigDecimal("4000")); // 960,000 pence: 5% = 48,000
        assertEquals(48_000, com.rndmodgames.futtoboru.engine.travel.TravelMeansProbe.affordable(100_000, ai));
        ai.setClubBalance(new BigDecimal("-5"));
        assertEquals(25_000, com.rndmodgames.futtoboru.engine.travel.TravelMeansProbe.affordable(100_000, ai), "the floor");
        ai.setClubBalance(new BigDecimal("1000000"));
        assertEquals(100_000, com.rndmodgames.futtoboru.engine.travel.TravelMeansProbe.affordable(100_000, ai), "a rich club pays in full");
    }
}
