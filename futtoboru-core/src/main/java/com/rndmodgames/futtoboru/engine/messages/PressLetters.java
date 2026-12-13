package com.rndmodgames.futtoboru.engine.messages;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEPTH-PRESS (D60 P5): the reporter's letter. The day after a defeat the club's own paper writes to the secretary;
 * he answers it (promise better), gives a team-news tip (the rumour), refuses comment, or writes a letter to the
 * editor. Each answer is a {@link PressRelations#give} statement (the once-a-week rule holds), so it moves the paper's
 * relation (and with it the paper's lines and the monthly word the committee hears), the terraces and the committee.
 * Unanswered in {@link PressRules#REPORTER_DAYS} days, the paper prints "declined to comment" ({@code no_comment}).
 *
 * <p>AI clubs (D31): the AI secretary answers at once with his standing statement after a defeat, read off his
 * president ({@link #aiAnswer}). No draw.
 */
public final class PressLetters {

    public static final String MSG_REPORTER = "PRESS_REPORTER_LETTER";
    /** the reporter letter's answers, in button order */
    public static final List<String> ANSWERS = List.of(PressRelations.PROMISE_BETTER, PressRelations.LEAK_RUMOUR,
            PressRelations.NO_COMMENT, PressRelations.LETTER_EDITOR);
    /** the answer recorded when the letter lapsed */
    public static final String LAPSED = "lapsed";

    private PressLetters() {
    }

    /** @return the bundle key of an answer's button ({@code press_reply_<statement>}) */
    public static String answerKey(String statement) {
        return "press_reply_" + statement;
    }

    /**
     * Each day: letters past their day lapse; every club beaten yesterday hears from its paper.
     *
     * @return the letters written (player's club) or answered (AI clubs) today
     */
    public static int daily(SaveGame game, Press press, LocalDateTime now, PressRules rules, MessageManager messages) {
        if (game == null || press == null || now == null) {
            return 0;
        }
        int n = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            ClubCommittee c = club.getCommittee();
            if (c == null) {
                continue;
            }
            PressBook book = c.getPress();
            if (book != null && book.isReporterOpen() && book.getReporterReplyBy() != null
                    && now.isAfter(book.getReporterReplyBy())) {
                lapse(game, club, now, rules, press);
            }
            Match lost = PressRelations.lastDefeat(club, now, 1);
            if (lost == null || !lost.getMatchDateTime().toLocalDate().equals(now.toLocalDate().minusDays(1))) {
                continue;
            }
            Press.Paper paper = WeeklyPaper.paperOf(club, press); // ARG-PLAY-5: the club's country's press
            if (paper == null) {
                continue;
            }
            if (TeamSheets.isManaged(club, game)) {
                if (book != null && book.isReporterOpen()) {
                    continue;
                }
                write(club, paper, now, rules, messages);
                n++;
            } else if (PressRelations.give(game, club, paper, aiAnswer(club, rules), now, rules)) {
                n++;
            }
        }
        return n;
    }

    /** D31: an AI secretary's answer after a defeat: his standing statement, a blunt one writing to the editor. */
    public static String aiAnswer(Club club, PressRules rules) {
        String s = PressRelations.aiStatement(club, rules);
        return PressRelations.BLAME_REFEREE.equals(s) ? PressRelations.LETTER_EDITOR : s;
    }

    /** NAC67-05: the weekday words, Monday first (the letter names the day of the match the club lost) */
    private static final String[] WEEKDAYS = { "report_weekday_1", "report_weekday_2", "report_weekday_3",
            "report_weekday_4", "report_weekday_5", "report_weekday_6", "report_weekday_7" };

    static Message write(Club club, Press.Paper paper, LocalDateTime now, PressRules rules, MessageManager messages) {
        PressBook book = club.getCommittee().press();
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_REPORTER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("press_reporter_title", paper.name(),
                com.rndmodgames.localization.GameFormat.mediumDate(now.toLocalDate()), paper.inText()));
        m.setPlainTextMessage(LanguageModLoader.format("press_reporter_body", paper.name(), club.getName(),
                paper.inText(), LanguageModLoader.getValue(WEEKDAYS[now.minusDays(1).getDayOfWeek().getValue() - 1])) + "\n"
                + LanguageModLoader.getValue(PressRelations.stanceKey(PressRelations.stance(club, paper.id(), rules))));
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setActionData(club.getId());
        LocalDateTime by = now.toLocalDate().plusDays(rules.getInt(PressRules.REPORTER_DAYS)).atTime(23, 59, 59);
        ReplyMarks.mark(m, by.toLocalDate());
        if (messages != null) {
            messages.deliverMessage(m);
        }
        book.setReporterLetter(m.getId() != null ? m.getId() : -1L);
        book.setReporterPaperId(paper.id());
        book.setReporterReplyBy(by);
        book.setReporterAnswer(null);
        return m;
    }

    /** @return the club a reporter's letter came to, or null when it is not one */
    public static Club ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_REPORTER.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) letter.getActionData()).longValue());
    }

    /** @return true once the letter is answered, lapsed or superseded */
    public static boolean answered(SaveGame game, Message letter) {
        Club club = ofLetter(game, letter);
        PressBook book = club != null && club.getCommittee() != null ? club.getCommittee().getPress() : null;
        return book == null || !book.isReporterOpen() || letter.getId() == null
                || !letter.getId().equals(book.getReporterLetter());
    }

    /** @return the bundle key of why this answer cannot be given now, or null */
    public static String whyNot(Club club, String statement, LocalDateTime now, PressRules rules) {
        return PressRelations.whyNot(club, statement, now, rules);
    }

    /**
     * The secretary answers the open reporter's letter with one of {@link #ANSWERS}.
     *
     * @return true when given (the letter is closed); false when the answer is refused now
     */
    public static boolean answer(SaveGame game, Club club, String statement, LocalDateTime now, PressRules rules,
            Press press) {
        PressBook book = club != null && club.getCommittee() != null ? club.getCommittee().getPress() : null;
        if (book == null || !book.isReporterOpen() || !ANSWERS.contains(statement) || press == null) {
            return false;
        }
        if (!PressRelations.give(game, club, press.byId(book.getReporterPaperId()), statement, now, rules)) {
            return false;
        }
        book.setReporterAnswer(statement);
        return true;
    }

    /**
     * QOL-DESK: the desk's answer to the open reporter's letter (a delegate, or the committee while the secretary is on
     * holiday): refuse comment. When this week's statement is already given the paper gets nothing new, and the letter
     * is closed as refused all the same (not left to lapse).
     *
     * @return true when the letter was open and is now closed
     */
    public static boolean refuseComment(SaveGame game, Club club, LocalDateTime now, PressRules rules, Press press) {
        PressBook book = club != null && club.getCommittee() != null ? club.getCommittee().getPress() : null;
        if (book == null || !book.isReporterOpen()) {
            return false;
        }
        if (!answer(game, club, PressRelations.NO_COMMENT, now, rules, press)) {
            book.setReporterAnswer(PressRelations.NO_COMMENT);
        }
        return true;
    }

    /** The letter lapsed: the paper prints that the club declined to comment (when this week allows a statement). */
    static void lapse(SaveGame game, Club club, LocalDateTime now, PressRules rules, Press press) {
        PressBook book = club.getCommittee().getPress();
        PressRelations.give(game, club, press.byId(book.getReporterPaperId()), PressRelations.NO_COMMENT, now, rules);
        book.setReporterAnswer(LAPSED);
    }
}
