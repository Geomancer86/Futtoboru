package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * The brains of the player AI as data (B-06H S1-03 and S1-07, MATCH_AI_HYBRID 3.1 and 4), from
 * {@code gamedata/core/engine/brains.json}: the phase parameter sets (the shape knobs each {@link TeamPhase} plays
 * with) and the brain profiles, one per slot line and club style. Immutable; a number left out falls back to the
 * engine's {@code AiParams} default. Carried by {@code AiParams#brains} so a test can pass its own.
 *
 * <p>Checked here and by {@code tools/data/validate.py}: known phases, knobs, roles, plans and utility keys; numbers
 * in range; every line has exactly one profile for each club style.
 */
public final class BrainProfiles {

    public static final String RESOURCE = "gamedata/core/engine/brains.json";

    /** The shape knobs a phase may set, in this order in {@link #phase}. */
    public static final List<String> KNOBS = List.of("shiftAttack", "shiftDefendBacks", "shiftDefendHalves",
            "shiftDefendForwards", "pushAttackM", "dropDefendM", "spreadCombination", "spreadDribbling", "spreadDefend",
            "lateralPull", "markWeight", "extraChasers", "runStartChance");
    public static final int K_SHIFT_ATTACK = 0, K_SHIFT_BACKS = 1, K_SHIFT_HALVES = 2, K_SHIFT_FORWARDS = 3,
            K_PUSH = 4, K_DROP = 5, K_SPREAD_COMBINATION = 6, K_SPREAD_DRIBBLING = 7, K_SPREAD_DEFEND = 8,
            K_LATERAL = 9, K_MARK_WEIGHT = 10, K_EXTRA_CHASERS = 11, K_RUN_START = 12;
    /** Highest value of each knob (the lowest is 0, extra chasers -2). */
    private static final double[] KNOB_MAX = {1.5, 1.5, 1.5, 1.5, 30, 30, 1.5, 1.5, 1.5, 1, 1, 3, 1};

    private static final String[] LINES = {"GOAL", "BACK", "HALF", "FORWARD"};
    /**
     * The club styles every line needs a profile for ({@code TeamStyle} order). TAC-03: a profile may also name a
     * passing game of the tactics catalogue ("longShort", "longRushes"...): a side playing it uses that profile where
     * one serves its line, else its club style's.
     */
    private static final List<String> BASE_STYLES = List.of("dribbling", "combination");

    /** Nothing set: every phase and every man on the engine defaults. */
    public static final BrainProfiles NONE = new BrainProfiles(emptyPhases(), List.of());

    /** Knob overrides by phase ordinal, NaN = engine default. */
    private final double[][] phases;
    private final List<BrainProfile> profiles;
    /** The style keys: the base styles, then the passing games the profiles name, in file order. */
    private final List<String> styles;
    /** [line][style] -> profile index, -1 none. */
    private final int[][] byLineStyle;
    /** B-08: the marking duties ({@code marking} block), {@link MarkingDuties#NONE} without one. */
    private final MarkingDuties marking;

    BrainProfiles(double[][] phases, List<BrainProfile> profiles) {
        this(phases, profiles, MarkingDuties.NONE);
    }

    BrainProfiles(double[][] phases, List<BrainProfile> profiles, MarkingDuties marking) {
        this.marking = marking;
        this.phases = new double[phases.length][];
        for (int k = 0; k < phases.length; k++) {
            this.phases[k] = phases[k].clone();
        }
        this.profiles = List.copyOf(profiles);
        List<String> keys = new ArrayList<>(BASE_STYLES);
        for (BrainProfile bp : this.profiles) {
            if (bp.styleKey != null && !keys.contains(bp.styleKey)) {
                keys.add(bp.styleKey);
            }
        }
        this.styles = List.copyOf(keys);
        this.byLineStyle = new int[LINES.length][styles.size()];
        for (int[] row : byLineStyle) {
            Arrays.fill(row, -1);
        }
        for (int p = 0; p < this.profiles.size(); p++) {
            BrainProfile bp = this.profiles.get(p);
            int own = bp.styleKey == null ? -1 : styles.indexOf(bp.styleKey);
            for (int l = 0; l < LINES.length; l++) {
                for (int s = 0; s < styles.size(); s++) {
                    // "any" serves the base styles only: a passing game falls back to its side's club style
                    boolean serves = own < 0 ? s < BASE_STYLES.size() : own == s;
                    if (bp.lines[l] && serves) {
                        if (byLineStyle[l][s] >= 0) {
                            throw new IllegalArgumentException("brains.json: two profiles for " + LINES[l] + " "
                                    + styles.get(s) + " (" + this.profiles.get(byLineStyle[l][s]).id + ", " + bp.id
                                    + ")");
                        }
                        byLineStyle[l][s] = p;
                    }
                }
            }
        }
    }

    /** The core pack's brains, read once on first use (class holder: no mutable static state). */
    private static final class Default {
        static final BrainProfiles BRAINS = load();

        private static BrainProfiles load() {
            String json = readResource(RESOURCE);
            return json == null ? NONE : parse(json);
        }
    }

