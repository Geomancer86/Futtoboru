package com.rndmodgames.futtoboru.engine.committee;

import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-08c (D89): a new comision cannot dismiss the man who is its own president. When its confidence vote would have
 * sent him away, one inbox letter lets him choose: stay as president and as secretary ({@link #STAY}), or stay
 * president and hand the side to a coach ({@link #HAND}). An unanswered letter lapses into staying. Placeholder
 * reply window (D30).
 */
public final class PresidentChoice {

    public static final String MSG = "COMISION_PRESIDENT_CHOICE";
    public static final String STAY = "comision_president_stay";
    public static final String HAND = "comision_president_hand";
    public static final int REPLY_DAYS = 14;

    private PresidentChoice() {
    }

    /** Posts the letter at the player's club. */
    public static Message ask(SaveGame game, Club club, LocalDateTime today) {
        Message m = new Message();
        m.setId(game.nextLetterId());
        m.setCategory(MessageCategory.JOB);
        m.setMessageType(MSG);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("comision_president_title", club.getName()));
        m.setPlainTextMessage(LanguageModLoader.format("comision_president_text", club.getName()));
        m.setMessageTime(today);
        m.setActionData(club.getId());
        m.setActionScreen(GameScreenId.COMMITTEE);
        m.setIsRead(false);
        m.setIsDeleted(false);
        ReplyMarks.mark(m, today.toLocalDate().plusDays(REPLY_DAYS));
        game.getAllMessages().add(m);
        return m;
    }

    /** @return the club of such a letter, or null when it is not one of this save */
    public static Club clubOf(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) letter.getActionData()).longValue());
    }

    /** @return the answer given: true handed the side over, false stayed, null still open */
    public static Boolean answerOf(Message letter) {
        if (letter == null || letter.getHandledChoiceKey() == null) {
            return null;
        }
        return HAND.equals(letter.getHandledChoiceKey()) ? Boolean.TRUE
                : STAY.equals(letter.getHandledChoiceKey()) ? Boolean.FALSE : null;
    }

    public static boolean canAnswer(SaveGame game, Message letter) {
        return clubOf(game, letter) != null && answerOf(letter) == null && game.getCurrentClub() != null
                && !(letter.getReplyBy() != null && game.getGameDate() != null
                        && ReplyMarks.lapsed(letter, game.getGameDate().toLocalDate()));
    }

    public static boolean answered(SaveGame game, Message letter) {
        return !canAnswer(game, letter);
    }

    /** The president chooses; handing over leaves the top post (the seat and presidency stay). */
    public static boolean answer(SaveGame game, Message letter, boolean hand) {
        if (!canAnswer(game, letter)) {
            return false;
        }
        Club club = clubOf(game, letter);
        letter.setHandledChoiceKey(hand ? HAND : STAY);
        if (hand) {
            ClubCommittee c = club.getCommittee();
            Long id = CommitteeManager.judgedId(game, club);
            Person top = CommitteeManager.person(game, id);
            if (c != null && top != null) {
                c.setSecretaryId(id);
                CommitteeManager.dismiss(game, club, c, game.getGameDate(), true, null, top, null);
            }
        }
        return true;
    }
}
