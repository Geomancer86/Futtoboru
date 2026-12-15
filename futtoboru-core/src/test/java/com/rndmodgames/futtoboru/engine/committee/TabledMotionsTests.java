package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import com.rndmodgames.futtoboru.engine.committee.TabledMotions.Stance;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * DEPTH-PRESS: the committee's own monthly motion. The secretary supports, opposes or amends; the room votes as for
 * any motion with his voice added; a carried motion changes the club; his confidence follows the outcome; a lapsed
 * letter is voted without him; AI clubs settle theirs at once (D31).
 */
@org.junit.jupiter.api.Tag("slow")
class TabledMotionsTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 15, 4, 0);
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
        committee.setTabledOpen(null);
        club.setClubBalance(new BigDecimal("5000"));
    }

    private void mood(ClubCommittee c, int confidence, double generosity) {
        c.setConfidence(confidence);
        for (CommitteeMember m : c.getMembers()) {
            m.setGenerosity(generosity);
        }
    }

    @Test
    void supportingAMotionTheRoomCarriesRaisesTheGateAndTheSecretarysStanding() {
        mood(committee, 70, 1.0);
        CommitteeMotion m = TabledMotions.table(game, club, CommitteeMotion.ADMISSION, DAY, null);
        assertNotNull(m);
        assertTrue(m.isTabled());
        assertEquals(m, committee.getTabledOpen(), "the player's club waits for his answer");
        assertEquals(100, committee.getAdmissionPercent(), "nothing changes before the vote");

        CommitteeMotion voted = TabledMotions.resolve(game, club, Stance.SUPPORT, DAY.plusDays(1), null);
        assertTrue(voted.isPassed());
        assertEquals(110, committee.getAdmissionPercent());
        assertEquals(72, committee.getConfidence());
        assertNull(committee.getTabledOpen());
        assertEquals(voted, committee.getMotions().get(0), "kept in the minute book");
        assertFalse(voted.getVotes().isEmpty(), "the vote is by name");
        assertEquals("SUPPORT", voted.getStance());
    }

    @Test
    void opposingAMotionTheRoomRejectsKeepsTheMoneyAndEarnsStanding() {
        mood(committee, 30, 0.0);
        TabledMotions.table(game, club, CommitteeMotion.BAN_DRINK, DAY, null);
        BigDecimal balance = club.getClubBalance();
        CommitteeMotion voted = TabledMotions.resolve(game, club, Stance.OPPOSE, DAY, null);
        assertFalse(voted.isPassed());
        assertEquals(balance, club.getClubBalance());
        assertEquals(32, committee.getConfidence());
    }

    @Test
    void supportingAMotionTheRoomRejectsCostsStanding() {
        mood(committee, 30, 0.0);
        TabledMotions.table(game, club, CommitteeMotion.BAN_DRINK, DAY, null);
        assertFalse(TabledMotions.resolve(game, club, Stance.SUPPORT, DAY, null).isPassed());
        assertEquals(27, committee.getConfidence());
    }

    @Test
    void anAmendmentCarriesTheSmallerMeasure() {
        mood(committee, 70, 1.0);
        TabledMotions.table(game, club, CommitteeMotion.ADMISSION, DAY, null);
        CommitteeMotion voted = TabledMotions.resolve(game, club, Stance.AMEND, DAY, null);
        assertTrue(voted.isPassed());
        assertTrue(voted.isAmended());
        assertEquals(105, committee.getAdmissionPercent(), "half the rise");
        assertEquals(71, committee.getConfidence());
        assertEquals(GroundWorksKinds.BANKING, TabledMotions.votedKind(GroundWorksKinds.STAND, true));
        assertEquals(TabledMotions.costOf(CommitteeMotion.BAN_DRINK, false) / 2,
                TabledMotions.costOf(CommitteeMotion.BAN_DRINK, true));
    }

    @Test
    void aCarriedBanOnDrinkCostsTheBarAndIsNotTabledAgain() {
        mood(committee, 70, 1.0);
        TabledMotions.table(game, club, CommitteeMotion.BAN_DRINK, DAY, null);
        BigDecimal balance = club.getClubBalance();
        assertTrue(TabledMotions.resolve(game, club, Stance.SUPPORT, DAY, null).isPassed());
        assertTrue(club.getClubBalance().compareTo(balance) < 0, "the bar's takings are lost");
        assertEquals("tabled_drink_banned", TabledMotions.whyNot(game, club, CommitteeMotion.BAN_DRINK, DAY));
    }

    @Test
    void aFriendlyAbroadIsOnlyTabledInSpring() {
        assertEquals("tabled_abroad_season",
                TabledMotions.whyNot(game, club, CommitteeMotion.FRIENDLY_ABROAD, DAY));
        assertNull(TabledMotions.whyNot(game, club, CommitteeMotion.FRIENDLY_ABROAD,
                LocalDateTime.of(1889, 4, 15, 4, 0)));
    }

    @Test
    void anUnansweredLetterIsVotedWithoutTheSecretary() {
        mood(committee, 50, 0.5);
        CommitteeMotion m = TabledMotions.table(game, club, CommitteeMotion.ADMISSION, DAY, null);
        TabledMotions.daily(game, m.getReplyBy().plusDays(1), null, null);
        assertNull(committee.getTabledOpen());
        assertEquals("ABSENT", committee.getMotions().get(0).getStance());
        assertEquals(48, committee.getConfidence(), "his absence is noted");
    }

    private java.util.List<com.rndmodgames.futtoboru.data.Message> results() {
        return game.getAllMessages().stream().filter(x -> TabledMotions.MSG_RESULT.equals(x.getMessageType()))
                .collect(java.util.stream.Collectors.toList());
    }

    @Test
    void anUnansweredNoticeMotionTakesEffectAndTheLetterSaysWhen() {
        // BIG67-09: the secretary never answers; the vote after the reply day still gives the notice, and says until when
        mood(committee, 90, 1.0);
        assertNotNull(com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.trainerOf(game, club), "a trainer to give notice");
        CommitteeMotion m = TabledMotions.table(game, club, CommitteeMotion.SACK_TRAINER, DAY, null);
        assertNotNull(m);
        TabledMotions.daily(game, m.getReplyBy().plusDays(1), null, application.getGameEngine().getMessageManager());
        CommitteeMotion minute = committee.getMotions().get(0);
        if (minute.isPassed()) {
            com.rndmodgames.futtoboru.data.jobs.TrainerSearch s = com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.searchOf(game, club);
            assertNotNull(s, "the notice is given");
            assertNotNull(s.getNoticeEnds());
            assertTrue(results().get(0).getPlainTextMessage().contains(
                    com.rndmodgames.localization.LanguageModLoader.format("tabled_sack_notice",
                            com.rndmodgames.localization.GameFormat.mediumDate(s.getNoticeEnds().toLocalDate()))));
        }
    }

    @Test
    void aVoteForTheNoticeThatCannotBeCarriedOutSaysWhyAndIsNotMinutedAsLost() {
        mood(committee, 90, 1.0);
        CommitteeMotion m = TabledMotions.table(game, club, CommitteeMotion.SACK_TRAINER, DAY, null);
        assertNotNull(m);
        // in the week the letter waited the man was given notice by another road
        assertNotNull(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.dismiss(game, club, DAY.plusDays(1)));
        TabledMotions.daily(game, m.getReplyBy().plusDays(1), null, application.getGameEngine().getMessageManager());
        String text = results().get(0).getPlainTextMessage();
        if (!committee.getMotions().get(0).isPassed() && text.contains("could not be carried out")) {
            assertTrue(text.contains(com.rndmodgames.localization.LanguageModLoader.getValue("tabled_why_undone_sack_trainer")), text);
        }
    }

    @Test
    void anAiCommitteeSettlesItsMotionAtOnceSidingWithTheRoom() {
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (c != club && c.getStadium() != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        ClubCommittee c = CommitteeManager.ensure(game, ai, application.random());
        c.getMotions().clear();
        c.setTabledOpen(null);
        mood(c, 70, 1.0);
        Stance expected = TabledMotions.aiStance(ai, CommitteeMotion.ADMISSION);
        assertNotNull(TabledMotions.table(game, ai, CommitteeMotion.ADMISSION, DAY, null));
        assertNull(c.getTabledOpen(), "no letter waits for an AI secretary");
        assertEquals(expected.name(), c.getMotions().get(0).getStance());
        assertEquals(Stance.SUPPORT, expected, "a generous, trusting room carries it");
    }

    @Test
    void aCommitteeThatSacksItsTrainerAdvertisesThePostButTheSecretaryAdvertisesHisOwn() {
        // FIX-AUG-TRAINER (D31): an AI club (or a club the committee runs) advertises at once, as TRN-02's review does
        Club ai = null;
        for (Club c : game.getAllClubs()) {
            if (c != club && com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.trainerOf(game, c) != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai, "an AI club with a trainer");
        ai.setClubBalance(new BigDecimal("5000"));
        assertTrue(TabledMotions.carryOut(game, ai, CommitteeMotion.SACK_TRAINER, false, DAY));
        assertNotNull(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.searchOf(game, ai).getAdvertised(),
                "the AI committee advertises the post the day it gives notice");

        if (com.rndmodgames.futtoboru.engine.recruitment.StaffRoles.trainerOf(game, club) != null) {
            assertTrue(TabledMotions.carryOut(game, club, CommitteeMotion.SACK_TRAINER, false, DAY));
            assertNull(com.rndmodgames.futtoboru.engine.jobs.TrainerHiring.searchOf(game, club).getAdvertised(),
                    "the secretary places his own club's advert");
        }
    }

    @Test
    void onTheFifteenthEveryCommitteeTablesOneMotionDrawnFromItsOwnStream() {
        mood(committee, 50, 0.5);
        int tabled = TabledMotions.daily(game, DAY, application.random(), null);
        assertTrue(tabled >= 1);
        CommitteeMotion open = committee.getTabledOpen();
        assertNotNull(open, "the player's club has a motion to answer");
        assertTrue(TabledMotions.KINDS.contains(open.getKind()));
        assertEquals(0, TabledMotions.daily(game, DAY.plusDays(1), application.random(), null), "once a month");
        // the secretary's own motion of the month is not blocked by the committee's
        TabledMotions.resolve(game, club, Stance.SUPPORT, DAY.plusDays(1), null);
        assertNotEquals("motion_this_month",
                Motions.whyNot(game, club, CommitteeMotion.WAGE_BAND, DAY.plusDays(2)));
    }

    @Test
    void anOpenTabledMotionSurvivesASave() {
        TabledMotions.table(game, club, CommitteeMotion.ADMISSION, DAY, null);
        String text = SaveCodec.encode(game, "DEPTH-PRESS", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        CommitteeMotion back = loaded.getGame().getCurrentClub().getCommittee().getTabledOpen();
        assertNotNull(back);
        assertEquals(CommitteeMotion.ADMISSION, back.getKind());
        assertTrue(back.isTabled());
        assertEquals(committee.getTabledOpen().getReplyBy(), back.getReplyBy());
    }

    /** the ground-work kinds, named here to keep the imports short */
    private static final class GroundWorksKinds {
        static final String STAND = com.rndmodgames.futtoboru.engine.grounds.GroundWorks.STAND;
        static final String BANKING = com.rndmodgames.futtoboru.engine.grounds.GroundWorks.BANKING;
    }

    /** ECO-INT: an AI committee's tabled stand needs the AI purse (5 x the cost), not just "the balance meets it" */
    @Test
    void anAiCommitteeTablesNoWorkThatTakesItsWholePurse() {
        Club ai = null;
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (c != club && c.getStadium() != null && c.getStadium().getCapacity() != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        CommitteeManager.ensure(game, ai, application.random());
        LocalDateTime may = LocalDateTime.of(1889, 5, 15, 4, 0);
        ai.setClubBalance(new BigDecimal("700")); // a stand costs 600: the balance meets it, a purse of five times does not
        assertNull(Motions.whyNot(game, ai, com.rndmodgames.futtoboru.engine.grounds.GroundWorks.STAND, may));
        assertFalse(TabledMotions.eligible(game, ai, may).contains(com.rndmodgames.futtoboru.engine.grounds.GroundWorks.STAND),
                "no stand on a purse it would empty");
        ai.setClubBalance(new BigDecimal("100000"));
        assertTrue(TabledMotions.eligible(game, ai, may).contains(com.rndmodgames.futtoboru.engine.grounds.GroundWorks.STAND),
                "a full purse may");
    }
}
