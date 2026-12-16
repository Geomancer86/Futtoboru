package com.rndmodgames.futtoboru.engine.jobs;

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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** TRN-01 + TRN-02: notice, advert, applicants by letter, the committee's vote, the AI clubs' turnover, the save. */
@Tag("slow") // D111: 22 s, over the 2 s of a per-merge test
class TrainerHiringTests extends BaseTest {

    private SaveGame game;
    private Club mine;
    private LocalDateTime day;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        mine = game.getCurrentClub();
        day = game.getGameDate();
        StaffRoles.ensure(game, day, application.random());
        mine.setClubBalance(new BigDecimal("500"));
    }

    /** one day for the staff posts and the trainer systems, as the day loop does them */
    private void passDays(int n) {
        for (int i = 0; i < n; i++) {
            day = day.plusDays(1);
            StaffRoles.ensure(game, day, application.random());
            TrainerHiring.daily(game, day, application.random());
        }
    }

    @Test
    void noticeKeepsTheManAWeekThenHeIsOnTheMarket() {
        Person old = StaffRoles.trainerOf(game, mine);
        assertNotNull(old);
        assertNotNull(TrainerHiring.dismiss(game, mine, day));
        assertNull(TrainerHiring.dismiss(game, mine, day), "one search at a time");
        passDays(TrainerHiring.NOTICE_DAYS - 1);
        assertEquals(old, StaffRoles.trainerOf(game, mine), "he keeps the post until the notice ends");
        passDays(2);
        assertNull(StaffRoles.trainerOf(game, mine), "the committee does not fill the post while it searches");
        assertNull(old.getCurrentClubId(), "he is out of work, on the market");
        assertEquals(old.getId(), game.getTrainerSearches().get(0).getDismissedId(), "this club does not take him back");
    }

    @Test
    void anAdvertCostsMoneyAndBringsApplicantsByLetterThatNeedsAReply() {
        assertFalse(TrainerHiring.advertise(game, mine, day), "nothing to advertise while he is in the post");
        TrainerHiring.dismiss(game, mine, day);
        BigDecimal before = mine.getClubBalance();
        assertTrue(TrainerHiring.advertise(game, mine, day));
        assertEquals(0, before.subtract(new BigDecimal("0.15")).compareTo(mine.getClubBalance()), "3s is 0.15 pounds");
        assertFalse(TrainerHiring.advertise(game, mine, day), "advertised once");
        passDays(TrainerHiring.APPLICANTS_AFTER_DAYS);
        TrainerSearch s = TrainerHiring.searchOf(game, mine);
        assertTrue(s.isApplicantsIn());
        assertTrue(s.getApplicants().size() >= TrainerHiring.MIN_APPLICANTS && s.getApplicants().size() <= 4);
        Message letter = null;
        for (Message m : game.getAllMessages()) {
            if (TrainerHiring.MSG_APPLICANTS.equals(m.getMessageType())) {
                letter = m;
            }
        }
        assertNotNull(letter);
        assertTrue(ReplyMarks.awaiting(game, letter, day.toLocalDate()));
    }

    @Test
    void engagingTakesThePostWhenTheNoticeEndsAndThePayIsTheAgreedWage() {
        Person old = StaffRoles.trainerOf(game, mine);
        TrainerHiring.dismiss(game, mine, day);
        TrainerHiring.advertise(game, mine, day);
        passDays(TrainerHiring.APPLICANTS_AFTER_DAYS);
        TrainerSearch s = TrainerHiring.searchOf(game, mine);
        Long chosen = null;
        for (Long id : s.getApplicants()) {
            TrainerHiring.Outcome o = TrainerHiring.engage(game, mine, id, day);
            if (o.result() == TrainerHiring.Result.ENGAGED) {
                chosen = id;
                break;
            }
            assertEquals(TrainerHiring.Result.VOTED_DOWN, o.result());
        }
        assertNotNull(chosen, "the committee engages one of the applicants (asks are inside its band)");
        assertEquals(old, StaffRoles.trainerOf(game, mine), "the old man serves his notice");
        assertTrue(ReplyMarks.answered(game, answeredLetter()));
        passDays(TrainerHiring.NOTICE_DAYS);
        Person now = StaffRoles.trainerOf(game, mine);
        assertNotNull(now);
        assertEquals(chosen, now.getId());
        assertEquals(s.getEngagedPence(), game.getTrainerWages().get(String.valueOf(mine.getId())));
        assertNull(TrainerHiring.searchOf(game, mine));
    }

    private Message answeredLetter() {
        for (Message m : game.getAllMessages()) {
            if (TrainerHiring.MSG_APPLICANTS.equals(m.getMessageType())) {
                return m;
            }
        }
        throw new AssertionError("no letter");
    }

    @Test
    void aMiddlingMenAsksStayInTheBandAndEvertonsMatchesItsSource() {
        Club everton = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if ("everton".equals(c.getDataId())) {
                everton = c;
            }
        }
        Person man = StaffRoles.trainerOf(game, mine);
        int ask = TrainerHiring.askOf(mine, man);
        assertTrue(ask >= TrainerHiring.ASK_MIN_PENCE && ask <= TrainerHiring.ASK_MIN_PENCE + TrainerHiring.ASK_SPAN_PENCE);
        assertNotNull(everton);
        int evertons = TrainerHiring.askOf(everton, man);
        assertTrue(Math.abs(evertons - TrainerHiring.EVERTON_PENCE) <= 130, "a middling man asks about 79 pounds a year");
    }

    @Tag("slow")
    @Test
    void anAiClubChangesItsTrainerByTheSamePathAndThePostIsNeverLeftEmpty() {
        int changes = 0;
        // TRN-02: the committees review their men after the season; weak men are the ones at risk
        for (Club c : ContractManager.uniqueClubs(game)) {
            Person man = StaffRoles.trainerOf(game, c);
            if (c != mine && man != null) {
                man.setJudgement(new com.rndmodgames.futtoboru.data.StaffJudgement(4, 4, 4, 4, null,
                        new java.util.ArrayList<>()));
            }
        }
        passDays(400);
        for (TrainerSearch s : game.getTrainerSearches()) {
            if (!mine.getId().equals(s.getClub())) {
                changes++;
                assertNotNull(s.getAdvertised(), "the AI club advertises as the player does");
            }
        }
        assertTrue(changes > 0, "some AI club changed its trainer in a year");
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (TrainerHiring.searchOf(game, c) == null) {
                assertNotNull(StaffRoles.trainerOf(game, c), "no club is left without a trainer: " + c.getName());
            }
        }
    }

    @Test
    void theSearchAndTheAgreedWageSurviveASave() {
        TrainerHiring.dismiss(game, mine, day);
        TrainerHiring.advertise(game, mine, day);
        passDays(TrainerHiring.APPLICANTS_AFTER_DAYS);
        game.getTrainerWages().put("999", 365);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "TRN-01", day));
        SaveGame back = loaded.getGame();
        assertEquals(1, back.getTrainerSearches().size());
        TrainerSearch s = back.getTrainerSearches().get(0);
        TrainerSearch was = game.getTrainerSearches().get(0);
        assertEquals(was.getApplicants(), s.getApplicants());
        assertEquals(was.getAsks(), s.getAsks());
        assertTrue(s.isApplicantsIn());
        assertEquals(was.getNoticeEnds(), s.getNoticeEnds());
        assertEquals(365, back.getTrainerWages().get("999"));
    }

    @Test
    void anOldSaveWithoutTheFieldsLoadsEmpty() {
        SaveGame fresh = new SaveGame();
        assertTrue(fresh.getTrainerSearches().isEmpty());
        assertTrue(fresh.getTrainerWages().isEmpty());
    }
}
