package com.rndmodgames.futtoboru.system.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * The era events (H-06, ERA_EVENTS_PROPOSAL.md, D30): the 1888-89 baseline of every rules / ball / kit / league
 * parameter plus the dated events that change them. {@link #at(LocalDate)} resolves all parameters for a date: start
 * from the baseline and apply, in date order, every event whose {@code effective} date has passed. The match engine
 * and the league read only the {@link Resolved} profile, never the events. Pure: no game state, no libGDX
 * application needed. The data is checked strictly by {@code tools/data/validate.py}; this class only refuses what it
 * cannot resolve (unknown parameter, wrong type).
 * <p>
 * Parameters are named {@code group.name} ({@code rules.offsideOpponents}, {@code ball.massMinG}, {@code
 * kit.numbers}, {@code league.maxWagePerWeek}). Numbers are held as doubles, flags as booleans, enums as text.
 * <p>
 * Events dated on or before the baseline date are already part of the baseline and are skipped (they stay in
 * {@link #events()} for history screens). An {@code adoption} (equipment that spreads over several seasons) moves the
 * value linearly from its {@code from} (default: the value before the event) to the result of the effect over N
 * seasons of 365.25 days after the effective date.
 */
public final class EraProfile {

    /** The default location of the files on the classpath. */
    public static final String RESOURCE_ROOT = "gamedata/core/era/";

    public enum Op {
        SET, SCALE, ADD
    }

    /** One change of one parameter. {@code adoptionSeasons == 0}: instant. */
    public record Effect(String param, Op op, Object value, int adoptionSeasons, Double adoptionFrom) {
    }

    /**
     * A dated era event. {@code countries} / {@code competitions} empty: everywhere.
     */
    public record Event(String id, String kind, String authority, LocalDate announced, LocalDate effective,
            List<String> countries, List<String> competitions, List<Effect> effects, String messageKey,
            List<String> requires, List<String> messageArgs, String priority, boolean mandatory, boolean newsOnly,
            String confidence, List<String> sources, String activation, LocalDate earliest, String pressure,
            boolean coded, String affordability, String power, List<ClubOp> clubOps, boolean silent) {

        /**
         * An event that is announced (every event before DC-06w2); {@code silent} (message {@code silent: true}) marks
         * a row read by the engine only (a placeholder era boundary): never an inbox message.
         */
        public Event(String id, String kind, String authority, LocalDate announced, LocalDate effective,
                List<String> countries, List<String> competitions, List<Effect> effects, String messageKey,
                List<String> requires, List<String> messageArgs, String priority, boolean mandatory, boolean newsOnly,
                String confidence, List<String> sources, String activation, LocalDate earliest, String pressure,
                boolean coded, String affordability, String power, List<ClubOp> clubOps) {
            this(id, kind, authority, announced, effective, countries, competitions, effects, messageKey, requires,
                    messageArgs, priority, mandatory, newsOnly, confidence, sources, activation, earliest, pressure,
                    coded, affordability, power, clubOps, false);
        }

        /** An event with no club ops (every event before ER66-08). */
        public Event(String id, String kind, String authority, LocalDate announced, LocalDate effective,
                List<String> countries, List<String> competitions, List<Effect> effects, String messageKey,
                List<String> requires, List<String> messageArgs, String priority, boolean mandatory, boolean newsOnly,
                String confidence, List<String> sources, String activation, LocalDate earliest, String pressure,
                boolean coded, String affordability, String power) {
            this(id, kind, authority, announced, effective, countries, competitions, effects, messageKey, requires,
                    messageArgs, priority, mandatory, newsOnly, confidence, sources, activation, earliest, pressure,
                    coded, affordability, power, List.of());
        }
    }

    /**
     * ER66-08: one change to a club on the event's {@code effective} day (not to a parameter): {@link #DISSOLVED} ends
     * the club (removed from its league, its men freed). {@code rescueLetter} / {@code rescueCostPounds} (placeholder,
     * D30): when the player's own club is the one named, a letter on that day offers a rescue costing at least that.
     */
    public record ClubOp(String op, String club, LocalDate rescueLetter, double rescueCostPounds) {
    }

    /** The club op that ends a club on a date (any club id). */
    public static final String DISSOLVED = "club.dissolved";

    /** The activation classes (WORLD_SETTINGS section 2): Q quality of life, V votable, T technology floor, E event, S sandbox. */
    public static final String ACTIVATION_DEFAULT = "E";

    private static final List<String> ACTIVATIONS = List.of("Q", "V", "T", "E", "S");

    /**
     * ER65-02 (D73, ERA_RULES_1946_1966 2.1): the words the 1946-66 text parameters may hold, in the baseline and in a
     * {@code set} effect ({@code tools/data/validate.py} ERA_WORDS checks the same, and the older words too).
     */
    public static final Map<String, List<String>> WORDS = Map.of(
            "rules.substituteReason", List.of("NONE", "GOALKEEPER_INJURY", "INJURY", "ANY"),
            "rules.substituteBefore", List.of("ANY", "INTERVAL"), // ERA-SUBWIN
            "league.titleTie", List.of("TIEBREAK", "PLAYOFF"),
            "league.relegation", List.of("PLACES", "AVERAGES", "NONE"),
            "league.reelection", List.of("VOTE", "NONE"),
            "tie.decider", List.of("REPLAY", "SHOOTOUT")); // ER66-09

    /** ER65-02: the word problem of one value, or null (a parameter without a word list is checked by type only). */
    static String wordProblem(String param, Object value) {
        List<String> words = WORDS.get(param);
        if (words == null || !(value instanceof String) || words.contains(value)) {
            return null;
        }
        return "`" + param + "` `" + value + "` is not one of " + String.join(", ", words);
    }

    /** The parameters on one date, and the ids of the events that produced them. */
    public static final class Resolved {

        private final LocalDate date;
        private final Map<String, Object> values;
        private final List<String> applied;

        Resolved(LocalDate date, Map<String, Object> values, List<String> applied) {
            this.date = date;
            this.values = values;
            this.applied = applied;
        }

        public LocalDate date() {
            return date;
        }

        public boolean has(String param) {
            return values.containsKey(param);
        }

        public double getDouble(String param) {
            Object v = get(param);
            if (v instanceof Double) {
                return (Double) v;
            }
            throw new IllegalArgumentException("`" + param + "` is not a number: " + v);
        }

        public int getInt(String param) {
            return (int) Math.round(getDouble(param));
        }

        public boolean getBoolean(String param) {
            Object v = get(param);
            if (v instanceof Boolean) {
                return (Boolean) v;
            }
            throw new IllegalArgumentException("`" + param + "` is not true/false: " + v);
        }

        public String getString(String param) {
            Object v = get(param);
            if (v instanceof String) {
                return (String) v;
            }
            throw new IllegalArgumentException("`" + param + "` is not text: " + v);
        }

        /** Every parameter, in baseline order (an unmodifiable copy). */
        public Map<String, Object> asMap() {
            return Collections.unmodifiableMap(values);
        }

        /**
         * CONT-12: a copy with {@code overrides} put over the values (a competition's own rule block, which holds
         * whatever the date's events say) and {@code source} added to the applied ids; this one when nothing is put.
         */
        public Resolved with(Map<String, Object> overrides, String source) {
            if (overrides == null || overrides.isEmpty()) {
                return this;
            }
            Map<String, Object> v = new LinkedHashMap<>(values);
            v.putAll(overrides);
            List<String> a = new ArrayList<>(applied);
            if (source != null) {
                a.add(source);
            }
            return new Resolved(date, v, a);
        }

        /** Ids of the events applied (effective by the date), in the order applied. */
        public List<String> appliedEvents() {
            return Collections.unmodifiableList(applied);
        }

        private Object get(String param) {
            Object v = values.get(param);
            if (v == null) {
                throw new IllegalArgumentException("unknown era parameter `" + param + "`");
            }
            return v;
        }
    }

    private final LocalDate baselineDate;
    private final Map<String, Object> baseline;
    private final List<Event> events;
    /** W-08: the T events whose scheduled date was lifted to their {@code earliest}: id to the date asked for. */
    private final Map<String, LocalDate> clamps;

    private EraProfile(LocalDate baselineDate, Map<String, Object> baseline, List<Event> events) {
        this(baselineDate, baseline, events, Map.of());
    }

    private EraProfile(LocalDate baselineDate, Map<String, Object> baseline, List<Event> events,
            Map<String, LocalDate> clamps) {
        this.baselineDate = baselineDate;
        this.baseline = baseline;
        this.events = events;
        this.clamps = clamps;
    }

    // ------------------------------------------------------------------------------------------------ loading

    /** Reads the shipped core files from the classpath. */
    public static EraProfile loadDefault() {
        String base = readResource(RESOURCE_ROOT + "baseline.json");
        String events = readResource(RESOURCE_ROOT + "events.json");
        if (base == null || events == null) {
            throw new IllegalStateException("era files missing under " + RESOURCE_ROOT);
        }
        return parse(base, List.of(events));
    }

    /**
     * @param baselineJson the text of {@code era/baseline.json}
     * @param eventsJson   the text of every {@code era/events.json} (core first, then mods), each a list of events
     */
    public static EraProfile parse(String baselineJson, List<String> eventsJson) {
        JsonValue b = new JsonReader().parse(baselineJson);
        LocalDate date = LocalDate.parse(b.getString("date"));
        Map<String, Object> values = new LinkedHashMap<>();
        for (JsonValue group = b.get("parameters").child; group != null; group = group.next) {
            for (JsonValue p = group.child; p != null; p = p.next) {
                String param = group.name + "." + p.name;
                Object value = scalar(p);
                String problem = wordProblem(param, value);
                if (problem != null) {
                    throw new IllegalArgumentException("era baseline: " + problem);
                }
                values.put(param, value);
            }
        }
        List<Event> events = new ArrayList<>();
        for (String text : eventsJson) {
            for (JsonValue e = new JsonReader().parse(text).child; e != null; e = e.next) {
                events.add(readEvent(e, values));
            }
        }
        events.sort(Comparator.comparing(Event::effective)); // stable: file order within a day
        return new EraProfile(date, values, Collections.unmodifiableList(events));
    }

    private static Event readEvent(JsonValue e, Map<String, Object> baseline) {
        String id = e.getString("id");
        List<Effect> effects = new ArrayList<>();
        JsonValue list = e.get("effects");
        for (JsonValue f = list == null ? null : list.child; f != null; f = f.next) {
            String param = f.getString("param");
            Object base = baseline.get(param);
            if (base == null) {
                throw new IllegalArgumentException("event `" + id + "`: unknown parameter `" + param + "`");
            }
            Op op = Op.valueOf(f.getString("op").toUpperCase());
            Object value = scalar(f.get("value"));
            boolean ok = op == Op.SET ? base.getClass() == value.getClass()
                    : base instanceof Double && value instanceof Double;
            if (!ok) {
                throw new IllegalArgumentException("event `" + id + "`: value of `" + param + "` has the wrong type");
            }
            String problem = op == Op.SET ? wordProblem(param, value) : null;
            if (problem != null) {
                throw new IllegalArgumentException("event `" + id + "`: " + problem);
            }
            JsonValue ad = f.get("adoption");
            int seasons = ad == null ? 0 : ad.getInt("seasons");
            Double from = ad == null || !ad.has("from") ? null : ad.getDouble("from");
            if (ad != null && !(base instanceof Double)) {
                throw new IllegalArgumentException("event `" + id + "`: adoption needs a number (`" + param + "`)");
            }
            effects.add(new Effect(param, op, value, seasons, from));
        }
        // W-02: optional activation fields, read and kept, read by nothing for play yet (Historical ignores them)
        String activation = e.getString("activation", ACTIVATION_DEFAULT);
        if (!ACTIVATIONS.contains(activation)) {
            throw new IllegalArgumentException(
                    "event `" + id + "`: activation `" + activation + "` is not one of Q, V, T, E, S");
        }
        LocalDate earliest = null;
        if (e.has("earliest") && !e.get("earliest").isNull()) {
            try {
                earliest = LocalDate.parse(e.getString("earliest"));
            } catch (java.time.format.DateTimeParseException ex) {
                throw new IllegalArgumentException("event `" + id + "`: earliest is not a date yyyy-mm-dd", ex);
            }
        }
        String pressure = e.has("pressure") && !e.get("pressure").isNull() ? e.getString("pressure") : null;
        JsonValue scope = e.get("scope");
        return new Event(id, e.getString("kind"), e.getString("authority"), LocalDate.parse(e.getString("announced")),
                LocalDate.parse(e.getString("effective")), strings(scope == null ? null : scope.get("countries")),
                strings(scope == null ? null : scope.get("competitions")), Collections.unmodifiableList(effects),
                e.get("message").getString("key"), strings(e.get("requires")), strings(e.get("message").get("args")),
                e.get("message").getString("priority", "NORMAL"), e.get("message").getBoolean("mandatory", false),
                e.get("message").getBoolean("newsOnly", false),
                e.getString("confidence", null), strings(e.get("sources")), // FILLER-MARK: the source line
                activation, earliest, pressure, e.getBoolean("coded", false),
                e.has("affordability") && !e.get("affordability").isNull() ? e.getString("affordability") : null,
                e.has("power") && !e.get("power").isNull() ? e.getString("power") : null, clubOps(id, e.get("clubOps")),
                e.get("message").getBoolean("silent", false));
    }

    private static List<ClubOp> clubOps(String id, JsonValue list) {
        List<ClubOp> out = new ArrayList<>();
        for (JsonValue o = list == null ? null : list.child; o != null; o = o.next) {
            String op = o.getString("op");
            if (!DISSOLVED.equals(op)) {
                throw new IllegalArgumentException("event `" + id + "`: unknown club op `" + op + "`");
            }
            JsonValue r = o.get("rescue");
            out.add(new ClubOp(op, o.getString("club"), r == null ? null : LocalDate.parse(r.getString("letter")),
                    r == null ? 0 : r.getDouble("cost", 0)));
        }
        return Collections.unmodifiableList(out);
    }

    private static List<String> strings(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue s = list == null ? null : list.child; s != null; s = s.next) {
            out.add(s.asString());
        }
        return Collections.unmodifiableList(out);
    }

    private static Object scalar(JsonValue v) {
        if (v.isBoolean()) {
            return v.asBoolean();
        }
        if (v.isNumber()) {
            return v.asDouble();
        }
        if (v.isString()) {
            return v.asString();
        }
        throw new IllegalArgumentException("era values are numbers, flags or text: " + v);
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = EraProfile.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------------ queries

    /** The date the baseline values hold on (8 September 1888). */
    public LocalDate baselineDate() {
        return baselineDate;
    }

    /** Every event, sorted by effective date (including those before the baseline date). */
    public List<Event> events() {
        return events;
    }

    /** The baseline itself, as the profile on its date (no event applied). */
    public Resolved baseline() {
        return new Resolved(baselineDate, new LinkedHashMap<>(baseline), new ArrayList<>());
    }

    /** The parameters on {@code date}, every event applying everywhere (scopes ignored). */
    public Resolved at(LocalDate date) {
        return at(date, null, null);
    }

    /**
     * The parameters on {@code date} for a country and competition. An event with a scope applies only when its
     * lists contain the given id; a null id means "not filtered by that dimension" (every scoped event applies).
     */
    public Resolved at(LocalDate date, String country, String competition) {
        return resolve(date, country, competition, null, false);
    }

    /**
     * ER65-01 (D73 Q4): the parameters on {@code date} for one match or competition read. An event scoped to
     * countries applies only when they contain {@code country}; a null country (unknown) matches no country-scoped
     * event, never every one. An event scoped to competitions applies when they contain {@code competition} or its
     * scope {@code family} ({@code football-league} reaches the Third Divisions); a null competition is not filtered.
     */
    public Resolved scoped(LocalDate date, String country, String competition, String family) {
        return scoped(date, country, competition, family, null);
    }

    /**
     * FIX-SCOPE65: as {@link #scoped(LocalDate, String, String, String)}; on a country read with no competition, an
     * event scoped to competitions applies only when one of them belongs to {@code country} ({@code competitionCountry}
     * gives a competition's country; null keeps the unfiltered behaviour). England's League substitute rule no longer
     * reaches an Argentine read.
     */
    public Resolved scoped(LocalDate date, String country, String competition, String family,
            java.util.function.Function<String, String> competitionCountry) {
        return resolve(date, country, competition, family, true, competitionCountry);
    }

    /**
     * POL-01: the parameters on {@code date} for a friendly (a match in no competition): the era default for
     * {@code country} (the home club's; null: none). An event scoped to competitions never applies (the League's
     * substitute rule stays out of a friendly); an event scoped to countries applies when it names {@code country}.
     */
    public Resolved friendly(LocalDate date, String country) {
        return resolve(date, country, null, null, true, null, true);
    }

    private Resolved resolve(LocalDate date, String country, String competition, String family,
            boolean strictCountry) {
        return resolve(date, country, competition, family, strictCountry, null);
    }

    private Resolved resolve(LocalDate date, String country, String competition, String family,
            boolean strictCountry, java.util.function.Function<String, String> competitionCountry) {
        return resolve(date, country, competition, family, strictCountry, competitionCountry, false);
    }

    private Resolved resolve(LocalDate date, String country, String competition, String family,
            boolean strictCountry, java.util.function.Function<String, String> competitionCountry,
            boolean friendly) {
        Map<String, Object> values = new LinkedHashMap<>(baseline);
        List<String> applied = new ArrayList<>();
        for (Event e : events) {
            if (e.effective().isAfter(date)) {
                break; // sorted
            }
            if (friendly && !e.competitions().isEmpty()) {
                continue; // POL-01: a competition's own rule never reaches a friendly
            }
            if (!e.effective().isAfter(baselineDate) || !inScope(e, country, competition, family, strictCountry)
                    || !competitionsInCountry(e, country, competition, competitionCountry)) {
                continue; // folded into the baseline, or not for this country / competition
            }
            for (Effect f : e.effects()) {
                apply(values, f, e.effective(), date);
            }
            applied.add(e.id());
        }
        return new Resolved(date, values, applied);
    }

    // ------------------------------------------------------------------------------------- W-03: the game's schedule

    /** {@link #withSchedule(Map, LocalDate)} with no V event held out: only the schedule's own entries apply. */
    public EraProfile withSchedule(Map<String, LocalDate> schedule) {
        return withSchedule(schedule, null);
    }

    /**
     * W-03 (WORLD_SETTINGS section 8): this profile as one game's world has it. An event with a date in
     * {@code schedule} takes effect on that date (its announcement moves by the same number of days); an event mapped
     * to {@code null} is held out (pending: not applied, not announced). With {@code holdVotesAfter} set (Living
     * History, Sandbox: the career's start), every V event without an entry whose sourced date is after it is held
     * out too, until a vote (W-05) or a pick (W-11) gives it a date. Unknown ids are ignored. An empty schedule and a
     * null {@code holdVotesAfter} resolve exactly as this profile (Historical).
     *
     * @param schedule       event id to its date in force, or to null for held out (null map: empty)
     * @param holdVotesAfter V events sourced after this date wait for the schedule; null: none wait
     */
    public EraProfile withSchedule(Map<String, LocalDate> schedule, LocalDate holdVotesAfter) {
        return withSchedule(schedule, holdVotesAfter, false);
    }

    /** W-11: true when some event is class S (sandbox only), hidden from every game that does not schedule it. */
    public boolean hasSandboxEvents() {
        for (Event e : events) {
            if ("S".equals(e.activation())) {
                return true;
            }
        }
        return false;
    }

    /**
     * W-11: {@link #withSchedule(Map, LocalDate)} where the S (sandbox only) events are held out unless the schedule
     * names them, and, with {@code ignoreFloors} (a Sandbox pick), a T event may be scheduled before its
     * {@code earliest} without being lifted to it.
     */
    public EraProfile withSchedule(Map<String, LocalDate> schedule, LocalDate holdVotesAfter, boolean ignoreFloors) {
        Map<String, LocalDate> s = schedule == null ? Map.of() : schedule;
        List<Event> out = new ArrayList<>(events.size());
        Map<String, LocalDate> clamped = new LinkedHashMap<>();
        for (Event e : events) {
            if ("E".equals(e.activation())) {
                out.add(e); // W-08: a dated event (a war) happens on its day in every setting; the schedule cannot move it
                continue;
            }
            if (s.containsKey(e.id())) {
                LocalDate date = s.get(e.id());
                if (date != null) {
                    if (!ignoreFloors && "T".equals(e.activation()) && e.earliest() != null
                            && date.isBefore(e.earliest())) {
                        clamped.put(e.id(), date); // W-08: no invention before its floor
                        date = e.earliest();
                    }
                    out.add(moved(e, date));
                }
                continue; // null: held out
            }
            if ("S".equals(e.activation())) {
                continue; // W-11: a sandbox-only idea is in no game unless its schedule picks it
            }
            if (holdVotesAfter != null && "V".equals(e.activation()) && e.effective().isAfter(holdVotesAfter)) {
                continue; // a votable law not passed yet
            }
            out.add(e);
        }
        out.sort(Comparator.comparing(Event::effective)); // stable: the shipped order within a day
        return new EraProfile(baselineDate, baseline, Collections.unmodifiableList(out),
                Collections.unmodifiableMap(clamped));
    }

    /** W-08: the T events whose scheduled date was lifted to their {@code earliest}, id to the date asked for. */
    public Map<String, LocalDate> clamps() {
        return clamps;
    }

    private static Event moved(Event e, LocalDate effective) {
        if (effective.equals(e.effective())) {
            return e;
        }
        long shift = ChronoUnit.DAYS.between(e.effective(), effective);
        return new Event(e.id(), e.kind(), e.authority(), e.announced().plusDays(shift), effective, e.countries(),
                e.competitions(), e.effects(), e.messageKey(), e.requires(), e.messageArgs(), e.priority(),
                e.mandatory(), e.newsOnly(), e.confidence(), e.sources(), e.activation(), e.earliest(), e.pressure(),
                e.coded(), e.affordability(), e.power(), e.clubOps(), e.silent());
    }

    /** Events announced after {@code after} (exclusive) and up to {@code upTo} (inclusive), in announcement order. */
    public List<Event> announcedBetween(LocalDate after, LocalDate upTo) {
        List<Event> out = new ArrayList<>();
        for (Event e : events) {
            if (e.announced().isAfter(after) && !e.announced().isAfter(upTo)) {
                out.add(e);
            }
        }
        out.sort(Comparator.comparing(Event::announced));
        return out;
    }

    /** FIX-SCOPE65: a country read without a competition takes competition-scoped events of that country only. */
    private static boolean competitionsInCountry(Event e, String country, String competition,
            java.util.function.Function<String, String> competitionCountry) {
        if (competitionCountry == null || competition != null || country == null || e.competitions().isEmpty()) {
            return true;
        }
        for (String c : e.competitions()) {
            if (country.equals(competitionCountry.apply(c))) {
                return true;
            }
        }
        return false;
    }

    private static boolean inScope(Event e, String country, String competition, String family,
            boolean strictCountry) {
        boolean countryOk = e.countries().isEmpty()
                || (country == null ? !strictCountry : e.countries().contains(country));
        return countryOk && (competition == null || e.competitions().isEmpty() || e.competitions().contains(competition)
                || (family != null && e.competitions().contains(family)));
    }

    private static void apply(Map<String, Object> values, Effect f, LocalDate effective, LocalDate date) {
        Object before = values.get(f.param());
        Object target;
        switch (f.op()) {
        case SET:
            target = f.value();
            break;
        case SCALE:
            target = (Double) before * (Double) f.value();
            break;
        default:
            target = (Double) before + (Double) f.value();
            break;
        }
        if (f.adoptionSeasons() > 0) {
            double from = f.adoptionFrom() != null ? f.adoptionFrom() : (Double) before;
            double seasons = ChronoUnit.DAYS.between(effective, date) / 365.25 / f.adoptionSeasons();
            double t = Math.max(0, Math.min(1, seasons));
            target = from + ((Double) target - from) * t;
        }
        values.put(f.param(), target);
    }
}
