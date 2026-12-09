package com.rndmodgames.futtoboru.engine.tactics;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;

/**
 * TAC-01 (Tactics Core): the period option catalogue, {@code gamedata/core/tactics/options.json}. One catalogue for
 * every match engine (producer C14): groups, settings of 2-4 notched steps in period words, and per step its text keys
 * (label, what it does, its counter), source, era gate and one effect block per engine ({@code instant}: attack and
 * defence multipliers, a variance, conditional factors; {@code ecs}: named knob deltas and allowed plans), plus the
 * place notes and the counter table. {@link TacticCompiler} turns a {@code Tactic} into a {@link TacticEffect} from it.
 *
 * <p>Every setting's default step is today's behaviour (neutral), so a tactic that chooses nothing plays as before
 * TAC-01. {@code tools/data/validate.py} checks the same rules ({@code check_tactics_options}). Immutable.
 */
public final class TacticCatalogue {

    public static final String RESOURCE = "gamedata/core/tactics/options.json";

    /** The instant conditions a step may carry factors for. */
    public static final String MUD = "mud", FROST = "frost", WIND = "wind", SECOND_HALF = "secondHalf";
    /** TAC66-04: the second half's factors of a side that led at the interval (read by the instant engine only). */
    public static final String AHEAD = "ahead";
    public static final List<String> CONDITIONS = List.of(MUD, FROST, WIND, SECOND_HALF, AHEAD);

    /** The setting that holds the shape (its steps name a {@link TeamShape}). */
    public static final String SHAPE = "shape";

    /** Attack and defence multipliers. */
    public record Factors(double attack, double defence) {
        public static final Factors NEUTRAL = new Factors(1.0, 1.0);

        public boolean neutral() {
            return attack == 1.0 && defence == 1.0;
        }
    }

    /** A step's instant-engine block: multipliers, the form-range widening and factors by condition. */
    public record Instant(double attack, double defence, double variance, Map<String, Factors> conditions) {
        public Instant {
            conditions = Collections.unmodifiableMap(new TreeMap<>(conditions));
        }
    }

    /** A step's ECS block: knob deltas by name and the planned moves it allows (null: unchanged). */
    public record Ecs(Map<String, Double> knobs, List<String> plans) {
        public Ecs {
            knobs = Collections.unmodifiableMap(new TreeMap<>(knobs));
            plans = plans == null ? null : List.copyOf(plans);
        }
    }

    /** Where an option comes from: H primary, M good secondary, L single or inferred; and the reference. */
    public record Source(String tag, String ref) {
    }

    /** One notched step of a setting. */
    public record Step(String setting, String id, String labelKey, String doesKey, String counterKey, Source source,
            Integer fromSeason, Integer untilSeason, TeamShape shape, ClubStyle legacyStyle,
            TeamInstruction instruction, Instant instant, Ecs ecs, String eraFrom, String eraUntil, String gateKey,
            boolean needsEngine, Map<String, Integer> countryFrom, Step backFour) {

        public Step {
            countryFrom = countryFrom == null ? Map.of() : Collections.unmodifiableMap(new TreeMap<>(countryFrom));
        }

        /** A step with no back-four form (TAC66-07). */
        public Step(String setting, String id, String labelKey, String doesKey, String counterKey, Source source,
                Integer fromSeason, Integer untilSeason, TeamShape shape, ClubStyle legacyStyle,
                TeamInstruction instruction, Instant instant, Ecs ecs, String eraFrom, String eraUntil, String gateKey,
                boolean needsEngine, Map<String, Integer> countryFrom) {
            this(setting, id, labelKey, doesKey, counterKey, source, fromSeason, untilSeason, shape, legacyStyle,
                    instruction, instant, ecs, eraFrom, eraUntil, gateKey, needsEngine, countryFrom, null);
        }

        /** "setting:step", the form the counter table and the ordinal map use. */
        public String ref() {
            return setting + ":" + id;
        }

        /** True when the laws of the season starting in {@code seasonStart} allow it (no gate: always). */
        public boolean allowedIn(int seasonStart) {
            return allowedIn(seasonStart, null);
        }

        /**
         * TAC65-03: as {@link #allowedIn(int)} in {@code country} (a country data id; null: unknown, the general
         * {@link #fromSeason} applies), whose own first season in {@code countryFrom} replaces the general one.
         */
        public boolean allowedIn(int seasonStart, String country) {
            return TacticEra.allowedIn(this, seasonStart, country); // TAC66-03: eraFrom/eraUntil read from the career's era
        }

        /** TAC65-03: the first season in {@code country}: its {@code countryFrom} entry, else {@link #fromSeason}. */
        public Integer fromSeason(String country) {
            Integer own = country == null ? null : countryFrom.get(country);
            return own != null ? own : fromSeason;
        }

        /** TAC-13: true when the step has an era gate (a first or last season). */
        public boolean eraGated() {
            return fromSeason != null || untilSeason != null || !countryFrom.isEmpty();
        }
    }

