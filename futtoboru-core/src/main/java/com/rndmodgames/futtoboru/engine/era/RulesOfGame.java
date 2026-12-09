package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-12: "Rules of the game: when and how". Every era rule (V votable laws, T technology floors, and the S rules a
 * Sandbox career took) in force or pending in one career, read from the {@link EraSchedule} ledger and the meeting
 * log: when it came in (or is expected) and how: its historical date, a vote at a meeting (the for/against and the
 * body that held it), carried by custom, a technology floor, or a Sandbox pick. A pending Living History law also
 * carries the pressure toward it, in words (D46). Works in every setting: Historical shows "historical date" for all,
 * and only what was announced by today (no spoilers, D17).
 */
public final class RulesOfGame {

    /** Where a rule stands today. */
    public enum State {
        /** in force */
        FORCE,
        /** put in the schedule for a later date (voted, or expected on its date) */
        EXPECTED,
        /** not passed yet (Living History): waits for a vote */
        PENDING,
        /** the Sandbox career took it out */
        NEVER
    }

    /** How a rule came in. */
    public enum How {
        HISTORICAL, VOTE, CUSTOM, TECHNOLOGY, SANDBOX, NONE
    }

    /** one voted result of the meeting log */
    public record Vote(String bodyId, String bodyName, LocalDate meeting, double forWeight, double against,
            boolean narrowly) {
    }

    /**
     * One row. {@code date} is the day it is in force or expected (null for pending/never); {@code vote} only for a
     * voted rule; {@code pressure} only for a pending law whose word has a reader.
     */
    public record Row(String eventId, String name, String kind, State state, How how, LocalDate date, Vote vote,
            PressureLedger.Reading pressure, boolean formed, LocalDate earliest) {

        /** the "when" in one line */
        public String when() {
            return switch (state) {
            case FORCE -> LanguageModLoader.format("rules_when_force", GameFormat.mediumDate(date));
            case EXPECTED -> LanguageModLoader.format("rules_when_expected", GameFormat.mediumDate(date));
            case PENDING -> LanguageModLoader.getValue("rules_when_pending");
            case NEVER -> LanguageModLoader.getValue("rules_when_never");
            };
        }

        /** the "how" in one line (the vote and its body for a voted rule) */
        public String howText() {
            switch (how) {
            case VOTE:
                return vote == null ? LanguageModLoader.getValue("rules_how_vote")
                        : LanguageModLoader.format(vote.narrowly() ? "rules_how_vote_narrow" : "rules_how_vote_for",
                                vote.bodyName(), GameFormat.mediumDate(vote.meeting()), fmt(vote.forWeight()),
                                fmt(vote.against()));
            case CUSTOM:
                return LanguageModLoader.getValue("rules_how_custom");
            case TECHNOLOGY:
                return earliest == null ? LanguageModLoader.getValue("rules_how_tech")
                        : LanguageModLoader.format("rules_how_tech_floor", GameFormat.mediumDate(earliest));
            case SANDBOX:
                return LanguageModLoader.getValue("rules_how_sandbox");
            case HISTORICAL:
                return LanguageModLoader.getValue("rules_how_historical");
            default:
                return "";
            }
        }

        /** the pressure toward a pending law in words ("Injuries: rising"), or "" */
        public String pressureText() {
            if (pressure == null) {
                return "";
            }
            return LanguageModLoader.format(formed ? "rules_pressure_formed" : "rules_pressure",
                    LanguageModLoader.getValue(pressure.wordKey()),
                    LanguageModLoader.getValue(pressure.levelKey()).toLowerCase(Locale.ROOT));
        }
    }

    private RulesOfGame() {
    }

    /** the rows of {@code game} today (loaded era data and bodies) */
    public static List<Row> of(SaveGame game) {
        return of(game, EraRules.loadedProfile(), Meetings.data());
    }

    static List<Row> of(SaveGame game, EraProfile era, LivingHistoryData data) {
        List<Row> out = new ArrayList<>();
        if (game == null || game.getGameDate() == null) {
            return out;
        }
        LocalDate today = game.getGameDate().toLocalDate();
        WorldMode mode = WorldOptions.worldMode(game);
        Map<String, LocalDate> dates = EraSchedule.dates(game);
        Map<String, EraSchedule.Entry> ledger = EraSchedule.ledger(game);
        String country = com.rndmodgames.futtoboru.engine.country.CountryContext.home(game);
        LocalDate start = game.getGameStartDate() == null ? null : game.getGameStartDate().toLocalDate();
        for (EraProfile.Event e : era.events()) {
            if (!appliesTo(e, country)) {
                continue;
            }
            if (settledBeforeCareer(start, dates.containsKey(e.id()) ? dates.get(e.id()) : e.effective(),
                    ledger.get(e.id()))) {
                continue; // ENGREV-09: the laws of the day are on the Laws page, not the book of changes since 1874
            }
            String a = e.activation();
            boolean rule = "V".equals(a) || "T".equals(a) || "S".equals(a);
            if (!rule || ("S".equals(a) && !dates.containsKey(e.id()))) {
                continue;
            }
            Row r = dates.containsKey(e.id())
                    ? scheduled(game, e, dates.get(e.id()), ledger.get(e.id()), today, mode, data)
                    : unscheduled(e, today);
            if (r != null) {
                out.add(r);
            }
        }
        out.sort(Comparator.comparing((Row r) -> r.state() == State.PENDING || r.state() == State.NEVER)
                .thenComparing(r -> r.date() == null ? LocalDate.MAX : r.date()).thenComparing(Row::eventId));
        return out;
    }

