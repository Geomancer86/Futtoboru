package com.rndmodgames.futtoboru.engine.training;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * G-09: the training data of {@code gamedata/core/training/} (sessions, intensities, era plans, special weeks away,
 * scalar rules). Without loaded game data the code defaults below are used: the same numbers as the shipped files
 * (all {@code estimate} or {@code placeholder}, D30 A3).
 */
public final class TrainingRules {

    public static final String PHYSICAL = "physical";
    public static final String TECHNICAL = "technical";
    public static final String REST = "rest";
    public static final String REST_DAY = "rest";

    /** One session kind. */
    public record Activity(String id, String group, List<String> attributes, double condition, double injury) {
    }

    /** One intensity. */
    /**
     * @param drain FIX-HARDWEEK: multiplies the daily condition drain of a session, apart from {@code injury} (the
     *              injury chance and the fatigue strain), so a hard week can tire men without the injury cliff
     */
    public record Intensity(String id, double trainedShare, double up, double down, double condition,
            double injury, double drain) {
        /** An intensity whose drain follows its injury multiplier (as before FIX-HARDWEEK). */
        public Intensity(String id, double trainedShare, double up, double down, double condition, double injury) {
            this(id, trainedShare, up, down, condition, injury, injury);
        }
    }

    /** An era's default week (Monday to Saturday). */
    public record Plan(String id, int from, Integer until, List<String> days, String intensity, boolean cupWeek) {
        boolean covers(int year) {
            return year >= from && (until == null || year <= until);
        }
    }

    /** A special week away before a cup tie. */
    public record Week(String id, String example, int days, List<String> activities, String intensity,
            int costPence, double condition, double injury) {
    }

    /** TR-2t: a plan template the player presses (a week in one go) and AI clubs pick by date. */
    public record Template(String id, List<String> days, String intensity, Integer aiFromMonth, Integer aiUntilMonth) {
        /** @return true when the AI's date rule picks this template in that month (1..12) */
        public boolean aiMonth(int month) {
            return aiFromMonth != null && aiUntilMonth != null && month >= aiFromMonth && month <= aiUntilMonth;
        }
    }

    public static final TrainingRules DEFAULTS = defaults();

    private static GameData cachedFor;
    private static TrainingRules cached;

    private final Map<String, Activity> activities;
    private final Map<String, Intensity> intensities;
    private final List<Plan> plans;
    private final Map<String, Week> weeks;
    private final Map<String, Template> templates;
    private final Map<String, Double> values;

    TrainingRules(Map<String, Activity> activities, Map<String, Intensity> intensities, List<Plan> plans,
            Map<String, Week> weeks, Map<String, Template> templates, Map<String, Double> values) {
        this.templates = Collections.unmodifiableMap(templates);
        this.activities = Collections.unmodifiableMap(activities);
        this.intensities = Collections.unmodifiableMap(intensities);
        this.plans = Collections.unmodifiableList(plans);
        this.weeks = Collections.unmodifiableMap(weeks);
        this.values = Collections.unmodifiableMap(values);
    }

