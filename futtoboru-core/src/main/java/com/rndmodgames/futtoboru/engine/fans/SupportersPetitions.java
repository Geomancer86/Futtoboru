package com.rndmodgames.futtoboru.engine.fans;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.inbox.DelegateEyes;
import com.rndmodgames.futtoboru.engine.inbox.DelegationCatalog;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEL-01a: the supporters' petition. On a Monday, a club whose supporters are discontented or angry (FAN-01 band 1 or
 * 0) and have not petitioned for a while sends the committee a petition about the side. The secretary answers:
 * <b>receive their deputation</b> (a small, safe gain), <b>promise to strengthen the side</b> (believed when the eleven
 * is truly below the League, resented when it is not) or <b>stand by the men</b> (believed when the eleven is truly
 * good). The answer moves the supporters' mood (and tells them why, a cause of the mood line); unanswered, the petition
 * lapses and they take the silence badly. The player's club gets a letter that needs a reply (and may hand it to a
 * committee man, {@code engine.inbox.PetitionScorer}); an AI club's petition is answered at once by {@link #advise},
 * reading its true eleven (D31). No draw. The mood reaches nothing else yet (FAN-02), so seeded results do not move.
 * Numbers: {@code inbox/delegation.json} {@code supporters-petition} weights ({@code placeholder}, D30).
 */
public final class SupportersPetitions {

    public static final String MSG_PETITION = "SUPPORTERS_PETITION";
    public static final String MSG_REPLY = "SUPPORTERS_PETITION_REPLY";
    /** the data rule whose weights carry the petition's numbers */
    public static final String RULE = "supporters-petition";

    public enum Answer { HEAR, PROMISE, STAND, LAPSED }

    /** the worst band that petitions: 1 = discontented (0 angry) */
    static final int MAX_BAND = 1;

    private SupportersPetitions() {
    }

    // ------------------------------------------------------------------------------------------------ the day

