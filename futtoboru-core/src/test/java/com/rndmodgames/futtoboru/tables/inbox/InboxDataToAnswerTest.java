package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/** DESK-01b: the "To answer" tab, sorted by the date due; answered and lapsed letters leave it; the menu badge. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class InboxDataToAnswerTest extends BaseTest {

    private static Message marked(long id, LocalDate replyBy) {
        Message m = new Message();
        m.setId(id);
        m.setTitle("letter " + id);
        m.setMessageType("TEST_REPLY");
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setMessageTime(LocalDateTime.of(1888, 9, 1, 9, 0));
        return ReplyMarks.mark(m, replyBy);
    }

    @Test
    void orderedByReplyByDateAndAnsweredLettersLeaveTheTab() {
        SaveGame game = NewGameFixture.newGame(application);
        LocalDate today = LocalDate.of(1888, 9, 10);
        Message late = marked(9001, LocalDate.of(1888, 9, 30));
        Message soon = marked(9002, LocalDate.of(1888, 9, 12));
        Message undated = marked(9003, null);
        Message lapsed = marked(9004, LocalDate.of(1888, 9, 9));
        Message plain = new Message();
        plain.setId(9005L);
        plain.setIsRead(false);
        List<Message> all = new ArrayList<>(List.of(late, soon, undated, lapsed, plain));

        assertEquals(List.of(soon, late, undated), InboxData.toAnswer(game, all, today));
        assertTrue(InboxData.filter(all, InboxData.Tab.TO_ANSWER).isEmpty(), "no message has it as its own tab");

        soon.setIsRead(true); // a plain marked letter is answered once read
        assertEquals(List.of(late, undated), InboxData.toAnswer(game, all, today));
        late.setIsDeleted(true);
        assertEquals(List.of(undated), InboxData.toAnswer(game, all, today));
    }

    @Test
    void anAnsweredInvitationLeavesTheTab() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message invitation = null;
        for (int week = 0; week < 12 && invitation == null; week++) {
            game.setGameDate(LocalDate.of(1888, 9, 3).plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
            invitation = game.getAllMessages().stream()
                    .filter(m -> FriendlyArranger.MESSAGE_INVITATION.equals(m.getMessageType())).findFirst()
                    .orElse(null);
        }
        assertTrue(invitation != null, "an AI club wrote to the manager's club");
        LocalDate today = game.getGameDate().toLocalDate();
        invitation.setIsRead(true); // read but not answered: it stays
        assertTrue(InboxData.toAnswer(game, game.getAllMessages(), today).contains(invitation));
        arranger.answerInvitation(((Number) invitation.getActionData()).longValue(), true);
        assertFalse(InboxData.toAnswer(game, game.getAllMessages(), today).contains(invitation));
    }

    @Test
    void replyByLineAndMenuBadge() {
        Message m = marked(1, LocalDate.of(1889, 5, 14));
        assertEquals(LanguageModLoader.format("inbox_reply_by", GameFormat.mediumDate(LocalDate.of(1889, 5, 14))),
                InboxData.replyByLine(m));
        assertEquals(LanguageModLoader.getValue("inbox_reply_no_date"), InboxData.replyByLine(marked(2, null)));
        assertEquals("Inbox", InboxData.menuLabel("Inbox", 0));
        assertEquals(LanguageModLoader.format("inbox_badge_one", "Inbox"), InboxData.menuLabel("Inbox", 1));
        assertTrue(InboxData.menuLabel("Inbox", 3).contains("3"));
    }
}
