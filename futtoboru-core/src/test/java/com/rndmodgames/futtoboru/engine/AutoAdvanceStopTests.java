package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BUG-01: "Continue to next event" stops on a new letter that needs an answer (a friendly invitation is NORMAL
 * priority), names it with its reply-by date, and does not stop on a lapsed or answered one.
 */
@Tag("slow") // D111: 19 s, over the 2 s of a per-merge test
class AutoAdvanceStopTests extends BaseTest {

    private SaveGame game;
    private FriendlyArranger arranger;
    private Set<Object> baseline;

    /** Mondays of the 1888 season from 3 Sep until an AI club has written to the manager's club (G-13). */
    private Message invitation() {
        game = NewGameFixture.newGame(application);
        arranger = new FriendlyArranger(application);
        baseline = application.getGameEngine().attentionSnapshot();
        LocalDate monday = LocalDate.of(1888, 9, 3);
        for (int week = 0; week < 12; week++) {
            game.setGameDate(monday.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
            for (Message m : game.getAllMessages()) {
                if (FriendlyArranger.MESSAGE_INVITATION.equals(m.getMessageType())) {
                    return m;
                }
            }
        }
        throw new AssertionError("no AI club wrote to the manager's club");
    }

    private Match matchOf(Message letter) {
        long id = ((Number) letter.getActionData()).longValue();
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getProposedMatches()) {
                if (m.getId() == id) {
                    return m;
                }
            }
        }
        throw new AssertionError("the invitation's match is not proposed");
    }

    @Test
    void anInvitationStopsTheRunAndTheReasonNamesTheLetter() {
        Message letter = invitation();
        Match match = matchOf(letter);
        assertEquals(Boolean.TRUE, letter.getNeedsReply());
        LocalDate replyBy = match.getMatchDateTime().toLocalDate().minusDays(FriendlyArranger.MIN_NOTICE_DAYS + 1L);
        assertEquals(replyBy, letter.getReplyBy().toLocalDate());

        AutoAdvanceStop stop = application.getGameEngine().autoAdvanceStopReason(baseline);
        assertNotNull(stop);
        assertEquals(AutoAdvanceStop.Kind.REPLY_NEEDED, stop.kind());
        assertSame(letter, stop.letter());
        assertEquals(replyBy, stop.replyBy());
        assertEquals(LanguageModLoader.format(stop.key(), GameFormat.mediumDate(replyBy), "", stop.from()), stop.text());
        assertTrue(stop.text().contains(GameFormat.mediumDate(replyBy)), stop.text());
    }

    @Test
    void aLapsedLetterDoesNotStopTheRun() {
        Message letter = invitation();
        game.setGameDate(letter.getReplyBy().plusDays(1));
        assertTrue(ReplyMarks.lapsed(letter, game.getGameDate().toLocalDate()));
        AutoAdvanceStop stop = application.getGameEngine().autoAdvanceStopReason(baseline);
        assertTrue(stop == null || stop.letter() != letter, String.valueOf(stop));
    }

    @Test
    void anAnsweredLetterDoesNotStopTheRun() {
        Message letter = invitation();
        Long id = ((Number) letter.getActionData()).longValue();
        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerInvitation(id, false));
        assertTrue(ReplyMarks.answered(game, letter));
        AutoAdvanceStop stop = application.getGameEngine().autoAdvanceStopReason(baseline);
        assertTrue(stop == null || stop.letter() != letter, String.valueOf(stop));
    }

    @Test
    void theAnswerDueFirstIsTheOneShown() {
        Message letter = invitation();
        Message later = new Message();
        later.setId(game.getIdAllocator().nextId());
        later.setTitle("later");
        later.setMessageType("TEST_LATER");
        later.setIsRead(false);
        later.setIsDeleted(false);
        ReplyMarks.mark(later, letter.getReplyBy().toLocalDate().plusDays(5));
        application.getGameEngine().getMessageManager().deliverMessage(later);
        assertSame(letter, application.getGameEngine().autoAdvanceStopReason(baseline).letter());
        later.setIsRead(true); // read: a plain marked letter is answered
        assertTrue(ReplyMarks.answered(game, later));
    }

    @Test
    void theMarkSurvivesASave() {
        Message letter = invitation();
        Message note = new Message();
        note.setTitle("a plain note");
        note.setMessageType("TEST_PLAIN");
        note.setIsRead(false);
        note.setIsDeleted(false);
        application.getGameEngine().getMessageManager().deliverMessage(note);
        LoadResult result = SaveCodec.decode(SaveCodec.encode(game, "BUG-01", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(List.of(), result.getProblems());
        Message again = result.getGame().getAllMessages().stream().filter(m -> letter.getId().equals(m.getId()))
                .findFirst().orElse(null);
        assertNotNull(again);
        assertEquals(Boolean.TRUE, again.getNeedsReply());
        assertEquals(letter.getReplyBy(), again.getReplyBy());
        Message plain = result.getGame().getAllMessages().stream().filter(m -> "TEST_PLAIN".equals(m.getMessageType()))
                .findFirst().orElse(null);
        assertNotNull(plain);
        assertNull(plain.getNeedsReply());
        assertNull(plain.getReplyBy());
    }
}
