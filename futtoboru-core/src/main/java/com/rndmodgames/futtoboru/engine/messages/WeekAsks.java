package com.rndmodgames.futtoboru.engine.messages;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.era.Consequences;
import com.rndmodgames.futtoboru.engine.finances.WorksProposals;
import com.rndmodgames.futtoboru.engine.jobs.TrainerHiring;
import com.rndmodgames.futtoboru.engine.season.ClubArrivals;
import com.rndmodgames.futtoboru.engine.season.SplitYear;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * WK-02 (FUT-07 card 26): the desk asks at most {@link #ASK_CAP} things at a time. Two rules, run daily after the
 * letters of the day arrived:
 * <ul>
 * <li>The five newer kinds ({@link #ALSO_KINDS}: socios letter, trainer engaged, split stage, member clubs, politics
 * consequences) go to "Also this week" (the week's digest) instead of the asking queue, unless they expire that day:
 * then they ask.</li>
 * <li>Of the other asks, an urgent or mandatory one, or one whose reply-by day is today, always asks; the rest ask in
 * order (priority, nearest reply-by day, arrival) up to the cap and the lowest fall to the digest with a why.</li>
 * </ul>
 * Nothing is lost: a held letter stays filed and openable, and is put back on the desk the day it expires or as soon
 * as a place frees. Held letters are never answered or lapsed silently: a reply-by day always shows as an ask first.
 * Only the player's desk has letters: AI clubs are unaffected.
 */
public final class WeekAsks {

    /** Asks shown at once (D30: placeholder). */
    public static final int ASK_CAP = 6;

    public static final String HELD_KIND = "kind";
    public static final String HELD_CAP = "cap";

    /** The five newer kinds: socios letter, trainer engaged, split stage, member clubs, politics consequences. */
    static final Set<String> ALSO_KINDS = Set.of(WorksProposals.MSG_WORKS, TrainerHiring.MSG_ENGAGED,
            SplitYear.MSG_SPLIT_STAGE, ClubArrivals.MSG_ARRIVED, ClubArrivals.MSG_SINCE, Consequences.MSG,
            Consequences.MSG_ADMIN, Consequences.MSG_PRESS);

    private WeekAsks() {
    }

    public static boolean isAlsoKind(String type) {
        return type != null && ALSO_KINDS.contains(type);
    }

    /** The day's pass. */
    public static void daily(SaveGame game, LocalDate today) {
        if (game == null || today == null || game.getAllMessages() == null) {
            return;
        }
        List<Message> contenders = new ArrayList<>();
        for (Message m : new ArrayList<>(game.getAllMessages())) {
            if (m == null || Boolean.TRUE.equals(m.getIsDeleted()) || m.isScheduled() || m.getMessageTime() == null
                    || InboxBudget.isOwnOrPaper(m)) {
                continue;
            }
            if (isAlsoKind(m.getMessageType())) {
                alsoKind(game, m, today);
            } else if (ReplyMarks.wouldAsk(game, m, today)) {
                contenders.add(m);
            }
        }
        capAsks(game, contenders, today);
    }

    private static void alsoKind(SaveGame game, Message m, LocalDate today) {
        boolean asks = Boolean.TRUE.equals(m.getNeedsReply());
        if (expiresOn(m, today)) {
            release(game, m, today); // it expires today: it asks (or sits in the tray) one last time
        } else if (m.getHeldBack() == null && m.getFoldedInto() == null && !Boolean.TRUE.equals(m.getIsFiled())) {
            if (asks ? !ReplyMarks.wouldAsk(game, m, today) : Boolean.TRUE.equals(m.getIsRead())) {
                return; // already answered, or already in the player's hand
            }
            hold(game, m, HELD_KIND, today, !asks);
        }
    }

    private static void capAsks(SaveGame game, List<Message> contenders, LocalDate today) {
        List<Message> always = new ArrayList<>();
        List<Message> others = new ArrayList<>();
        for (Message m : contenders) {
            if (m.getPriority() == MessagePriority.URGENT || Boolean.TRUE.equals(m.getIsMandatory())
                    || expiresOn(m, today)) {
                always.add(m);
            } else {
                others.add(m);
            }
        }
        others.sort(RANK);
        int room = Math.max(0, ASK_CAP - always.size());
        for (Message m : always) {
            if (m.getHeldBack() != null) {
                release(game, m, today);
            }
        }
        for (int i = 0; i < others.size(); i++) {
            Message m = others.get(i);
            if (i < room) {
                if (m.getHeldBack() != null) {
                    release(game, m, today);
                }
            } else if (m.getHeldBack() == null) {
                hold(game, m, HELD_CAP, today, false);
            }
        }
    }

    /** True when the letter's reply-by day (or else its expiry) is {@code today}. */
    static boolean expiresOn(Message m, LocalDate today) {
        if (m.getReplyBy() != null) {
            return m.getReplyBy().toLocalDate().equals(today);
        }
        return m.getExpirationDate() != null && m.getExpirationDate().toLocalDate().equals(today);
    }

    private static void hold(SaveGame game, Message m, String why, LocalDate today, boolean markRead) {
        Message digest = InboxBudget.digestOf(game, InboxBudget.weekStart(today), today);
        m.setHeldBack(why);
        m.setFoldedInto(digest.getId());
        m.setIsFiled(true);
        if (markRead) {
            m.setIsRead(true); // news only; a letter that asks is never marked read for the player
        }
        refresh(game, digest);
    }

    private static void release(SaveGame game, Message m, LocalDate today) {
        if (m.getHeldBack() == null && m.getFoldedInto() == null) {
            return;
        }
        Long was = m.getFoldedInto();
        m.setHeldBack(null);
        m.setFoldedInto(null);
        m.setIsFiled(false);
        m.setIsRead(false);
        for (Message d : game.getAllMessages()) {
            if (d != null && was != null && was.equals(d.getId())) {
                refresh(game, d);
            }
        }
    }

    private static void refresh(SaveGame game, Message digest) {
        InboxBudget.redate(game, digest);
        LetterTokens.set(digest, InboxBudget.digestBody(game, digest));
        digest.setIsRead(false);
    }

    /** Priority, then the nearest reply-by day (none last), then arrival, then id. */
    private static final Comparator<Message> RANK = Comparator
            .comparing((Message m) -> m.getPriority() == null ? MessagePriority.NORMAL.ordinal()
                    : m.getPriority().ordinal())
            .thenComparing(Message::getReplyBy, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Message::getMessageTime, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Message::getId, Comparator.nullsLast(Comparator.naturalOrder()));
}
