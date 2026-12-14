package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-06 (WORLD_SETTINGS 7): meetings become visible. After a meeting the secretary gets "Minutes of the {body} meeting":
 * the motions, the votes for and against, passed or failed, the date a passed law takes effect and a few "why" lines.
 * Living History reads the {@link SaveGame#getMeetingLog() meeting log}; Historical reads the delegate's book (the
 * ceremonial vote; the sourced date holds). A notable result (passed, carried by custom, or a failed motion that was
 * urgent or close) also gets a press editorial from the paper of the club's place. Words only, no levers; the minutes
 * of one meeting are sent once (marker in the delegate book). Sandbox never meets, so nothing is sent.
 */
public final class Minutes {

    public static final String MSG_MINUTES = "MEETING_MINUTES";
    public static final String MSG_EDITORIAL = "MEETING_EDITORIAL";
    /** The most "why" lines a motion shows in the minutes. */
    static final int WHY_LINES = 2;

    /** One motion of a logged meeting. */
    public record Entry(String eventId, String outcome, double forWeight, double cast, boolean narrowly,
            boolean urgent) {

        public boolean voted() {
            return Meetings.PASSED.equals(outcome) || Meetings.FAILED.equals(outcome);
        }
    }

    private Minutes() {
    }

    /** Reads one meeting log line ("ev=passed 3/4 narrowly urgent;ev2=failed 1/3") into its motions. */
    public static List<Entry> parse(String line) {
        List<Entry> out = new ArrayList<>();
        if (line == null) {
            return out;
        }
        for (String part : line.split(";")) {
            int eq = part.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String[] t = part.substring(eq + 1).trim().split(" ");
            double f = 0;
            double c = 0;
            boolean narrowly = false;
            boolean urgent = false;
            for (int i = 1; i < t.length; i++) {
                if (t[i].contains("/")) {
                    try {
                        f = Double.parseDouble(t[i].substring(0, t[i].indexOf('/')));
                        c = Double.parseDouble(t[i].substring(t[i].indexOf('/') + 1));
                    } catch (NumberFormatException ex) {
                        // a malformed weight reads as none
                    }
                } else if ("narrowly".equals(t[i])) {
                    narrowly = true;
                } else if ("urgent".equals(t[i])) {
                    urgent = true;
                }
            }
            out.add(new Entry(part.substring(0, eq).trim(), t[0], f, c, narrowly, urgent));
        }
        return out;
    }

