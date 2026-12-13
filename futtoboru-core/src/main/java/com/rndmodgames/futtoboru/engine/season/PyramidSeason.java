package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.cup.TieResolver;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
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
 * club and the AI's (D31). {@link ThirdDivision} is the adapter for England's level 2/3 link; the votes stay in the
 * meetings until C2-09.
 * <p>
 * C2-08 adds the match mechanisms: {@code testMatches} ({@link #crossTies}) and {@code playoff}
 * ({@link #playoffEntrants}, {@link #bracketRound}), ties settled by {@link #tieWinner} through C2-10's
 * {@link TieResolver}, and the per-link {@code blocking} flag ({@link Link#blocks()}). {@link TestMatches} is the
 * adapter for England's level 1/2 link: test matches 1893-98 and automatic moves from 1898, both read from the data.
 * <p>
 * C2-09 adds the votes: a link's {@code exit} list ({@code reElection}: {@link ReElectionRule#ofPyramid} for a
 * division with no rule of its own; {@code election}: {@link #electionMembers}; {@code expand}: {@link #expandTarget}),
 * a level's {@code formedBy} ({@link Formation}) and a pyramid's {@code lapses} ({@link Lapse}). {@link SecondDivision}
 * is the adapter for the 1892 founding meeting.
 * <p>
 * C2-14 adds the last link kinds: {@code promocion} ({@link #promocionTies}, {@link #promocionSwaps}), {@code round}
 * ({@link #roundEntrants}, {@link #roundGroups}, {@link #roundFixtures}, {@link #roundPromoted}, {@link #upSwaps}),
 * {@code closed} ({@link Link#closed()}: the link moves nobody) and {@code averages} ({@link #averagesRelegated}).
 * Nothing in the shipped England/Scotland/Argentina data uses them yet; they run on test data.
 */
public final class PyramidSeason {

    /** The rule file with the latitudes of clubs' towns ({@code by: latitude}); the only list the data has. */
    static final String LATITUDES = "football-league-third-moves";

    private PyramidSeason() {
    }

    /** C2-14: the mechanism kind of a link with no movement between its levels. */
    public static final String CLOSED = "closed";

    /** The mechanisms that play matches between the levels (C2-08: they block the close season by default). */
    public static final Set<String> MATCH_KINDS = Set.of("testMatches", "playoff", "promocion", "round",
            ReclassificationStage.KIND);

    /**
     * One mechanism of a link's {@code up} or {@code down} list. C2-08 adds the match fields: {@code pairs} and
     * {@code pairing} (test matches), {@code places}/{@code upperPlaces}/{@code format} (a play-off's entrants and
     * shape), {@code legs} and {@code tie} (the {@link TieRules} words), {@code blocking} (null: a match mechanism or
     * {@code auto} blocks the next editions until it is applied) and {@code eraKey} (the era parameter that gives the
     * count when the era has it).
     */
    public record Mechanism(String kind, Integer count, Integer perGroup, String by, Integer pairs, String pairing,
            Integer legs, List<String> tie, List<Integer> places, List<Integer> upperPlaces, String format,
            Boolean blocking, String eraKey, String body, Integer chairs, Integer targetSize, List<String> fillFrom, Boolean held,
            List<Integer> lowerPlaces, Integer groupSize, Integer qualify, Integer seasons, Integer minSeasons,
            String competition) {

        public Mechanism(String kind, Integer count, Integer perGroup, String by) {
            this(kind, count, perGroup, by, null, null, null, List.of(), List.of(), List.of(), null, null, null, null,
                    null, null, List.of(), null, List.of(), null, null, null, null, null);
        }

        /**
         * C2-17: false when the game shows the mechanism's table marks but does not hold it yet (a vote not modelled:
         * the Scottish and Argentine re-elections); null or true otherwise.
         */
        public boolean isHeld() {
            return !Boolean.FALSE.equals(held);
        }

        /** C2-09: true when this mechanism's empty chairs are also filled from the clubs of {@code kind}. */
        public boolean fillsFrom(String kind) {
            return fillFrom != null && fillFrom.contains(kind);
        }

        static Mechanism parse(JsonValue v) {
            JsonValue b = v.get("blocking");
            return new Mechanism(v.getString("kind", null), integer(v, "count"), integer(v, "perGroup"),
                    v.getString("by", null), integer(v, "pairs"), v.getString("pairing", null), integer(v, "legs"),
                    strings(v.get("tie")), ints(v.get("places")), ints(v.get("upperPlaces")),
                    v.getString("format", null), b != null && b.isBoolean() ? b.asBoolean() : null,
                    v.getString("eraKey", null), v.getString("body", null), integer(v, "chairs"),
                    integer(v, "targetSize"), strings(v.get("fillFrom")),
                    v.get("held") != null && v.get("held").isBoolean() ? v.get("held").asBoolean() : null,
                    ints(v.get("lowerPlaces")), integer(v, "groupSize"), integer(v, "qualify"),
                    integer(v, "seasons"), integer(v, "minSeasons"), v.getString("competition", null));
        }

        private static Integer integer(JsonValue v, String field) {
            JsonValue x = v.get(field);
            return x != null && x.isNumber() ? x.asInt() : null;
        }

        private static List<String> strings(JsonValue list) {
            List<String> out = new ArrayList<>();
            for (JsonValue x = list != null ? list.child : null; x != null; x = x.next) {
                if (x.isString()) {
                    out.add(x.asString());
                }
            }
            return List.copyOf(out);
        }

        private static List<Integer> ints(JsonValue list) {
            List<Integer> out = new ArrayList<>();
            for (JsonValue x = list != null ? list.child : null; x != null; x = x.next) {
                if (x.isNumber()) {
                    out.add(x.asInt());
                }
            }
            return List.copyOf(out);
        }

        /** True for a mechanism that plays matches ({@link #MATCH_KINDS}). */
        public boolean playsMatches() {
            return MATCH_KINDS.contains(kind);
        }

        /** C2-14: true for a mechanism that moves clubs between the levels (auto, averages or a match kind). */
        public boolean moves() {
            return "auto".equals(kind) || "averages".equals(kind) || playsMatches();
        }

        /**
         * True when the next editions wait until this mechanism is applied: the data's flag, else matches, auto and
         * averages (all three need the final tables).
         */
        public boolean blocks() {
            if (blocking != null) {
                return blocking;
            }
            return moves();
        }

        /** The tie rules of this mechanism's matches ({@code legs}, {@code tie}); {@code fallback} with no words. */
        public TieRules tieRules(TieRules fallback) {
            if (tie == null || tie.isEmpty()) {
                return fallback;
            }
            return TieRules.of(legs != null ? legs : 1, Integer.MAX_VALUE, tie.toArray(new String[0]));
        }
    }

    /**
     * A link between two levels: the seasons it holds ({@code from}..{@code until}, start years, inclusive; until
     * {@link Integer#MAX_VALUE} when open), the levels (an exit link has no upper) and its mechanisms.
     */
    public record Link(int from, int until, Integer upper, Integer lower, List<Mechanism> up, List<Mechanism> down,
            List<Mechanism> exit) {

        public Link(int from, int until, Integer upper, Integer lower, List<Mechanism> up, List<Mechanism> down) {
            this(from, until, upper, lower, up, down, List.of());
        }

        /** C2-09: the first {@code exit} mechanism of this kind (a vote at the level's foot), or null */
        public Mechanism exit(String kind) {
            return first(exit, kind);
        }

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

        /** @return the first mechanism of this kind, {@code up} then {@code down}, or null */
        public Mechanism mechanism(String kind) {
            Mechanism m = up(kind);
            return m != null ? m : down(kind);
        }

        /** C2-14: true when the link is {@code closed}: no club moves between its levels that season. */
        public boolean closed() {
            return mechanism(CLOSED) != null;
        }

        /** True when this link moves clubs between its levels (auto, averages or a match mechanism; never closed). */
        public boolean moves() {
            if (closed()) {
                return false;
            }
            for (List<Mechanism> side : List.of(up, down)) {
                for (Mechanism m : side) {
                    if (m.moves()) {
                        return true;
                    }
                }
            }
            return false;
        }

        /**
         * C2-08: true when the levels' next editions wait for this link's moves (a moving mechanism that
         * {@link Mechanism#blocks()}): the close season's "blocks" flag, per pyramid link.
         */
        public boolean blocks() {
            if (closed()) {
                return false;
            }
            for (List<Mechanism> side : List.of(up, down)) {
                for (Mechanism m : side) {
                    if (m.moves() && m.blocks()) {
                        return true;
                    }
                }
            }
            return false;
        }

        /** A link record of {@code pyramids.json}. */
        public static Link parse(JsonValue v) {
            int from = seasonYear(v.getString("from", null), Integer.MIN_VALUE);
            int until = seasonYear(v.getString("until", null), Integer.MAX_VALUE);
            JsonValue upper = v.get("upper");
            JsonValue lower = v.get("lower");
            return new Link(from, until, upper != null && upper.isNumber() ? upper.asInt() : null,
                    lower != null && lower.isNumber() ? lower.asInt() : null, mechanisms(v.get("up")),
                    mechanisms(v.get("down")), mechanisms(v.get("exit")));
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
                    && !l.closed() && (l.up("auto") != null || l.down("auto") != null)) {
                return l;
            }
        }
        return null;
    }

    /**
     * C2-08: the link that moves clubs between these two levels after the season starting in {@code year}. With a
     * {@code kind} (the era's word: {@code testMatches}, {@code auto}...) the link with a mechanism of that kind, the
     * one that holds in the year first, else the nearest in time (an era moved by the schedule keeps the data's
     * details); without one, the moving link that holds in the year. Null when there is none.
     */
    public static Link moveLink(String pyramidId, int upper, int lower, int year, String kind) {
        return moveLink(Pyramids.links(pyramidId), upper, lower, year, kind);
    }

    static Link moveLink(List<Link> links, int upper, int lower, int year, String kind) {
        Link best = null;
        long bestGap = Long.MAX_VALUE;
        for (Link l : links) {
            if (l.upper() == null || l.upper() != upper || l.lower() == null || l.lower() != lower || !l.moves()) {
                continue;
            }
            if (kind == null) {
                if (l.holdsIn(year)) {
                    return l;
                }
                continue;
            }
            if (l.mechanism(kind) == null) {
                continue;
            }
            long gap = l.holdsIn(year) ? 0 : year < l.from() ? (long) l.from() - year : (long) year - l.until();
            if (gap < bestGap) {
                best = l;
                bestGap = gap;
            }
        }
        return best;
    }

    /**
     * C2-08: how many ties or places a mechanism moves: the value of the era parameter its {@code eraKey} names when
     * the era has it (the caller reads it, null when absent), else the mechanism's {@code pairs} or {@code count},
     * else {@code fallback}.
     */
    public static int size(Mechanism m, Integer eraValue, int fallback) {
        if (eraValue != null) {
            return Math.max(0, eraValue);
        }
        if (m != null && m.pairs() != null) {
            return m.pairs();
        }
        if (m != null && m.count() != null) {
            return m.count();
        }
        return fallback;
    }

    // ------------------------------------------------------------------------------------------------ test matches

    /** One tie: {@code upper} (side A, the upper side or the better seed) against {@code lower}. */
    public record Tie<T>(T upper, T lower) {
    }

    /**
     * {@code testMatches} with {@code pairing: cross} (the FL 1893-98): the upper table's n-k+1..n meet the lower
     * table's k..1 (16th v 1st, 15th v 2nd, 14th v 3rd), the upper level's bottom club first.
     */
    public static <T> List<Tie<T>> crossTies(List<T> upper, List<T> lower, int n) {
        List<Tie<T>> out = new ArrayList<>();
        if (upper == null || lower == null) {
            return out;
        }
        int k = Math.min(n, Math.min(upper.size(), lower.size()));
        for (int i = 0; i < k; i++) {
            out.add(new Tie<>(upper.get(upper.size() - 1 - i), lower.get(i)));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ playoff

    /**
     * {@code playoff}: the entrants in seed order, the upper table's {@code upperPlaces} first (1 = top), then the
     * lower table's {@code places}. A place beyond a table is left out.
     */
    public static <T> List<T> playoffEntrants(Mechanism playoff, List<T> upper, List<T> lower) {
        List<T> out = new ArrayList<>();
        if (playoff == null) {
            return out;
        }
        pick(out, playoff.upperPlaces(), upper);
        pick(out, playoff.places(), lower);
        return out;
    }

    private static <T> void pick(List<T> out, List<Integer> places, List<T> table) {
        if (places == null || table == null) {
            return;
        }
        for (Integer p : places) {
            if (p != null && p >= 1 && p <= table.size()) {
                out.add(table.get(p - 1));
            }
        }
    }

    /**
     * A {@code format: bracket} round: the best seed meets the worst, the second the second-worst, and so on (the
     * better seed is side A, the nominal home side); an odd seed out goes through alone (a tie with no lower).
     */
    public static <T> List<Tie<T>> bracketRound(List<T> seeds) {
        List<Tie<T>> out = new ArrayList<>();
        if (seeds == null) {
            return out;
        }
        int n = seeds.size();
        for (int i = 0; i < n / 2; i++) {
            out.add(new Tie<>(seeds.get(i), seeds.get(n - 1 - i)));
        }
        if (n % 2 == 1) {
            out.add(new Tie<>(seeds.get(n / 2), null));
        }
        return out;
    }

    /**
     * A tie of a match mechanism after the matches played, through C2-10's {@link TieResolver} with the mechanism's
     * tie rules: the winner, or null while a match (a second leg, extra time, a replay) is still to come. The same call
     * for the player's club and the AI's (D31).
     *
     * @param upperIsA for {@code UPPER_STAYS}: side A (the tie's {@code upper}) is the upper level's club
     * @param fallback the rules when the mechanism names no {@code tie} words
     */
    public static <T> T tieWinner(Mechanism m, Tie<T> tie, List<TieResolver.Played> played, boolean upperIsA,
            int seasonYear, TieRules fallback) {
        TieResolver.Decision d = decide(m, tie, played, upperIsA, seasonYear, fallback);
        if (d == null) {
            return tie.lower() == null ? tie.upper() : null;
        }
        return d.kind != TieResolver.Kind.DECIDED ? null : d.aWins ? tie.upper() : tie.lower();
    }

    /** The resolver's answer for a tie (null with no lower side or no match played). */
    public static <T> TieResolver.Decision decide(Mechanism m, Tie<T> tie, List<TieResolver.Played> played,
            boolean upperIsA, int seasonYear, TieRules fallback) {
        if (tie.lower() == null || played == null || played.isEmpty()) {
            return null;
        }
        return TieResolver.resolve(m != null ? m.tieRules(fallback) : fallback, played, upperIsA, seasonYear, null);
    }

    /** How many clubs a {@code playoff} sends up ({@code count}, default 1). */
    public static int playoffWinners(Mechanism playoff) {
        return playoff != null && playoff.count() != null ? playoff.count() : 1;
    }

    // ------------------------------------------------------------------------------------ votes, formation, lapses

    /**
     * C2-09: a level record's {@code formedBy}: how a division comes to be. {@code data} (a founded league),
     * {@code vote} (the 1892 Second Division: the body's {@code election} fills its chairs and it forms only with
     * {@code minimumClubs} members, else it waits a year) or {@code replaces} (it takes over another division).
     */
    public record Formation(String kind, Integer minimumClubs, String replaces) {

        static Formation parse(JsonValue v) {
            if (v == null || !v.isObject()) {
                return null;
            }
            return new Formation(v.getString("kind", null), Mechanism.integer(v, "minimumClubs"),
                    v.getString("replaces", null));
        }

        public boolean byVote() {
            return "vote".equals(kind);
        }
    }

    /**
     * C2-09: a pyramid's {@code lapses} entry: a division or feeder league that lapses when fewer than
     * {@code minimumClubs} clubs are left in it after the meetings (the Alliance in 1892, F6), in the seasons
     * {@code from}..{@code until}.
     */
    public record Lapse(String division, Integer minimumClubs, int from, int until) {

        public boolean holdsIn(int year) {
            return year >= from && year <= until;
        }

        static Lapse parse(JsonValue v) {
            return new Lapse(v.getString("division", null), Mechanism.integer(v, "minimumClubs"),
                    seasonYear(v.getString("from", null), Integer.MIN_VALUE),
                    seasonYear(v.getString("until", null), Integer.MAX_VALUE));
        }
    }

    /**
     * C2-09: the pyramid's link whose {@code exit} (the vote at the foot of {@code level}) has a mechanism of this
     * kind ({@code reElection}, {@code election}, {@code expand}) in the season starting in {@code year}, or null.
     */
    public static Link exitLink(String pyramidId, int level, int year, String kind) {
        return exitLink(Pyramids.links(pyramidId), level, year, kind);
    }

    static Link exitLink(List<Link> links, int level, int year, String kind) {
        for (Link l : links) {
            if (l.lower() != null && l.lower() == level && l.holdsIn(year) && l.exit(kind) != null) {
                return l;
            }
        }
        return null;
    }

    /**
     * C2-09: the {@code expand} mechanism that sizes {@code level} in the season starting in {@code year}: an
     * {@code exit} expand of a link whose lower level it is, else an {@code up} expand of a link whose upper level it
     * is; null when the data has none.
     */
    static Mechanism expandOf(List<Link> links, int level, int year) {
        Link exit = exitLink(links, level, year, "expand");
        if (exit != null) {
            return exit.exit("expand");
        }
        for (Link l : links) {
            if (l.upper() != null && l.upper() == level && l.holdsIn(year) && l.up("expand") != null) {
                return l.up("expand");
            }
        }
        return null;
    }

    /** C2-09: the size an {@code expand} gives a level: the era's value when it has one, else its targetSize. */
    public static Integer expandTarget(List<Link> links, int level, int year, Integer eraValue) {
        Mechanism m = expandOf(links, level, year);
        if (m == null) {
            return eraValue;
        }
        return size(m, eraValue, m.targetSize() != null ? m.targetSize() : 0);
    }

    /** C2-09: the members a {@code formedBy: vote} division needs: the data's, else the rule file's, else fallback. */
    public static int minimumClubs(Formation f, Integer fromRule, int fallback) {
        if (f != null && f.minimumClubs() != null) {
            return f.minimumClubs();
        }
        return fromRule != null ? fromRule : fallback;
    }

    /** C2-09: true when a {@code formedBy: vote} division forms with this many members (else it waits a year). */
    public static boolean forms(int members, int minimumClubs) {
        return members >= minimumClubs;
    }

    /** C2-09: the club count under which a league lapses: the data's, else the rule file's, else fallback. */
    public static int lapseMinimum(Lapse l, Integer fromRule, int fallback) {
        if (l != null && l.minimumClubs() != null) {
            return l.minimumClubs();
        }
        return fromRule != null ? fromRule : fallback;
    }

    /** C2-09: true when a league with this many clubs left lapses. */
    public static boolean lapses(int clubsLeft, int minimumClubs) {
        return clubsLeft < minimumClubs;
    }

    /**
     * C2-09: an {@code election}'s members: the clubs the ballot elected (all of them), then, when the mechanism
     * {@code fillFrom}s {@code reElection} (or there is no data), the retiring clubs no ballot took, in table order,
     * until {@code chairs} are full. Only {@code eligible} clubs count (in the game, not already in the upper level).
     * The same for the player's club and the AI's (D31).
     */
    public static <T> List<T> electionMembers(Mechanism election, List<T> elected, List<T> retiring, int chairs,
            java.util.function.Predicate<T> eligible) {
        List<T> out = new ArrayList<>();
        for (T t : elected != null ? elected : List.<T>of()) {
            if (t != null && !out.contains(t) && eligible.test(t)) {
                out.add(t);
            }
        }
        if (election != null && !election.fillsFrom("reElection")) {
            return out;
        }
        for (T t : retiring != null ? retiring : List.<T>of()) {
            if (out.size() >= chairs) {
                break;
            }
            if (t != null && !out.contains(t) && eligible.test(t)) {
                out.add(t);
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ auto

    /** How many clubs an {@code auto} mechanism moves with this many groups on the lower level (0 without one). */
    public static int count(Mechanism auto, int groups) {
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
        if (link == null || link.closed() || upper == null || groups == null || groups.isEmpty()) {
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

    // ------------------------------------------------------------------------------------------------ promocion

    /**
     * C2-14 {@code promocion} (Spain's two-legged play-off): the upper table's {@code upperPlaces} (1 = top) meet the
     * lower groups' {@code lowerPlaces}, each place taken from every group in group order; the i-th upper entrant
     * meets the i-th lower one. The upper club is side A. A place beyond a table is left out (and its pair with it).
     */
    public static <T> List<Tie<T>> promocionTies(Mechanism m, List<T> upper, List<List<T>> groups) {
        List<Tie<T>> out = new ArrayList<>();
        List<T> ups = promocionUppers(m, upper);
        List<int[]> lows = promocionLowers(m, groups);
        for (int i = 0; i < Math.min(ups.size(), lows.size()); i++) {
            int[] at = lows.get(i);
            out.add(new Tie<>(ups.get(i), groups.get(at[0]).get(at[1])));
        }
        return out;
    }

    private static <T> List<T> promocionUppers(Mechanism m, List<T> upper) {
        List<T> out = new ArrayList<>();
        if (m != null) {
            pick(out, m.upperPlaces(), upper);
        }
        return out;
    }

    /** {group, index} of each lower entrant: place by place, group by group. */
    private static <T> List<int[]> promocionLowers(Mechanism m, List<List<T>> groups) {
        List<int[]> out = new ArrayList<>();
        if (m == null || m.lowerPlaces() == null || groups == null) {
            return out;
        }
        for (Integer p : m.lowerPlaces()) {
            for (int g = 0; g < groups.size(); g++) {
                List<T> t = groups.get(g);
                if (p != null && t != null && p >= 1 && p <= t.size()) {
                    out.add(new int[] { g, p - 1 });
                }
            }
        }
        return out;
    }

    /**
     * C2-14: the moves a {@code promocion} makes once its ties are decided: each tie the lower club won is a swap (the
     * upper club goes down into the winner's group). {@code winner} gives a tie's winner (through {@link #tieWinner};
     * null while undecided: that tie moves nobody yet). The same for the player's club and the AI's (D31).
     */
    public static <T> List<Swap<T>> promocionSwaps(Mechanism m, List<T> upper, List<List<T>> groups,
            Function<Tie<T>, T> winner) {
        List<Swap<T>> out = new ArrayList<>();
        List<T> ups = promocionUppers(m, upper);
        List<int[]> lows = promocionLowers(m, groups);
        for (int i = 0; i < Math.min(ups.size(), lows.size()); i++) {
            int[] at = lows.get(i);
            Tie<T> tie = new Tie<>(ups.get(i), groups.get(at[0]).get(at[1]));
            T w = winner.apply(tie);
            if (w != null && w.equals(tie.lower())) {
                out.add(new Swap<>(tie.upper(), tie.lower(), at[0]));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ round

    /**
     * C2-14 {@code round} (a promotion round such as the Regionalliga Aufstiegsrunde): the entrants are the top
     * {@code qualify} clubs (default 1) of each regional league, the winners of every league first (league order),
     * then the runners-up. Each entry is {@code {league, index}}.
     */
    public static <T> List<int[]> roundEntrants(Mechanism m, List<List<T>> leagues) {
        List<int[]> out = new ArrayList<>();
        if (m == null || leagues == null) {
            return out;
        }
        int q = m.qualify() != null ? Math.max(1, m.qualify()) : 1;
        for (int place = 0; place < q; place++) {
            for (int g = 0; g < leagues.size(); g++) {
                List<T> t = leagues.get(g);
                if (t != null && place < t.size()) {
                    out.add(new int[] { g, place });
                }
            }
        }
        return out;
    }

    /**
     * C2-14: the round's groups: {@code entrants / groupSize} groups (at least one), the entrants dealt in turn (the
     * first to group 1, the second to group 2...), so the league winners spread over the groups before the
     * runners-up. Deterministic: the same entrants always make the same groups.
     */
    public static <T> List<List<T>> roundGroups(Mechanism m, List<T> entrants) {
        List<List<T>> out = new ArrayList<>();
        if (entrants == null || entrants.isEmpty()) {
            return out;
        }
        int size = m != null && m.groupSize() != null ? Math.max(2, m.groupSize()) : entrants.size();
        int n = Math.max(1, entrants.size() / size);
        for (int g = 0; g < n; g++) {
            out.add(new ArrayList<>());
        }
        for (int i = 0; i < entrants.size(); i++) {
            out.get(i % n).add(entrants.get(i));
        }
        return out;
    }

    /**
     * C2-14: a round group's matches, home side first ({@link Tie#upper()} is the home club), matchday by matchday
     * (the circle method); with {@code legs: 2} (the default) the return matches follow, home and away swapped.
     */
    public static <T> List<Tie<T>> roundFixtures(Mechanism m, List<T> group) {
        List<T> clubs = new ArrayList<>(group);
        if (clubs.size() % 2 == 1) {
            clubs.add(null); // a rest day
        }
        int k = clubs.size();
        List<Tie<T>> first = new ArrayList<>();
        for (int day = 0; day < k - 1; day++) {
            for (int i = 0; i < k / 2; i++) {
                T x = clubs.get(i);
                T y = clubs.get(k - 1 - i);
                if (x != null && y != null) {
                    first.add(day % 2 == 0 ? new Tie<>(x, y) : new Tie<>(y, x));
                }
            }
            clubs.add(1, clubs.remove(k - 1));
        }
        List<Tie<T>> out = new ArrayList<>(first);
        if (m == null || m.legs() == null || m.legs() != 1) {
            for (Tie<T> f : first) {
                out.add(new Tie<>(f.lower(), f.upper()));
            }
        }
        return out;
    }

    /**
     * C2-14: who goes up from the round: the group winners in group order, then the runners-up, until {@code count}
     * clubs (default one per group). Each table is a group's final order, top first.
     */
    public static <T> List<T> roundPromoted(Mechanism m, List<List<T>> groupTables) {
        List<T> out = new ArrayList<>();
        if (groupTables == null || groupTables.isEmpty()) {
            return out;
        }
        int n = m != null && m.count() != null ? m.count() : groupTables.size();
        for (int place = 0; out.size() < n; place++) {
            boolean any = false;
            for (List<T> t : groupTables) {
                if (t != null && place < t.size() && out.size() < n) {
                    out.add(t.get(place));
                    any = true;
                }
            }
            if (!any) {
                break;
            }
        }
        return out;
    }

    /**
     * C2-14: the swaps when {@code promoted} clubs go up (a round's winners): as many of the upper level's bottom
     * clubs go down, the bottom club first, each into the group its partner came from ({@code fromGroup}, -1 when the
     * caller places it by {@code assign}). Never more than half the upper table.
     */
    public static <T> List<Swap<T>> upSwaps(List<T> upper, List<T> promoted, List<Integer> fromGroup) {
        List<Swap<T>> out = new ArrayList<>();
        if (upper == null || promoted == null) {
            return out;
        }
        int n = Math.min(promoted.size(), upper.size() / 2);
        for (int i = 0; i < n; i++) {
            int g = fromGroup != null && i < fromGroup.size() && fromGroup.get(i) != null ? fromGroup.get(i) : -1;
            out.add(new Swap<>(upper.get(upper.size() - 1 - i), promoted.get(i), g));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ averages

    /** C2-14: one season of a club at the level: its points and matches played. */
    public record SeasonRecord(int points, int played) {
    }

    /** C2-14: the seasons {@code averages} counts: the era's value when it has one, else {@code seasons}, else 3. */
    public static int averageSeasons(Mechanism m, Integer eraValue) {
        if (eraValue != null && eraValue > 0) {
            return eraValue;
        }
        return m != null && m.seasons() != null && m.seasons() > 0 ? m.seasons() : 3;
    }

    /**
     * C2-14: a club's points average (points per game) over its last {@code seasons} seasons at the level, the
     * current season first in {@code history}. A club with fewer seasons there (just promoted) is averaged over the
     * seasons it has (Argentina's promedios). 0 with no game played.
     */
    public static double pointsAverage(List<SeasonRecord> history, int seasons) {
        int points = 0;
        int played = 0;
        for (int i = 0; history != null && i < Math.min(seasons, history.size()); i++) {
            SeasonRecord r = history.get(i);
            if (r != null) {
                points += r.points();
                played += r.played();
            }
        }
        return played > 0 ? (double) points / played : 0.0;
    }

    /**
     * C2-14 {@code averages}: the {@code count} clubs (default 2, never more than half the table) of the final
     * {@code table} with the lowest {@link #pointsAverage} go down, the lowest first; on an equal average the club
     * lower in this season's table goes first. {@code minSeasons} is the data's note of the shortest record the rule
     * averages; a club with fewer seasons is averaged over those it has. The same call for the player's club and the
     * AI's (D31).
     *
     * @param history    a club's seasons at this level, the current one first
     * @param eraSeasons the era's {@code league.averageSeasons} when it has one, else null
     */
    public static <T> List<T> averagesRelegated(Mechanism m, List<T> table, Function<T, List<SeasonRecord>> history,
            Integer eraSeasons) {
        List<T> out = new ArrayList<>();
        if (table == null || table.isEmpty()) {
            return out;
        }
        int seasons = averageSeasons(m, eraSeasons);
        int n = Math.min(m != null && m.count() != null ? m.count() : 2, table.size() / 2);
        List<Integer> order = new ArrayList<>();
        double[] avg = new double[table.size()];
        for (int i = 0; i < table.size(); i++) {
            order.add(i);
            avg[i] = pointsAverage(history.apply(table.get(i)), seasons);
        }
        order.sort((a, b) -> {
            int c = Double.compare(avg[a], avg[b]);
            return c != 0 ? c : Integer.compare(b, a); // lower in the table first
        });
        for (int i = 0; i < n; i++) {
            out.add(table.get(order.get(i)));
        }
        return out;
    }
}
