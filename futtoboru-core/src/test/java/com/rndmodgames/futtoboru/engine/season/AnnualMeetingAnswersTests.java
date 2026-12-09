package com.rndmodgames.futtoboru.engine.season;

import static com.rndmodgames.futtoboru.engine.season.AnnualMeetingTests.NOW;
import static com.rndmodgames.futtoboru.engine.season.AnnualMeetingTests.meetingWorld;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** AGM-01b: the player's answers to his annual meeting: the three questions, the terms accepted or refused. */
public class AnnualMeetingAnswersTests extends BaseTest {

    private static AnnualMeetingRecord held(EngineTestWorld world, Club mine) {
        AnnualMeeting.hold(world.app, world.league, world.league.getEditions().get(0), NOW);
        return AnnualMeeting.find(world.game, mine.getId(), 1888);
    }

    @Test
    void acceptingTheTermsKeepsTheSecretaryAndTheAnswersMoveTheConfidence() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        mine.getCommittee().setConfidence(60);
        Long secretary = mine.getCommittee().getSecretaryId();
        AnnualMeetingRecord r = held(world, mine);
        assertTrue(r.isReengaged());
        assertFalse(r.isDecided());

        assertTrue(AnnualMeeting.settle(world.app, r, List.of(0, 0, 1), true));
        assertTrue(r.isDecided());
        assertTrue(r.isAccepted());
        assertEquals(List.of(0, 0, 1), r.getAnswers());
        assertEquals(60 + 3 + 3 + 1, mine.getCommittee().getConfidence());
        assertEquals(secretary, mine.getCommittee().getSecretaryId());
        assertFalse(AnnualMeeting.settle(world.app, r, List.of(2, 2, 2), true), "a meeting settles once");
        assertEquals(67, mine.getCommittee().getConfidence());
    }

    @Test
    void lookingElsewhereLeavesTheClub() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        mine.getCommittee().setConfidence(60);
        mine.getCommittee().setSecretaryId(world.game.getOwner().getId()); // the player is the secretary
        world.game.getAllPersons().add(world.game.getOwner());
        AnnualMeetingRecord r = held(world, mine);
        assertTrue(AnnualMeeting.settle(world.app, r, List.of(1, 1, 1), false));
        assertTrue(r.isDecided());
        assertFalse(r.isAccepted());
        assertNull(mine.getCommittee().getSecretaryId(), "he is no longer the club's secretary");
        assertNull(world.game.getCurrentClub(), "and has no club");
    }

    @Test
    void termsNotOfferedCannotBeAcceptedButHeMayLeave() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        mine.getCommittee().setConfidence(10);
        AnnualMeetingRecord r = held(world, mine);
        assertFalse(r.isReengaged());
        assertFalse(AnnualMeeting.settle(world.app, r, List.of(0, 0, 0), true));
        assertFalse(r.isDecided());
        assertTrue(AnnualMeeting.settle(world.app, r, List.of(0, 0, 0), false));
        assertTrue(r.isDecided());
    }

    @Test
    void allThreeAnswersMustBeValid() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        mine.getCommittee().setConfidence(60);
        AnnualMeetingRecord r = held(world, mine);
        assertFalse(AnnualMeeting.settle(world.app, r, List.of(0, 1), true));
        assertFalse(AnnualMeeting.settle(world.app, r, List.of(0, 1, 3), true));
        assertFalse(AnnualMeeting.settle(world.app, r, List.of(0, -1, 2), true));
        assertFalse(AnnualMeeting.settle(world.app, r, null, true));
        assertFalse(r.isDecided());
        assertEquals(60, mine.getCommittee().getConfidence());
    }

    @Test
    void thePageShowsWhatWasTrueAtTheMeetingAndTheAnswersAreSaved() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        mine.getCommittee().setConfidence(60);
        AnnualMeetingRecord r = held(world, mine);
        AnnualMeetingPage open = AnnualMeetingPage.of(world.game, mine);
        assertNotNull(open);
        assertEquals(1888, open.seasonYear);
        assertEquals(3, open.questions.size());
        assertEquals(9, open.income.size() + open.spending.size());
        assertEquals(Integer.valueOf(1), open.place);
        assertTrue(open.termsOffered);
        assertFalse(open.settled);
        assertNotNull(open.nextTarget, "the committee's view of next season");
        assertTrue(open.nextTarget >= 1 && open.nextTarget <= 12);

        AnnualMeeting.settle(world.app, r, List.of(2, 1, 0), true);
        AnnualMeetingPage done = AnnualMeetingPage.of(world.game, mine);
        assertTrue(done.settled);
        assertTrue(done.accepted);
        assertEquals(List.of(2, 1, 0), done.answers);

        AnnualMeetingRecord again = AnnualMeeting.find(SaveCodec.decode(SaveCodec.encode(world.game, "AGM", NOW)).getGame(),
                mine.getId(), 1888);
        assertEquals(List.of(2, 1, 0), again.getAnswers());
        assertTrue(again.isAccepted());
    }

    @Test
    void theScreenHasItsOwnNumber() {
        assertEquals(10011, GameScreenId.ANNUAL_MEETING.id());
        assertEquals(GameScreenId.ANNUAL_MEETING, GameScreenId.fromId(10011));
    }

    @Test
    void silenceAtTheRolloverIsConsentWhenTermsWereOffered() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        mine.getCommittee().setConfidence(60);
        Long secretary = mine.getCommittee().getSecretaryId();
        AnnualMeetingRecord r = held(world, mine);
        assertEquals(1, AnnualMeeting.settleUndecided(world.app, NOW));
        assertTrue(r.isDecided());
        assertTrue(r.isAccepted());
        assertEquals(60, mine.getCommittee().getConfidence(), "neutral answers: no confidence change");
        assertEquals(secretary, mine.getCommittee().getSecretaryId());
        assertEquals(0, AnnualMeeting.settleUndecided(world.app, NOW), "settled once");
    }

    @Test
    void silenceAtTheRolloverIsResignationWhenNoTermsWereOffered() {
        EngineTestWorld world = meetingWorld(0);
        Club mine = world.club(0);
        mine.getCommittee().setConfidence(5);
        mine.getCommittee().setSecretaryId(world.game.getOwner().getId());
        world.game.getAllPersons().add(world.game.getOwner());
        AnnualMeetingRecord r = held(world, mine);
        assertFalse(r.isReengaged());
        assertEquals(1, AnnualMeeting.settleUndecided(world.app, NOW));
        assertTrue(r.isDecided());
        assertFalse(r.isAccepted());
        assertNull(mine.getCommittee().getSecretaryId());
    }
}