    /**
     * One setting: its steps in catalogue order and the default; {@code fromSeason} (TAC65-11, null: always) is the
     * first season the sheet shows it (the full-backs' overlap, 1958).
     */
    public record Setting(String id, String group, String labelKey, String defaultId, List<Step> steps,
            Integer fromSeason) {
        public Setting {
            steps = List.copyOf(steps);
        }

        public Setting(String id, String group, String labelKey, String defaultId, List<Step> steps) {
            this(id, group, labelKey, defaultId, steps, null);
        }

        /** @return the step with this id, or null */
        public Step step(String stepId) {
            for (Step s : steps) {
                if (s.id().equals(stepId)) {
                    return s;
                }
            }
            return null;
        }

        public Step defaultStep() {
            return step(defaultId);
        }
    }

    public record Group(String id, String labelKey) {
    }

    /** A note for one kind of place (outside right: "middle early"): a small ECS bias for that man. */
    public record PlaceNote(String id, List<Position> positions, String labelKey, String doesKey, Source source,
            Map<String, Double> knobs) {
        public PlaceNote {
            positions = List.copyOf(positions);
            knobs = Collections.unmodifiableMap(new TreeMap<>(knobs));
        }
    }

    /**
     * TAC-08 (producer C5/C6): what familiarity and cohesion do to the instant result. Each reading (0..1) is scored
     * against its neutral point: below it the score runs 0..-1 (at 0), above it 0..+1 (at 1). A side's attack moves by
     * the familiarity score and the forwards' cohesion score (times {@code combinationWeight} when the passing game is
     * combination or long-and-short, {@code otherPassingWeight} otherwise), its defence by the familiarity score and the
     * backs' and half-backs' cohesion score (times {@code combinedWeight} with combined marking,
     * {@code independentWeight} otherwise): {@code loss*} per unit of a negative score, {@code lift*} per unit of a
     * positive one; each multiplier is kept within {@code [1 - cap, 1 + liftCap]} (C6: about 6% of team strength, a
     * settled side gains only a little). Variance: {@code varianceLoss} per unit of the mean negative score widens the
     * form range, {@code varianceLift} per unit of the mean positive score narrows it (C5: an unsettled side is less
     * predictable). At the neutral points everything is exactly neutral. {@code reportBelow}: a score under minus this
     * gets a line in the match report. Placeholders (D30).
     */
    public record Understanding(double neutralFamiliarity, double neutralCohesion, double lossFamiliarity,
            double lossCohesion, double liftFamiliarity, double liftCohesion, double cap, double liftCap,
            double varianceLoss, double varianceLift, double combinationWeight, double otherPassingWeight,
            double combinedWeight, double independentWeight, double reportBelow) {

        /** No effect at all (a catalogue without an {@code understanding} block). */
        public static final Understanding NONE = new Understanding(0.6, 0.6, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1);

        /** The score of a reading against its neutral point: -1 at 0, 0 at the point, +1 at 1. */
        public static double score(double reading, double neutral) {
            if (reading == neutral) {
                return 0.0;
            }
            return reading < neutral ? (neutral <= 0 ? 0 : (reading - neutral) / neutral)
                    : (neutral >= 1 ? 0 : (reading - neutral) / (1 - neutral));
        }
    }

