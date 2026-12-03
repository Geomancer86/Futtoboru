package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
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
        club.setClubBalance(new BigDecimal("50"));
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
}
