package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class InboxDataTest {

    private static Message msg(long id, MessageCategory c, boolean read, MessagePriority p, int day) {
        Message m = new Message();
        m.setId(id);
        m.setCategory(c);
        m.setIsRead(read);
        m.setPriority(p);
        m.setMessageTime(LocalDateTime.of(1888, 9, day, 9, 0));
        return m;
    }

    @Test
    void tabsAndCounts() {
        Message paper = msg(1, MessageCategory.SYSTEM, false, MessagePriority.NORMAL, 3);
        paper.setMessageType(WeeklyPaper.MSG_TYPE);
        Message personal = msg(2, MessageCategory.JOB, false, MessagePriority.NORMAL, 3);
        personal.setRemitent(new Person());
        Message league = msg(3, MessageCategory.CUP, true, MessagePriority.NORMAL, 3);
        Message player = msg(4, MessageCategory.RECRUITMENT, false, MessagePriority.NORMAL, 3);
        Message club = msg(5, MessageCategory.MATCH, false, MessagePriority.NORMAL, 3);
        Message deleted = msg(6, MessageCategory.MATCH, false, MessagePriority.NORMAL, 3);
        deleted.setIsDeleted(true);
        List<Message> all = Arrays.asList(paper, personal, league, player, club, deleted, null);

        assertEquals(InboxData.Tab.NEWSPAPER, InboxData.tabOf(paper));
        assertEquals(InboxData.Tab.PERSONAL, InboxData.tabOf(personal));
        assertEquals(1, InboxData.filter(all, InboxData.Tab.LEAGUE_AUTHORITY).size());
        assertEquals(5, InboxData.filter(all, InboxData.Tab.ALL).size());
        var counts = InboxData.unreadCounts(all);
        assertEquals(4, counts.get(InboxData.Tab.ALL));
        assertEquals(0, counts.get(InboxData.Tab.LEAGUE_AUTHORITY));
        assertEquals(1, counts.get(InboxData.Tab.PLAYERS));
        assertEquals(1, counts.get(InboxData.Tab.CLUB));
    }

    @Test
    void orderUnreadThenPriorityThenNewest() {
        Message readNew = msg(1, MessageCategory.LEAGUE, true, MessagePriority.URGENT, 9);
        Message unreadOld = msg(2, MessageCategory.LEAGUE, false, MessagePriority.NORMAL, 1);
        Message unreadNew = msg(3, MessageCategory.LEAGUE, false, MessagePriority.NORMAL, 5);
        Message unreadUrgent = msg(4, MessageCategory.LEAGUE, false, MessagePriority.URGENT, 2);
        List<Message> sorted = InboxData.filter(List.of(readNew, unreadOld, unreadNew, unreadUrgent),
                InboxData.Tab.ALL);
        assertEquals(List.of(unreadUrgent, unreadNew, unreadOld, readNew), sorted);
    }

    @Test
    void markAllReadOnlyTouchesTheTab() {
        Message a = msg(1, MessageCategory.LEAGUE, false, MessagePriority.NORMAL, 1);
        Message b = msg(2, MessageCategory.MATCH, false, MessagePriority.NORMAL, 1);
        assertEquals(1, InboxData.markAllRead(List.of(a, b), InboxData.Tab.LEAGUE_AUTHORITY));
        assertFalse(InboxData.isUnread(a));
        assertTrue(InboxData.isUnread(b));
        assertEquals(1, InboxData.markAllRead(List.of(a, b), InboxData.Tab.ALL));
    }

    @Test
    void kinds() {
        Message circular = msg(1, MessageCategory.AUTHORITY, false, MessagePriority.NORMAL, 1);
        Message telegram = msg(2, MessageCategory.MATCH, false, MessagePriority.NORMAL, 1);
        Message letter = msg(3, MessageCategory.JOB, false, MessagePriority.NORMAL, 1);
        assertEquals(InboxData.Kind.CIRCULAR, InboxData.kindOf(circular));
        assertEquals(InboxData.Kind.TELEGRAM, InboxData.kindOf(telegram));
        assertEquals(InboxData.Kind.LETTER, InboxData.kindOf(letter));
    }
}
