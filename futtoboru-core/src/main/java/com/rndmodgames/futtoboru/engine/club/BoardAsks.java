package com.rndmodgames.futtoboru.engine.club;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GP-09a (Council FUT-05): what the chairman asks of his manager, by his trait ({@link BoardTraits}): a thrifty one
 * to cut the wage bill, an ambitious one for a cup run, a patient one to give the side time, a meddling one to play
 * a man he likes. Only a club on the manager's rung is asked (the 1965 words); on an interval of
 * {@code ask/cadence-days}. The player answers a letter (Do it / Plead my case / Refuse); the AI club's chairman puts
 * the same ask and the AI manager answers at once by his own trait ({@link #aiAnswer}, no dice). Each answer moves
 * the board's confidence by the chairman's trait ({@code ask-confidence-*}, placeholder D30).
 */
public final class BoardAsks {

    public static final String MSG_ASK = "CHAIRMAN_ASK";
    /** bundle key prefixes (the rest of the key is a data id) */
    public static final String BODY_PREFIX = "board_ask_body_";
    public static final String TRAIT_PREFIX = "board_trait_chairman_";
    public static final String REPLY_PREFIX = "board_ask_reply_";
    public static final String DONE_PREFIX = "board_ask_done_";
    public static final String YES = "yes";
    public static final String PLEAD = "plead";
    public static final String NO = "no";
    public static final String LAPSED = "lapsed";
    /** the answers, in button order */
    public static final List<String> ANSWERS = List.of(YES, PLEAD, NO);

    /** the ask each chairman trait makes, parallel to {@link BoardTraits#CHAIRMAN} */
    private static final List<String> ASKS = List.of("cut-wages", "cup-run", "settle-squad", "pick-man");
    /**
     * how an AI manager takes each ask (+ agrees, 0 pleads, - refuses): rows parallel to {@link BoardTraits#MANAGER},
     * columns to {@link #ASKS} (placeholder, D30).
     */
    private static final String[] AFFINITY = { "+0+-", "+0+0", "0+--", "-+-0" };

    static final double DEFAULT_CADENCE = 56;
    static final double DEFAULT_REPLY = 10;

    private BoardAsks() {
    }

    /** @return the ask a chairman of this trait makes, or null for an unknown trait */
    public static String askOf(String chairmanTrait) {
        int i = BoardTraits.CHAIRMAN.indexOf(chairmanTrait);
        return i < 0 ? null : ASKS.get(i);
    }

    /** @return how an AI manager of this trait answers this ask: yes, plead or no (no dice) */
    public static String aiAnswer(String managerTrait, String ask) {
        int row = BoardTraits.MANAGER.indexOf(managerTrait);
        int col = ASKS.indexOf(ask);
        if (row < 0 || col < 0) {
            return PLEAD;
        }
        char c = AFFINITY[row].charAt(col);
        return c == '+' ? YES : c == '-' ? NO : PLEAD;
    }

    /** the board's confidence change for an answer to this chairman's trait (data) */
    public static int confidenceDelta(GameData data, String chairmanTrait, String answer, int season) {
        String group = YES.equals(answer) ? "ask-confidence-yes" : PLEAD.equals(answer) ? "ask-confidence-plead"
                : "ask-confidence-no";
        return (int) Math.round(BoardTraits.number(data, group, chairmanTrait, season, 0));
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * Each day: a player's letter past its day lapses to a refusal; every club on the manager's rung whose next ask is
     * due hears its chairman (the player's club by letter, an AI club's manager answers at once).
     *
     * @return the asks put today
     */
    public static int daily(SaveGame game, GameData data, LocalDateTime now, MessageManager messages) {
        if (game == null || now == null) {
            return 0;
        }
        LocalDate today = now.toLocalDate();
        int season = CommitteeManager.footballYear(now);
        int cadence = (int) BoardTraits.number(data, "ask", "cadence-days", season, DEFAULT_CADENCE);
        int replyDays = (int) BoardTraits.number(data, "ask", "reply-days", season, DEFAULT_REPLY);
        int n = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            BoardBook b = club.getBoard();
            if (b == null || b.getChairmanTrait() == null || !ClubRoles.isManager(club.getRung())) {
                continue;
            }
            if (b.getOpenAsk() != null && b.getAskReplyBy() != null && today.isAfter(b.getAskReplyBy())) {
                answer(data, club, LAPSED, now);
            }
            if (b.getNextAskOn() == null) {
                long offset = club.getId() != null ? Math.floorMod(club.getId(), (long) cadence) : 0;
                b.setNextAskOn(today.plusDays(7 + offset));
            }
            if (b.getOpenAsk() != null || today.isBefore(b.getNextAskOn())) {
                continue;
            }
            b.setNextAskOn(today.plusDays(cadence));
            String ask = askOf(b.getChairmanTrait());
            if (ask == null) {
                continue;
            }
            if (TeamSheets.isManaged(club, game)) {
                write(club, ask, now, replyDays, messages);
            } else {
                b.setOpenAsk(ask);
                String reply = aiAnswer(b.getManagerTrait(), ask);
                answer(data, club, reply, now);
                com.rndmodgames.futtoboru.engine.finances.AiClubEvents.noteAsk(game, club, today, ask, reply); // PAR-LINE
                com.rndmodgames.futtoboru.engine.report.AiLedger.hit(club, com.rndmodgames.futtoboru.engine.report.AiLedger.Kind.LETTER);
            }
            n++;
        }
        return n;
    }

    /** the letter on the player's desk; the club holds the ask open until it is answered or lapses */
    static Message write(Club club, String ask, LocalDateTime now, int replyDays, MessageManager messages) {
        BoardBook b = club.getBoard();
        Message m = new Message();
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(MSG_ASK);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("board_ask_title", club.getName()));
        LetterTokens.set(m, LanguageModLoader.format(key(BODY_PREFIX, ask), LetterTokens.club(club), // LINK-ALL-01
                LanguageModLoader.getValue(key(TRAIT_PREFIX, b.getChairmanTrait())))
                + "\n" + LanguageModLoader.format("board_ask_reply_by", GameFormat.mediumDate(
                        now.toLocalDate().plusDays(replyDays))));
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setActionData(club.getId());
        ReplyMarks.mark(m, now.toLocalDate().plusDays(replyDays));
        if (messages != null) {
            messages.deliverMessage(m);
        }
        b.setOpenAsk(ask);
        b.setAskLetter(m.getId() != null ? m.getId() : -1L);
        b.setAskReplyBy(now.toLocalDate().plusDays(replyDays));
        return m;
    }

    /**
     * Resolves the club's open ask with this answer: the board's confidence moves by the chairman's trait; the club
     * remembers what was asked and answered.
     *
     * @return false when there is no open ask
     */
    public static boolean answer(GameData data, Club club, String answer, LocalDateTime now) {
        BoardBook b = club != null ? club.getBoard() : null;
        if (b == null || b.getOpenAsk() == null) {
            return false;
        }
        int delta = confidenceDelta(data, b.getChairmanTrait(), LAPSED.equals(answer) ? NO : answer,
                CommitteeManager.footballYear(now));
        ClubCommittee c = club.getCommittee();
        if (c != null) {
            c.setConfidence(Math.max(0, Math.min(100, c.getConfidence() + delta)));
        }
        b.setLastAsk(b.getOpenAsk());
        b.setLastAnswer(answer);
        b.setOpenAsk(null);
        b.setAskReplyBy(null);
        return true;
    }

    // ------------------------------------------------------------------------------------------------ the letter

    /** @return the club a chairman's ask came to, or null when the letter is not one */
    public static Club ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_ASK.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) letter.getActionData()).longValue());
    }

    /** @return true once the letter is answered, lapsed or superseded */
    public static boolean answered(SaveGame game, Message letter) {
        Club club = ofLetter(game, letter);
        BoardBook b = club != null ? club.getBoard() : null;
        return b == null || b.getOpenAsk() == null || letter.getId() == null
                || !letter.getId().equals(b.getAskLetter());
    }

    /** a bundle key made of a prefix and an id (the ids are data: the key test cannot read them) */
    public static String key(String prefix, String id) {
        return prefix + id;
    }

    /** @return the bundle key of an answer's button ({@code board_ask_reply_<answer>}) */
    public static String answerKey(String answer) {
        return key(REPLY_PREFIX, answer);
    }
}
