package com.rndmodgames.futtoboru.engine.messages;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NP-02: the back numbers. Every Monday the player's own paper reaches the inbox; the other papers' numbers of the same
 * week are kept out of the tray (marked deleted, low priority) so the player can leaf through them from the Newspaper
 * tab's back-numbers page. A number is a stored message of type {@link WeeklyPaper#MSG_TYPE}; its {@code actionData} is
 * the id of the paper that printed it (a number from before NP-04 has none and belongs to the fallback paper).
 */
public final class BackNumbers {

    /** Other papers' numbers older than this many days are dropped (the player's own papers are kept). */
    public static final int KEEP_DAYS = 366;

    private BackNumbers() {
    }

    /** One printed number of a paper. */
    public record Issue(Message message, Press.Paper paper, LocalDate date) {
    }

    /** @return the id of the paper that printed this number */
    public static String paperIdOf(Message message, Press press) {
        return message.getActionData() instanceof String id ? id : press.forRegion(null).id();
    }

    /** @return true when the message is a number of a paper (the inbox's own or a kept back number) */
    public static boolean isNumber(Message m) {
        return m != null && WeeklyPaper.MSG_TYPE.equals(m.getMessageType());
    }

    /** Keeps a number of another paper: out of the inbox tray, in the back numbers; old ones of the same kind go. */
    public static void archive(SaveGame game, Message number, Supplier<Long> nextId) {
        number.setIsDeleted(true);
        number.setIsRead(true);
        number.setPriority(MessagePriority.LOW);
        if (number.getId() == null) {
            number.setId(nextId.get());
        }
        LocalDate cut = number.getMessageTime() == null ? null : number.getMessageTime().toLocalDate().minusDays(KEEP_DAYS);
        if (cut != null) {
            game.getAllMessages().removeIf(m -> isArchived(m) && m.getMessageTime() != null
                    && m.getMessageTime().toLocalDate().isBefore(cut));
        }
        game.getAllMessages().add(number);
    }

    private static boolean isArchived(Message m) {
        return isNumber(m) && Boolean.TRUE.equals(m.getIsDeleted()) && m.getPriority() == MessagePriority.LOW;
    }

    /** @return every paper the player can open: his own place's first, then the others in file order */
    public static List<Press.Paper> papers(SaveGame game, Press press) {
        // ARG-PLAY-5: the papers of the club's country only (The Standard and the Herald in Buenos Aires)
        return papers(WeeklyPaper.pressOf(game == null ? null : game.getCurrentClub(), press),
                WeeklyPaper.paperOf(game, press));
    }

    /** @return every paper, {@code own} first, then the others in file order */
    public static List<Press.Paper> papers(Press press, Press.Paper own) {
        List<Press.Paper> out = new ArrayList<>();
        out.add(own);
        for (Press.Paper p : press.all()) {
            if (!p.id().equals(own.id()) && WeeklyPaper.keptAlongside(press, own, p)) { // ARG68-06
                out.add(p);
            }
        }
        return out;
    }

    /** @return the numbers printed by one paper, the newest first (a number the player deleted from the tray stays here) */
    public static List<Issue> issues(SaveGame game, Press press, String paperId) {
        List<Issue> out = new ArrayList<>();
        if (game == null || game.getAllMessages() == null) {
            return out;
        }
        for (Message m : game.getAllMessages()) {
            if (isNumber(m) && m.getMessageTime() != null && paperId.equals(paperIdOf(m, press))) {
                Press.Paper paper = press.byId(paperId);
                out.add(new Issue(m, paper != null ? paper : press.forRegion(null), m.getMessageTime().toLocalDate()));
            }
        }
        out.sort(Comparator.comparing(Issue::date).reversed());
        return out;
    }
}
