package com.rndmodgames.futtoboru.engine.era;

import static com.rndmodgames.futtoboru.engine.era.Committee.opt;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Committee.Question;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;

/**
 * GB-3 (GOVERNING_BODIES 4.1, WORLD_SETTINGS 9, D61 Q-3, D64): the Football Association council, the Association
 * route of the governing-body career beside GB-2's League committee ({@link Committee}). The same machinery
 * ({@link Seat}): the invitation fourteen days before the FA's annual meeting (era/bodies.json {@code fa.meets}, a
 * placeholder date until R-730 sources it, D30), the election there by Standing + club record with AI secretaries
 * standing by club stature (D31), the cap of two offices, one per route (D64-7: the council beside the League
 * committee is allowed), and one rung down on a defeat or three low seasons (D64-6).
 * <p>
 * The way in (GOVERNING_BODIES 4.1): Standing alone ({@link #THRESHOLD}), or a lower bar ({@link #ROUTE_BAR}) for a man
 * on his county FA ({@link #county}, the ceremonial rung of D64-8: no meeting until a county cup ships) or with
 * {@link #COMMITTEE_YEARS} seasons on the League committee. Four council questions a season on Association matters (a
 * registration dispute, a cup-tie protest, an international trial, amateurs against professionals), each answer moving
 * the five judged values. In Historical the seat's votes on dated laws stay ceremonial (D63-1). Every number is a
 * placeholder (D30).
 */
public final class Council {

    public static final String BODY = "fa";
    public static final String OFFICE = "council";

    /** Standing that earns the invitation by Standing alone (placeholder, D30). */
    static final int THRESHOLD = 65;
    /** Standing that earns it through the county rung or years on the League committee (placeholder, D30). */
    static final int ROUTE_BAR = 55;
    /** Standing that puts the secretary on his county FA council, the ceremonial rung (placeholder, D30). */
    static final int COUNTY_LINE = 45;
    /** Seasons on the League committee that open the lower bar (placeholder, D30). */
    static final int COMMITTEE_YEARS = 2;
    /** Council seats open to club men when the body gives none (placeholder, D30), and the AI line (stature). */
    static final int SEATS = 10;
    static final double AI_LINE = 55;

    /** The council's questions of a season, in date order (placeholder moves, D30). */
    public static final List<Question> QUESTIONS = List.of(
            new Question("registration", 9, 15, List.of(
                    opt("first", 0, 0, 0, 6, 1),
                    opt("choose", 0, 2, -1, -3, 0),
                    opt("suspend", 0, -2, -2, 5, -2))),
            new Question("cuptie", 12, 5, List.of(
                    opt("replay", 3, 2, -2, 3, 0),
                    opt("stand", 0, 0, 1, -3, 1),
                    opt("expel", 2, -4, -3, 5, -2))),
            new Question("trial", 2, 1, List.of(
                    opt("trial", 0, 4, -2, 2, 1),
                    opt("name", 0, 0, 2, -3, 0),
                    opt("open", 0, 5, 0, 1, -1))),
            new Question("amateur", 4, 15, List.of(
                    opt("tolerate", 0, 2, 3, -4, 0),
                    opt("enquire", 0, 0, -1, 4, 1),
                    opt("bar", 0, -3, -4, 5, -3))));

    /** GB-3's seat: the FA council. */
    public static final Seat FA = new Seat(BODY, OFFICE, "council", "council ", Council::bar, SEATS, AI_LINE,
            QUESTIONS);

    private Council() {
    }

    /**
     * True when the secretary sits on his county FA council: the ceremonial rung (D64-8, no meeting until a county cup
     * ships). He is put on it at the FA's annual meeting once his Standing reaches {@link #COUNTY_LINE}, and keeps it.
     */
    public static boolean county(SaveGame game) {
        return countySince(game) != null;
    }

