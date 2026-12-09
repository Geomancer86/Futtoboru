package com.rndmodgames.futtoboru.match.ecs.view;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * STANDS-01 (docs/design/MATCH_CROWD_POLISH.md §1, MATCH_VIEWER_PLAN items 19-20): the stands of each ground as the
 * viewer draws them, read from {@link #PATH} (view-side data; {@code gamedata/core} has no stands field yet). Each
 * ground lists its four sides as seen from the camera (far touchline, near touchline, left end, right end); a side has
 * structures (covered stand, open stand, grandstand, pavilion) with a centre, a length and a share of the ground's
 * capacity, and an open part (ropes, bank or nothing) holding the rest of that side's share. Shares of a ground add up
 * to 1. A ground id the game does not know, an unknown kind or side, or shares that do not add up fail the load (and
 * so a test). A ground with no entry keeps the generic crowd ({@link CrowdPass} fallback). View only: never read by
 * the match.
 */
public final class GroundStands {

    public static final String PATH = "gfx/ground_stands.json";
    /** The ground ids the descriptor may use (the core pack's grounds). */
    public static final String GROUNDS_PATH = "gamedata/core/grounds.json";
    public static final int SCHEMA_VERSION = 1;
    /** Shares of a ground must add up to 1 within this. */
    static final double SHARE_TOLERANCE = 0.005;
    /** Nominal half spans (metres) for the overlap check at load time: default 1888 pitch, touchlines run 14 m past. */
    static final double NOMINAL_TOUCHLINE_HALF_M = 64;
    static final double NOMINAL_END_HALF_M = 32;

    /** Sides as the camera sees them: far and near touchline, the end at -x (left) and +x (right). */
    public enum Side {
        FAR, NEAR, LEFT, RIGHT;

        public boolean end() {
            return this == LEFT || this == RIGHT;
        }

        /** The crowd stand code ({@link CrowdMoments#FAR}, {@link CrowdMoments#NEAR}, {@link CrowdMoments#END}). */
        public int crowdStand() {
            return this == FAR ? CrowdMoments.FAR : this == NEAR ? CrowdMoments.NEAR : CrowdMoments.END;
        }
    }

    /** What a section of a side is. */
    public enum Kind {
        ROPES, BANK, STAND, GRANDSTAND, PAVILION;

        public boolean structure() {
            return this == STAND || this == GRANDSTAND || this == PAVILION;
        }
    }

    /** Most rows of figures a section holds (placeholders, D30): [kind][0 far, 1 near, 2 end]. */
    private static final int[][] MAX_ROWS = {
            { CrowdLayout.MAX_ROWS_TOUCHLINE, CrowdPass.NEAR_ROWS, 6 }, // ropes
            { 10, 3, CrowdLayout.MAX_ROWS_END }, // bank
            { 6, 2, 8 }, // stand
            { 8, 2, 10 }, // grandstand
            { 3, 2, 3 }, // pavilion
    };

    /** How readily a section fills as the gate rises (placeholders, D30, as {@link CrowdLayout} SPEED). */
    static double pull(Side side, Kind kind) {
        double p = side.end() ? 1.4 : side == Side.FAR ? 1.2 : 1.0;
        return kind == Kind.PAVILION ? p * 0.7 : p;
    }

    /** One section of a side: a structure or the side's open part. */
    public static final class Section {
        public final int index;
        public final Side side;
        public final Kind kind;
        public final boolean covered;
        /** Centre along the side, -1..1 of its half span (structures; 0 for the open part). */
        public final double at;
        /** Length along the side, metres (structures; NaN for the open part, which fills the gaps). */
        public final double length;
        /** Share of the ground's capacity this section holds. */
        public final double share;
        /** FIX-VIEW-CROWD: how deep the section is against its kind's rows (1 = as drawn; a big ground's terraces go back further). */
        public final double depth;

        Section(int index, Side side, Kind kind, boolean covered, double at, double length, double share) {
            this(index, side, kind, covered, at, length, share, 1);
        }

        Section(int index, Side side, Kind kind, boolean covered, double at, double length, double share,
                double depth) {
            this.index = index;
            this.side = side;
            this.kind = kind;
            this.covered = covered;
            this.at = at;
            this.length = length;
            this.share = share;
            this.depth = depth > 0 ? depth : 1;
        }

        public boolean open() {
            return Double.isNaN(length);
        }

        /** Most rows of figures: the kind's rows times the section's {@link #depth}. */
        public int maxRows() {
            int rows = MAX_ROWS[kind.ordinal()][side == Side.FAR ? 0 : side == Side.NEAR ? 1 : 2];
            return depth == 1 ? rows : Math.max(1, (int) Math.round(rows * depth));
        }

        /** Start and end along the side (x for touchlines, y for ends), metres, clipped to the side; structures only. */
        public double from(PitchGeometry pitch) {
            double half = halfSpan(side, pitch);
            return Math.max(-half, at * half - length / 2);
        }

        public double to(PitchGeometry pitch) {
            double half = halfSpan(side, pitch);
            return Math.min(half, at * half + length / 2);
        }
    }

    /** The stands of one ground. */
    public static final class Layout {
        public final String groundId;
        public final boolean placeholder;
        private final List<Section> sections;
        private final EnumMap<Side, List<Section>> structures = new EnumMap<>(Side.class);
        private final EnumMap<Side, Section> open = new EnumMap<>(Side.class);

        Layout(String groundId, boolean placeholder, List<Section> sections) {
            this.groundId = groundId;
            this.placeholder = placeholder;
            this.sections = Collections.unmodifiableList(sections);
            for (Side s : Side.values()) {
                structures.put(s, new ArrayList<>());
            }
            for (Section s : sections) {
                if (s.open()) {
                    open.put(s.side, s);
                } else {
                    structures.get(s.side).add(s);
                }
            }
        }

        public List<Section> sections() {
            return sections;
        }

        /** The structures of a side. */
        public List<Section> structures(Side side) {
            return structures.get(side);
        }

        /** The open part of a side (ropes, bank or none). */
        public Section open(Side side) {
            return open.get(side);
        }

        /** The section at {@code along} (x on a touchline, y on an end): the structure there, else the open part. */
        public Section at(Side side, double along, PitchGeometry pitch) {
            for (Section s : structures.get(side)) {
                if (along >= s.from(pitch) && along < s.to(pitch)) {
                    return s;
                }
            }
            return open.get(side);
        }

        /** Whether any section is a pavilion. */
        public boolean hasPavilion() {
            for (Section s : sections) {
                if (s.kind == Kind.PAVILION) {
                    return true;
                }
            }
            return false;
        }
    }

    /** Half the length of a side, metres: touchlines run {@link CrowdPass#END_M} past each goal line. */
    public static double halfSpan(Side side, PitchGeometry pitch) {
        return side.end() ? pitch.halfWidth() : pitch.halfLength() + CrowdPass.END_M;
    }

    private static final Set<String> TOP_LEVEL = Set.of("schemaVersion", "note", "grounds");
    private static final Set<String> GROUND_FIELDS = Set.of("status", "source", "note", "far", "near", "left", "right");
    private static final Set<String> SIDE_FIELDS = Set.of("open", "openShare", "structures");
    private static final Set<String> STRUCTURE_FIELDS = Set.of("kind", "covered", "at", "length", "share", "note");

    private static volatile GroundStands shared;

    private final Map<String, Layout> layouts;

    private GroundStands(Map<String, Layout> layouts) {
        this.layouts = layouts;
    }

    /** The shipped descriptor, loaded once; null when it cannot be read (logged; the crowd keeps the generic look). */
    public static GroundStands shared() {
        GroundStands s = shared;
        if (s == null) {
            synchronized (GroundStands.class) {
                s = shared;
                if (s == null) {
                    try {
                        s = load();
                    } catch (RuntimeException broken) {
                        com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.ENGINE_MATCH,
                                "GroundStands", "cannot load " + PATH + ": " + broken.getMessage());
                        s = new GroundStands(Map.of());
                    }
                    shared = s;
                }
            }
        }
        return s;
    }

    /** The layout of a ground, or null (no entry, or no id): the generic crowd. */
    public Layout layout(String groundId) {
        return groundId == null ? null : layouts.get(groundId);
    }

    /**
     * The stands of the ground a match is played at, as {@link CrowdLayout#groundCapacity} picks it: the venue on a
     * neutral ground, else the home club's; null (generic crowd) when unknown or without an entry.
     */
    public static Layout forMatch(boolean neutral, String venue,
            java.util.function.Function<String, com.rndmodgames.futtoboru.data.Stadium> grounds,
            com.rndmodgames.futtoboru.data.Stadium homeGround) {
        com.rndmodgames.futtoboru.data.Stadium ground = neutral && venue != null ? grounds.apply(venue) : null;
        if (ground == null) {
            ground = homeGround;
        }
        Layout layout = forGround(ground);
        // FIX-VIEW-CROWD: a big ground with no descriptor gets stands generated to its size, never the small generic field
        if (layout == null && ground != null && ground.getCapacity() != null
                && ground.getCapacity() >= GroundBuiltStands.BIG_GROUND) {
            layout = generatedFor(ground);
        }
        return layout;
    }

    /**
     * GRD-VIS: the stands of a ground with the works built there ({@link GroundBuiltStands}) on its descriptor; with no
     * works, the descriptor as it is (null: the generic crowd).
     */
    public static Layout forGround(com.rndmodgames.futtoboru.data.Stadium ground) {
        if (ground == null) {
            return null;
        }
        Layout base = shared().layout(ground.getDataId());
        return ground.getBuilt().isEmpty() ? base : merged(ground, base);
    }

    /** As {@link #forGround} but a ground with no descriptor and no works gets a generated one too. */
    public static Layout generatedFor(com.rndmodgames.futtoboru.data.Stadium ground) {
        return ground == null ? null : merged(ground, shared().layout(ground.getDataId()));
    }

    private static Layout merged(com.rndmodgames.futtoboru.data.Stadium ground, Layout base) {
        return GroundBuiltStands.merge(ground.getDataId(), base, ground.getCapacity() != null ? ground.getCapacity() : 0,
                ground.getBuilt());
    }

    /** Ground ids with an entry. */
    public Set<String> groundIds() {
        return layouts.keySet();
    }

    /** {@link #PATH} checked against the core pack's ground ids. */
    public static GroundStands load() {
        return parse(resource(PATH), groundIds(resource(GROUNDS_PATH)));
    }

    private static String resource(String path) {
        try (InputStream in = GroundStands.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException(path + " is missing from the classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    /** The {@code id} of every record of a grounds pack file. */
    static Set<String> groundIds(String groundsJson) {
        JsonValue root = new JsonReader().parse(groundsJson);
        Set<String> ids = new HashSet<>();
        for (JsonValue g = root.child; g != null; g = g.next) {
            String id = g.getString("id", null);
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    public static GroundStands parse(String json, Set<String> knownGrounds) {
        JsonValue root = new JsonReader().parse(json);
        if (root == null || !root.isObject()) {
            throw new IllegalArgumentException(PATH + ": not a JSON object");
        }
        fields(root, TOP_LEVEL, "top level");
        if (root.getInt("schemaVersion", -1) != SCHEMA_VERSION) {
            throw new IllegalArgumentException(PATH + ": schemaVersion must be " + SCHEMA_VERSION);
        }
        JsonValue grounds = root.get("grounds");
        if (grounds == null || !grounds.isObject()) {
            throw new IllegalArgumentException(PATH + ": grounds must be an object");
        }
        Map<String, Layout> out = new LinkedHashMap<>();
        for (JsonValue g = grounds.child; g != null; g = g.next) {
            if (!knownGrounds.contains(g.name)) {
                throw new IllegalArgumentException(PATH + ": unknown ground id " + g.name);
            }
            out.put(g.name, ground(g));
        }
        return new GroundStands(Collections.unmodifiableMap(out));
    }

    private static Layout ground(JsonValue g) {
        String id = g.name;
        fields(g, GROUND_FIELDS, id);
        String status = g.getString("status", "");
        if (!status.equals("sourced") && !status.equals("placeholder")) {
            throw new IllegalArgumentException(PATH + ": " + id + " status must be sourced or placeholder");
        }
        if (status.equals("sourced") && g.getString("source", "").isBlank()) {
            throw new IllegalArgumentException(PATH + ": " + id + " is sourced but has no source");
        }
        List<Section> sections = new ArrayList<>();
        double total = 0;
        for (Side side : Side.values()) {
            String name = side.name().toLowerCase(java.util.Locale.ROOT);
            JsonValue s = g.get(name);
            if (s == null || !s.isObject()) {
                throw new IllegalArgumentException(PATH + ": " + id + " has no " + name + " side");
            }
            fields(s, SIDE_FIELDS, id + "." + name);
            List<double[]> spans = new ArrayList<>();
            JsonValue list = s.get("structures");
            if (list != null) {
                for (JsonValue st = list.child; st != null; st = st.next) {
                    Section sec = structure(id + "." + name, side, sections.size(), st);
                    double half = side.end() ? NOMINAL_END_HALF_M : NOMINAL_TOUCHLINE_HALF_M;
                    double a = sec.at * half - sec.length / 2;
                    double b = sec.at * half + sec.length / 2;
                    for (double[] o : spans) {
                        if (a < o[1] && b > o[0]) {
                            throw new IllegalArgumentException(PATH + ": " + id + "." + name + " structures overlap");
                        }
                    }
                    spans.add(new double[] { a, b });
                    sections.add(sec);
                    total += sec.share;
                }
            }
            String open = s.getString("open", "");
            double openShare = s.getDouble("openShare", 0);
            if (!(openShare >= 0 && openShare <= 1)) {
                throw new IllegalArgumentException(PATH + ": " + id + "." + name + " openShare must be 0..1");
            }
            Kind kind;
            switch (open) {
                case "ropes" -> kind = Kind.ROPES;
                case "bank" -> kind = Kind.BANK;
                case "none" -> {
                    if (openShare != 0) {
                        throw new IllegalArgumentException(PATH + ": " + id + "." + name + " open none holds nobody");
                    }
                    kind = null;
                }
                default -> throw new IllegalArgumentException(PATH + ": " + id + "." + name + " open must be ropes, bank or none");
            }
            if (kind != null) {
                sections.add(new Section(sections.size(), side, kind, false, 0, Double.NaN, openShare));
                total += openShare;
            }
        }
        if (Math.abs(total - 1) > SHARE_TOLERANCE) {
            throw new IllegalArgumentException(PATH + ": " + id + " shares add up to " + total + ", not 1");
        }
        return new Layout(id, status.equals("placeholder"), sections);
    }

    private static Section structure(String where, Side side, int index, JsonValue st) {
        fields(st, STRUCTURE_FIELDS, where);
        String k = st.getString("kind", "");
        Kind kind;
        switch (k) {
            case "stand" -> kind = Kind.STAND;
            case "grandstand" -> kind = Kind.GRANDSTAND;
            case "pavilion" -> kind = Kind.PAVILION;
            default -> throw new IllegalArgumentException(PATH + ": " + where + " unknown structure kind " + k);
        }
        boolean covered = st.getBoolean("covered", kind != Kind.STAND);
        double at = st.getDouble("at", 0);
        double length = st.getDouble("length", -1);
        double share = st.getDouble("share", -1);
        if (!(at >= -1 && at <= 1) || !(length > 0) || !(share >= 0 && share <= 1)) {
            throw new IllegalArgumentException(PATH + ": " + where + " " + k + " needs at -1..1, length > 0, share 0..1");
        }
        return new Section(index, side, kind, covered, at, length, share);
    }

    private static void fields(JsonValue v, Set<String> allowed, String where) {
        for (JsonValue f = v.child; f != null; f = f.next) {
            if (!allowed.contains(f.name)) {
                throw new IllegalArgumentException(PATH + ": " + where + " unknown field " + f.name);
            }
        }
    }

    // ---- who stands where -------------------------------------------------------------------------------------------

    /**
     * How full each section is (0..1, by {@link Section#index}) for {@code attendance} at a ground of {@code capacity}
     * (unknown: {@link CrowdLayout#FALLBACK_CAPACITY}). Each section holds its share of the capacity; the gate goes in
     * by each section's {@link #pull} (ends and the far side first), never past a section's places. On a wet day the
     * covered places fill before anyone stands in the open. Pure numbers.
     */
    public static double[] fills(Layout layout, int attendance, int capacity, boolean wet) {
        List<Section> all = layout.sections();
        int n = all.size();
        int cap = capacity > 0 ? capacity : CrowdLayout.FALLBACK_CAPACITY;
        double left = Math.max(0, Math.min(attendance, cap));
        double[] people = new double[n];
        double[] places = new double[n];
        for (Section s : all) {
            places[s.index] = s.share * cap;
        }
        if (wet) {
            left = pour(all, places, people, left, true);
        }
        pour(all, places, people, left, false);
        double[] fill = new double[n];
        for (int i = 0; i < n; i++) {
            fill[i] = places[i] > 0 ? Math.min(1, people[i] / places[i]) : 0;
        }
        return fill;
    }

    /**
     * Pours {@code amount} people into the sections not yet full (only covered ones when {@code coveredOnly}) in
     * proportion to places x pull, topping out full sections and pouring the overflow again. Returns what is left.
     */
    private static double pour(List<Section> all, double[] places, double[] people, double amount,
            boolean coveredOnly) {
        double left = amount;
        for (int round = 0; round < all.size() + 1 && left > 1e-9; round++) {
            double weight = 0;
            for (Section s : all) {
                if ((!coveredOnly || s.covered) && people[s.index] < places[s.index]) {
                    weight += places[s.index] * pull(s.side, s.kind);
                }
            }
            if (weight <= 0) {
                break;
            }
            double rate = left / weight;
            double poured = 0;
            for (Section s : all) {
                int i = s.index;
                if ((!coveredOnly || s.covered) && people[i] < places[i]) {
                    double add = Math.min(places[i] - people[i], rate * places[i] * pull(s.side, s.kind));
                    people[i] += add;
                    poured += add;
                }
            }
            left -= poured;
        }
        return Math.max(0, left);
    }

    /** People in each section (fill x places), for tests and the inspector. */
    public static double[] people(Layout layout, int attendance, int capacity, boolean wet) {
        double[] fill = fills(layout, attendance, capacity, wet);
        int cap = capacity > 0 ? capacity : CrowdLayout.FALLBACK_CAPACITY;
        double[] out = new double[fill.length];
        for (Section s : layout.sections()) {
            out[s.index] = fill[s.index] * s.share * cap;
        }
        return out;
    }
}