    /** Called once a day, after the date moved: lets old petitions lapse; on Mondays, petitions arrive. */
    public static void daily(SaveGame game, LocalDateTime today, MessageManager messages) {
        if (game == null || today == null || game.getAllClubs() == null) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            SupportersMood s = club.getSupporters();
            if (s != null && s.isPetitionOpen() && s.getPetitionReplyBy() != null
                    && today.toLocalDate().isAfter(s.getPetitionReplyBy().toLocalDate())) {
                answer(game, club, Answer.LAPSED, today, messages);
            }
        }
        if (today.getDayOfWeek() != DayOfWeek.MONDAY) {
            return;
        }
        for (Club club : ContractManager.uniqueClubs(game)) {
            petition(game, club, today, messages);
        }
    }

    /** One club's Monday: a petition when the supporters are unhappy and have been quiet long enough. */
    static boolean petition(SaveGame game, Club club, LocalDateTime today, MessageManager messages) {
        SupportersMood s = club.getSupporters();
        if (club.getId() == null || s == null || Supporters.band(s.getMood()) > MAX_BAND || s.isPetitionOpen()) {
            return false;
        }
        if (s.getPetitionOn() != null
                && today.isBefore(s.getPetitionOn().plusDays((long) w("gapDays", 42)))) {
            return false;
        }
        s.setPetitionOn(today);
        s.setPetitionAnswer(null);
        s.setPetitionLetter(null);
        s.setPetitionReplyBy(today.toLocalDate().plusDays((long) w("replyDays", 7)).atTime(23, 59, 59));
        if (TeamSheets.isManaged(club, game)) {
            Message letter = letter(club, s, today);
            if (messages != null) {
                messages.deliverMessage(letter);
            }
            s.setPetitionLetter(letter.getId());
        } else {
            answer(game, club, advise(game, club), today, null); // D31: the AI secretary, reading the true eleven
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------ the answer

    /**
     * @return how far the club's eleven truly stands above (+) or below (-) the League's, in [-1, 1]: what the
     *         supporters will learn by Saturday, whatever the committee says
     */
    public static double trueStanding(SaveGame game, Club club) {
        return standing(DelegateEyes.trueSideStrength(club), DelegateEyes.leagueStrength(game));
    }

    /** @return a side strength against the League's, in [-1, 1] by {@code strengthScale} attribute points */
    public static double standing(double side, double league) {
        double scale = Math.max(0.1, w("strengthScale", 1.0));
        return Math.max(-1, Math.min(1, (side - league) / scale));
    }

    /** @return the mood an answer earns when the eleven stands at {@code standing} (+ above the League, - below) */
    public static double gain(Answer a, double standing) {
        return switch (a) {
            case HEAR -> w("hearGain", 3);
            case PROMISE -> -standing * w("promiseGain", 8);
            case STAND -> standing * w("standGain", 8);
            default -> -w("lapseLoss", 4);
        };
    }

    /** What a sensible secretary answers, knowing his own eleven: the AI clubs' answer and the PlayerBot's. */
    public static Answer advise(SaveGame game, Club club) {
        return best(trueStanding(game, club));
    }

    /** @return the answer that earns the most at a standing (ties to hearing them, the safest) */
    public static Answer best(double standing) {
        Answer best = Answer.HEAR;
        for (Answer a : new Answer[] { Answer.PROMISE, Answer.STAND }) {
            if (gain(a, standing) > gain(best, standing)) {
                best = a;
            }
        }
        return best;
    }

    /**
     * Applies an answer: the supporters' mood moves by what it truly earns (with its cause on the mood line). Returns
     * the follow-up letter for the player's club (null for an AI club or when the petition was answered already).
     */
    public static Message answer(SaveGame game, Club club, Answer a, LocalDateTime today, MessageManager messages) {
        SupportersMood s = club != null ? club.getSupporters() : null;
        if (s == null || a == null || !s.isPetitionOpen()) {
            return null;
        }
        int delta = (int) Math.round(gain(a, trueStanding(game, club)));
        s.setPetitionAnswer(a.name());
        s.setMood(Math.max(0, Math.min(100, s.getMood() + delta)));
        if (delta != 0) {
            s.addCauses(List.of(new CommitteeMover(today, causeOf(a), delta > 0, Math.abs(delta), null)));
        }
        if (!TeamSheets.isManaged(club, game) || messages == null || a == Answer.LAPSED) {
            return null;
        }
        Message follow = followUp(club, a, delta, today);
        messages.deliverMessage(follow);
        return follow;
    }

    /** @return the cause name of an answer on the supporters' mood line ({@code supporters_cause_<name>}) */
    static String causeOf(Answer a) {
        return switch (a) {
            case HEAR -> "petition_heard";
            case PROMISE -> "petition_promise";
            case STAND -> "petition_stand";
            default -> "petition_ignored";
        };
    }

    // ------------------------------------------------------------------------------------------------ lookups

    /** @return the club a petition letter came to (its action data is the club id), or null */
    public static Club ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_PETITION.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        return game.getClubById(((Number) letter.getActionData()).longValue());
    }

    /** @return true once this petition letter is answered (or lapsed, or superseded by a newer petition) */
    public static boolean answered(SaveGame game, Message letter) {
        Club club = ofLetter(game, letter);
        SupportersMood s = club != null ? club.getSupporters() : null;
        return s == null || !s.isPetitionOpen() || letter.getId() == null
                || !letter.getId().equals(s.getPetitionLetter());
    }

    // ------------------------------------------------------------------------------------------------ letters

    private static Message letter(Club club, SupportersMood s, LocalDateTime today) {
        String text = LanguageModLoader.format("petition_body",
                LanguageModLoader.getValue(Supporters.bandKey(s.getMood())))
                + " " + Supporters.causeLine(s, 2) + "\n" + LanguageModLoader.getValue("petition_ask");
        Message m = base(MSG_PETITION, LanguageModLoader.format("petition_title",
                GameFormat.mediumDate(today.toLocalDate())), text, today);
        m.setActionData(club.getId());
        ReplyMarks.mark(m, s.getPetitionReplyBy().toLocalDate());
        return m;
    }

    private static Message followUp(Club club, Answer a, int delta, LocalDateTime today) {
        String said = LanguageModLoader.getValue(switch (a) {
            case PROMISE -> "petition_said_promise";
            case STAND -> "petition_said_stand";
            default -> "petition_said_hear";
        });
        String took = LanguageModLoader.getValue(delta > 0 ? "petition_took_well" : "petition_took_badly");
        return base(MSG_REPLY, LanguageModLoader.format("petition_reply_title",
                GameFormat.mediumDate(today.toLocalDate())), said + "\n" + took, today);
    }

    private static Message base(String type, String title, String text, LocalDateTime when) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(type);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(text);
        m.setMessageTime(when);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    private static double w(String name, double def) {
        return DelegationCatalog.weight(RULE, name, def);
    }
}