    /** The daily hook: on a meeting day, the minutes (and the editorial) of what was decided. Returns what was sent. */
    public static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages) {
        return daily(game, today, messages, Meetings.data(), EraRules.loadedProfile());
    }

    static List<Message> daily(SaveGame game, LocalDate today, MessageManager messages, LivingHistoryData data,
            EraProfile era) {
        List<Message> sent = new ArrayList<>();
        if (game == null || today == null || game.getCurrentClub() == null
                || WorldOptions.worldMode(game) == WorldMode.SANDBOX) {
            return sent;
        }
        boolean living = Meetings.living(game);
        for (Body body : data.meetingBodies()) {
            if (!today.equals(body.meeting(today.getYear())) || today.isBefore(body.from())) {
                continue;
            }
            String marker = "minutes-sent " + today + " " + body.id();
            if (game.getDelegateBook().containsKey(marker)) {
                continue;
            }
            Message minutes = null;
            Message editorial = null;
            if (living) {
                String line = game.getMeetingLog().get(today + " " + body.id());
                if (line != null) {
                    List<Entry> entries = parse(line);
                    minutes = livingMinutes(game, body, today, entries, era);
                    editorial = editorial(game, body, today, entries, era);
                }
            } else {
                String book = game.getDelegateBook().get("minutes " + today + " " + body.id());
                if (book != null) {
                    minutes = ceremonialMinutes(body, today, book, era);
                }
            }
            if (minutes == null) {
                continue;
            }
            game.getDelegateBook().put(marker, "sent");
            sent.add(minutes);
            if (editorial != null) {
                sent.add(editorial);
            }
        }
        if (messages != null) {
            for (Message m : sent) {
                messages.deliverMessage(m);
            }
        }
        return sent;
    }

    // ------------------------------------------------------------------------------------------------ the minutes

    private static EraProfile.Event event(EraProfile era, String id) {
        for (EraProfile.Event e : era.events()) {
            if (e.id().equals(id)) {
                return e;
            }
        }
        return null;
    }

    private static String title(EraProfile era, String id) {
        EraProfile.Event e = event(era, id);
        return e == null ? id : LanguageModLoader.format(e.messageKey() + ".title", e.messageArgs().toArray());
    }

    private static String fmt(double w) {
        return w == Math.rint(w) ? String.valueOf((long) w) : String.format(Locale.ROOT, "%.1f", w);
    }

    /** One motion's outcome in words ("Carried: 3 for, 1 against."); the delegate's own vote in Historical. */
    public static String outcomeText(Entry e) {
        String f = fmt(e.forWeight());
        String a = fmt(e.cast() - e.forWeight());
        return switch (e.outcome()) {
            case Meetings.PASSED -> LanguageModLoader.format("minutes_passed", f, a);
            case Meetings.FAILED -> LanguageModLoader.format("minutes_failed", f, a);
            case Meetings.CUSTOM -> LanguageModLoader.getValue("minutes_custom");
            case Meetings.ANCHOR -> LanguageModLoader.getValue("minutes_anchor");
            case Meetings.DEFERRED -> LanguageModLoader.getValue("minutes_deferred");
            case Meetings.LAPSED -> LanguageModLoader.getValue("minutes_lapsed");
            case "for" -> LanguageModLoader.getValue("delegate_voted_for");
            case "against" -> LanguageModLoader.getValue("delegate_voted_against");
            case "abstain" -> LanguageModLoader.getValue("delegate_voted_abstain");
            default -> e.outcome();
        };
    }

    private static String seat(SaveGame game, String why) {
        String out = why;
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && c.getName() != null) {
                out = out.replace("club:" + c.getId() + " ", c.getName() + " ");
            }
        }
        return out;
    }

    private static Message livingMinutes(SaveGame game, Body body, LocalDate date, List<Entry> entries,
            EraProfile era) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format("minutes_intro", Bodies.nameOf(body, date),
                GameFormat.mediumDate(date)));
        Map<String, LocalDate> dates = EraSchedule.dates(game);
        if (entries.isEmpty()) {
            text.append("\n\n").append(LanguageModLoader.getValue("minutes_none"));
        }
        for (Entry e : entries) {
            text.append("\n\n").append(title(era, e.eventId())).append('\n');
            text.append(outcomeText(e));
            if (e.voted() && e.narrowly()) {
                text.append(' ').append(LanguageModLoader.getValue("minutes_narrowly"));
            }
            if (e.urgent() && !Meetings.CUSTOM.equals(e.outcome())) {
                text.append(' ').append(LanguageModLoader.getValue("minutes_urgent"));
            }
            LocalDate inForce = dates.get(e.eventId());
            if (inForce != null && e.outcome() != null && !Meetings.FAILED.equals(e.outcome())
                    && !Meetings.DEFERRED.equals(e.outcome()) && !Meetings.LAPSED.equals(e.outcome())) {
                text.append(' ').append(LanguageModLoader.format("minutes_in_force", GameFormat.mediumDate(inForce)));
            }
            if (Meetings.FAILED.equals(e.outcome())) {
                text.append(' ').append(LanguageModLoader.getValue("minutes_will_return"));
            }
            String why = game.getMeetingLog().get(date + " " + body.id() + " why " + e.eventId());
            if (why != null) {
                String[] lines = why.split(" \\| ");
                for (int i = 0; i < Math.min(WHY_LINES, lines.length); i++) {
                    text.append("\n  - ").append(seat(game, lines[i]));
                }
            }
        }
        return letter(body, date, text.toString());
    }

    private static Message ceremonialMinutes(Body body, LocalDate date, String book, EraProfile era) {
        StringBuilder text = new StringBuilder(LanguageModLoader.format("minutes_intro", Bodies.nameOf(body, date),
                GameFormat.mediumDate(date)));
        for (String part : book.split(";")) {
            int eq = part.indexOf('=');
            if (eq < 0) {
                continue;
            }
            String id = part.substring(0, eq);
            Delegate.Choice c = Delegate.Choice.parse(part.substring(eq + 1));
            EraProfile.Event e = event(era, id);
            text.append("\n\n").append(title(era, id)).append('\n')
                    .append(LanguageModLoader.getValue(switch (c) {
                        case FOR -> "delegate_voted_for";
                        case AGAINST -> "delegate_voted_against";
                        case ABSTAIN -> "delegate_voted_abstain";
                    }));
            if (e != null) {
                text.append(' ').append(LanguageModLoader.format("minutes_in_force", GameFormat.mediumDate(e.effective())));
            }
        }
        text.append("\n\n").append(LanguageModLoader.getValue("delegate_ceremonial_note"));
        return letter(body, date, text.toString());
    }

    private static final String MEETING_END = "meeting";
    private static final String TITLE_KEY = "minutes_title";
    private static final String TITLE_KEY_NAMED = "minutes_title_named";

    /** ENGREV-05: a body already called "... meeting" is not "meeting meeting" */
    public static String titleKey(String bodyName) {
        return bodyName.endsWith(MEETING_END) ? TITLE_KEY_NAMED : TITLE_KEY;
    }

    private static Message letter(Body body, LocalDate date, String text) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_MINUTES);
        m.setSender(body.id());
        m.setPriority(MessagePriority.NORMAL);
        // FIX-RED-1214: "Minutes of the The Football Association meeting": the article is the title's own
        String name = Bodies.nameOf(body, date);
        String shown = name.startsWith("The ") ? name.substring(4) : name;
        m.setTitle(LanguageModLoader.format(titleKey(name), shown));
        m.setPlainTextMessage(text);
        m.setMessageTime(date.atStartOfDay());
        m.setActionData(body.id() + "|" + date);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    // ------------------------------------------------------------------------------------------------ the editorial

    /** The most notable voted motion: carried by custom, passed, or a failed one that was urgent or close. */
    static Entry notable(List<Entry> entries) {
        Entry best = null;
        int bestScore = 0;
        for (Entry e : entries) {
            boolean custom = Meetings.CUSTOM.equals(e.outcome());
            boolean pass = Meetings.PASSED.equals(e.outcome());
            boolean fail = Meetings.FAILED.equals(e.outcome()) && (e.urgent() || e.narrowly());
            if (!(custom || pass || fail)) {
                continue;
            }
            int score = 1 + (e.urgent() ? 4 : 0) + (e.narrowly() ? 2 : 0) + (pass || custom ? 1 : 0);
            if (score > bestScore) {
                best = e;
                bestScore = score;
            }
        }
        return best;
    }

    private static String paperName(SaveGame game) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        return WeeklyPaper.paperOf(game, db == null || db.getPress() == null ? Press.none() : db.getPress()).name();
    }

    private static Message editorial(SaveGame game, Body body, LocalDate date, List<Entry> entries, EraProfile era) {
        Entry e = notable(entries);
        if (e == null) {
            return null;
        }
        String outcome = e.outcome();
        String law = title(era, e.eventId());
        String paper = paperName(game);
        boolean failed = Meetings.FAILED.equals(outcome);
        boolean custom = Meetings.CUSTOM.equals(outcome);
        StringBuilder text = new StringBuilder(LanguageModLoader.format(
                failed ? "editorial_failed_body" : custom ? "editorial_custom_body" : "editorial_passed_body",
                Bodies.nameOf(body, date), law, fmt(e.forWeight()), fmt(e.cast() - e.forWeight())));
        EraProfile.Event ev = event(era, e.eventId());
        if (ev != null && ev.pressure() != null && PressureLedger.WORDS.contains(ev.pressure())) {
            PressureLedger.Reading r = PressureLedger.reading(ev.pressure(), Meetings.levelOf(game, ev));
            text.append(' ').append(LanguageModLoader.format("editorial_pressure",
                    LanguageModLoader.getValue(r.wordKey()).toLowerCase(Locale.ROOT),
                    LanguageModLoader.getValue(r.levelKey()).toLowerCase(Locale.ROOT), r.stars()));
        }
        LocalDate inForce = EraSchedule.dates(game).get(e.eventId());
        if (inForce != null && !Meetings.FAILED.equals(outcome)) {
            text.append(' ').append(LanguageModLoader.format("minutes_in_force", GameFormat.mediumDate(inForce)));
        }
        text.append("\n\n").append(LanguageModLoader.format("editorial_signed", paper));
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_EDITORIAL);
        m.setSender(paper);
        m.setPriority(MessagePriority.LOW);
        m.setTitle(LanguageModLoader.format(
                failed ? "editorial_failed_title" : custom ? "editorial_custom_title" : "editorial_passed_title",
                Bodies.nameOf(body, date), law));
        m.setPlainTextMessage(text.toString());
        m.setMessageTime(date.atStartOfDay());
        m.setActionData(body.id() + "|" + date);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