    /** The year he went onto his county FA council, or null. */
    public static Integer countySince(SaveGame game) {
        String v = game == null ? null : game.getDelegateBook().get("county seat");
        try {
            return v == null ? null : Integer.valueOf(v);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** At the FA's annual meeting: the county rung for a man whose Standing reaches the line (no office, no cap). */
    static boolean countyRung(SaveGame game, int year) {
        if (!Committee.active(game) || county(game) || Delegate.standing(game).points() < COUNTY_LINE) {
            return false;
        }
        game.getDelegateBook().put("county seat", String.valueOf(year));
        return true;
    }

    /** Seasons he has sat on the League committee, counted to {@code season}; 0 when he does not sit. */
    static int committeeYears(SaveGame game, int season) {
        Integer since = Committee.LEAGUE.since(game);
        return since == null ? 0 : Math.max(0, season - since);
    }

    /** The Standing that earns this man the invitation: lower through the county rung or the League committee. */
    static int bar(SaveGame game) {
        int season = game == null || game.getGameDate() == null ? 0
                : Committee.season(game.getGameDate().toLocalDate());
        Integer county = countySince(game);
        boolean viaCounty = county != null && county <= season;
        return viaCounty || committeeYears(game, season) >= COMMITTEE_YEARS ? ROUTE_BAR : THRESHOLD;
    }

    /** The Standing that earns the invitation by Standing alone. */
    public static int threshold() {
        return THRESHOLD;
    }

    public static boolean seated(SaveGame game) {
        return FA.seated(game);
    }

    /** True when the letter is a council letter. */
    public static boolean owns(Message letter) {
        return FA.owns(letter);
    }

    /** The daily hook with the loaded bodies. */
    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages) {
        return daily(game, today, messages, Meetings.data());
    }

    /** The council's day, then the county rung at the FA's annual meeting (it counts from the next year). */
    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages,
            LivingHistoryData data) {
        List<Message> sent = FA.daily(game, today, messages, data);
        LivingHistoryData.Body body = FA.body(data);
        if (game != null && today != null && body != null && body.meets()
                && today.equals(body.meeting(today.getYear())) && !today.isBefore(body.from())) {
            countyRung(game, today.getYear());
            Message m = meetingLetter(game, today, data, body);
            if (m != null) {
                if (messages != null) {
                    messages.deliverMessage(m);
                }
                sent.add(m);
            }
        }
        return sent;
    }

    public static final String MSG_MEETING = "COUNCIL_MEETING";

    /**
     * FIX-POL88 (POL88-07): in Historical the meeting day sends no question or vote, so the seat is told what the council
     * did that day: the sourced business it carried (the dated laws of the year) and that he sits on it. Informational,
     * once a year; null when he does not sit, the career is not Historical or it went out already.
     */
    static Message meetingLetter(SaveGame game, LocalDate today, LivingHistoryData data, LivingHistoryData.Body body) {
        if (!seated(game) || !Delegate.ceremonial(game)
                || game.getDelegateBook().containsKey("council meeting " + today.getYear())) {
            return null;
        }
        game.getDelegateBook().put("council meeting " + today.getYear(), "sent");
        String name = Bodies.nameOf(data, body, today);
        StringBuilder text = new StringBuilder(com.rndmodgames.localization.LanguageModLoader.format("council_meeting_text",
                name, com.rndmodgames.localization.GameFormat.mediumDate(today)));
        com.rndmodgames.futtoboru.system.data.EraProfile era = EraRules.loadedProfile();
        Delegate.Brief b = era == null ? null : Delegate.brief(game, data, era, body.id(), today.getYear());
        if (b != null && !b.motions().isEmpty()) {
            text.append("\n\n").append(com.rndmodgames.localization.LanguageModLoader.getValue("council_meeting_business"));
            for (Delegate.Item it : b.motions()) {
                text.append("\n- ").append(it.title());
            }
        } else {
            text.append("\n\n").append(com.rndmodgames.localization.LanguageModLoader.getValue("council_meeting_quiet"));
        }
        Message m = new Message();
        m.setCategory(com.rndmodgames.futtoboru.data.MessageCategory.AUTHORITY);
        m.setMessageType(MSG_MEETING);
        m.setSender(body.id());
        m.setPriority(com.rndmodgames.futtoboru.data.MessagePriority.NORMAL);
        m.setTitle(com.rndmodgames.localization.LanguageModLoader.format("council_meeting_title", name));
        m.setPlainTextMessage(text.toString());
        m.setMessageTime(today.atStartOfDay());
        m.setActionData(body.id() + "|" + today.getYear());
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