    private static TrainingRules defaults() {
        Map<String, Activity> a = new LinkedHashMap<>();
        a.put("walking", new Activity("walking", PHYSICAL, List.of("stamina", "endurance"), 8, 0.0005));
        a.put("sprints", new Activity("sprints", PHYSICAL, List.of("speed", "acceleration"), 6, 0.003));
        a.put("skipping", new Activity("skipping", PHYSICAL, List.of("dexterity", "jumping", "stamina"), 5, 0.001));
        a.put("ball-practice", new Activity("ball-practice", TECHNICAL,
                List.of("passing", "dribbling", "kicking", "trickShots", "oneTwos", "heading"), 4, 0.002));
        a.put("practice-combination", new Activity("practice-combination", TECHNICAL, // TAC-06
                List.of("passing", "oneTwos"), 4, 0.0025));
        a.put(REST_DAY, new Activity(REST_DAY, REST, List.of(), 40, 0));
        Map<String, Intensity> i = new LinkedHashMap<>();
        i.put("light", new Intensity("light", 0.35, 0.36, 0.30, 0.7, 0.5));
        i.put("normal", new Intensity("normal", 0.5, 0.38, 0.30, 1.0, 1.0));
        i.put("hard", new Intensity("hard", 0.65, 0.40, 0.30, 1.3, 1.3, 2.0));
        List<Plan> p = List.of(new Plan("era-1880s", 1880, 1914,
                List.of(REST_DAY, "walking", "sprints", "ball-practice", "skipping", REST_DAY), "normal", true));
        Map<String, Week> w = new LinkedHashMap<>();
        w.put("country-retreat", new Week("country-retreat", "Aston Villa at Holt Fleet, 1887", 6,
                List.of("walking", "sprints", "ball-practice"), "hard", 2880, 18, 0.01));
        w.put("seaside", new Week("seaside", "Liverpool at St Anne's, 1899", 6, List.of("walking", "sprints", REST_DAY),
                "normal", 3600, 22, 0.008));
        Map<String, Template> t = new LinkedHashMap<>();
        t.put("era-week", new Template("era-week", p.get(0).days(), "normal", null, null));
        t.put("cup-week", new Template("cup-week",
                List.of("walking", "sprints", "ball-practice", "sprints", REST_DAY, REST_DAY), "hard", null, null));
        t.put("recovery", new Template("recovery",
                List.of("walking", REST_DAY, "walking", REST_DAY, "skipping", REST_DAY), "light", null, null));
        t.put("pre-season", new Template("pre-season",
                List.of("walking", "sprints", "walking", "ball-practice", "sprints", "skipping"), "hard", 7, 8));
        Map<String, Double> v = new LinkedHashMap<>();
        v.put("condition-start", 80.0);
        v.put("condition-decay", 0.5);
        v.put("condition-match", 4.0);
        v.put("condition-session-drain", 3.5);
        v.put("condition-pivot", 70.0);
        v.put("condition-result-weight", 0.1);
        v.put("trainer-scale-min", 0.75);
        v.put("trainer-scale-max", 1.25);
        v.put("no-trainer-scale", 0.6);
        v.put("trainer-recovery-cut", 0.15);
        v.put("injury-min-days", 2.0);
        v.put("injury-max-days", 10.0);
        v.put("week-window-days", 14.0);
        v.put("ai-week-chance", 0.4);
        v.put("ai-week-balance", 4.0);
        v.put("history-weeks", 8.0);
        return new TrainingRules(a, i, new ArrayList<>(p), w, t, v);
    }

    /**
     * RF-02: the rules of that database's game data (code defaults without a database or data). Callers pass the
     * database they were given ({@link TrainingContext#database()}, {@code GameSession.database()}); this package
     * never looks it up statically.
     */
    public static synchronized TrainingRules of(DatabaseLoader database) {
        GameData data = database != null ? database.getGameData() : null;
        if (data == null) {
            return DEFAULTS;
        }
        if (data != cachedFor) {
            cached = from(data);
            cachedFor = data;
        }
        return cached;
    }

