package com.rndmodgames.futtoboru.tables.inbox;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * F-19: the inbox without the widgets: which tab a message belongs to, the unread count per tab, the list order, how a
 * message is set (letter, telegram, newspaper, circular) and "mark all read".
 * <p>
 * Order: unread first, then urgent before normal before low, then newest first (ties: highest id first).
 */
public final class InboxData {

    /** The tabs. {@link #ALL} holds every message; each message is in exactly one other tab. */
    public enum Tab {
        ALL("inbox_tab_all"), LEAGUE_AUTHORITY("inbox_tab_league"), CLUB("inbox_tab_club"),
        PLAYERS("inbox_tab_players"), NEWSPAPER("inbox_tab_newspaper"), PERSONAL("inbox_tab_personal");

        public final String key;

        Tab(String key) {
            this.key = key;
        }
    }

    /** How the message view is set. */
    public enum Kind {
        LETTER, TELEGRAM, NEWSPAPER, CIRCULAR
    }

    private InboxData() {
    }

    /**
     * The tab of a message: the paper goes to Newspaper, a message from a person to Personal, then by category: league,
     * cup and authority to League and Authority; match and system to Club; recruitment and job to Players.
     */
    public static Tab tabOf(Message m) {
        if (isPaper(m)) {
            return Tab.NEWSPAPER;
        }
        if (m.getRemitent() != null) {
            return Tab.PERSONAL;
        }
        MessageCategory c = m.getCategory();
        if (c == null) {
            return Tab.CLUB;
        }
        switch (c) {
        case LEAGUE:
        case CUP:
        case AUTHORITY:
            return Tab.LEAGUE_AUTHORITY;
        case RECRUITMENT:
        case JOB:
            return Tab.PLAYERS;
        default:
            return Tab.CLUB;
        }
    }

    /** How a message is set: the paper, an official circular, a telegram (match news, urgent notes), else a letter. */
    public static Kind kindOf(Message m) {
        if (isPaper(m)) {
            return Kind.NEWSPAPER;
        }
        if (m.getSender() != null || m.getCategory() == MessageCategory.AUTHORITY) {
            return Kind.CIRCULAR;
        }
        if (m.getCategory() == MessageCategory.MATCH || m.getPriority() == MessagePriority.URGENT) {
            return Kind.TELEGRAM;
        }
        return Kind.LETTER;
    }

    public static boolean isUnread(Message m) {
        return m.getIsRead() == null || !m.getIsRead();
    }

    /** The messages of a tab, in list order. Null and deleted messages are left out. */
    public static List<Message> filter(List<Message> all, Tab tab) {
        List<Message> out = new ArrayList<>();
        for (Message m : live(all)) {
            if (tab == Tab.ALL || tabOf(m) == tab) {
                out.add(m);
            }
        }
        out.sort(ORDER);
        return out;
    }

    /** Unread messages per tab; {@link Tab#ALL} counts them all. */
    public static Map<Tab, Integer> unreadCounts(List<Message> all) {
        Map<Tab, Integer> counts = new EnumMap<>(Tab.class);
        for (Tab t : Tab.values()) {
            counts.put(t, 0);
        }
        for (Message m : live(all)) {
            if (isUnread(m)) {
                counts.merge(Tab.ALL, 1, Integer::sum);
                counts.merge(tabOf(m), 1, Integer::sum);
            }
        }
        return counts;
    }

    /** Marks every message of the tab read; returns how many changed. */
    public static int markAllRead(List<Message> all, Tab tab) {
        int changed = 0;
        for (Message m : filter(all, tab)) {
            if (isUnread(m)) {
                m.setIsRead(true);
                changed++;
            }
        }
        return changed;
    }

    private static boolean isPaper(Message m) {
        return WeeklyPaper.MSG_TYPE.equals(m.getMessageType());
    }

    private static List<Message> live(List<Message> all) {
        List<Message> out = new ArrayList<>();
        if (all != null) {
            for (Message m : all) {
                if (m != null && (m.getIsDeleted() == null || !m.getIsDeleted())) {
                    out.add(m);
                }
            }
        }
        return out;
    }

    private static int rank(Message m) {
        MessagePriority p = m.getPriority();
        return p == MessagePriority.URGENT ? 0 : p == MessagePriority.LOW ? 2 : 1;
    }

    private static final Comparator<Message> ORDER = Comparator
            .comparing((Message m) -> !isUnread(m))
            .thenComparingInt(InboxData::rank)
            .thenComparing(Message::getMessageTime, Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()))
            .thenComparing(Message::getId, Comparator.nullsLast(Comparator.<Long>reverseOrder()));
}
