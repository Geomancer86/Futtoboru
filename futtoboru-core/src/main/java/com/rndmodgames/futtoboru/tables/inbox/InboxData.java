package com.rndmodgames.futtoboru.tables.inbox;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.FindData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

import java.time.LocalDate;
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

    /**
     * The tabs. {@link #ALL} holds every message; each message is in exactly one other tab, apart from
     * {@link #TO_ANSWER} (DESK-01b), the letters awaiting an answer whatever their tab ({@link #toAnswer}).
     */
    public enum Tab {
        ALL("inbox_tab_all"), TO_ANSWER("inbox_tab_to_answer"), LEAGUE_AUTHORITY("inbox_tab_league"), CLUB("inbox_tab_club"),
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
        if (isPaper(m) || isNationalPress(m)) {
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

    /** QOL-14: true when the letter is filed away (out of the tray, in the Filed view). */
    public static boolean isFiled(Message m) {
        return m != null && Boolean.TRUE.equals(m.getIsFiled());
    }

    /** The messages of a tab, in list order. Null, deleted and filed (QOL-14) messages are left out. */
    public static List<Message> filter(List<Message> all, Tab tab) {
        List<Message> out = new ArrayList<>();
        for (Message m : live(all)) {
            if (!isFiled(m) && (tab == Tab.ALL || tabOf(m) == tab)) {
                out.add(m);
            }
        }
        out.sort(ORDER);
        return out;
    }

    /** Unread messages per tab; {@link Tab#ALL} counts them all. Filed letters are not counted (QOL-14). */
    public static Map<Tab, Integer> unreadCounts(List<Message> all) {
        Map<Tab, Integer> counts = new EnumMap<>(Tab.class);
        for (Tab t : Tab.values()) {
            counts.put(t, 0);
        }
        for (Message m : live(all)) {
            if (isUnread(m) && !isFiled(m)) {
                counts.merge(Tab.ALL, 1, Integer::sum);
                counts.merge(tabOf(m), 1, Integer::sum);
            }
        }
        return counts;
    }

    /** QOL2-U3: the list title; the unread among the shown letters ride along, so it agrees with the filter counts. */
    public static String listTitle(List<Message> shown) {
        int unread = 0;
        for (Message m : shown) {
            if (isUnread(m)) {
                unread++;
            }
        }
        return unread > 0 ? LanguageModLoader.format("inbox_messages_count_unread", shown.size(), unread)
                : LanguageModLoader.format("inbox_messages_count", shown.size());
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

    /**
     * DESK-01b: the letters awaiting an answer on {@code today} ({@link ReplyMarks#awaiting}: marked, not lapsed, not
     * answered), the one due first on top; letters with no date last, then oldest first. Filed letters are left out
     * (QOL-14).
     */
    public static List<Message> toAnswer(SaveGame game, List<Message> all, LocalDate today) {
        List<Message> out = new ArrayList<>();
        if (game == null || today == null) {
            return out;
        }
        for (Message m : live(all)) {
            if (!isFiled(m) && ReplyMarks.awaiting(game, m, today)) {
                out.add(m);
            }
        }
        out.sort(DUE_ORDER);
        return out;
    }

    /** UXP-01: the letters of one kind (null: every kind), in the order given. */
    public static List<Message> ofKind(List<Message> shown, Kind kind) {
        if (kind == null) {
            return shown;
        }
        List<Message> out = new ArrayList<>();
        for (Message m : shown) {
            if (kindOf(m) == kind) {
                out.add(m);
            }
        }
        return out;
    }

    /**
     * UXP-01: the letters that wait on the secretary's answer first (read or not), the rest after them, each part in the
     * order it came in (a stable split).
     */
    public static List<Message> answersFirst(SaveGame game, List<Message> shown, LocalDate today) {
        if (game == null || today == null) {
            return shown;
        }
        List<Message> asking = new ArrayList<>();
        List<Message> rest = new ArrayList<>();
        for (Message m : shown) {
            (ReplyMarks.awaiting(game, m, today) ? asking : rest).add(m);
        }
        if (asking.isEmpty()) {
            return shown;
        }
        asking.addAll(rest);
        return asking;
    }

    /** QOL-14: the filed letters, newest first (ties: highest id first). */
    public static List<Message> filed(List<Message> all) {
        List<Message> out = new ArrayList<>();
        for (Message m : live(all)) {
            if (isFiled(m)) {
                out.add(m);
            }
        }
        out.sort(Comparator
                .comparing(Message::getMessageTime, Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()))
                .thenComparing(Message::getId, Comparator.nullsLast(Comparator.<Long>reverseOrder())));
        return out;
    }

    /**
     * QOL-14: true when every typed word is in the letter's sender, subject or body (case and accents ignored, as the
     * Find box); an empty query matches every letter.
     */
    public static boolean matches(Message m, String query) {
        String q = FindData.fold(query);
        if (q.isEmpty()) {
            return true;
        }
        if (m == null) {
            return false;
        }
        String text = FindData.fold(MessageView.senderName(m) + " " + (m.getTitle() != null ? m.getTitle() : "") + " "
                + (m.getPlainTextMessage() != null ? m.getPlainTextMessage() : ""));
        for (String word : q.split(" ")) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    /** QOL-14: the letters of {@code shown} that {@link #matches} the query, in the same order. */
    public static List<Message> search(List<Message> shown, String query) {
        List<Message> out = new ArrayList<>();
        for (Message m : shown) {
            if (matches(m, query)) {
                out.add(m);
            }
        }
        return out;
    }

    /**
     * QOL-14: whether the letter may be filed away on {@code today}: not when it is already filed, and not while it
     * still awaits an answer ({@link ReplyMarks#awaiting}); the answer has to be given first.
     */
    public static boolean canFile(SaveGame game, Message m, LocalDate today) {
        return m != null && !isFiled(m) && (game == null || today == null || !ReplyMarks.awaiting(game, m, today));
    }

    /** QOL-14: files the letter away (it is marked read); false, and nothing changes, when {@link #canFile} says no. */
    public static boolean file(SaveGame game, Message m, LocalDate today) {
        if (!canFile(game, m, today)) {
            return false;
        }
        m.setIsFiled(true);
        m.setIsRead(true);
        return true;
    }

    /** QOL-14: puts a filed letter back in the tray; false when it was not filed. */
    public static boolean unfile(Message m) {
        if (!isFiled(m)) {
            return false;
        }
        m.setIsFiled(null);
        return true;
    }

    /** DESK-01b: "Reply by 14 May 1889" for a marked letter with a date, "An answer is wanted" without one. */
    public static String replyByLine(Message m) {
        return m.getReplyBy() != null
                ? LanguageModLoader.format("inbox_reply_by", GameFormat.mediumDate(m.getReplyBy().toLocalDate()))
                : LanguageModLoader.getValue("inbox_reply_no_date");
    }

    /**
     * UXP-13: "Reply by 14 May 1889: 3 days left" (the last day: "today is the last day"), or the plain
     * {@link #replyByLine} for a letter without a day to show; the date is in the game's form.
     */
    public static String deadlineLine(Message m, LocalDate today) {
        if (m.getReplyBy() == null || today == null) {
            return replyByLine(m);
        }
        LocalDate by = m.getReplyBy().toLocalDate();
        long left = java.time.temporal.ChronoUnit.DAYS.between(today, by);
        String when = left <= 0 ? LanguageModLoader.getValue("inbox_deadline_today")
                : left == 1 ? LanguageModLoader.getValue("inbox_deadline_one")
                : LanguageModLoader.format("inbox_deadline_days", left);
        return LanguageModLoader.format("inbox_deadline", GameFormat.mediumDate(by), when);
    }

    /**
     * UXP-13: the nearest letter of {@code shown} after (step 1) or before (step -1) position {@code at} that still
     * awaits an answer on {@code today}, or null when none does.
     */
    public static Message unansweredNeighbour(SaveGame game, List<Message> shown, int at, int step, LocalDate today) {
        if (at < 0 || today == null) {
            return null;
        }
        for (int i = at + step; i >= 0 && i < shown.size(); i += step) {
            if (ReplyMarks.awaiting(game, shown.get(i), today)) {
                return shown.get(i);
            }
        }
        return null;
    }

    /** DESK-01b: the Inbox entry of the left menu: "Inbox", or with the count of letters to answer. */
    public static String menuLabel(String inbox, int toAnswer) {
        if (toAnswer <= 0) {
            return inbox;
        }
        return toAnswer == 1 ? LanguageModLoader.format("inbox_badge_one", inbox)
                : LanguageModLoader.format("inbox_badge_many", inbox, toAnswer);
    }

    private static final Comparator<Message> DUE_ORDER = Comparator
            .comparing(Message::getReplyBy, Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()))
            .thenComparing(Message::getMessageTime, Comparator.nullsLast(Comparator.<LocalDateTime>naturalOrder()))
            .thenComparing(Message::getId, Comparator.nullsLast(Comparator.<Long>naturalOrder()));

    /** NATARG-02: a paper's word on a national match (the preview and the report) files under Newspaper. */
    static boolean isNationalPress(Message m) {
        return com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.MSG_PREVIEW.equals(m.getMessageType())
                || com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay.MSG_REPORT.equals(m.getMessageType());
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
