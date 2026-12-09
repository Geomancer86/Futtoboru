package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * QOL-14: the tray's search (sender, subject, body; case and accents ignored), filing a letter away and putting it
 * back, a letter wanting an answer cannot be filed, and the unread and to-answer counts leave filed letters out.
 */
class InboxFilingTest extends BaseTest {

    private static final LocalDate TODAY = LocalDate.of(1888, 9, 10);

    private static Message letter(long id, String title, String body) {
        Message m = new Message();
        m.setId(id);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setCategory(MessageCategory.SYSTEM);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setMessageTime(LocalDateTime.of(1888, 9, (int) (id % 9) + 1, 9, 0));
        return m;
    }

    @Test
    void searchMatchesSenderSubjectAndBodyAsYouType() {
        Message fromPerson = letter(1, "Terms for the season", "The wages are agreed.");
        Person writer = new Person();
        writer.setName("William Sudell");
        fromPerson.setRemitent(writer);
        Message circular = letter(2, "Rules of the game", "The offside law stands, as at Deepdale.");
        circular.setSender("ifab");
        Message plain = letter(3, "Ground at Deepdale", "The pitch is muddy after the rain at Ca\u00f1izares.");

        assertTrue(InboxData.matches(fromPerson, "sudell"), "the sender");
        assertTrue(InboxData.matches(fromPerson, "SEASON"), "the subject, case ignored");
        assertTrue(InboxData.matches(fromPerson, "wages agreed"), "every word, in any place");
        assertFalse(InboxData.matches(fromPerson, "wages offside"), "a missing word fails");
        assertTrue(InboxData.matches(circular, "ifab"), "an authority's id");
        assertTrue(InboxData.matches(plain, "canizares"), "accents ignored");
        assertTrue(InboxData.matches(plain, "dee"), "as you type: a word's start");
        assertTrue(InboxData.matches(plain, "  "), "a blank query matches every letter");
        assertTrue(InboxData.matches(plain, null));

        List<Message> shown = List.of(fromPerson, circular, plain);
        assertEquals(List.of(circular, plain), InboxData.search(shown, "DEEPDALE"), "list order kept");
        assertEquals(shown, InboxData.search(shown, ""));
        assertTrue(InboxData.search(shown, "zeppelin").isEmpty());
    }

    @Test
    void aFiledLetterLeavesTheTrayAndCanBePutBack() {
        SaveGame game = new SaveGame();
        Message a = letter(11, "A", "a");
        Message b = letter(12, "B", "b");
        List<Message> all = new ArrayList<>(List.of(a, b));

        assertTrue(InboxData.canFile(game, a, TODAY));
        assertTrue(InboxData.file(game, a, TODAY));
        assertTrue(InboxData.isFiled(a));
        assertTrue(a.getIsRead(), "filing reads the letter");
        assertFalse(InboxData.canFile(game, a, TODAY), "already filed");
        assertFalse(InboxData.file(game, a, TODAY));

        assertEquals(List.of(b), InboxData.filter(all, InboxData.Tab.ALL), "out of the tray");
        assertEquals(List.of(b), InboxData.filter(all, InboxData.Tab.CLUB));
        assertEquals(List.of(a), InboxData.filed(all), "in the Filed view");

        assertTrue(InboxData.unfile(a));
        assertNull(a.getIsFiled(), "back in the tray (no field written)");
        assertFalse(InboxData.unfile(a), "not filed any more");
        assertEquals(2, InboxData.filter(all, InboxData.Tab.ALL).size());
        assertTrue(InboxData.filed(all).isEmpty());
    }

    @Test
    void aLetterWantingAnAnswerCannotBeFiled() {
        SaveGame game = new SaveGame();
        Message asks = ReplyMarks.mark(letter(21, "Will you play us?", "Reply soon"), TODAY.plusDays(5));
        assertTrue(ReplyMarks.awaiting(game, asks, TODAY));

        assertFalse(InboxData.canFile(game, asks, TODAY));
        assertFalse(InboxData.file(game, asks, TODAY));
        assertFalse(InboxData.isFiled(asks));
        assertFalse(asks.getIsRead(), "a refused filing changes nothing");

        assertTrue(InboxData.canFile(game, asks, TODAY.plusDays(6)), "lapsed: it may be filed");
        asks.setIsRead(true); // a plain marked letter is answered once read
        assertTrue(InboxData.canFile(game, asks, TODAY), "answered: it may be filed");
        assertTrue(InboxData.file(game, asks, TODAY));
    }

    @Test
    void countsLeaveFiledLettersOut() {
        SaveGame game = new SaveGame();
        Message unread = letter(31, "Unread", "x");
        Message asks = ReplyMarks.mark(letter(32, "Asks", "y"), TODAY.plusDays(3));
        List<Message> all = new ArrayList<>(List.of(unread, asks));

        assertEquals(2, InboxData.unreadCounts(all).get(InboxData.Tab.ALL));
        assertEquals(List.of(asks), InboxData.toAnswer(game, all, TODAY));

        assertTrue(InboxData.file(game, unread, TODAY));
        unread.setIsRead(false); // marked unread again in the Filed view: still not counted
        assertEquals(1, InboxData.unreadCounts(all).get(InboxData.Tab.ALL));
        assertEquals(1, InboxData.unreadCounts(all).get(InboxData.Tab.CLUB));

        asks.setIsFiled(true); // a filed letter that came to want an answer (old data): not in the count either
        assertTrue(InboxData.toAnswer(game, all, TODAY).isEmpty());
        assertEquals(0, InboxData.unreadCounts(all).get(InboxData.Tab.ALL));
    }
}