    /** The profiles of the core pack (read once); {@link #NONE} without the file. */
    public static BrainProfiles loadDefault() {
        return Default.BRAINS;
    }

    public List<BrainProfile> profiles() {
        return profiles;
    }

    /** ERA-25: the marking duties of a side with a third back ({@code markingThirdBack} block), NONE without one. */
    private MarkingDuties markingThirdBack = MarkingDuties.NONE;

    /** ERA-25: the marking duties of a side playing a third back ({@link MarkingDuties#NONE} when the file has none). */
    public MarkingDuties markingThirdBack() {
        return markingThirdBack;
    }

    /** TAC65-05: the marking duties of a side in a 1958-70 shape ({@code markingModern} block), NONE without one. */
    private MarkingDuties markingModern = MarkingDuties.NONE;

    /** TAC65-05: the marking duties of a side playing a shape with anchors ({@link MarkingDuties#NONE} without). */
    public MarkingDuties markingModern() {
        return markingModern;
    }

    /** TAC65-06: the marking duties of a catenaccio side ({@code markingSweeper} block), NONE without one. */
    private MarkingDuties markingSweeper = MarkingDuties.NONE;
    /** TAC65-06: the libero's and the stoppers' knobs ({@code markingSweeper} block). */
    private SweeperKnobs sweeper = SweeperKnobs.DEFAULT;

    /** TAC65-06: the marking duties of a side with a libero ({@link MarkingDuties#NONE} without; the libero has none). */
    public MarkingDuties markingSweeper() {
        return markingSweeper;
    }

    /** TAC65-06: how the libero and the stoppers play. */
    public SweeperKnobs sweeper() {
        return sweeper;
    }

    /** TAC66-25: the overlapping full back's pattern ({@code overlap} block). */
    private OverlapKnobs overlap = OverlapKnobs.DEFAULT;

    /** TAC66-25: how the overlapping full back and his cover play. */
    public OverlapKnobs overlap() {
        return overlap;
    }

    /** TAC66-26: fluid interchange ({@code interchange} block). */
    private InterchangeKnobs interchange = InterchangeKnobs.DEFAULT;

    /** TAC66-26: how a side with the interchange setting swaps places. */
    public InterchangeKnobs interchange() {
        return interchange;
    }

    /** B-08: the marking duties of the file ({@link MarkingDuties#NONE} when it has none). */
    public MarkingDuties marking() {
        return marking;
    }

    /** The profile index for a slot line and style index ({@link #styleIndex}), -1 when no profile serves them. */
    public int indexOf(int line, int style) {
        return byLineStyle[line][style];
    }

    /**
     * TAC-03: the profile index for a line of a side playing style index {@code style}, falling back to its club
     * style ({@code TeamStyle} ordinal) where no profile of that passing game serves the line.
     */
    public int indexOf(int line, int style, int clubStyle) {
        int k = byLineStyle[line][style];
        return k >= 0 || style == clubStyle ? k : byLineStyle[line][clubStyle];
    }

    /**
     * TAC-03: the style index of a passing game key (a profile style of the file), else of the club style
     * ({@code TeamStyle} ordinal). Null key: the club style.
     */
    public int styleIndex(String key, int clubStyle) {
        if (key != null) {
            for (int s = BASE_STYLES.size(); s < styles.size(); s++) {
                if (styles.get(s).equals(key)) {
                    return s;
                }
            }
        }
        return clubStyle;
    }

    /** TAC-03: the style keys (the base styles first, then the passing games the profiles name). */
    public List<String> styles() {
        return styles;
    }

    /** The knob value {@code k} of a phase, or {@code fallback} when the file leaves it out. */
    public double knob(TeamPhase phase, int k, double fallback) {
        double v = phases[phase.ordinal()][k];
        return Double.isNaN(v) ? fallback : v;
    }

