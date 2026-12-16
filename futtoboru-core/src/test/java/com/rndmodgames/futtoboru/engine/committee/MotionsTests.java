package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** COM-01: a motion a month, the vote by name, a carried motion done through the existing systems, AI too. */
@Tag("slow") // D111: 33 s, over the 2 s of a per-merge test
class MotionsTests extends BaseTest {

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
    void theVoteIsByNameAndTheSameEachTime() {
        mood(60, 0.5);
        List<CommitteeMotion.MemberVote> a = Motions.tally(club, CommitteeMotion.WAGE_BAND, 0);
        List<CommitteeMotion.MemberVote> b = Motions.tally(club, CommitteeMotion.WAGE_BAND, 0);
        assertEquals(committee.getMembers().size(), a.size());
        for (int i = 0; i < a.size(); i++) {
            assertEquals(committee.getMembers().get(i).getFullName(), a.get(i).getName());
            assertEquals(a.get(i).isYes(), b.get(i).isYes());
            assertNotNull(a.get(i).getReason());
        }
    }

    @Test
    void oneMotionAMonth() {
        mood(90, 1.0);
        assertNotNull(Motions.put(game, club, CommitteeMotion.WAGE_BAND, DAY, application.random()));
        assertEquals("motion_this_month", Motions.whyNot(game, club, CommitteeMotion.ADVERT, DAY.plusDays(5)));
        assertNull(Motions.put(game, club, CommitteeMotion.ADVERT, DAY.plusDays(5), application.random()));
        assertEquals(1, committee.getMotions().size());
        assertNull(Motions.whyNot(game, club, CommitteeMotion.WAGE_BAND, DAY.plusMonths(1)));
    }

    @Test
    void aCarriedBandMotionWidensTheBandAndALostOneDoesNot() {
        committee.setWageBandPence(480);
        mood(20, 0.0);
        CommitteeMotion lost = Motions.put(game, club, CommitteeMotion.WAGE_BAND, DAY, application.random());
        assertFalse(lost.isPassed());
        assertEquals(480, committee.getWageBandPence().intValue());
        mood(90, 1.0);
        CommitteeMotion carried = Motions.put(game, club, CommitteeMotion.WAGE_BAND, DAY.plusMonths(1),
                application.random());
        assertTrue(carried.isPassed());
        assertEquals(600, committee.getWageBandPence().intValue());
        assertEquals(2, committee.getMotions().size());
        assertSame(carried, committee.getMotions().get(0));
    }

    private static void assertSame(Object a, Object b) {
        org.junit.jupiter.api.Assertions.assertSame(a, b);
    }

    @Test
    void aCarriedAdvertIsPlacedAndPaid() {
        mood(90, 1.0);
        BigDecimal before = club.getClubBalance();
        int adverts = game.getAdverts().size();
        CommitteeMotion m = Motions.put(game, club, CommitteeMotion.ADVERT, DAY, application.random());
        assertNotNull(m);
        assertTrue(m.isPassed());
        assertTrue(m.getCostPence() > 0);
        assertEquals(adverts + 1, game.getAdverts().size());
        assertTrue(club.getClubBalance().compareTo(before) < 0);
    }

    @Test
    void anAdvertTheClubCannotPayForCannotBePut() {
        club.setClubBalance(new BigDecimal("-100000"));
        assertEquals("motion_no_money", Motions.whyNot(game, club, CommitteeMotion.ADVERT, DAY));
    }

    @Test
    void aWeekAwayNeedsACupTie() {
        assertEquals("motion_no_tie", Motions.whyNot(game, club, CommitteeMotion.WEEK_AWAY, DAY));
    }

    @Test
    void aiSecretariesPutMotionsOnTheEighthOnTheirOwnStream() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            CommitteeManager.ensure(game, c, application.random());
            c.setClubBalance(new BigDecimal("5000"));
        }
        assertEquals(0, Motions.aiMonthly(game, DAY.plusDays(1), application.random())); // not the 8th
        int total = 0;
        for (int month = 0; month < 3; month++) {
            total += Motions.aiMonthly(game, DAY.plusMonths(month), application.random());
        }
        assertTrue(total > 0, "some AI secretary put a motion");
        int again = 0;
        List<Integer> sizes = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club) {
                sizes.add(c.getCommittee().getMotions().size());
            }
        }
        for (int s : sizes) {
            again += s;
        }
        assertEquals(total, again);
        assertEquals(0, committee.getMotions().size(), "the player's own committee hears only what he puts");
    }

    @Test
    void saveRoundTripKeepsTheMinuteBook() {
        mood(90, 1.0);
        Motions.put(game, club, CommitteeMotion.WAGE_BAND, DAY, application.random());
        String text = SaveCodec.encode(game, "COM-01", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        ClubCommittee back = loaded.getGame().getCurrentClub().getCommittee();
        assertEquals(1, back.getMotions().size());
        CommitteeMotion m = back.getMotions().get(0);
        assertEquals(CommitteeMotion.WAGE_BAND, m.getKind());
        assertTrue(m.isPassed());
        assertEquals(DAY, m.getPutOn());
        assertEquals(committee.getMembers().size(), m.getVotes().size());
        assertEquals(committee.getMembers().get(0).getFullName(), m.getVotes().get(0).getName());
        assertEquals(committee.getWageBandPence(), back.getWageBandPence());
        NewGameFixture.bind(application, game);
    }
}