    /** A side playing {@code side} against an opponent playing {@code opponent} gets these factors. */
    public record Counter(String id, String side, String opponent, Factors factors) {
    }

    private final double instantCap;
    private final List<String> knobs;
    private final List<Group> groups;
    private final Map<String, Setting> settings;
    private final Map<String, PlaceNote> notes;
    private final List<Counter> counters;
    private final Understanding understanding;

    private TacticCatalogue(double instantCap, List<String> knobs, List<Group> groups, Map<String, Setting> settings,
            Map<String, PlaceNote> notes, List<Counter> counters, Understanding understanding) {
        this.instantCap = instantCap;
        this.understanding = understanding != null ? understanding : Understanding.NONE;
        this.knobs = List.copyOf(knobs);
        this.groups = List.copyOf(groups);
        this.settings = Collections.unmodifiableMap(new LinkedHashMap<>(settings));
        this.notes = Collections.unmodifiableMap(new LinkedHashMap<>(notes));
        this.counters = List.copyOf(counters);
    }

    /** The core pack's catalogue, read once on first use (class holder: no mutable static state). */
    private static final class Default {
        static final TacticCatalogue CATALOGUE = load();

        private static TacticCatalogue load() {
            String json = readResource(RESOURCE);
            if (json == null) {
                throw new IllegalStateException(RESOURCE + " is missing");
            }
            return parse(json, TacticTimeline.loadDefault());
        }
    }

    /** The catalogue of the core pack (read once). */
    public static TacticCatalogue loadDefault() {
        return Default.CATALOGUE;
    }

    /** Most an instant attack or defence multiplier may move from 1 once all steps are multiplied. */
    public double instantCap() {
        return instantCap;
    }

    /** TAC-08: the familiarity and cohesion effect numbers ({@link Understanding#NONE} when the block is absent). */
    public Understanding understanding() {
        return understanding;
    }

    /** The ECS knob names a step may move. */
    public List<String> knobs() {
        return knobs;
    }

    public List<Group> groups() {
        return groups;
    }

    /** The settings in catalogue order. */
    public List<Setting> settings() {
        return new ArrayList<>(settings.values());
    }

    /** @return the setting with this id, or null */
    public Setting setting(String id) {
        return settings.get(id);
    }

    /** @return the step {@code stepId} of setting {@code settingId}, or null */
    public Step step(String settingId, String stepId) {
        Setting s = settings.get(settingId);
        return s == null ? null : s.step(stepId);
    }

    /** @return the step for "setting:step", or null */
    public Step step(String ref) {
        int colon = ref == null ? -1 : ref.indexOf(':');
        return colon < 0 ? null : step(ref.substring(0, colon), ref.substring(colon + 1));
    }

    /** @return the shape setting's step for {@code shape}, or null when the catalogue has none */
    public Step shapeStep(TeamShape shape) {
        Setting s = settings.get(SHAPE);
        if (s != null) {
            for (Step st : s.steps()) {
                if (st.shape() == shape) {
                    return st;
                }
            }
        }
        return null;
    }

    public List<PlaceNote> placeNotes() {
        return new ArrayList<>(notes.values());
    }

    /** @return the place note with this id, or null */
    public PlaceNote placeNote(String id) {
        return notes.get(id);
    }

    public List<Counter> counters() {
        return counters;
    }

    // ------------------------------------------------------------------------------------------------ parsing

    /** A catalogue from the text of an {@code options.json}. Throws on anything the compiler cannot run with. */
    public static TacticCatalogue parse(String json) {
        return parse(json, TacticTimeline.EMPTY);
    }