    /** Brains from the text of a {@code brains.json}. Throws on anything the AI cannot run with. */
    public static BrainProfiles parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        if (root.getInt("version", 0) != 1) {
            throw new IllegalArgumentException("brains.json: version must be 1");
        }
        double[][] phases = emptyPhases();
        JsonValue ph = root.get("phases");
        for (JsonValue v = ph == null ? null : ph.child; v != null; v = v.next) {
            TeamPhase phase = enumOf(TeamPhase.class, v.name, "phase");
            for (JsonValue k = v.child; k != null; k = k.next) {
                int idx = KNOBS.indexOf(k.name);
                if (idx < 0) {
                    throw new IllegalArgumentException("brains.json: phase " + v.name + ": unknown knob " + k.name);
                }
                phases[phase.ordinal()][idx] = range(k, idx == K_EXTRA_CHASERS ? -2 : 0, KNOB_MAX[idx],
                        v.name + "." + k.name);
            }
        }
        List<BrainProfile> list = new ArrayList<>();
        JsonValue pr = root.get("profiles");
        for (JsonValue v = pr == null ? null : pr.child; v != null; v = v.next) {
            list.add(profile(v));
        }
        BrainProfiles b = new BrainProfiles(phases, list, MarkingDuties.parse(root.get("marking")));
        b.markingThirdBack = MarkingDuties.parse(root.get("markingThirdBack")); // ERA-25
        b.markingModern = MarkingDuties.parse(root.get("markingModern")); // TAC65-05
        b.markingSweeper = MarkingDuties.parse(root.get("markingSweeper")); // TAC65-06
        b.sweeper = SweeperKnobs.parse(root.get("markingSweeper"));
        b.overlap = OverlapKnobs.parse(root.get("overlap")); // TAC66-25
        b.interchange = InterchangeKnobs.parse(root.get("interchange")); // TAC66-26
        if (!list.isEmpty()) {
            for (int l = 0; l < LINES.length; l++) {
                for (int s = 0; s < BASE_STYLES.size(); s++) {
                    if (b.byLineStyle[l][s] < 0) {
                        throw new IllegalArgumentException("brains.json: no profile for " + LINES[l] + " "
                                + BASE_STYLES.get(s));
                    }
                }
            }
        }
        return b;
    }

    private static BrainProfile profile(JsonValue v) {
        String id = v.name;
        BrainProfile e = BrainProfile.empty(id);
        boolean[] lines = new boolean[LINES.length];
        JsonValue ls = v.get("lines");
        if (ls == null || ls.child == null) {
            throw new IllegalArgumentException("brains.json: profile " + id + " has no lines");
        }
        for (JsonValue l = ls.child; l != null; l = l.next) {
            int idx = Arrays.asList(LINES).indexOf(l.asString());
            if (idx < 0) {
                throw new IllegalArgumentException("brains.json: profile " + id + ": unknown line " + l.asString());
            }
            lines[idx] = true;
        }
        String st = v.getString("style", "any");
        if (st.isBlank() || !st.chars().allMatch(Character::isLetterOrDigit)) {
            throw new IllegalArgumentException("brains.json: profile " + id + ": bad style " + st);
        }
        int style = "any".equals(st) ? -1 : BASE_STYLES.indexOf(st);
        String styleKey = "any".equals(st) ? null : st;
        double[] hold = e.holdS.clone();
        JsonValue h = v.get("hold");
        for (JsonValue k = h == null ? null : h.child; k != null; k = k.next) {
            hold[enumOf(Role.class, k.name, "role").ordinal()] = range(k, 0, 10, id + ".hold." + k.name);
        }
        double[] hy = e.hysteresis.clone();
        JsonValue y = v.get("hysteresis");
        for (JsonValue k = y == null ? null : y.child; k != null; k = k.next) {
            int idx = BrainProfile.HYSTERESIS.indexOf(k.name);
            if (idx < 0) {
                throw new IllegalArgumentException("brains.json: profile " + id + ": unknown hysteresis " + k.name);
            }
            hy[idx] = range(k, 0, 10, id + ".hysteresis." + k.name);
        }
        double[] u = e.utility.clone();
        JsonValue ut = v.get("utility");
        for (JsonValue k = ut == null ? null : ut.child; k != null; k = k.next) {
            int idx = BrainProfile.UTILITY.indexOf(k.name);
            if (idx < 0) {
                throw new IllegalArgumentException("brains.json: profile " + id + ": unknown utility " + k.name);
            }
            u[idx] = range(k, 0, 3, id + ".utility." + k.name);
        }
        List<String> plans = new ArrayList<>();
        JsonValue pl = v.get("plans");
        for (JsonValue k = pl == null ? null : pl.child; k != null; k = k.next) {
            if (!BrainProfile.PLANS.contains(k.asString())) {
                throw new IllegalArgumentException("brains.json: profile " + id + ": unknown plan " + k.asString());
            }
            plans.add(k.asString());
        }
        double stick = v.has("stick") ? range(v.get("stick"), 0, 1, id + ".stick") : Double.NaN;
        double hold2 = v.has("dribbleHoldS") ? range(v.get("dribbleHoldS"), 0, 3, id + ".dribbleHoldS") : Double.NaN;
        JsonValue duty = v.get("duty");
        double trackBack = duty != null && duty.has("trackBack") ? range(duty.get("trackBack"), 0, 1,
                id + ".duty.trackBack") : 0;
        return new BrainProfile(id, lines, style, styleKey, hold, hy, stick, hold2, u, plans, trackBack);
    }

    private static double[][] emptyPhases() {
        double[][] p = new double[TeamPhase.values().length][KNOBS.size()];
        for (double[] row : p) {
            Arrays.fill(row, Double.NaN);
        }
        return p;
    }

    private static double range(JsonValue v, double lo, double hi, String what) {
        if (!v.isNumber()) {
            throw new IllegalArgumentException("brains.json: " + what + " must be a number");
        }
        double d = v.asDouble();
        if (!(d >= lo && d <= hi)) {
            throw new IllegalArgumentException("brains.json: " + what + " = " + d + " outside " + lo + ".." + hi);
        }
        return d;
    }

    private static <E extends Enum<E>> E enumOf(Class<E> type, String name, String what) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("brains.json: unknown " + what + " " + name, e);
        }
    }

    private static String readResource(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = BrainProfiles.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
