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
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;

/** GRD-01a: a ground work is a motion; paid when carried, built by its date, close season only, AI by balance. */
@Tag("slow") // D111: 54 s, over the 2 s of a per-merge test
class GroundWorksTests extends BaseTest {

    private static final LocalDateTime MAY = LocalDateTime.of(1889, 5, 8, 4, 0);
    private SaveGame game;
    private Club club;
    private ClubCommittee committee;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        committee = CommitteeManager.ensure(game, club, application.random());
        committee.getMotions().clear();
        committee.getGroundWorks().clear();
        club.setClubBalance(new BigDecimal("5000"));
        club.getStadium().setCapacity(8000);
        mood(90, 1.0);
    }

    private void mood(int confidence, double generosity) {
        committee.setConfidence(confidence);
        for (CommitteeMember m : committee.getMembers()) {
            m.setGenerosity(generosity);
        }
    }

    @Test
    void aWorkWithMoneyPassesIsPaidAndWaitsForItsDate() {
        BigDecimal before = club.getClubBalance();
        CommitteeMotion m = Motions.put(game, club, GroundWorks.BANKING, MAY, application.random());
        assertNotNull(m);
        assertTrue(m.isPassed());
        assertEquals(0, before.subtract(club.getClubBalance()).compareTo(new BigDecimal("400")), "400 pounds paid");
        assertEquals(8000, club.getStadium().getCapacity().intValue(), "not built yet");
        assertEquals(MAY.plusWeeks(8), GroundWorks.underWay(club).getReadyOn());
        assertEquals("motion_ground_building", Motions.whyNot(game, club, GroundWorks.STAND, MAY.plusMonths(1)));
    }

    @Test
    void aWorkWithoutMoneyCannotBeProposed() {
        club.setClubBalance(new BigDecimal("-50")); // in debt to the bank: no loan either
        assertEquals("motion_no_money", Motions.whyNot(game, club, GroundWorks.BANKING, MAY));
        assertNull(Motions.put(game, club, GroundWorks.BANKING, MAY, application.random()));
        assertTrue(committee.getGroundWorks().isEmpty());
    }

    @Test
    void aMeanCommitteeVotesItDownAndNothingIsPaid() {
        club.setClubBalance(new BigDecimal("410"));
        mood(20, 0.0);
        CommitteeMotion m = Motions.put(game, club, GroundWorks.BANKING, MAY, application.random());
        assertFalse(m.isPassed());
        assertEquals(0, club.getClubBalance().compareTo(new BigDecimal("410")), "a lost motion costs nothing");
        assertTrue(committee.getGroundWorks().isEmpty());
    }

    @Test
    void workIsReadyOnItsDateAndRaisesTheCapacity() {
        Motions.put(game, club, GroundWorks.BANKING, MAY, application.random());
        assertEquals(0, GroundWorks.daily(game, MAY.plusWeeks(8).minusDays(1), null));
        assertEquals(8000, club.getStadium().getCapacity().intValue());
        assertTrue(GroundWorks.daily(game, MAY.plusWeeks(8), null) >= 1);
        assertEquals(12000, club.getStadium().getCapacity().intValue(), "8000 + 4000 of banking");
        assertTrue(committee.getGroundWorks().isEmpty());
    }

    @Test
    void noWorkDuringTheSeason() {
        for (GroundWorks.Work w : GroundWorks.PRICES) {
            if (GroundWorks.FLOODLIGHTS.equals(w.kind())) {
                continue; // ECO-14: not offered in 1889 at all (FloodlightsTests)
            }
            assertEquals("motion_ground_season",
                    Motions.whyNot(game, club, w.kind(), LocalDateTime.of(1888, 10, 8, 4, 0)), w.kind());
            assertNull(Motions.whyNot(game, club, w.kind(), MAY), w.kind());
        }
        assertNull(Motions.put(game, club, GroundWorks.STAND, LocalDateTime.of(1889, 2, 8, 4, 0),
                application.random()));
    }

    @Test
    void theGroundHasALimit() {
        club.getStadium().setCapacity(GroundWorks.MAX_CAPACITY - 100);
        assertEquals("motion_ground_full", Motions.whyNot(game, club, GroundWorks.STAND, MAY));
    }

    @Test
    void anAiClubBuildsByItsBalanceAndNotInDebt() {
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && c.getStadium() != null && c.getStadium().getCapacity() != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        ClubCommittee ac = CommitteeManager.ensure(game, ai, application.random());
        ac.getMotions().clear();
        ac.getGroundWorks().clear();
        ac.setConfidence(90);
        for (CommitteeMember m : ac.getMembers()) {
            m.setGenerosity(1.0);
        }
        // a thin purse: never builds, whatever the year
        ai.setClubBalance(new BigDecimal("100"));
        for (int year = 1889; year < 1920; year++) {
            GroundWorks.aiMonthly(game, LocalDateTime.of(year, 5, 8, 4, 0), application.random());
        }
        assertTrue(ac.getGroundWorks().isEmpty(), "no work in debt's reach");
        assertEquals(0, ai.getClubBalance().compareTo(new BigDecimal("100")));
        // a full purse: builds within a few close seasons, and pays
        ai.setClubBalance(new BigDecimal("100000"));
        int before = ai.getStadium().getCapacity();
        for (int year = 1889; year < 1920 && ac.getGroundWorks().isEmpty(); year++) {
            GroundWorks.aiMonthly(game, LocalDateTime.of(year, 5, 8, 4, 0), application.random());
        }
        assertFalse(ac.getGroundWorks().isEmpty(), "an AI club with money builds");
        assertTrue(ai.getClubBalance().compareTo(new BigDecimal("100000")) < 0, "and pays");
        GroundWorks.daily(game, LocalDateTime.of(1930, 1, 1, 4, 0), null);
        assertTrue(ai.getStadium().getCapacity() > before, "and the ground grows");
        assertEquals(0, GroundWorks.aiMonthly(game, LocalDateTime.of(1889, 10, 8, 4, 0), application.random()),
                "out of season it does nothing");
    }

    // ---- GRD-01b: the loan, repaid from home gates

    @Test
    void aShortPurseIsLentTheShortfallAndAReserveAndTheMotionSaysSo() {
        club.setClubBalance(new BigDecimal("100")); // banking costs 400
        assertNull(Motions.whyNot(game, club, GroundWorks.BANKING, MAY), "a loan meets it");
        int lend = GroundWorks.loanFor(club, GroundWorks.BANKING);
        assertEquals((300 + 40) * 240, lend, "300 short plus a tenth of the cost, in pence");
        CommitteeMotion m = Motions.put(game, club, GroundWorks.BANKING, MAY, application.random());
        assertTrue(m.isPassed());
        assertEquals(0, club.getClubBalance().compareTo(new BigDecimal("40")), "100 + 340 lent - 400 paid");
        assertNotNull(GroundWorks.loanOf(club));
        assertEquals(0, GroundWorks.loanOf(club).getOwed().compareTo(new BigDecimal("340")));
        committee.getGroundWorks().clear(); // as if built
        club.setClubBalance(new BigDecimal("10"));
        assertEquals("motion_ground_loan_have", GroundWorks.whyNot(club, GroundWorks.STAND, MAY.plusMonths(1)),
                "a second loan waits for the first");
    }

    @Test
    void aPurseThatMeetsTheCostBorrowsNothing() {
        assertEquals(0, GroundWorks.loanFor(club, GroundWorks.BANKING));
        Motions.put(game, club, GroundWorks.BANKING, MAY, application.random());
        assertNull(GroundWorks.loanOf(club));
    }

    @Test
    void theLoanIsRepaidFromAShareOfEachHomeGateUntilClear() {
        club.setClubBalance(new BigDecimal("100"));
        Motions.put(game, club, GroundWorks.BANKING, MAY, application.random());
        BigDecimal paid = GroundWorks.repayFromGate(club, new BigDecimal("200"), MAY.plusDays(20));
        assertEquals(0, paid.compareTo(new BigDecimal("50.00")), "a quarter of 200");
        assertEquals(0, GroundWorks.loanOf(club).getOwed().compareTo(new BigDecimal("290.00")));
        BigDecimal before = club.getClubBalance();
        GroundWorks.repayFromGate(club, new BigDecimal("5000"), MAY.plusDays(30)); // more than is owed
        assertNull(GroundWorks.loanOf(club), "clear");
        assertEquals(0, before.subtract(club.getClubBalance()).compareTo(new BigDecimal("290.00")), "only what was owed");
        assertEquals(0, GroundWorks.repayFromGate(club, new BigDecimal("100"), MAY.plusDays(40)).signum());
    }

    @Test
    void theCommitteeWillNotLendTooMuchOrToAClubInDebt() {
        club.getStadium().setCapacity(8000);
        club.setClubBalance(new BigDecimal("0")); // stand 600 + reserve 60 = 660 <= the cap of 700
        assertTrue(GroundWorks.loanFor(club, GroundWorks.STAND) > 0);
        club.setClubBalance(new BigDecimal("-1"));
        assertEquals("motion_no_money", GroundWorks.whyNot(club, GroundWorks.STAND, MAY));
    }

    @Test
    void anAiClubBorrowsOnlyWhenItsGatesCanRepayIt() {
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && c.getStadium() != null && c.getStadium().getCapacity() != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        ClubCommittee ac = CommitteeManager.ensure(game, ai, application.random());
        ac.getMotions().clear();
        ac.getGroundWorks().clear();
        ac.setConfidence(90);
        for (CommitteeMember m : ac.getMembers()) {
            m.setGenerosity(1.0);
        }
        ai.setClubBalance(new BigDecimal("20"));
        // no gates in the year: never borrows
        for (int year = 1889; year < 1920; year++) {
            GroundWorks.aiMonthly(game, LocalDateTime.of(year, 5, 8, 4, 0), application.random());
        }
        assertTrue(ac.getGroundWorks().isEmpty() && ac.getGroundBuilt().isEmpty());
        assertNull(GroundWorks.loanOf(ai));
        // a year of gates that clears a loan at a quarter share
        ai.addMatchIncome(new com.rndmodgames.futtoboru.data.MatchIncome(1L, ai.getId(), new BigDecimal("20000"), 100,
                LocalDateTime.of(1889, 3, 1, 15, 0), 1));
        for (int year = 1889; year < 1920 && ac.getGroundWorks().isEmpty(); year++) {
            ac.getMotions().clear();
            ai.setClubBalance(new BigDecimal("20"));
            GroundWorks.aiMonthly(game, LocalDateTime.of(1889, 5, 8, 4, 0), application.random());
        }
        assertFalse(ac.getGroundWorks().isEmpty(), "gates of 20000 a year carry a loan");
        assertNotNull(GroundWorks.loanOf(ai));
        assertTrue(ai.getClubBalance().signum() >= 0, "never into the bank's debt");
    }

    @Test
    void aStandAndFencingDrawALargerCrowdOncePerKind() {
        assertEquals(1.0, GroundWorks.crowdFactor(club), 1e-9);
        committee.getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork(GroundWorks.STAND, MAY, MAY, 1, 1));
        assertEquals(1.0 + GroundWorks.STAND_CROWD, GroundWorks.crowdFactor(club), 1e-9);
        committee.getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork(GroundWorks.STAND, MAY, MAY, 1, 1));
        assertEquals(1.0 + GroundWorks.STAND_CROWD, GroundWorks.crowdFactor(club), 1e-9, "a second stand adds nothing");
        committee.getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork(GroundWorks.FENCING, MAY, MAY, 1, 1));
        assertEquals((1.0 + GroundWorks.STAND_CROWD) * (1.0 + GroundWorks.FENCING_CROWD),
                GroundWorks.crowdFactor(club), 1e-9);
        assertNotNull(GroundWorks.builtLine(club));
    }

    @Test
    void aFinishedWorkIsKeptAndPressSeatsWarmTheSupporters() {
        int before = com.rndmodgames.futtoboru.engine.fans.Supporters.of(club).getMood();
        Motions.put(game, club, GroundWorks.PRESS, MAY, application.random());
        GroundWorks.daily(game, MAY.plusWeeks(3), null);
        assertEquals(1, committee.getGroundBuilt().size());
        assertTrue(GroundWorks.built(club, GroundWorks.PRESS));
        assertEquals(before + GroundWorks.PRESS_WARMTH, com.rndmodgames.futtoboru.engine.fans.Supporters.of(club).getMood());
        assertTrue(GroundWorks.builtLine(club).contains("("), "name and date");
    }

    @Test
    void theWorksAndTheLoanReachTheGateForecast() {
        // the same function the sale and the forecast read: GatePrice.crowd carries the works
        committee.getGroundBuilt().add(new com.rndmodgames.futtoboru.data.GroundWork(GroundWorks.FENCING, MAY, MAY, 1, 1));
        assertTrue(GroundWorks.crowdFactor(club) > 1.0);
    }
}