    /** TAC66-20: {@link #parse(String)} with the shape rows of a {@link TacticTimeline} laid over each step's {@code countryFrom}. */
    static TacticCatalogue parse(String json, TacticTimeline timeline) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject() || root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("tactics/options.json: version must be 1");
        }
        double cap = root.getDouble("instantCap", 0.08);
        List<String> knobs = new ArrayList<>();
        for (JsonValue k = child(root, "knobs"); k != null; k = k.next) {
            knobs.add(k.asString());
        }
        List<Group> groups = new ArrayList<>();
        for (JsonValue g = child(root, "groups"); g != null; g = g.next) {
            groups.add(new Group(g.getString("id"), g.getString("labelKey")));
        }
        Map<String, Setting> settings = new LinkedHashMap<>();
        for (JsonValue s = child(root, "settings"); s != null; s = s.next) {
            String sid = s.getString("id");
            List<Step> steps = new ArrayList<>();
            for (JsonValue p = child(s, "steps"); p != null; p = p.next) {
                steps.add(step(sid, p, knobs, timeline));
            }
            Setting setting = new Setting(sid, s.getString("group"), s.getString("labelKey"), s.getString("default"),
                    steps, s.has("fromSeason") && !s.get("fromSeason").isNull() ? s.getInt("fromSeason") : null);
            if (setting.defaultStep() == null) {
                throw new IllegalArgumentException("tactics/options.json: " + sid + ": default is not a step");
            }
            settings.put(sid, setting);
        }
        if (!settings.containsKey(SHAPE) || !settings.containsKey("passing")) {
            throw new IllegalArgumentException("tactics/options.json: the shape and passing settings are required");
        }
        Map<String, PlaceNote> notes = new LinkedHashMap<>();
        for (JsonValue n = child(root, "placeNotes"); n != null; n = n.next) {
            List<Position> positions = new ArrayList<>();
            for (JsonValue p = child(n, "positions"); p != null; p = p.next) {
                positions.add(Position.valueOf(p.asString()));
            }
            JsonValue ecs = n.get("ecs");
            notes.put(n.getString("id"), new PlaceNote(n.getString("id"), positions, n.getString("labelKey"),
                    n.getString("doesKey"), source(n), knobs(ecs, knobs, n.getString("id"))));
        }
        List<Counter> counters = new ArrayList<>();
        for (JsonValue c = child(root, "counters"); c != null; c = c.next) {
            counters.add(new Counter(c.getString("id"), c.getString("side"), c.getString("opponent"),
                    new Factors(c.getDouble("attack", 1.0), c.getDouble("defence", 1.0))));
        }
        TacticCatalogue out = new TacticCatalogue(cap, knobs, groups, settings, notes, counters,
                understanding(root.get("understanding")));
        for (Counter c : counters) {
            if (out.step(c.side()) == null || out.step(c.opponent()) == null) {
                throw new IllegalArgumentException("tactics/options.json: counter " + c.id() + " names an unknown step");
            }
        }
        return out;
    }

    /** TAC-08: the {@code understanding} block (absent: no effect). */
    private static Understanding understanding(JsonValue u) {
        if (u == null) {
            return Understanding.NONE;
        }
        Understanding d = Understanding.NONE;
        return new Understanding(u.getDouble("neutralFamiliarity", d.neutralFamiliarity()),
                u.getDouble("neutralCohesion", d.neutralCohesion()), u.getDouble("lossFamiliarity", 0),
                u.getDouble("lossCohesion", 0), u.getDouble("liftFamiliarity", 0), u.getDouble("liftCohesion", 0),
                u.getDouble("cap", 0), u.getDouble("liftCap", 0), u.getDouble("varianceLoss", 0),
                u.getDouble("varianceLift", 0), u.getDouble("combinationWeight", 1),
                u.getDouble("otherPassingWeight", 1), u.getDouble("combinedWeight", 1),
                u.getDouble("independentWeight", 1), u.getDouble("reportBelow", 1));
    }

    private static Step step(String setting, JsonValue p, List<String> knobs, TacticTimeline timeline) {
        return step(setting, p, knobs, null, timeline);
    }

    /**
     * One step; {@code base} non-null parses the {@code backFour} form of that step (TAC66-07): its own gate, instant
     * and ECS blocks, the base step's ids and words. {@code timeline} (TAC66-20) overlays the dated shape countries.
     */
    private static Step step(String setting, JsonValue p, List<String> knobs, Step base, TacticTimeline timeline) {
        String id = base != null ? base.id() : p.getString("id");
        JsonValue inst = p.get("instant");
        if (inst == null || p.get("ecs") == null) {
            throw new IllegalArgumentException("tactics/options.json: " + setting + ":" + id + " needs instant and ecs");
        }
        Map<String, Factors> conditions = new TreeMap<>();
        for (JsonValue c = child(inst, "conditions"); c != null; c = c.next) {
            if (!CONDITIONS.contains(c.name)) {
                throw new IllegalArgumentException("tactics/options.json: unknown condition " + c.name);
            }
            conditions.put(c.name, new Factors(c.getDouble("attack", 1.0), c.getDouble("defence", 1.0)));
        }
        Instant instant = new Instant(inst.getDouble("attack", 1.0), inst.getDouble("defence", 1.0),
                inst.getDouble("variance", 0.0), conditions);
        JsonValue ecs = p.get("ecs");
        List<String> plans = null;
        if (ecs.has("plans")) {
            plans = new ArrayList<>();
            for (JsonValue x = child(ecs, "plans"); x != null; x = x.next) {
                plans.add(x.asString());
            }
        }
        String shape = p.getString("shape", null);
        String style = p.getString("legacyStyle", null);
        String instruction = p.getString("instruction", null);
        Step own = new Step(setting, id, base != null ? base.labelKey() : p.getString("labelKey"),
                base != null ? base.doesKey() : p.getString("doesKey"),
                base != null ? base.counterKey() : p.getString("counterKey"),
                source(p), p.has("fromSeason") && !p.get("fromSeason").isNull() ? p.getInt("fromSeason") : null,
                p.has("untilSeason") && !p.get("untilSeason").isNull() ? p.getInt("untilSeason") : null,
                shape != null ? TeamShape.valueOf(shape) : null, style != null ? ClubStyle.valueOf(style) : null,
                instruction != null ? TeamInstruction.valueOf(instruction) : null, instant,
                new Ecs(knobs(ecs, knobs, setting + ":" + id), plans), p.getString("eraFrom", null),
                p.getString("eraUntil", null), p.getString("gateKey", base != null ? base.gateKey() : null),
                p.getBoolean("needsEngine", false),
                SHAPE.equals(setting) && timeline != null ? timeline.overlay("shape", id, countryFrom(p)) : countryFrom(p));
        JsonValue four = base == null ? p.get("backFour") : null;
        if (four == null) {
            return own;
        }
        // TAC66-07: the step's second meaning for a back four, gated by its own dated law
        Step variant = step(setting, four, knobs, own, timeline);
        return new Step(own.setting(), own.id(), own.labelKey(), own.doesKey(), own.counterKey(), own.source(),
                own.fromSeason(), own.untilSeason(), own.shape(), own.legacyStyle(), own.instruction(), own.instant(),
                own.ecs(), own.eraFrom(), own.eraUntil(), own.gateKey(), own.needsEngine(), own.countryFrom(),
                variant);
    }

    /** TAC65-03: a step's {@code countryFrom} (country data id to its first season start year), empty when absent. */
    private static Map<String, Integer> countryFrom(JsonValue p) {
        Map<String, Integer> out = new TreeMap<>();
        JsonValue c = p.get("countryFrom");
        for (JsonValue e = c == null ? null : c.child; e != null; e = e.next) {
            out.put(e.name, e.asInt());
        }
        return out;
    }

    private static Map<String, Double> knobs(JsonValue ecs, List<String> known, String where) {
        Map<String, Double> out = new TreeMap<>();
        for (JsonValue k = ecs == null ? null : child(ecs, "knobs"); k != null; k = k.next) {
            if (!known.contains(k.name)) {
                throw new IllegalArgumentException("tactics/options.json: " + where + ": unknown knob " + k.name);
            }
            out.put(k.name, k.asDouble());
        }
        return out;
    }

    private static Source source(JsonValue v) {
        JsonValue s = v.get("source");
        return s == null ? null : new Source(s.getString("tag", null), s.getString("ref", null));
    }

    private static JsonValue child(JsonValue v, String field) {
        JsonValue list = v == null ? null : v.get(field);
        return list == null ? null : list.child;
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = TacticCatalogue.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