    /**
     * ENGREV-09: a rule that came in on its dated day before the career began (and no meeting or pick moved it) is part
     * of the laws the career starts under; the book lists the rules that change in the career's own time.
     */
    static boolean settledBeforeCareer(LocalDate careerStart, LocalDate inForce, EraSchedule.Entry entry) {
        return careerStart != null && inForce != null && inForce.isBefore(careerStart)
                && (entry == null || entry.how() == EraSchedule.How.HISTORICAL);
    }

    /**
     * FIX-ARGREV-02: whether {@code e} belongs to the career country's rule book. An event scoped to countries must
     * name it; one scoped only to competitions needs a competition of that country; an unscoped event (the
     * International Board's laws) is global. An unknown country (null) filters nothing.
     */
    public static boolean appliesTo(EraProfile.Event e, String country) {
        if (country == null) {
            return true;
        }
        if (!e.countries().isEmpty()) {
            return e.countries().contains(country);
        }
        for (String c : e.competitions()) {
            if (country.equals(EraRules.competitionScope(c)[0])) {
                return true;
            }
        }
        return e.competitions().isEmpty();
    }

    /** a rule the schedule does not hold: its sourced date (Historical, and any rule before the career) */
    private static Row unscheduled(EraProfile.Event e, LocalDate today) {
        boolean tech = "T".equals(e.activation());
        How how = tech && e.earliest() != null ? How.TECHNOLOGY : How.HISTORICAL;
        if (!e.effective().isAfter(today)) {
            return row(e, State.FORCE, how, e.effective(), null, null, false);
        }
        if (e.announced() != null && !e.announced().isAfter(today)) { // announced already: no spoilers beyond that
            return row(e, State.EXPECTED, how, e.effective(), null, null, false);
        }
        return null;
    }

    private static Row scheduled(SaveGame game, EraProfile.Event e, LocalDate date, EraSchedule.Entry entry,
            LocalDate today, WorldMode mode, LivingHistoryData data) {
        if (date == null) {
            if (mode == WorldMode.SANDBOX) {
                return row(e, State.NEVER, How.SANDBOX, null, null, null, false);
            }
            PressureLedger.Reading reading = null;
            boolean formed = false;
            if (Meetings.votable(e)) {
                reading = PressureLedger.reading(e.pressure(), Meetings.levelOf(game, e));
                formed = Meetings.formed(Meetings.levels(game, e.pressure(),
                        Meetings.failures(game, e.id()) * data.constants().returnBonus()), data.constants());
            }
            return row(e, State.PENDING, How.NONE, null, null, reading, formed);
        }
        boolean floor = "T".equals(e.activation()) && e.earliest() != null;
        How how = floor ? How.TECHNOLOGY : How.HISTORICAL;
        Vote vote = null;
        if (entry != null) {
            switch (entry.how()) {
            case VOTE -> {
                how = How.VOTE;
                vote = vote(game, e.id(), data);
            }
            case CUSTOM -> how = How.CUSTOM;
            case SANDBOX -> how = How.SANDBOX;
            default -> {
            }
            }
        }
        return row(e, date.isAfter(today) ? State.EXPECTED : State.FORCE, how, date, vote, null, false);
    }

    private static Row row(EraProfile.Event e, State state, How how, LocalDate date, Vote vote,
            PressureLedger.Reading pressure, boolean formed) {
        return new Row(e.id(), SandboxRules.name(e), e.activation(), state, how, date, vote, pressure, formed,
                e.earliest());
    }

    /** the newest meeting-log line in which {@code eventId} was carried by a vote */
    static Vote vote(SaveGame game, String eventId, LivingHistoryData data) {
        Vote best = null;
        for (Map.Entry<String, String> kv : game.getMeetingLog().entrySet()) {
            String[] k = kv.getKey().split(" ");
            if (k.length != 2) {
                continue;
            }
            LocalDate d;
            try {
                d = LocalDate.parse(k[0]);
            } catch (DateTimeParseException ex) {
                continue;
            }
            for (Minutes.Entry m : Minutes.parse(kv.getValue())) {
                if (m.eventId().equals(eventId) && Meetings.PASSED.equals(m.outcome())
                        && (best == null || !d.isBefore(best.meeting()))) {
                    LivingHistoryData.Body b = data.body(k[1]);
                    best = new Vote(k[1], b == null ? k[1] : b.name(), d, m.forWeight(), m.cast() - m.forWeight(),
                            m.narrowly());
                }
            }
        }
        return best;
    }

    private static String fmt(double w) {
        return w == Math.rint(w) ? String.valueOf((long) w) : String.format(Locale.ROOT, "%.1f", w);
    }
}
