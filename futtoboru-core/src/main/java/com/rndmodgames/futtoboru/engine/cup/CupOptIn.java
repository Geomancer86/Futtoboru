package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * START65-12 (C2-11 {@code optIn}, COMPETITIONS_V2 Q5 A): a cup a club may decline (the League Cup of 1965-66). The
 * player's secretary decides by a letter (Enter / Decline) before the first draw; the AI clubs follow the block's
 * sourced {@code declined} list ({@link CupStructure#decliners}). The answer is kept on the letter
 * ({@link Message#getHandledChoiceKey()}); a letter left unanswered keeps the club as the entry has it. Only a cup
 * whose structure has {@code optIn} sends it: the FA Cup and every 1888 career are untouched.
 */
public final class CupOptIn {

    public static final String MSG_LETTER = "CUP_OPT_IN";
    public static final String ENTER = "cup_optin_enter";
    public static final String DECLINE = "cup_optin_decline";

    private CupOptIn() {
    }

    /** True when the cup's structure asks the club (its level is one of the listed ones). */
    public static boolean asks(SaveGame game, CupStructure structure, Club club) {
        return structure != null && club != null && structure.asks(structure.levelOf(game, club));
    }

    /** True when the club is in the edition's draw. */
    public static boolean in(CompetitionEdition edition, Club club) {
        return edition != null && club != null && club.getId() != null
                && edition.getParticipantClubsIds().contains(club.getId());
    }

    /**
     * Sends the player's club its letter when {@code structure} asks it; nothing for a cup with no {@code optIn} and
     * for a club of another level.
     *
     * @return the letter, or null when none was sent
     */
    public static Message send(SaveGame game, CompetitionEdition edition, CupStructure structure,
            MessageManager messages, LocalDate replyBy) {
        Club own = game != null ? game.getCurrentClub() : null;
        if (structure == null || !structure.optIn() || edition == null || messages == null
                || !asks(game, structure, own)) {
            return null;
        }
        Message m = letter(edition, own, replyBy);
        messages.deliverMessage(m);
        Log.info(Log.ENGINE_CUP, "CupOptIn", edition.getName() + ": " + own.getName() + " asked whether it enters");
        return m;
    }

    /** The letter: the question, the entry as it stands, and the why line; due by {@code replyBy}. */
    public static Message letter(CompetitionEdition edition, Club own, LocalDate replyBy) {
        boolean entered = in(edition, own);
        Message m = new Message();
        m.setCategory(MessageCategory.CUP);
        m.setMessageType(MSG_LETTER);
        m.setPriority(MessagePriority.NORMAL);
        m.setActionData(edition.getId());
        m.setTitle(FriendlyArranger.fill(LanguageModLoader.getValue("cup_optin_title"), edition.getName()));
        m.setPlainTextMessage(FriendlyArranger.fill(
                LanguageModLoader.getValue(entered ? "cup_optin_body_in" : "cup_optin_body_out"), own.getName(),
                edition.getName(), String.valueOf(edition.getParticipantClubsIds().size()),
                replyBy != null ? FriendlyArranger.formatDate(replyBy.atStartOfDay()) : "")
                + "\n\n" + LanguageModLoader.getValue("cup_optin_why"));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return ReplyMarks.mark(m, replyBy);
    }

    /** The edition a letter asks about, or null. */
    public static CompetitionEdition editionOf(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_LETTER.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        for (Competition cup : game.getAllCups()) {
            for (CompetitionEdition e : cup.getEditions()) {
                if (e != null && e.getId() != null && e.getId() == id) {
                    return e;
                }
            }
        }
        return null;
    }

    private static Competition cupOf(SaveGame game, CompetitionEdition edition) {
        for (Competition cup : game.getAllCups()) {
            if (cup.getEditions().contains(edition)) {
                return cup;
            }
        }
        return null;
    }

    /** The answer given: true entered, false declined, null still open. */
    public static Boolean answerOf(Message letter) {
        if (letter == null || letter.getHandledChoiceKey() == null) {
            return null;
        }
        return ENTER.equals(letter.getHandledChoiceKey()) ? Boolean.TRUE
                : DECLINE.equals(letter.getHandledChoiceKey()) ? Boolean.FALSE : null;
    }

    /** True when the letter is open and its day has not passed. */
    public static boolean canAnswer(SaveGame game, Message letter) {
        return editionOf(game, letter) != null && answerOf(letter) == null && game.getCurrentClub() != null
                && !(letter.getReplyBy() != null && game.getGameDate() != null
                        && ReplyMarks.lapsed(letter, game.getGameDate().toLocalDate()));
    }

    /** True when the question is settled (answered, lapsed, or not this save's). */
    public static boolean answered(SaveGame game, Message letter) {
        return !canAnswer(game, letter);
    }

    /**
     * The secretary answers: Decline takes the club out of the draw, Enter keeps it (or puts it in, when history left
     * it out).
     *
     * @return true when the answer was taken
     */
    public static boolean answer(SaveGame game, Message letter, boolean enter) {
        if (!canAnswer(game, letter)) {
            return false;
        }
        CompetitionEdition edition = editionOf(game, letter);
        Club own = game.getCurrentClub();
        apply(game, cupOf(game, edition), edition, own, enter);
        letter.setHandledChoiceKey(enter ? ENTER : DECLINE);
        Log.info(Log.ENGINE_CUP, "CupOptIn", edition.getName() + ": " + own.getName() + (enter ? " enters" : " declines"));
        return true;
    }

    /** Puts the club in or out of the edition's entry (a bye round by the structure when it goes in). */
    static void apply(SaveGame game, Competition cup, CompetitionEdition edition, Club club, boolean enter) {
        Long id = club.getId();
        List<Long> entrants = new ArrayList<>(edition.getParticipantClubsIds());
        List<Long> exempt = new ArrayList<>(edition.getExemptClubsIds());
        if (!enter) {
            entrants.remove(id);
            exempt.remove(id);
        } else if (!entrants.contains(id)) {
            entrants.add(id);
            entrants.sort(Comparator.naturalOrder());
            CupStructure s = cup != null && edition.getStartDate() != null
                    ? CupStructure.of(game, cup, NationalCups.seasonOf(cup, edition.getStartDate().toLocalDate()))
                    : null;
            String token = s != null ? s.entryToken(s.levelOf(game, club), null, false) : null;
            if (token != null && CupStructure.bracketRound(token, edition.getQualifyingRounds()) > 1) {
                exempt.add(id);
            }
        }
        edition.setParticipantClubsIds(entrants);
        edition.setParticipantClubs(entrants.size());
        edition.setExemptClubsIds(exempt);
    }
}