    /** The data's records over the defaults (a kind with no records keeps the defaults). */
    public static TrainingRules from(GameData data) {
        Map<String, Activity> a = new LinkedHashMap<>();
        for (DataRecord r : data.all(GameData.TRAINING_ACTIVITY)) {
            a.put(r.id(), new Activity(r.id(), r.str("group"), r.strs("attributes"), num(r, "condition", 0),
                    num(r, "injury", 0)));
        }
        Map<String, Intensity> i = new LinkedHashMap<>();
        for (DataRecord r : data.all(GameData.TRAINING_INTENSITY)) {
            i.put(r.id(), new Intensity(r.id(), num(r, "trainedShare", 0), num(r, "up", 0), num(r, "down", 0),
                    num(r, "condition", 1), num(r, "injury", 1),
                    num(r, "drain", num(r, "injury", 1))));
        }
        List<Plan> p = new ArrayList<>();
        for (DataRecord r : data.all(GameData.TRAINING_PLAN)) {
            List<String> days = new ArrayList<>();
            for (String d : new String[] { "monday", "tuesday", "wednesday", "thursday", "friday", "saturday" }) {
                days.add(r.ref(d) != null ? r.ref(d) : REST_DAY);
            }
            p.add(new Plan(r.id(), r.integer("from"), r.integer("until"), days, r.ref("intensity"),
                    Boolean.TRUE.equals(r.bool("cupWeek", false))));
        }
        Map<String, Week> w = new LinkedHashMap<>();
        for (DataRecord r : data.all(GameData.TRAINING_WEEK)) {
            w.put(r.id(), new Week(r.id(), r.str("example"), r.integer("days"), r.refs("activities"),
                    r.ref("intensity"), r.integer("costPence"), num(r, "condition", 0), num(r, "injury", 0)));
        }
        Map<String, Template> t = new LinkedHashMap<>();
        for (DataRecord r : data.all(GameData.TRAINING_TEMPLATE)) {
            List<String> days = new ArrayList<>();
            for (String d : new String[] { "monday", "tuesday", "wednesday", "thursday", "friday", "saturday" }) {
                days.add(r.ref(d) != null ? r.ref(d) : REST_DAY);
            }
            t.put(r.id(), new Template(r.id(), days, r.ref("intensity"),
                    r.has("aiFromMonth") ? r.integer("aiFromMonth") : null,
                    r.has("aiUntilMonth") ? r.integer("aiUntilMonth") : null));
        }
        Map<String, Double> v = new LinkedHashMap<>(DEFAULTS.values);
        for (DataRecord r : data.all(GameData.TRAINING_RULE)) {
            v.put(r.id(), num(r, "value", 0));
        }
        return new TrainingRules(a.isEmpty() ? DEFAULTS.activities : a, i.isEmpty() ? DEFAULTS.intensities : i,
                p.isEmpty() ? DEFAULTS.plans : p, w.isEmpty() ? DEFAULTS.weeks : w,
                t.isEmpty() ? DEFAULTS.templates : t, v);
    }

    /** The defaults with these rule values replaced (tests, tuning). */
    public TrainingRules withValue(String id, double value) {
        Map<String, Double> v = new LinkedHashMap<>(values);
        v.put(id, value);
        return new TrainingRules(activities, intensities, plans, weeks, templates, v);
    }

    private static double num(DataRecord r, String field, double def) {
        BigDecimal v = r.has(field) ? r.decimal(field) : null;
        return v != null ? v.doubleValue() : def;
    }

    public Activity activity(String id) {
        Activity a = id != null ? activities.get(id) : null;
        return a != null ? a : activities.get(REST_DAY);
    }

    /** @return the session kinds in data order */
    public List<Activity> activities() {
        return new ArrayList<>(activities.values());
    }

    public Intensity intensity(String id) {
        Intensity i = id != null ? intensities.get(id) : null;
        return i != null ? i : intensities.getOrDefault("normal", intensities.values().iterator().next());
    }

    public List<Intensity> intensities() {
        return new ArrayList<>(intensities.values());
    }

    /** @return the era plan of that year (the nearest one before it, else the first) */
    public Plan planFor(int year) {
        Plan best = null;
        for (Plan p : plans) {
            if (p.covers(year)) {
                return p;
            }
            if (p.from() <= year && (best == null || p.from() > best.from())) {
                best = p;
            }
        }
        return best != null ? best : plans.get(0);
    }

    public Week week(String id) {
        return id != null ? weeks.get(id) : null;
    }

    public List<Week> weeks() {
        return new ArrayList<>(weeks.values());
    }

    public Template template(String id) {
        return id != null ? templates.get(id) : null;
    }

    /** @return the plan templates in data order (era week, cup week, recovery, pre-season) */
    public List<Template> templates() {
        return new ArrayList<>(templates.values());
    }

    public double value(String id) {
        Double v = values.get(id);
        return v != null ? v : 0;
    }
}
