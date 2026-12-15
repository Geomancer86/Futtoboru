package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Constants;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-13 (WORLD_SETTINGS 9, GB-1): the club's delegate to the League AGM and the FA meeting. Fourteen days before a body
 * meets, the secretary gets a letter listing the motions with a words + stars pressure reading (D46) and why they touch
 * his club; he answers For, Against or Abstain on each (no answer abstains). In Living History he may also table one
 * pending law a year, even below the pressure threshold; it needs a seconder, and an AI seat seconds it by its stance
 * ({@link Meetings} runs the vote with the delegate's seat). In Historical the same letter and vote run but are
 * ceremonial: the minutes record the vote and the sourced date holds. Sandbox has no meetings and no letter.
 * <p>
 * <b>Standing</b> (0-100, shown as words + stars): up when the delegate votes with the winning side or tables a motion
 * that passes; down when a tabled motion finds no seconder. Stored in {@link SaveGame#getDelegateStanding()}; the
 * book of votes in {@link SaveGame#getDelegateBook()}. The numbers are placeholders (D30). No draws.
 */
public final class Delegate {

    public static final String MSG_BRIEF = "DELEGATE_BRIEF";

    /** The delegate's answer on a motion. */
    public enum Choice {
        FOR, AGAINST, ABSTAIN;

        public static Choice parse(String word) {
            for (Choice c : values()) {
                if (c.name().equalsIgnoreCase(word == null ? "" : word.trim())) {
                    return c;
                }
            }
            return ABSTAIN;
        }
    }

    /** Days before a meeting that the letter comes (placeholder, D30). */
    static final int LETTER_DAYS = 14;
    /** Standing points (placeholder, D30): the start, a vote with the winners, a tabled motion carried, one lapsed. */
    static final int START = 50;
    static final int WIN = 4;
    static final int TABLE_PASSES = 8;
    static final int TABLE_LAPSES = -8;
    /** The most pending laws the letter offers to table (the most pressing first). */
    static final int TABLEABLE_MAX = 6;

    /** One law in the letter: its title, pressure reading, why it touches the club and the delegate's answer. */
    public record Item(String eventId, String title, String word, PressureLedger.Reading reading, boolean urgent,
            String why, Choice choice) {
    }

    /** One meeting's letter: the motions, and (Living History) the laws the delegate may table. */
    public record Brief(String bodyId, String bodyName, int year, LocalDate meeting, boolean ceremonial,
            List<Item> motions, List<Item> tableable, String tabled) {
    }

    /** The Standing index: its points and its words + 1-5 stars. */
    public record Standing(int points, int stars) {
        public String wordKey() {
            return "delegate_standing_" + stars;
        }

        public PerceptionStars.Rating rating() {
            return new PerceptionStars.Rating(true, stars * 2, stars * 2);
        }
    }

    private Delegate() {
    }

    // ------------------------------------------------------------------------------------------------ the seat

    /** The player's club when it has a seat at {@code body}'s meeting of {@code date}, else null. */
    static Club seatClub(SaveGame game, Body body, LocalDate date) {
        Club mine = game == null ? null : game.getCurrentClub();
        if (mine == null || mine.getId() == null || !seated(game)) {
            return null;
        }
        for (Meetings.Voter v : Meetings.voters(game, body, date)) {
            if (v.club() != null && mine.getId().equals(v.club().getId())) {
                return mine;
            }
        }
        return null;
    }

    private static boolean seated(SaveGame game) {
        return WorldOptions.worldMode(game) != WorldMode.SANDBOX;
    }

    // ------------------------------------------------------------------------------------------------ the book

    private static String voteKey(int year, String bodyId, String eventId) {
        return "vote " + year + " " + bodyId + " " + eventId;
    }

    /** The delegate's answer on a motion; abstain when none was given. */
    public static Choice choice(SaveGame game, String bodyId, int year, String eventId) {
        return Choice.parse(game.getDelegateBook().get(voteKey(year, bodyId, eventId)));
    }

    /** True when the delegate answered this motion. */
    public static boolean answered(SaveGame game, String bodyId, int year, String eventId) {
        return game.getDelegateBook().containsKey(voteKey(year, bodyId, eventId));
    }

    /** Records the delegate's answer on a motion (before the meeting). */
    public static void vote(SaveGame game, String bodyId, int year, String eventId, Choice choice) {
        game.getDelegateBook().put(voteKey(year, bodyId, eventId), choice.name());
    }

    /** The law tabled for the meetings of {@code year}, or null (one a year). */
    public static String tabledEvent(SaveGame game, int year) {
        return game == null ? null : game.getDelegateBook().get("table " + year);
    }

    /** The tabled motion's state: "seconded by ...", "lapsed", "passed", "failed", or null while pending. */
    public static String tabledState(SaveGame game, int year) {
        return game.getDelegateBook().get("table " + year + " state");
    }

    /**
     * Tables a pending law for {@code bodyId}'s meeting in {@code year}. Living History only, one a year, and only a
     * law still pending in this game.
     *
     * @return true when it was tabled
     */
    public static boolean table(SaveGame game, String bodyId, int year, String eventId) {
        return table(game, Meetings.data(), bodyId, year, eventId);
    }

    static boolean table(SaveGame game, LivingHistoryData data, String bodyId, int year, String eventId) {
        if (!Meetings.living(game) || tabledEvent(game, year) != null || eventId == null
                || !EraSchedule.dates(game).containsKey(eventId) || EraSchedule.dates(game).get(eventId) != null) {
            return false;
        }
        Body body = data.body(bodyId);
        if (body == null || seatClub(game, body, body.meeting(year)) == null) {
            return false;
        }
        game.getDelegateBook().put("table " + year, eventId);
        return true;
    }

    /** Withdraws a tabled motion before the meeting. */
    public static void withdraw(SaveGame game, int year) {
        game.getDelegateBook().remove("table " + year);
        game.getDelegateBook().remove("table " + year + " state");
    }

    static void tabledSeconded(SaveGame game, int year, String by) {
        game.getDelegateBook().put("table " + year + " state", "seconded by " + by);
    }

    static void tabledLapsed(SaveGame game, int year) {
        game.getDelegateBook().put("table " + year + " state", "lapsed");
        move(game, TABLE_LAPSES);
    }

    /**
     * An AI seat seconds a tabled law by its stance: the first other seat whose support (the law's pressure plus its
     * stance) reaches the line. Returns the seat and its reason, or null when no seat does (no draw).
     */
    static String seconder(List<Meetings.Voter> voters, String word, double pressure, Constants c,
            Map<Long, Stances.ClubState> states, double meanInjury, LivingHistoryData data, Club mine) {
        for (Meetings.Voter v : voters) {
            if (v.club() != null && mine != null && mine.getId().equals(v.club().getId())) {
                continue;
            }
            Stances.Stance st = Meetings.stance(v, word, c, states, meanInjury, data);
            if (pressure + st.value() >= 0.5) {
                return v.id() + (st.why().isEmpty() ? "" : " " + st.why());
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ standing

    /** The delegate's Standing. */
    public static Standing standing(SaveGame game) {
        int p = game == null || game.getDelegateStanding() == null ? START : game.getDelegateStanding();
        return new Standing(p, PressureLedger.stars(p / 100.0));
    }

    /** GB-2: moves Standing by {@code delta} (a committee answer, an election), clamped to 0-100. */
    public static void adjust(SaveGame game, int delta) {
        move(game, delta);
    }

    private static void move(SaveGame game, int delta) {
        int p = game.getDelegateStanding() == null ? START : game.getDelegateStanding();
        game.setDelegateStanding(Math.max(0, Math.min(100, p + delta)));
    }

    /**
     * Judges the delegate's seat once a motion is decided: a vote with the winning side lifts Standing; a tabled
     * motion that passes lifts it more. A tabled motion that fails costs nothing (it was seconded).
     */
    static void judge(SaveGame game, int year, Choice choice, boolean passed, boolean tabled) {
        if (tabled) {
            game.getDelegateBook().put("table " + year + " state", passed ? "passed" : "failed");
            if (passed) {
                move(game, TABLE_PASSES);
            }
        } else if (choice != Choice.ABSTAIN && (choice == Choice.FOR) == passed) {
            move(game, WIN);
        }
    }

    // ------------------------------------------------------------------------------------------------ the letter

    /** True when the career is Historical (the seat is ceremonial). */
    public static boolean ceremonial(SaveGame game) {
        return WorldOptions.worldMode(game) == WorldMode.HISTORICAL;
    }

    /**
     * The letter's content for {@code bodyId}'s meeting in {@code year}, or null when the club has no seat there.
     * Living History: the formed motions and the pending laws that may be tabled. Historical: the laws the sourced
     * calendar brings in the year after the meeting (ceremonial).
     */
    public static Brief brief(SaveGame game, String bodyId, int year) {
        return brief(game, Meetings.data(), EraRules.loadedProfile(), bodyId, year);
    }

    public static Brief brief(SaveGame game, LivingHistoryData data, EraProfile era, String bodyId, int year) {
        Body body = data.body(bodyId);
        if (body == null || game == null || game.getGameStartDate() == null) {
            return null;
        }
        LocalDate meeting = body.meeting(year);
        Club mine = seatClub(game, body, meeting);
        if (mine == null) {
            return null;
        }
        Constants c = data.constants();
        Map<Long, Stances.ClubState> states = Stances.states(game, meeting);
        double meanInjury = Stances.meanInjury(states);
        Meetings.Voter me = new Meetings.Voter("club:" + mine.getId(), 1, mine);
        boolean ceremonial = ceremonial(game);
        List<Item> motions = new ArrayList<>();
        List<Item> tableable = new ArrayList<>();
        if (ceremonial) {
            LocalDate start = game.getGameStartDate().toLocalDate();
            for (EraProfile.Event e : era.events()) {
                if ("V".equals(e.activation()) && Meetings.isOwner(data, body, e, meeting) && e.effective().isAfter(meeting)
                        && !e.effective().isAfter(meeting.plusYears(1)) && e.effective().isAfter(start)) {
                    motions.add(item(game, body, year, e, Meetings.levelOf(game, e), false, me, states, meanInjury, c,
                            data));
                }
            }
            motions.sort(Comparator.comparing(Item::eventId));
        } else {
            for (Meetings.AgendaItem a : Meetings.agenda(game, body, meeting, true, data, era)) {
                Item it = item(game, body, year, a.event(), a.pressure(), a.urgent(), me, states, meanInjury, c, data);
                if (a.formed()) {
                    motions.add(it);
                } else if (tableable.size() < TABLEABLE_MAX) {
                    tableable.add(it);
                }
            }
        }
        return new Brief(body.id(), Bodies.nameOf(data, body, meeting), year, meeting, ceremonial, motions, tableable,
                tabledEvent(game, year));
    }

    private static Item item(SaveGame game, Body body, int year, EraProfile.Event e, double level, boolean urgent,
            Meetings.Voter me, Map<Long, Stances.ClubState> states, double meanInjury, Constants c,
            LivingHistoryData data) {
        String why = "";
        if (e.pressure() != null && PressureLedger.WORDS.contains(e.pressure())) {
            why = Stances.of(me, e.pressure(), states, meanInjury, c.ownState(), data).why();
        }
        String title = titleOf(e);
        return new Item(e.id(), title, e.pressure(), PressureLedger.reading(e.pressure(), level), urgent, why,
                choice(game, body.id(), year, e.id()));
    }

    private static String titleOf(EraProfile.Event e) {
        return LanguageModLoader.format(e.messageKey() + ".title", e.messageArgs().toArray());
    }

    /** The announcement title of an era event (its id when unknown). */
    public static String titleOf(String eventId) {
        for (EraProfile.Event e : EraRules.loadedProfile().events()) {
            if (e.id().equals(eventId)) {
                return titleOf(e);
            }
        }
        return eventId;
    }

    /** The brief a letter carries (action data "body|year"), or null. */
    public static Brief ofLetter(SaveGame game, Message letter) {
        if (game == null || letter == null || !MSG_BRIEF.equals(letter.getMessageType())
                || !(letter.getActionData() instanceof String s) || !s.contains("|")) {
            return null;
        }
        try {
            return brief(game, s.substring(0, s.indexOf('|')), Integer.parseInt(s.substring(s.indexOf('|') + 1)));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /** True once the letter needs no more from the secretary: every motion answered, or the meeting is held. */
    public static boolean answered(SaveGame game, Message letter) {
        Brief b = ofLetter(game, letter);
        if (b == null || closed(game, b)) {
            return true;
        }
        for (Item it : b.motions()) {
            if (!answered(game, b.bodyId(), b.year(), it.eventId())) {
                return false;
            }
        }
        return true;
    }

    /** True when the meeting of this letter has been held. */
    public static boolean closed(SaveGame game, Brief b) {
        return game.getGameDate() != null && !game.getGameDate().toLocalDate().isBefore(b.meeting());
    }

    // ------------------------------------------------------------------------------------------------ the day

    /**
     * The daily hook: the letter fourteen days before a meeting, and on a Historical meeting day the ceremonial
     * minutes. Returns the letters sent. Living meetings are held by {@link Meetings#daily}.
     */
    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages) {
        return daily(game, today, messages, Meetings.data(), EraRules.loadedProfile());
    }

    static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages, LivingHistoryData data,
            EraProfile era) {
        List<Message> sent = new ArrayList<>();
        if (game == null || today == null || game.getCurrentClub() == null || !seated(game)) {
            return sent;
        }
        LocalDate ahead = today.plusDays(LETTER_DAYS);
        for (Body body : data.meetingBodies()) {
            if (ahead.equals(body.meeting(ahead.getYear())) && !ahead.isBefore(body.from())
                    && !game.getDelegateBook().containsKey("letter " + ahead.getYear() + " " + body.id())) {
                Brief b = brief(game, data, era, body.id(), ahead.getYear());
                if (b != null && (!b.motions().isEmpty() || !b.tableable().isEmpty())) {
                    game.getDelegateBook().put("letter " + ahead.getYear() + " " + body.id(), "sent");
                    Message m = letter(b, today);
                    if (messages != null) {
                        messages.deliverMessage(m);
                    }
                    sent.add(m);
                }
            }
            if (ceremonial(game) && today.equals(body.meeting(today.getYear()))
                    && game.getDelegateBook().containsKey("letter " + today.getYear() + " " + body.id())) {
                minutes(game, data, era, body, today);
            }
        }
        return sent;
    }

    /** Historical meeting day: the minutes record the delegate's votes; the sourced date holds (no schedule change). */
    private static void minutes(SaveGame game, LivingHistoryData data, EraProfile era, Body body,
            LocalDate date) {
        Brief b = brief(game, data, era, body.id(), date.getYear());
        if (b == null) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Item it : b.motions()) {
            Choice ch = choice(game, body.id(), date.getYear(), it.eventId());
            sb.append(sb.length() == 0 ? "" : ";").append(it.eventId()).append('=').append(ch.name().toLowerCase(Locale.ROOT));
            // the sourced law carries: a vote for it was with the winning side
            judge(game, date.getYear(), ch, true, false);
        }
        if (sb.length() > 0) {
            game.getDelegateBook().put("minutes " + date + " " + body.id(), sb.toString());
        }
    }

    private static Message letter(Brief b, LocalDate today) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format(
                b.ceremonial() ? "delegate_intro_ceremonial" : "delegate_intro", b.bodyName(),
                GameFormat.mediumDate(b.meeting())));
        text.append('\n');
        for (Item it : b.motions()) {
            text.append("\n- ").append(it.title()).append(": ")
                    .append(LanguageModLoader.getValue(it.reading().levelKey())).append(" (").append(it.reading().stars())
                    .append("/5)");
            if (!it.why().isEmpty()) {
                text.append(" - ").append(it.why());
            }
        }
        if (b.motions().isEmpty()) {
            text.append('\n').append(LanguageModLoader.getValue("delegate_no_motions"));
        }
        text.append("\n\n").append(LanguageModLoader.getValue(b.ceremonial() ? "delegate_ask_ceremonial" : "delegate_ask"));
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_BRIEF);
        m.setSender(b.bodyId());
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("delegate_title", b.bodyName()));
        m.setPlainTextMessage(text.toString());
        m.setMessageTime(today.atStartOfDay());
        m.setActionData(b.bodyId() + "|" + b.year());
        m.setIsRead(false);
        m.setIsDeleted(false);
        if (!b.motions().isEmpty()) {
            ReplyMarks.mark(m, b.meeting().minusDays(1));
        }
        return m;
    }
}
