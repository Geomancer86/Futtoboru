package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.GroundLease;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** GRD-03a: who owns the ground: the landlord, the rent rise at renewal, negotiate, buy, a patron's loan, a search, AI. */
@Tag("slow") // D111: 59 s, over the 2 s of a per-merge test
class GroundLeasesTests extends BaseTest {

    private static final LocalDateTime MAY = LocalDateTime.of(1889, 5, 20, 4, 0);
    private SaveGame game;
    private Club club;
    private ClubCommittee committee;
    private GroundLease lease;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        committee = CommitteeManager.ensure(game, club, application.random());
        club.getStadium().setOwned(false);
        club.getStadium().setAnnualRent(new BigDecimal("100"));
        club.setClubBalance(new BigDecimal("5000"));
        committee.setConfidence(50);
        committee.setStanding("middling");
        lease = GroundLeases.ensure(club, MAY);
        lease.setLandlordKind(GroundLease.BREWER);
        lease.setLeverage(0);
    }

    private void gates(Club c, String pounds, LocalDateTime on) {
        c.addMatchIncome(new MatchIncome(1L, c.getId(), new BigDecimal(pounds), 100, on, 1));
    }

    @Test
    void theLandlordIsDrawnOnceFromTheClubAndAnOwnedGroundHasNone() {
        Club other = ContractManager.uniqueClubs(game).stream().filter(c -> c != club).findFirst().orElseThrow();
        CommitteeManager.ensure(game, other, application.random());
        GroundLease a = GroundLeases.ensure(other, MAY);
        String kind = a.getLandlordKind();
        String name = a.getLandlordName();
        assertNotNull(name);
        assertEquals(kind, GroundLeases.ensure(other, MAY.plusDays(40)).getLandlordKind(), "drawn once");
        assertEquals(name, GroundLeases.ensure(other, MAY.plusDays(40)).getLandlordName());
        assertNotNull(a.getRenewalOn());
        assertEquals(6, a.getRenewalOn().getMonthValue(), "the lease comes up in June");
        other.getStadium().setOwned(true);
        assertEquals(GroundLease.CLUB, GroundLeases.ensure(other, MAY).getLandlordKind());
        assertNull(GroundLeases.ensure(other, MAY).getRenewalOn());
    }

    @Test
    void theRentRisesByTheRuleMoreWhenGatesAreGoodAndLessFromAPublican() {
        // no gates: the base rise only (1 per cent of 100, never nothing)
        assertEquals(new BigDecimal("101"), GroundLeases.ask(club, lease, MAY).rent());
        assertEquals("ground_rent_why_steady", GroundLeases.ask(club, lease, MAY).why());
        // 1500 pounds of gates against 100 of rent: ratio 15, +9 points, 5.5 per cent
        gates(club, "1500", MAY.minusDays(100));
        assertEquals(new BigDecimal("106"), GroundLeases.ask(club, lease, MAY).rent());
        assertEquals("ground_rent_why_gates", GroundLeases.ask(club, lease, MAY).why());
        lease.setLandlordKind(GroundLease.PUBLICAN); // he profits on match days
        assertEquals(new BigDecimal("103"), GroundLeases.ask(club, lease, MAY).rent());
        lease.setLandlordKind(GroundLease.LANDOWNER);
        assertEquals(new BigDecimal("107"), GroundLeases.ask(club, lease, MAY).rent());
        lease.setLandlordKind(GroundLease.BREWER);
        lease.setLeverage(1); // a ground found: half the rise
        assertEquals(new BigDecimal("103"), GroundLeases.ask(club, lease, MAY).rent());
    }

    @Test
    void theEvertonHookAsksHalfAgainInTheDisputeYearOnly() {
        club.setDataId("everton");
        assertEquals(new BigDecimal("150"), GroundLeases.ask(club, lease, LocalDateTime.of(1891, 6, 10, 4, 0)).rent());
        assertEquals("ground_rent_why_dispute", GroundLeases.ask(club, lease, LocalDateTime.of(1891, 6, 10, 4, 0)).why());
        assertEquals(new BigDecimal("101"), GroundLeases.ask(club, lease, LocalDateTime.of(1890, 6, 10, 4, 0)).rent());
    }

    @Test
    void theNoticeComesOnRenewalDayAndUnansweredIsPaidWhenItsDaysRunOut() {
        LocalDateTime day = lease.getRenewalOn();
        GroundLeases.daily(game, day.minusDays(1), application.random(), null);
        assertNull(lease.getPendingRent(), "not yet");
        GroundLeases.daily(game, day, application.random(), null);
        assertEquals(new BigDecimal("101"), lease.getPendingRent());
        assertEquals(day.plusDays(28), lease.getAnswerBy());
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("100")), "still the old rent");
        GroundLeases.daily(game, day.plusDays(27), application.random(), null);
        assertNotNull(lease.getPendingRent());
        GroundLeases.daily(game, day.plusDays(28), application.random(), null);
        assertNull(lease.getPendingRent());
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("101")));
        assertEquals("ground_rent_out_late", lease.getLastOutcome());
        assertEquals(day.plusYears(1), lease.getRenewalOn());
    }

    @Test
    void payingSettlesAtOnce() {
        lease.setPendingRent(new BigDecimal("110"));
        assertTrue(GroundLeases.pay(club, MAY));
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("110")));
        assertEquals("ground_rent_out_paid", lease.getLastOutcome());
        assertFalse(GroundLeases.pay(club, MAY), "nothing more to pay");
    }

    @Test
    void negotiatingFollowsTheCommitteesStandingAndTheLandlordsKind() {
        committee.setConfidence(95);
        committee.setStanding("leading"); // .45 + .15 + president + purse
        lease.setPendingRent(new BigDecimal("120"));
        assertTrue(GroundLeases.leaning(club, lease) >= 0.35);
        assertTrue(GroundLeases.negotiate(club, MAY));
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("100")), "the rise waived");
        assertEquals("ground_rent_out_waived", lease.getLastOutcome());

        committee.setConfidence(55);
        committee.setStanding("small");
        lease.setPendingRent(new BigDecimal("120"));
        double lean = GroundLeases.leaning(club, lease);
        assertTrue(lean >= 0.1 && lean < 0.35, "half: " + lean);
        GroundLeases.negotiate(club, MAY);
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("110")), "half the rise");

        committee.setConfidence(10);
        lease.setLandlordKind(GroundLease.LANDOWNER);
        club.setClubBalance(new BigDecimal("-10"));
        lease.setPendingRent(new BigDecimal("130"));
        assertTrue(GroundLeases.leaning(club, lease) < -0.1);
        GroundLeases.negotiate(club, MAY);
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("130")), "he will not move");
        assertEquals("ground_rent_out_refused", lease.getLastOutcome());
        assertEquals("ground_rent_lean_refuse", GroundLeases.leaningKey(GroundLeases.leaning(club, lease)));
        assertTrue(GroundLeases.leaningStars(-0.5).seen());
    }

    @Test
    void buyingTheFreeholdFromThePurseEndsTheRent() {
        assertEquals(new BigDecimal("2000"), GroundLeases.freeholdPrice(club)); // 20 years
        lease.setLandlordKind(GroundLease.COMMITTEE_MAN);
        assertEquals(new BigDecimal("1600"), GroundLeases.freeholdPrice(club), "a friend sells fair");
        lease.setLandlordKind(GroundLease.BREWER);
        assertNull(GroundLeases.buyWhyNot(club));
        assertTrue(GroundLeases.buy(club, MAY));
        assertTrue(club.getStadium().isOwned());
        assertEquals(0, club.getStadium().getAnnualRent().signum());
        assertEquals(0, club.getClubBalance().compareTo(new BigDecimal("3000")));
        assertEquals(GroundLease.CLUB, lease.getLandlordKind());
        assertEquals("ground_rent_out_bought", lease.getLastOutcome());
        assertEquals("ground_buy_owned", GroundLeases.buyWhyNot(club));
        assertEquals(0, com.rndmodgames.futtoboru.engine.finances.GroundRent.annual(game, club, MAY.toLocalDate()).signum());
    }

    @Test
    void withoutTheMoneyAPatronLendsWithStringsAndIsRepaidFromTheGate() {
        club.setClubBalance(new BigDecimal("1500"));
        assertEquals("ground_buy_money", GroundLeases.buyWhyNot(club));
        assertEquals(new BigDecimal("700"), GroundLeases.patronLoan(club), "shortfall 500 and a tenth of the price");
        int members = committee.getMembers().size();
        assertTrue(GroundLeases.buyWithPatron(club, GroundLeases.TIE_SEAT, MAY));
        assertTrue(club.getStadium().isOwned());
        assertEquals(0, club.getClubBalance().compareTo(new BigDecimal("200")), "1500 + 700 - 2000");
        assertEquals(members + 1, committee.getMembers().size(), "he has a seat");
        assertEquals(0, lease.getPatronOwed().compareTo(new BigDecimal("700")));
        assertEquals("ground_buy_owned", GroundLeases.patronWhyNot(club));
        BigDecimal paid = GroundLeases.repayPatron(club, new BigDecimal("400"), MAY);
        assertEquals(0, paid.compareTo(new BigDecimal("100")), "a quarter of the gate");
        GroundLeases.repayPatron(club, new BigDecimal("4000"), MAY);
        assertFalse(lease.patronOwing());
        assertEquals(members, committee.getMembers().size(), "his seat goes with the debt");
        assertNull(lease.getPatronTie());
    }

    @Test
    void aPatronsSayInSigningsHoldsTheWageBandUntilHeIsRepaid() {
        club.setClubBalance(new BigDecimal("1500"));
        committee.setWageBandPence(1000);
        BigDecimal before = Committee.bandWeekly(club);
        assertTrue(GroundLeases.buyWithPatron(club, GroundLeases.TIE_SAY, MAY));
        assertEquals(0, Committee.bandWeekly(club).compareTo(BigDecimal.valueOf(800).divide(new BigDecimal("240"), 2,
                java.math.RoundingMode.HALF_UP)), "four fifths");
        GroundLeases.repayPatron(club, new BigDecimal("4000"), MAY);
        assertEquals(0, Committee.bandWeekly(club).compareTo(before), "back when he is paid");
    }

    @Test
    void aPatronDeclinesAClubInDebtOrAPriceBeyondHisMeans() {
        club.setClubBalance(new BigDecimal("-1"));
        assertEquals("ground_patron_declines", GroundLeases.patronWhyNot(club));
        club.setClubBalance(new BigDecimal("0"));
        club.getStadium().setAnnualRent(new BigDecimal("500")); // price 10,000: shortfall past the cap
        assertEquals("ground_patron_declines", GroundLeases.patronWhyNot(club));
        assertFalse(GroundLeases.buyWithPatron(club, GroundLeases.TIE_SEAT, MAY));
    }

    @Test
    void aSearchCostsMoneyEndsAfterItsDaysCanFailAndLeansOnTheRenewal() {
        BigDecimal before = club.getClubBalance();
        lease.setRenewalOn(MAY.plusYears(1)); // no renewal inside the search
        assertNull(GroundLeases.seekWhyNot(club, MAY));
        assertTrue(GroundLeases.seek(club, MAY));
        assertEquals(0, before.subtract(club.getClubBalance()).compareTo(new BigDecimal("2")), "two pounds");
        assertEquals("ground_seek_open", GroundLeases.seekWhyNot(club, MAY));
        GroundLeases.daily(game, MAY.plusDays(27), application.random(), null);
        assertNotNull(lease.getSearchOn(), "not yet");
        GroundLeases.daily(game, MAY.plusDays(28), application.random(), null);
        assertNull(lease.getSearchOn());
        assertEquals(1, Math.abs(lease.getLeverage()), "found (+1) or failed (-1)");
        assertEquals(lease.getLeverage() > 0, lease.isSearchFound());
        assertEquals("ground_seek_recent", GroundLeases.seekWhyNot(club, MAY.plusDays(40)));
        // the same seed, the same ending
        double p = GroundLeases.searchChance(club);
        assertTrue(p >= 0.15 && p <= 0.85);
    }

    @Test
    void aSearchOpenWhenTheNoticeIsOutLeansOnItAtOnce() {
        lease.setPendingRent(new BigDecimal("120"));
        lease.setAnswerBy(MAY.plusDays(28));
        committee.setConfidence(100); // the best chance, still a draw
        GroundLeases.seek(club, MAY);
        GroundLeases.daily(game, MAY.plusDays(28), application.random(), null);
        // the search ended first; then the late notice was paid, at half the rise when a ground was found
        assertEquals("ground_rent_out_late", lease.getLastOutcome());
        BigDecimal rent = club.getStadium().getAnnualRent();
        assertTrue(rent.compareTo(new BigDecimal(lease.isSearchFound() ? "110" : "120")) == 0, "rent " + rent);
    }

    @Test
    void anAiClubWithTheMoneyBuysAPoorOneBargainsOrPays() {
        Club ai = ContractManager.uniqueClubs(game).stream().filter(c -> c != club).findFirst().orElseThrow();
        ClubCommittee c = CommitteeManager.ensure(game, ai, application.random());
        ai.getStadium().setOwned(false);
        ai.getStadium().setAnnualRent(new BigDecimal("100"));
        GroundLease l = GroundLeases.ensure(ai, MAY);
        l.setLandlordKind(GroundLease.BREWER);
        l.setLeverage(0);
        // rich: three times the price in hand buys the freehold
        ai.setClubBalance(new BigDecimal("7000"));
        l.setPendingRent(new BigDecimal("120"));
        GroundLeases.aiChoose(ai, l, MAY);
        assertTrue(ai.getStadium().isOwned(), "rich: it buys");
        // a good standing negotiates
        ai.getStadium().setOwned(false);
        ai.getStadium().setAnnualRent(new BigDecimal("100"));
        l.setLandlordKind(GroundLease.BREWER);
        ai.setClubBalance(new BigDecimal("500"));
        c.setConfidence(90);
        c.setStanding("leading");
        l.setPendingRent(new BigDecimal("120"));
        GroundLeases.aiChoose(ai, l, MAY);
        assertEquals(0, ai.getStadium().getAnnualRent().compareTo(new BigDecimal("100")), "it talked the rise away");
        // a poor club that the landlord will not yield to, with a small rise, pays
        c.setConfidence(20);
        c.setStanding("small");
        ai.setClubBalance(new BigDecimal("-5"));
        l.setLandlordKind(GroundLease.LANDOWNER);
        l.setPendingRent(new BigDecimal("105"));
        GroundLeases.aiChoose(ai, l, MAY);
        assertEquals(0, ai.getStadium().getAnnualRent().compareTo(new BigDecimal("105")), "it pays");
        // a big rise it cannot talk down makes it look for another ground, the notice waiting
        ai.setClubBalance(new BigDecimal("50"));
        l.setPendingRent(new BigDecimal("125"));
        GroundLeases.aiChoose(ai, l, MAY);
        assertNotNull(l.getSearchOn(), "it looks elsewhere");
        assertNotNull(l.getPendingRent());
    }

    @Test
    void theAiClubsRentsMoveOnlyOnTheirRenewalDay() {
        Club ai = ContractManager.uniqueClubs(game).stream().filter(c -> c != club).findFirst().orElseThrow();
        CommitteeManager.ensure(game, ai, application.random());
        ai.getStadium().setOwned(false);
        ai.getStadium().setAnnualRent(new BigDecimal("100"));
        GroundLease l = GroundLeases.ensure(ai, MAY);
        l.setLandlordKind(GroundLease.PUBLICAN);
        LocalDateTime day = l.getRenewalOn();
        GroundLeases.daily(game, day.minusDays(1), application.random(), null);
        assertEquals(0, ai.getStadium().getAnnualRent().compareTo(new BigDecimal("100")));
        GroundLeases.daily(game, day, application.random(), null);
        assertNotNull(l.getLastOutcome(), "an AI club answers at once");
        assertEquals(day.plusYears(1), l.getRenewalOn());
    }

    @Test
    void theLeaseSurvivesASaveAndAnOldSaveWithoutOneGetsOne() {
        lease.setPendingRent(new BigDecimal("111"));
        lease.setPendingWhy("ground_rent_why_gates");
        lease.setAnswerBy(MAY.plusDays(28));
        lease.setPatronOwed(new BigDecimal("300"));
        lease.setPatronName("Mr Test");
        lease.setPatronTie(GroundLeases.TIE_SAY);
        lease.setSearchOn(MAY);
        lease.setLeverage(-1);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "GRD-03a", LocalDateTime.of(2000, 1, 1, 0, 0)));
        GroundLease back = loaded.getGame().getCurrentClub().getCommittee().getGroundLease();
        assertNotNull(back);
        assertEquals(lease.getLandlordKind(), back.getLandlordKind());
        assertEquals(lease.getLandlordName(), back.getLandlordName());
        assertEquals(lease.getRenewalOn(), back.getRenewalOn());
        assertEquals(0, back.getPendingRent().compareTo(new BigDecimal("111")));
        assertEquals("ground_rent_why_gates", back.getPendingWhy());
        assertEquals(MAY.plusDays(28), back.getAnswerBy());
        assertEquals(0, back.getPatronOwed().compareTo(new BigDecimal("300")));
        assertEquals(GroundLeases.TIE_SAY, back.getPatronTie());
        assertEquals(MAY, back.getSearchOn());
        assertEquals(-1, back.getLeverage());
        // an older save has no lease: the next game day makes one
        committee.setGroundLease(null);
        LoadResult old = SaveCodec.decode(SaveCodec.encode(game, "GRD-03a", LocalDateTime.of(2000, 1, 1, 0, 0)));
        Club mine = old.getGame().getCurrentClub();
        assertNull(mine.getCommittee().getGroundLease());
        assertNotNull(GroundLeases.ensure(mine, MAY));
    }
}
