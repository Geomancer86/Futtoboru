package com.rndmodgames.futtoboru.engine.committee;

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
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.PressRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * PRESS-01: the three new monthly motions (admission price, trainer's wage, a friendly against a famous side): the
 * same vote by name, a carried one done through the existing systems, a lost one changing nothing, AI clubs the same.
 */
@Tag("slow") // D111: 37 s, over the 2 s of a per-merge test
class MotionsPressTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 8, 4, 0);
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
        club.setClubBalance(new BigDecimal("5000"));
    }

    private void mood(int confidence, double generosity) {
        committee.setConfidence(confidence);
        for (CommitteeMember m : committee.getMembers()) {
            m.setGenerosity(generosity);
        }
    }

    @Test
    void theThreeKindsAreOnTheMotionList() {
        assertTrue(Motions.KINDS.containsAll(java.util.List.of(CommitteeMotion.ADMISSION, CommitteeMotion.TRAINER_WAGE,
                CommitteeMotion.FAMOUS_FRIENDLY)));
        assertEquals("motion_kind_admission_price", Motions.kindKey(CommitteeMotion.ADMISSION));
        assertEquals("motion_kind_trainer_wage", Motions.kindKey(CommitteeMotion.TRAINER_WAGE));
        assertEquals("motion_kind_famous_friendly", Motions.kindKey(CommitteeMotion.FAMOUS_FRIENDLY));
    }

    @Test
    void aCarriedAdmissionMotionRaisesTheGateAndCoolsTheTerracesALostOneDoesNot() {
        mood(20, 0.0);
        CommitteeMotion lost = Motions.put(game, club, CommitteeMotion.ADMISSION, DAY, application.random());
        assertFalse(lost.isPassed());
        assertEquals(100, committee.getAdmissionPercent());
        assertFalse(lost.getVotes().isEmpty(), "the vote is by name");

        mood(90, 1.0);
        int before = club.getSupporters() != null ? club.getSupporters().getMood() : 50;
        CommitteeMotion carried = Motions.put(game, club, CommitteeMotion.ADMISSION, DAY.plusMonths(1),
                application.random());
        assertTrue(carried.isPassed());
        assertEquals(110, committee.getAdmissionPercent());
        assertEquals(before - 1, club.getSupporters().getMood());
    }

    @Test
    void theGateIsNeverCarriedAboveTheCap() {
        mood(90, 1.0);
        committee.setAdmissionPercent(130);
        assertEquals("motion_admission_top", Motions.whyNot(game, club, CommitteeMotion.ADMISSION, DAY));
    }

    @Test
    void aTrainersWageRiseNeedsATrainerAndIsGivenOnceASeason() {
        mood(90, 1.0);
        assertEquals("motion_no_trainer", Motions.whyNot(game, club, CommitteeMotion.TRAINER_WAGE, DAY));
        game.getTrainerWages().put(String.valueOf(club.getId()), 600);
        assertNull(Motions.whyNot(game, club, CommitteeMotion.TRAINER_WAGE, DAY));
        CommitteeMotion m = Motions.put(game, club, CommitteeMotion.TRAINER_WAGE, DAY, application.random());
        assertTrue(m.isPassed());
        assertEquals(660, (int) game.getTrainerWages().get(String.valueOf(club.getId())));
        assertEquals("motion_trainer_enough",
                Motions.whyNot(game, club, CommitteeMotion.TRAINER_WAGE, DAY.plusMonths(1)));
    }

    @Test
    void aLostWageMotionLeavesTheWageAlone() {
        mood(20, 0.0);
        game.getTrainerWages().put(String.valueOf(club.getId()), 600);
        CommitteeMotion m = Motions.put(game, club, CommitteeMotion.TRAINER_WAGE, DAY, application.random());
        assertFalse(m.isPassed());
        assertEquals(600, (int) game.getTrainerWages().get(String.valueOf(club.getId())));
    }

    private Club famousSide() {
        club.setStature(10.0);
        Club best = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (!c.getId().equals(club.getId()) && c.getStadium() != null && c.getPlayers().size() >= 11) {
                best = best == null ? c : best;
                c.setStature(20.0);
            }
        }
        assertNotNull(best);
        best.setStature(95.0);
        return best;
    }

    @Test
    void aCarriedFamousFriendlyPaysTheGuaranteeAndFixesAMatchAtHome() {
        Club famous = famousSide();
        mood(90, 1.0);
        BigDecimal before = club.getClubBalance();
        int guarantee = Motions.costOf(game, club, CommitteeMotion.FAMOUS_FRIENDLY, DAY);
        assertEquals(PressRules.defaults().getInt(PressRules.FAMOUS_GUARANTEE), guarantee);
        CommitteeMotion m = Motions.put(game, club, CommitteeMotion.FAMOUS_FRIENDLY, DAY, application.random());
        assertNotNull(m);
        assertTrue(m.isPassed(), "whyNot: " + m.getVotes());
        assertEquals(before.subtract(new BigDecimal("10.00")).setScale(2), club.getClubBalance().setScale(2));
        Match friendly = club.getScheduledMatches().stream().filter(x -> x.getId().equals(m.getMatchId())).findFirst()
                .orElse(null);
        assertNotNull(friendly);
        assertEquals(Match.FRIENDLY_MATCH, friendly.getMatchType());
        assertEquals(club.getId(), friendly.getHomeClubId());
        assertEquals(famous.getId(), friendly.getAwayClubId());
        assertTrue(famous.getScheduledMatches().contains(friendly));
        assertEquals("motion_famous_enough", Motions.whyNot(game, club, CommitteeMotion.FAMOUS_FRIENDLY, DAY.plusMonths(1)));
    }

    @Test
    void aLostFamousFriendlyCostsNothingAndNobodyIsInvited() {
        famousSide();
        mood(20, 0.0);
        BigDecimal before = club.getClubBalance();
        int scheduled = club.getScheduledMatches().size();
        CommitteeMotion m = Motions.put(game, club, CommitteeMotion.FAMOUS_FRIENDLY, DAY, application.random());
        assertNotNull(m);
        assertFalse(m.isPassed());
        assertEquals(before, club.getClubBalance());
        assertEquals(scheduled, club.getScheduledMatches().size());
    }

    @Test
    void noFamousSideMeansNoMotion() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            c.setStature(c.getId().equals(club.getId()) ? 90.0 : 30.0);
        }
        assertEquals("motion_no_famous", Motions.whyNot(game, club, CommitteeMotion.FAMOUS_FRIENDLY, DAY));
    }

    @Test
    void anAiClubPutsTheSameMotionsThroughTheSameVote() {
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getCommittee() != null && !c.getId().equals(club.getId())) {
                ai = c;
                break;
            }
        }
        if (ai == null) {
            ai = ContractManager.uniqueClubs(game).stream().filter(c -> !c.getId().equals(club.getId())).findFirst()
                    .orElseThrow();
            CommitteeManager.ensure(game, ai, application.random());
        }
        for (CommitteeMember m : ai.getCommittee().getMembers()) {
            m.setGenerosity(1.0);
        }
        ai.getCommittee().setConfidence(90);
        ai.setClubBalance(new BigDecimal("5000"));
        CommitteeMotion m = Motions.put(game, ai, CommitteeMotion.ADMISSION, DAY, application.random());
        assertNotNull(m);
        assertTrue(m.isPassed());
        assertEquals(110, ai.getCommittee().getAdmissionPercent());
        assertEquals(ai.getCommittee().getMembers().size(), m.getVotes().size());
    }

    @Test
    void theSaveKeepsThePriceAndTheMinute() {
        mood(90, 1.0);
        Motions.put(game, club, CommitteeMotion.ADMISSION, DAY, application.random());
        String text = SaveCodec.encode(game, "PRESS-01", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        ClubCommittee back = loaded.getGame().getCurrentClub().getCommittee();
        assertEquals(110, back.getAdmissionPercent());
        assertEquals(CommitteeMotion.ADMISSION, back.getMotions().get(0).getKind());
        NewGameFixture.bind(application, game);
    }
}
