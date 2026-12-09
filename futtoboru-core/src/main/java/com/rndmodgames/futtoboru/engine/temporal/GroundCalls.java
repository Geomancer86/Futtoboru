package com.rndmodgames.futtoboru.engine.temporal;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.GroundCall;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.finances.GateRefund;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * WEATHER-01 (D60 P5): the secretary's say on a doubtful ground. On the morning of the player's home match, when the
 * ground is frozen or waterlogged ({@link Postponements#causeOf}), a letter asks: play, ask the referee to inspect, or
 * call it off. Until he answers the match stands as "play". The AI clubs decide by the old rule
 * ({@link Postponements#calledOff}) and never reach here.
 * <ul>
 * <li><b>Play:</b> the match is played on the ground; knocks are likelier ({@link #KNOCK_FACTOR}, through
 * {@code MatchInjuries.roll}'s knock chance) and the gate is smaller ({@link #GATE_FACTOR}), the letter's paper line
 * says so.</li>
 * <li><b>Inspect:</b> the referee's verdict is the seeded draw of the existing postponement stream
 * ({@code root.fork("postpone:" + date + ":" + ground)}, first draw against the ground's unfit odds): unfit, the match
 * is put off as the referee's call (tickets stand); fit, it is played as if the secretary had said play.</li>
 * <li><b>Call it off:</b> the committee's call on the day: put off by the League's rule, the tickets sold are paid back
 * and the visitors may protest ({@link #PROTEST_CHANCE}, their expenses paid, {@link #PROTEST_PENCE}).</li>
 * </ul>
 * All numbers are placeholders (D30).
 */
public final class GroundCalls {

    public static final String MSG_CALL = "GROUND_CALL";
    public static final String MSG_OUTCOME = "GROUND_CALL_OUTCOME";

    /** placeholder (D30): playing on an unfit ground multiplies each man's knock chance by this. */
    public static final double KNOCK_FACTOR = 2.0;
    /** placeholder (D30): playing on an unfit ground keeps this share of the crowd at home. */
    public static final double GATE_FACTOR = 0.85;
    /** placeholder (D30): the share of late call-offs the visiting club protests. */
    static final double PROTEST_CHANCE = 0.5;
    /** placeholder (D30): the visitors' expenses the home club pays when they protest, in pence (10 pounds). */
    static final int PROTEST_PENCE = 10 * 240;

    /** What the secretary may answer. */
    public enum Answer {
        PLAY, INSPECT, CALL_OFF
    }

    private GroundCalls() {
    }

    /** The multiplier of each man's knock chance in a match (1 unless the secretary played on a doubtful ground). */
    public static double knockFactor(Match match) {
        return match != null && Boolean.TRUE.equals(match.getGroundRisk()) ? KNOCK_FACTOR : 1.0;
    }

    /** The multiplier of the crowd (1 unless the secretary played on a doubtful ground). */
    public static double crowdFactor(Match match) {
        return match != null && Boolean.TRUE.equals(match.getGroundRisk()) ? GATE_FACTOR : 1.0;
    }

    /**
     * The morning letter: records the call as open, leaves the match standing as "play" and sends the letter.
     *
     * @return the call
     */
    static GroundCall open(SaveGame game, Match match, Club home, Club away, Postponements.Cause cause, boolean hard,
            LocalDate today, Consumer<Message> letters) {
        GroundCall c = new GroundCall();
        c.setId(nextId(game));
        c.setMatchId(match.getId());
        c.setClubId(home.getId());
        c.setCause(cause.id);
        c.setHardFrost(hard);
        c.setReplyBy(today.atTime(23, 59, 59));
        game.getGroundCalls().add(c);
        match.setGroundRisk(true); // unanswered, the match is played
        Message m = base(MSG_CALL, LanguageModLoader.format("ground_call_title", name(home), name(away),
                GameFormat.mediumDate(today)),
                LanguageModLoader.format(cause == Postponements.Cause.FROST ? "ground_call_frost" : "ground_call_flood",
                        groundName(game, match, home))
                        + (hard ? " " + LanguageModLoader.getValue("msg_postponed_hard_frost") : "") + "\n\n"
                        + LanguageModLoader.getValue("ground_call_options"),
                today.atStartOfDay());
        m.setActionData(c.getId());
        ReplyMarks.mark(m, today);
        if (letters != null) {
            letters.accept(m);
        }
        c.setLetterId(m.getId());
        Log.info(Log.ENGINE_SCHEDULING, "GroundCalls", name(home) + " v " + name(away) + " on " + today
                + ": ground " + cause.id + ", the secretary is asked");
        return c;
    }

    /**
     * Playtest 4 Dec (sitting 3, bug 11): the ground-call letter still waiting on an answer on the game's day, or null.
     * The player's match is not played past it (the top bar opens the letter instead).
     */
    public static Message openLetterToday(SaveGame game) {
        if (game == null || game.getAllMessages() == null || game.getGameDate() == null) {
            return null;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        for (Message m : game.getAllMessages()) {
            if (m != null && MSG_CALL.equals(m.getMessageType()) && !Boolean.TRUE.equals(m.getIsDeleted())
                    && !answered(game, m) && !ReplyMarks.lapsed(m, today)) {
                return m;
            }
        }
        return null;
    }

    /** The call a letter tells (its action data is the call id), or null. */
    public static GroundCall ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !(letter.getActionData() instanceof Number)) {
            return null;
        }
        long id = ((Number) letter.getActionData()).longValue();
        for (GroundCall c : game.getGroundCalls()) {
            if (c.getId() != null && c.getId() == id) {
                return c;
            }
        }
        return null;
    }

    /** True once the secretary has chosen (or the call is gone). */
    public static boolean answered(SaveGame game, Message letter) {
        GroundCall c = ofLetter(game, letter);
        return c == null || !c.isOpen();
    }

    /**
     * The secretary's answer. Does nothing (null) when the call is answered already or the match is no longer to be
     * played today.
     *
     * @param root     the game's random root (the inspection draws on the postponement stream)
     * @param messages where the outcome letters go (null: none)
     * @return the result: {@code played}, {@code referee_fit}, {@code referee_off} or {@code club_off}
     */
    public static String answer(SaveGame game, GroundCall call, Answer answer, RandomSource root, LocalDateTime now,
            Consumer<Message> messages) {
        if (game == null || call == null || !call.isOpen() || answer == null || root == null) {
            return null;
        }
        Club home = game.getClubById(call.getClubId());
        Match match = matchOf(home, call.getMatchId());
        if (home == null || match == null || Boolean.TRUE.equals(match.getIsPlayed())) {
            return null;
        }
        Club away = game.getClubById(match.getAwayClubId());
        Postponements.Cause cause = "flood".equals(call.getCause()) ? Postponements.Cause.FLOOD
                : Postponements.Cause.FROST;
        LocalDate today = match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate()
                : now.toLocalDate();
        call.setAnswer(answer.name());
        call.setAnsweredOn(now);
        String result;
        switch (answer) {
            case CALL_OFF -> {
                result = "club_off";
                callOff(game, call, match, home, away, cause, today, root, now, messages);
            }
            case INSPECT -> {
                // the referee's draw is the old stream's own: the ground is unfit when the first draw says so
                Postponements.CallOff off = Postponements.calledOff(root, today, Postponements.groundOf(match, home),
                        Postponements.drainFactor(match, home));
                if (off != null) {
                    result = "referee_off";
                    match.setGroundRisk(null);
                    Postponements.Postponed p = Postponements.putOff(game, match, home, away,
                            new Postponements.CallOff(cause, true, call.isHardFrost()), today, before(match));
                    send(messages, Postponements.letter(game, p, home, away));
                } else {
                    result = "referee_fit";
                    send(messages, base(MSG_OUTCOME, LanguageModLoader.format("ground_call_title", name(home),
                            name(away), GameFormat.mediumDate(today)),
                            LanguageModLoader.format("ground_call_inspect_fit", groundName(game, match, home)) + "\n\n"
                                    + paper(cause, home),
                            now));
                }
            }
            default -> {
                result = "played";
                send(messages, base(MSG_OUTCOME, LanguageModLoader.format("ground_call_title", name(home), name(away),
                        GameFormat.mediumDate(today)),
                        LanguageModLoader.getValue("ground_call_play") + "\n\n" + paper(cause, home), now));
            }
        }
        call.setResult(result);
        Log.info(Log.ENGINE_SCHEDULING, "GroundCalls", name(home) + " v " + (away != null ? name(away) : "?")
                + ": the secretary says " + answer + " -> " + result);
        return result;
    }

    private static void callOff(SaveGame game, GroundCall call, Match match, Club home, Club away,
            Postponements.Cause cause, LocalDate today, RandomSource root, LocalDateTime now,
            Consumer<Message> messages) {
        match.setGroundRisk(null);
        java.math.BigDecimal refund = GateRefund.refund(match, home, away);
        Postponements.Postponed p = Postponements.putOff(game, match, home, away,
                new Postponements.CallOff(cause, false, call.isHardFrost()), today, before(match));
        String protest = LanguageModLoader.getValue("ground_call_no_protest");
        if (away != null && root.fork("protest:" + match.getId() + ":" + today).nextDouble() < PROTEST_CHANCE) {
            Shortlists.book(home, PROTEST_PENCE, now);
            Shortlists.receive(away, PROTEST_PENCE, now);
            protest = LanguageModLoader.format("ground_call_protest", name(away),
                    Money.format(Shortlists.pounds(PROTEST_PENCE)));
        }
        Message m = Postponements.letter(game, p, home, away);
        String refundLine = refund.signum() > 0
                ? LanguageModLoader.format("ground_call_refund", com.rndmodgames.futtoboru.engine.finances.BookMoney.text(home, refund))
                : LanguageModLoader.getValue("ground_call_no_refund");
        // the ordinary letter says the tickets stand; this call-off hands them back
        m.setPlainTextMessage(m.getPlainTextMessage().replace(LanguageModLoader.getValue("msg_postponed_gate"),
                refundLine) + "\n\n" + protest);
        send(messages, m);
    }

    private static int before(Match match) {
        return match.getPostponements() != null ? match.getPostponements() : 0;
    }

    private static String paper(Postponements.Cause cause, Club home) {
        return LanguageModLoader.format(cause == Postponements.Cause.FROST ? "ground_call_paper_frost"
                : "ground_call_paper_flood", name(home));
    }

    private static void send(Consumer<Message> messages, Message m) {
        if (messages != null && m != null) {
            messages.accept(m);
        }
    }

    private static Match matchOf(Club home, Long id) {
        if (home == null || id == null || home.getScheduledMatches() == null) {
            return null;
        }
        for (Match m : home.getScheduledMatches()) {
            if (m != null && id.equals(m.getId())) {
                return m;
            }
        }
        return null;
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

    private static long nextId(SaveGame game) {
        long max = 0;
        for (GroundCall c : game.getGroundCalls()) {
            max = Math.max(max, c.getId() == null ? 0 : c.getId());
        }
        return max + 1;
    }

    private static String name(Club c) {
        return c.getName() != null ? c.getName() : String.valueOf(c.getId());
    }

    private static String groundName(SaveGame game, Match match, Club home) {
        com.rndmodgames.futtoboru.data.Stadium s = NeutralVenues.isNeutral(match)
                ? NeutralVenues.stadiumOf(match, game) : home.getStadium();
        return s != null && s.getName() != null ? s.getName()
                : LanguageModLoader.format("msg_postponed_ground_of", name(home));
    }
}
