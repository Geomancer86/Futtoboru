package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * C2-07 (D73, docs/design/COMPETITIONS_V2.md §2.1): the generic end-of-season moves between two adjacent levels of a
 * pyramid, read from the {@code links} of {@code pyramids.json}. Two mechanisms live here:
 * <ul>
 * <li>{@code auto}: {@code count} clubs (one group) or {@code perGroup} clubs from each regional group go up; as many
 * of the upper level's bottom clubs go down (the bottom club first). Each club that goes up swaps with one that goes
 * down.</li>
 * <li>{@code assign}: where a club is placed in a level. {@code by: latitude} sends the relegated clubs into the
 * groups that lost a club, the more northern club into the more northern group (F7's rule as data; town latitudes in
 * {@link #LATITUDES}, placeholder D30). {@code by: data} places clubs a record lists into a division (a founding,
 * the Third Division of 1920-21: {@link #assignByData}).</li>
 * </ul>
 * Pure functions over the tables; the caller applies the moves with {@link Leagues#join}, the same for the player's
 * club and the AI's (D31). {@link ThirdDivision} is the adapter for England's level 2/3 link; the level 1/2 link of
 * 1898 stays in {@link TestMatches} until C2-08, the votes in the meetings until C2-09.
 */
public final class PyramidSeason {

    /** The rule file with the latitudes of clubs' towns ({@code by: latitude}); the only list the data has. */
    static final String LATITUDES = "football-league-third-moves";

    private PyramidSeason() {
    }

    /** One mechanism of a link's {@code up} or {@code down} list. */
    public record Mechanism(String kind, Integer count, Integer perGroup, String by) {

        static Mechanism parse(JsonValue v) {
            return new Mechanism(v.getString("kind", null), integer(v, "count"), integer(v, "perGroup"),
                    v.getString("by", null));
        }

        private static Integer integer(JsonValue v, String field) {
            JsonValue x = v.get(field);
            return x != null && x.isNumber() ? x.asInt() : null;
        }
    }

    /**
     * A link between two levels: the seasons it holds ({@code from}..{@code until}, start years, inclusive; until
     * {@link Integer#MAX_VALUE} when open), the levels (an exit link has no upper) and its mechanisms.
     */
    public record Link(int from, int until, Integer upper, Integer lower, List<Mechanism> up, List<Mechanism> down) {

        public boolean holdsIn(int year) {
            return year >= from && year <= until;
        }

        /** @return the first {@code up} mechanism of this kind, or null */
        public Mechanism up(String kind) {
            return first(up, kind);
        }

        /** @return the first {@code down} mechanism of this kind, or null */
        public Mechanism down(String kind) {
            return first(down, kind);
        }

        private static Mechanism first(List<Mechanism> list, String kind) {
            for (Mechanism m : list) {
                if (kind.equals(m.kind())) {
                    return m;
                }
            }
            return null;
        }

        /** A link record of {@code pyramids.json}. */
        public static Link parse(JsonValue v) {
            int from = seasonYear(v.getString("from", null), Integer.MIN_VALUE);
            int until = seasonYear(v.getString("until", null), Integer.MAX_VALUE);
            JsonValue upper = v.get("upper");
            JsonValue lower = v.get("lower");
            return new Link(from, until, upper != null && upper.isNumber() ? upper.asInt() : null,
                    lower != null && lower.isNumber() ? lower.asInt() : null, mechanisms(v.get("up")),
                    mechanisms(v.get("down")));
        }

        private static List<Mechanism> mechanisms(JsonValue list) {
            List<Mechanism> out = new ArrayList<>();
            for (JsonValue m = list != null ? list.child : null; m != null; m = m.next) {
                out.add(Mechanism.parse(m));
            }
            return List.copyOf(out);
        }
    }

    /** England's level 2/3 link as the game played it before C2-07 (the fallback when the data has none). */
    static final Link THIRD_DIVISION_DEFAULT = new Link(1920, Integer.MAX_VALUE, 2, 3,
            List.of(new Mechanism("auto", null, 1, null)),
            List.of(new Mechanism("auto", null, 1, null), new Mechanism("assign", null, null, "latitude")));

    /** @return the start year of a season key ({@code "1920-21"} is 1920), or {@code def} when there is none */
    static int seasonYear(String key, int def) {
        if (key == null || key.length() < 4) {
            return def;
        }
        try {
            return Integer.parseInt(key.substring(0, 4));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /**
     * @return the pyramid's link between these two levels that holds in the season starting in {@code year} and moves
     *         clubs automatically ({@code auto} up or down), or null
     */
    public static Link autoLink(String pyramidId, int upper, int lower, int year) {
        return autoLink(Pyramids.links(pyramidId), upper, lower, year);
    }

    static Link autoLink(List<Link> links, int upper, int lower, int year) {
        for (Link l : links) {
            if (l.upper() != null && l.upper() == upper && l.lower() != null && l.lower() == lower && l.holdsIn(year)
                    && (l.up("auto") != null || l.down("auto") != null)) {
                return l;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ auto

    /** How many clubs an {@code auto} mechanism moves with this many groups on the lower level (0 without one). */
    static int count(Mechanism auto, int groups) {
        if (auto == null) {
            return 0;
        }
        if (auto.perGroup() != null) {
            return auto.perGroup() * groups;
        }
        return auto.count() != null ? auto.count() : 0;
    }

    /**
     * One move: {@code down} leaves the upper level for the lower level's group {@code group}, {@code up} (from that
     * group's table) takes its place.
     */
    public record Swap<T>(T down, T up, int group) {
    }

    /**
     * The {@code auto} moves of a link after a season, the {@code assign} rule placing the clubs that go down.
     *
     * @param upper    the upper level's final table, top first
     * @param groups   each lower group's final table, top first, in the link's group order
     * @param latitude a club's town latitude (NaN when unknown), for {@code by: latitude}
     * @return the swaps, the upper level's bottom club first; as many as go up and down both (never more than half
     *         the upper table)
     */
    public static <T> List<Swap<T>> autoMoves(Link link, List<T> upper, List<List<T>> groups,
            ToDoubleFunction<T> latitude) {
        List<Swap<T>> out = new ArrayList<>();
        if (link == null || upper == null || groups == null || groups.isEmpty()) {
            return out;
        }
        int ups = count(link.up("auto"), groups.size());
        int downs = count(link.down("auto"), groups.size());
        int n = Math.min(Math.min(ups, downs), upper.size() / 2);
        List<T> promoted = promoted(link.up("auto"), groups, n);
        List<Integer> from = promotedGroups(link.up("auto"), groups, n);
        n = Math.min(n, promoted.size());
        List<T> relegated = new ArrayList<>();
        List<Double> downLat = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            T row = upper.get(upper.size() - 1 - i); // the bottom club first
            relegated.add(row);
            downLat.add(latitude != null ? latitude.applyAsDouble(row) : Double.NaN);
        }
        int[] to = destinations(link.down("assign"), downLat, from, groups, latitude);
        for (int i = 0; i < n; i++) {
            // the club that goes up from the group the relegated club goes into
            int k = from.indexOf(to[i]);
            T up = promoted.get(k);
            from.set(k, -1); // used
            out.add(new Swap<>(relegated.get(i), up, to[i]));
        }
        return out;
    }

    /** The clubs that go up, at most {@code n}: {@code perGroup} from each group in order, or the top of the first. */
    private static <T> List<T> promoted(Mechanism auto, List<List<T>> groups, int n) {
        List<T> out = new ArrayList<>();
        for (int[] at : promotedAt(auto, groups, n)) {
            out.add(groups.get(at[0]).get(at[1]));
        }
        return out;
    }

    private static <T> List<Integer> promotedGroups(Mechanism auto, List<List<T>> groups, int n) {
        List<Integer> out = new ArrayList<>();
        for (int[] at : promotedAt(auto, groups, n)) {
            out.add(at[0]);
        }
        return out;
    }

    /** {group, place} of each club that goes up, in order. */
    private static <T> List<int[]> promotedAt(Mechanism auto, List<List<T>> groups, int n) {
        List<int[]> out = new ArrayList<>();
        if (auto == null) {
            return out;
        }
        int per = auto.perGroup() != null ? auto.perGroup() : Math.max(1, (count(auto, 1) + groups.size() - 1) / groups.size());
        for (int place = 0; place < per && out.size() < n; place++) {
            for (int g = 0; g < groups.size() && out.size() < n; g++) {
                if (groups.get(g) != null && place < groups.get(g).size()) {
                    out.add(new int[] { g, place });
                }
            }
        }
        return out;
    }

    /**
     * The group each relegated club goes into: by latitude into the groups that lost a club (north to north), else
     * (one group, or no {@code assign}) the group of the club it swaps with, in order.
     */
    private static <T> int[] destinations(Mechanism assign, List<Double> downLat, List<Integer> from,
            List<List<T>> groups, ToDoubleFunction<T> latitude) {
        int n = downLat.size();
        int[] out = new int[n];
        if (assign != null && "latitude".equals(assign.by()) && latitude != null) {
            List<Double> groupLat = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                groupLat.add(meanLatitude(groups.get(from.get(i)), latitude));
            }
            int[] slot = byLatitude(downLat, groupLat);
            for (int i = 0; i < n; i++) {
                out[i] = from.get(slot[i]);
            }
            return out;
        }
        for (int i = 0; i < n; i++) {
            out[i] = from.get(i);
        }
        return out;
    }

    private static <T> double meanLatitude(List<T> table, ToDoubleFunction<T> latitude) {
        double sum = 0;
        int known = 0;
        for (T row : table) {
            double lat = latitude.applyAsDouble(row);
            if (!Double.isNaN(lat)) {
                sum += lat;
                known++;
            }
        }
        return known > 0 ? sum / known : Double.NaN;
    }

    // ------------------------------------------------------------------------------------------------ assign

    /**
     * {@code assign by: latitude}: relegated club i (bottom first) goes to slot {@code result[i]}. Every slot takes
     * one club; the clubs from north to south fill the slots from north to south. A club or slot without a latitude
     * sorts after the known ones, the bottom club first.
     */
    public static int[] byLatitude(List<Double> clubLatitudes, List<Double> slotLatitudes) {
        int n = Math.min(clubLatitudes.size(), slotLatitudes.size());
        List<Integer> clubs = new ArrayList<>();
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            clubs.add(i);
            slots.add(i);
        }
        clubs.sort(northFirst(clubLatitudes));
        slots.sort(northFirst(slotLatitudes));
        int[] out = new int[n];
        for (int k = 0; k < n; k++) {
            out[clubs.get(k)] = slots.get(k);
        }
        return out;
    }

    private static Comparator<Integer> northFirst(List<Double> lat) {
        return (a, b) -> {
            double x = lat.get(a) != null ? lat.get(a) : Double.NaN;
            double y = lat.get(b) != null ? lat.get(b) : Double.NaN;
            if (Double.isNaN(x) || Double.isNaN(y)) {
                return Double.isNaN(x) == Double.isNaN(y) ? Integer.compare(a, b) : (Double.isNaN(x) ? 1 : -1);
            }
            int c = Double.compare(y, x);
            return c != 0 ? c : Integer.compare(a, b);
        };
    }

    /** The latitude of a club's town ({@link #LATITUDES}), or NaN when it is not listed. */
    public static double latitude(String clubDataId) {
        JsonValue file = RuleFile.of(LATITUDES);
        JsonValue all = file != null ? file.get("latitudes") : null;
        JsonValue v = all != null && clubDataId != null ? all.get(clubDataId) : null;
        return v != null && v.isNumber() ? v.asDouble() : Double.NaN;
    }

    /**
     * {@code assign by: data}: the clubs a record names (a founding's founders, the Third Division of 1920-21) are
     * placed into the division, in data order, each leaving its other league (the one-league rule).
     */
    public static void assignByData(SaveGame game, League division, List<Club> clubs) {
        for (Club club : clubs) {
            Leagues.join(game, division, club);
        }
    }
}
