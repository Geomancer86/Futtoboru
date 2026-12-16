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
import com.rndmodgames.futtoboru.data.GroundMove;
import com.rndmodgames.futtoboru.data.LimitedCompany;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** GRD-03b: the limited company (vote, shares, directors, patron seat, debt) and the move of ground. */
@Tag("slow") // D111: 69 s, over the 2 s of a per-merge test
class GroundCompanyMoveTests extends BaseTest {

    private static final LocalDateTime JUNE = LocalDateTime.of(1889, 6, 5, 4, 0);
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
        club.getStadium().setCapacity(5000);
        club.setClubBalance(new BigDecimal("5000"));
        committee.setConfidence(70);
        committee.setStanding("middling");
        Supporters.of(club).setMood(60);
        lease = GroundLeases.ensure(club, JUNE);
        lease.setLandlordKind(GroundLease.BREWER);
        lease.setLandlordName("Ashworth");
        lease.setLeverage(0);
    }

    private void found() {
        lease.endSearch(JUNE.minusDays(10), true);
    }

    // ------------------------------------------------------------------------------------------- the company

    @Test
    void theMembersVoteByAScoreThatFollowsConfidenceMoodAndStanding() {
        // 0.4*70 + 0.3*60 + 0 gates + 5 middling = 51
        assertEquals(51.0, LimitedCompanies.support(club, JUNE), 1e-9);
        committee.setConfidence(30);
        Supporters.of(club).setMood(20);
        assertEquals(23.0, LimitedCompanies.support(club, JUNE), 1e-9); // 12 + 6 + 5
        assertEquals("company_support_1", LimitedCompanies.supportKey(23));
        assertEquals("company_support_4", LimitedCompanies.supportKey(85));
        club.setDataId("small_heath"); // the 1888 hook leans 10 in favour, 1888-89 only, never forced
        assertEquals(33.0, LimitedCompanies.support(club, JUNE), 1e-9);
        assertEquals(23.0, LimitedCompanies.support(club, LocalDateTime.of(1892, 6, 5, 4, 0)), 1e-9);
    }

    @Test
    void aProposalIsHeardOnlyInTheCloseSeasonAndOnlyOnce() {
        assertEquals("company_season", LimitedCompanies.proposeWhyNot(club, LocalDateTime.of(1889, 11, 5, 4, 0)));
        assertNull(LimitedCompanies.proposeWhyNot(club, JUNE));
        assertTrue(LimitedCompanies.propose(club, JUNE));
        assertEquals("company_already", LimitedCompanies.proposeWhyNot(club, JUNE));
        assertFalse(LimitedCompanies.propose(club, JUNE));
    }

    @Test
    void aLostVoteChangesNothingAndIsNotTriedAgainForAYear() {
        committee.setConfidence(20);
        Supporters.of(club).setMood(10);
        BigDecimal before = club.getClubBalance();
        assertFalse(LimitedCompanies.propose(club, JUNE));
        assertFalse(LimitedCompanies.isCompany(club));
        assertEquals(0, before.compareTo(club.getClubBalance()));
        assertEquals("company_recent", LimitedCompanies.proposeWhyNot(club, JUNE.plusDays(30)));
        assertNull(LimitedCompanies.proposeWhyNot(club, JUNE.plusDays(366)));
    }

    @Test
    void sharesSellByMoodGatesAndConfidenceAndTheMoneyGoesToThePurse() {
        // 0.15 + 0.5*0.6 + 0 + 0.15*0.7 = 0.555 -> 555 shares, plus the brewer landlord's block of 100
        assertEquals(555, LimitedCompanies.expectedShares(club, JUNE));
        BigDecimal before = club.getClubBalance();
        assertTrue(LimitedCompanies.propose(club, JUNE));
        LimitedCompany co = LimitedCompanies.of(club);
        assertEquals(655, co.getSharesSold());
        assertEquals(655L * 240, co.getRaisedPence());
        assertEquals(0, club.getClubBalance().subtract(before).compareTo(new BigDecimal("655")), "£1 a share");
        Supporters.of(club).setMood(100);
        committee.setConfidence(100);
        assertEquals(800, LimitedCompanies.expectedShares(club, JUNE), "the best mood and confidence, no gates yet");
        Supporters.of(club).setMood(0);
        committee.setConfidence(0);
        assertEquals(150, LimitedCompanies.expectedShares(club, JUNE), "and its floor");
    }

    @Test
    void theBigShareholderTakesABlockAndASeatOnTheBoard() {
        int members = committee.getMembers().size();
        assertTrue(LimitedCompanies.propose(club, JUNE));
        LimitedCompany co = LimitedCompanies.of(club);
        assertEquals("Mr Ashworth", co.getBigHolderName(), "the brewer landlord");
        assertEquals(100, co.getBigHolderShares());
        assertEquals(members + 1, committee.getMembers().size());
        assertTrue(committee.getMembers().stream().anyMatch(m -> "Mr Ashworth".equals(m.getFullName())));
    }

    @Test
    void aPatronWhoAlreadySitsIsTheBigShareholderAndGetsNoSecondSeat() {
        club.setClubBalance(new BigDecimal("1500"));
        assertTrue(GroundLeases.buyWithPatron(club, GroundLeases.TIE_SEAT, JUNE.minusMonths(2)));
        int members = committee.getMembers().size();
        club.getStadium().setOwned(false);
        club.getStadium().setAnnualRent(new BigDecimal("100"));
        assertTrue(LimitedCompanies.propose(club, JUNE));
        assertEquals(lease.getPatronName(), LimitedCompanies.of(club).getBigHolderName());
        assertEquals(members, committee.getMembers().size());
    }

    @Test
    void aPublicanAsLandlordIsNoBigShareholder() {
        lease.setLandlordKind(GroundLease.PUBLICAN);
        assertTrue(LimitedCompanies.propose(club, JUNE));
        assertNull(LimitedCompanies.of(club).getBigHolderName());
        assertEquals(555, LimitedCompanies.of(club).getSharesSold());
    }

    @Test
    void limitedLiabilityEasesTheCommitteesFearOfDebtByOneStep() {
        assertEquals(2, LimitedCompanies.easeDebt(club, 2), "a members' club feels all of it");
        assertTrue(LimitedCompanies.propose(club, JUNE));
        assertEquals(1, LimitedCompanies.easeDebt(club, 2));
        assertEquals(0, LimitedCompanies.easeDebt(club, 1));
        assertEquals(0, LimitedCompanies.easeDebt(club, 0), "never below nothing");
    }

    @Test
    void theShareholdersElectTheDirectorsEachJuneAndVoteOffOneWhenConfidenceIsLow() {
        assertTrue(LimitedCompanies.propose(club, JUNE));
        LimitedCompany co = LimitedCompanies.of(club);
        int members = committee.getMembers().size();
        committee.setConfidence(60);
        LocalDateTime election = LocalDateTime.of(1890, 6, 20, 4, 0);
        LimitedCompanies.daily(game, election, null);
        assertEquals(1890, co.getLastElectionYear());
        assertEquals("company_election_returned", co.getLastElection());
        assertEquals(members, committee.getMembers().size());
        committee.setConfidence(10);
        LimitedCompanies.daily(game, election.plusYears(1), null);
        assertEquals("company_election_voted_off", co.getLastElection());
        assertEquals(members - 1, committee.getMembers().size());
        assertTrue(committee.getMembers().stream().anyMatch(m -> "Mr Ashworth".equals(m.getFullName())), "the big holder stays");
        LimitedCompanies.daily(game, election.plusYears(1), null);
        assertEquals(members - 1, committee.getMembers().size(), "once a year");
    }

    // ------------------------------------------------------------------------------------------------ the move

    @Test
    void aMoveNeedsAGroundFoundAndNotTooLongAgo() {
        assertEquals("ground_move_nofound", GroundMoves.whyNot(club, GroundMove.LEASE, JUNE));
        found();
        assertNull(GroundMoves.whyNot(club, GroundMove.LEASE, JUNE));
        assertEquals("ground_move_nofound", GroundMoves.whyNot(club, GroundMove.LEASE, JUNE.plusDays(121)), "the offer lapses");
        club.setClubBalance(new BigDecimal("100"));
        assertEquals("motion_no_money", GroundMoves.whyNot(club, GroundMove.BUILD, JUNE));
        assertNull(GroundMoves.whyNot(club, GroundMove.LEASE, JUNE), "a lease costs 30 + half of 110 = 85 pounds");
    }

    @Test
    void takingALeaseCostsADepositEndsTheNoticeAndMovesAfterWeeksOfWorks() {
        found();
        lease.setPendingRent(new BigDecimal("120"));
        BigDecimal before = club.getClubBalance();
        assertEquals(85 * 240, GroundMoves.costPence(club, GroundMove.LEASE));
        assertTrue(GroundMoves.start(club, GroundMove.LEASE, JUNE));
        assertEquals(0, before.subtract(club.getClubBalance()).compareTo(new BigDecimal("85")));
        assertNull(lease.getPendingRent(), "the old lease ends with notice: no new rent");
        assertFalse(lease.isSearchFound(), "the found ground is taken");
        assertEquals("ground_move_busy", GroundMoves.whyNot(club, GroundMove.BUILD, JUNE));
        assertEquals("ground_move_busy", GroundWorks.whyNot(club, GroundWorks.STAND, JUNE), "no works at a ground being left");
        GroundMove m = lease.getMove();
        assertEquals(JUNE.plusWeeks(4), m.getReadyOn());
        // the old ground and rent hold until the day
        GroundMoves.daily(game, JUNE.plusWeeks(4).minusDays(1), null);
        assertEquals(5000, club.getStadium().getCapacity());
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("100")));
        int mood = Supporters.of(club).getMood();
        assertEquals(1, GroundMoves.daily(game, JUNE.plusWeeks(4), null));
        assertEquals(4000, club.getStadium().getCapacity(), "a found ground is smaller");
        assertEquals(0, club.getStadium().getAnnualRent().compareTo(new BigDecimal("110")), "and dearer");
        assertFalse(club.getStadium().isOwned());
        assertEquals(mood - 4, Supporters.of(club).getMood(), "a mile for the loyal to walk");
        assertEquals("ground_rent_out_moved", lease.getLastOutcome());
        assertNotNull(lease.getRenewalOn());
        assertFalse(GroundMoves.underWay(club));
    }

    @Test
    void buildingANewGroundMakesTheClubItsOwnerAfterTwelveWeeks() {
        found();
        club.getCommittee().getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork("ground_stand", JUNE, JUNE, 1, 100));
        assertTrue(GroundMoves.start(club, GroundMove.BUILD, JUNE));
        assertEquals(JUNE.plusWeeks(12), lease.getMove().getReadyOn());
        assertEquals(0, GroundMoves.daily(game, JUNE.plusWeeks(11), null));
        assertEquals(1, GroundMoves.daily(game, JUNE.plusWeeks(12), null));
        assertTrue(club.getStadium().isOwned());
        assertEquals(0, club.getStadium().getAnnualRent().signum());
        assertEquals(5000, club.getStadium().getCapacity());
        assertTrue(club.getCommittee().getGroundBuilt().isEmpty(), "a new ground has none of the old works");
        assertEquals(GroundLease.CLUB, GroundLeases.ensure(club, JUNE.plusWeeks(12)).getLandlordKind());
        assertEquals("ground_rent_out_built", lease.getLastOutcome());
    }

    @Test
    void theGatesOnTheMoveANoveltyCrowdThenItSettlesWhileTheLoyalWalk() {
        found();
        GroundMoves.start(club, GroundMove.BUILD, JUNE);
        LocalDateTime day = JUNE.plusWeeks(12);
        assertEquals(1.0, GroundMoves.crowd(club, day.minusDays(1)), 1e-9, "no move yet");
        GroundMoves.daily(game, day, null);
        // day 0: +20 novelty - 2 miles * 3 = 6 travel
        assertEquals(1.14, GroundMoves.crowd(club, day), 1e-9);
        assertTrue(GroundMoves.crowd(club, day.plusDays(28)) < GroundMoves.crowd(club, day), "the novelty falls away");
        // day 56: novelty gone, travel 6 * (1 - 56/180)
        assertEquals(1.0 - 0.06 * (1 - 56.0 / 180), GroundMoves.crowd(club, day.plusDays(56)), 1e-9);
        assertEquals(1.0, GroundMoves.crowd(club, day.plusDays(180)), 1e-9, "settled");
        assertNotNull(GroundMoves.crowdLine(club, day));
        assertNull(GroundMoves.crowdLine(club, day.plusDays(200)));
    }

    // ------------------------------------------------------------------------------------------------- the AI

    private Club ai() {
        Club other = ContractManager.uniqueClubs(game).stream().filter(c -> c != club).findFirst().orElseThrow();
        CommitteeManager.ensure(game, other, application.random());
        other.getStadium().setOwned(false);
        other.getStadium().setAnnualRent(new BigDecimal("100"));
        other.getStadium().setCapacity(4000);
        other.setClubBalance(new BigDecimal("300"));
        other.getCommittee().setConfidence(70);
        other.getCommittee().setStanding("middling");
        Supporters.of(other).setMood(60);
        GroundLease l = GroundLeases.ensure(other, JUNE);
        l.setLandlordKind(GroundLease.BREWER);
        l.setLandlordName("Brindle");
        return other;
    }

    @Test
    void anAiClubShortOfMoneyProposesAtItsMeetingAndOneWithMoneyStaysAMembersClub() {
        Club poor = ai();
        assertTrue(LimitedCompanies.aiYearly(poor, JUNE));
        assertTrue(LimitedCompanies.isCompany(poor));
        assertEquals(0, poor.getClubBalance().compareTo(new BigDecimal("955")), "300 and 655 raised");
        Club rich = ContractManager.uniqueClubs(game).stream().filter(c -> c != club && c != poor).findFirst().orElseThrow();
        CommitteeManager.ensure(game, rich, application.random());
        rich.getStadium().setOwned(true);
        rich.setClubBalance(new BigDecimal("9000"));
        assertFalse(LimitedCompanies.aiYearly(rich, JUNE));
        assertFalse(LimitedCompanies.isCompany(rich), "money in hand: stays a members' club");
    }

    @Test
    void anAiClubWhoseMembersWouldRefuseDoesNotBecomeACompanyAndWaitsAYear() {
        Club poor = ai();
        poor.getCommittee().setConfidence(10);
        Supporters.of(poor).setMood(10);
        assertFalse(LimitedCompanies.aiYearly(poor, JUNE));
        assertFalse(LimitedCompanies.isCompany(poor));
        assertEquals("company_recent", LimitedCompanies.proposeWhyNot(poor, JUNE.plusDays(10)));
    }

    @Test
    void theDayStepNoLongerDecidesTheAiMotionItWaitsForTheMeeting() { // GRD-03c: CompanyMotionTests holds the meeting
        Club poor = ai();
        LimitedCompanies.daily(game, LocalDateTime.of(1889, 6, 12, 4, 0), null);
        assertFalse(LimitedCompanies.isCompany(poor));
        assertFalse(LimitedCompanies.standing(poor));
        assertFalse(LimitedCompanies.isCompany(club), "the player's club decides for itself");
    }

    @Test
    void anAiClubInTroubleWithItsLandlordMovesWhenItFoundAGroundAndHasTheMoney() {
        Club c = ai();
        GroundLease l = c.getCommittee().getGroundLease();
        l.endSearch(JUNE, true);
        l.setPendingRent(new BigDecimal("130"));
        c.setClubBalance(new BigDecimal("1000"));
        assertTrue(GroundMoves.aiMove(c, JUNE));
        assertEquals(GroundMove.LEASE, l.getMove().getPath(), "not rich enough to build (3 x 500)");
        assertNull(l.getPendingRent());
    }

    @Test
    void aRichAiClubBuildsAndASourOrContentOneStays() {
        Club c = ai();
        GroundLease l = c.getCommittee().getGroundLease();
        l.endSearch(JUNE, true);
        l.setPendingRent(new BigDecimal("130"));
        c.setClubBalance(new BigDecimal("2000"));
        Supporters.of(c).setMood(20);
        assertFalse(GroundMoves.aiMove(c, JUNE), "sour supporters would not follow");
        Supporters.of(c).setMood(60);
        l.setPendingRent(null);
        l.setLast("ground_rent_out_paid", JUNE, new BigDecimal("100"));
        assertFalse(GroundMoves.aiMove(c, JUNE), "no trouble with the landlord, no move");
        l.setPendingRent(new BigDecimal("130"));
        c.setClubBalance(new BigDecimal("2500"));
        assertTrue(GroundMoves.aiMove(c, JUNE));
        assertEquals(GroundMove.BUILD, l.getMove().getPath());
    }

    // -------------------------------------------------------------------------------------------------- saves

    @Test
    void theCompanyAndTheMoveSurviveASaveAndAnOldSaveHasNeither() {
        found();
        assertTrue(LimitedCompanies.propose(club, JUNE));
        club.setClubBalance(new BigDecimal("5000"));
        assertTrue(GroundMoves.start(club, GroundMove.LEASE, JUNE));
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "GRD-03b", LocalDateTime.of(2000, 1, 1, 0, 0)));
        Club back = loaded.getGame().getCurrentClub();
        LimitedCompany co = back.getCommittee().getCompany();
        assertNotNull(co);
        assertEquals(655, co.getSharesSold());
        assertEquals("Mr Ashworth", co.getBigHolderName());
        GroundMove m = back.getCommittee().getGroundLease().getMove();
        assertEquals(GroundMove.LEASE, m.getPath());
        assertEquals(JUNE.plusWeeks(4), m.getReadyOn());
        assertEquals(4000, m.getNewCapacity());
        assertTrue(GroundMoves.underWay(back));
        committee.setCompany(null);
        lease.setMove(null);
        Club old = SaveCodec.decode(SaveCodec.encode(game, "GRD-03b", LocalDateTime.of(2000, 1, 1, 0, 0))).getGame().getCurrentClub();
        assertFalse(LimitedCompanies.isCompany(old));
        assertFalse(GroundMoves.underWay(old));
        assertEquals(1.0, GroundMoves.crowd(old, JUNE), 1e-9);
    }
}
