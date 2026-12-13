package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-13 (COMPETITIONS_V2 2.5, D73): the qualification graph of {@code qualification.json}. A record names a target
 * competition, the seasons it covers and its edges, each from an outcome of a finished edition (a league place, a cup's
 * winner or runner-up, a stage reached, the holders, a committee list) to an entry of the target:
 *
 * <pre>
 * { "to": "fa-cup", "from": "1888-89", "until": "1926-27", "count": 16,
 *   "edges": [ { "source": "HOLDER" }, { "source": "STAGE", "stage": "L16" },
 *              { "source": "LEAGUE_PLACE", "pyramid": "england-fl", "level": 1, "places": [1], "fill": true } ],
 *   "constraints": ["notAlreadyIn"], "fallback": "NEXT_PLACE" }
 * </pre>
 *
 * <ul>
 * <li><b>Edges</b> are taken in order; a club enters once (the first edge that names it, {@code notAlreadyIn} always
 * holds), the record's {@code count} (or the caller's limit) caps the total.</li>
 * <li><b>Fallback</b> ({@code NEXT_PLACE} / {@code RUNNER_UP}, the edge's own or the record's): when the club an edge
 * names is already in, excluded or cannot field a side, the next club of the same outcome takes its place (the next
 * table place, the cup's runner-up); {@code NONE}: nobody. {@code CUP_RUNNER_UP_IF_DOUBLE} names the runner-up only when
 * the winner qualified elsewhere (by another edge, or excluded: in the European Cup).</li>
 * <li><b>Constraints</b>: {@code excludeIfIn} (clubs entered in those competitions stay out), {@code oneClubPerCity}.</li>
 * <li><b>Qualification day</b>: each source is read as its last edition finished by that day of the target's start
 * year ({@link #qualificationDate}); no day: the last finished edition.</li>
 * <li><b>closed</b>: only the clubs the edges name enter (a continental cup); otherwise every eligible club enters and
 * the edges name who is exempt (the FA Cup).</li>
 * </ul>
 * A national cup reads its exemptions here ({@link CupEntry#next}, {@link CupStructure#entry}); AI clubs and the
 * player's club alike (D31). {@code PYRAMID} edges stay with the pyramid's moves ({@code PyramidSeason}), and
 * {@code topFlights} / {@code perAssociation} wait for the continental cups: both resolve to nobody here.
 *
 * <p>CONT-05 (CONTINENTAL_CUPS 3.1): the continental entry edges. {@code CHAMPION} and {@code RUNNER_UP} are a league's
 * place 1 and 2 (a {@code competition} or a {@code pyramid} level); {@code HOLDER} names the target's last winner;
 * {@code CUP_WINNER} with the {@code RUNNER_UP} fallback passes the slot to the cup's runner-up when the winner is
 * already in or excluded; {@code WINNER_OF} is the winner of another edition ({@link Outcomes#winnerOf}, the
 * Intercontinental); {@code WITHDRAWAL} is a data row that empties a slot: its {@code clubs} never enter and the edge
 * that names one gives its place to nobody (no fallback), its {@code competition} feeds nobody. The design's lower-case
 * names ({@code cup-winner}, {@code winner-of}) parse to the same sources. The one-UEFA-cup rule is the data's
 * {@code excludeIfIn} resolved in order ({@link ContinentalEntry}).
 *
 * <p>CONT-06: {@code INVITATION} with a {@code cities} list is the Fairs Cup's entry: one club per listed city, the
 * best-placed free club of the edge's table (a club in a higher cup is not free, so its city's next club takes it);
 * without a city list it is still the named {@code clubs}. {@code REGIONAL} is an organiser's fixed national slots (the
 * Mitropa Cup): the top {@code count} free clubs of the edge's table or of its {@code country}'s top flight.
 */
public final class Qualification {

    public static final String LEAGUE_PLACE = "LEAGUE_PLACE";
    public static final String CUP_WINNER = "CUP_WINNER";
    public static final String CUP_RUNNER_UP_IF_DOUBLE = "CUP_RUNNER_UP_IF_DOUBLE";
    public static final String HOLDER = "HOLDER";
    public static final String INVITATION = "INVITATION";
    public static final String NOMINEE = "NOMINEE";
    public static final String STAGE = "STAGE";
    /** ARG67-05a: a {@code STAGE} edge's stage: the winners of each group of a groups stage (the Torneo Regional's). */
    public static final String GROUP_WINNERS = "GW";
    /** CONT-05: a league's place 1 (the country's champion). */
    public static final String CHAMPION = "CHAMPION";
    /** CONT-05: the winner of another competition's edition (EC and Libertadores winners into the Intercontinental). */
    public static final String WINNER_OF = "WINNER_OF";
    /** CONT-05: a dated row that empties a slot (a club or a whole source withdraws). */
    public static final String WITHDRAWAL = "WITHDRAWAL";
    /** CONT-06: an organiser's fixed national slots (the Mitropa Cup): the top {@code count} free clubs of a country. */
    public static final String REGIONAL = "REGIONAL";
    /** ARG67-12: a fixed place: the named clubs (or a league's clubs at its places) enter without playing the qualifier. */
    public static final String FIXED = "FIXED";
    /** ARG67-12: a deciding match between two entrants (named, or ranked in a table); the winner takes the place. */
    public static final String PLAYOFF = "PLAYOFF";

    /** ARG67-12: a play-off's tie rules, when the match ends level. */
    public static final String EXTRA_TIME = "EXTRA_TIME";
    public static final String REPLAY = "REPLAY";
    public static final String PENALTIES = "PENALTIES";
    public static final String GOALS_FOR = "GOALS_FOR";
    /** ARG67-12: a play-off's venue rules: the first-named entrant hosts, or a neutral ground. */
    public static final String VENUE_HOME = "home";
    public static final String VENUE_NEUTRAL = "neutral";

    public static final String NEXT_PLACE = "NEXT_PLACE";
    /** A fallback (the cup's runner-up, the next place); as a source (CONT-05) a league's place 2. */
    public static final String RUNNER_UP = "RUNNER_UP";
    public static final String NONE = "NONE";
    /** ER66-03: the fallback word of an edge copy that put a club in because the cup winner could not take the place. */
    public static final String PASSED_ON = "PASSED_ON";
    /** ARG67-04: a {@code LEAGUE_PLACE} edge's {@code season}: the league season of the target edition's year */
    public static final String CURRENT = "current";
    /** ARG67-04: a {@code LEAGUE_PLACE} edge's {@code season}: the league season of the year before */
    public static final String PREVIOUS = "previous";

    public static final String ONE_CLUB_PER_CITY = "oneClubPerCity";

    /**
     * One edge: its source and the fields that source reads. {@code round}: the round the clubs it names enter (null:
     * the target's own rule); {@code fallback}: the edge's own (null: the record's); {@code qualificationDay}: the
     * edge's own day (null: the record's). ER66-03: {@code league} on a {@code CUP_WINNER} edge is the league whose
     * clubs may take the place (the League Cup's Fairs place is for a Division 1 club): a winner outside its table
     * passes the place to the best free club of that table, and the pick carries {@link #PASSED_ON} as its fallback.
     * ARG67-01b: {@code perSection} on a {@code LEAGUE_PLACE} edge takes its places in each section (zone) of the
     * table in turn ({@link Outcomes#sections}), the first section first (the Metropolitano's six of each zone).
     * ARG67-04: {@code season} on a {@code LEAGUE_PLACE} edge ({@link #CURRENT} | {@link #PREVIOUS}) reads the final
     * table of that season of the league ({@link Outcomes#seasonTable}: the target edition's year, or the year before)
     * instead of its last table finished by the qualification day; null keeps the last finished one. ARG67-22: a
     * {@code season} edge's {@code clubs} are history's holders of its places, used only when the world holds no table
     * of that season (a season before the career's start, D17).
     * ARG67-24: {@code story} is the language key of the edge's history line (the real route of the clubs it names:
     * "In 1969 the Cordoba place went to Talleres after a play-off ..."), shown on their card and start step; {@code storyClubs} are the clubs it tells of (named
     * in {@code clubs} too, where the source reads them).
     */
    public record Edge(String source, String competition, String pyramid, Integer level, boolean topFlights,
            List<Integer> places, boolean fill, String stage, Integer count, List<String> clubs, String round,
            String fallback, MonthDay qualificationDay, String country, List<City> cities, String league,
            boolean perSection, String tieRule, String venue, String season, String story, List<String> storyClubs) {

        /** An edge with no {@code story} (every source before ARG67-24). */
        public Edge(String source, String competition, String pyramid, Integer level, boolean topFlights,
                List<Integer> places, boolean fill, String stage, Integer count, List<String> clubs, String round,
                String fallback, MonthDay qualificationDay, String country, List<City> cities, String league,
                boolean perSection, String tieRule, String venue, String season) {
            this(source, competition, pyramid, level, topFlights, places, fill, stage, count, clubs, round, fallback,
                    qualificationDay, country, cities, league, perSection, tieRule, venue, season, null, null);
        }

        /** An edge with no {@code season} (every source before ARG67-04). */
        public Edge(String source, String competition, String pyramid, Integer level, boolean topFlights,
                List<Integer> places, boolean fill, String stage, Integer count, List<String> clubs, String round,
                String fallback, MonthDay qualificationDay, String country, List<City> cities, String league,
                boolean perSection, String tieRule, String venue) {
            this(source, competition, pyramid, level, topFlights, places, fill, stage, count, clubs, round, fallback,
                    qualificationDay, country, cities, league, perSection, tieRule, venue, null);
        }

        /** An edge with no tie or venue rule (every source before ARG67-12). */
        public Edge(String source, String competition, String pyramid, Integer level, boolean topFlights,
                List<Integer> places, boolean fill, String stage, Integer count, List<String> clubs, String round,
                String fallback, MonthDay qualificationDay, String country, List<City> cities, String league,
                boolean perSection, String season) {
            this(source, competition, pyramid, level, topFlights, places, fill, stage, count, clubs, round, fallback,
                    qualificationDay, country, cities, league, perSection, null, null, season);
        }

        /** An edge before ARG67-04 and ARG67-12 (no season, no tie or venue rule). */
        public Edge(String source, String competition, String pyramid, Integer level, boolean topFlights,
                List<Integer> places, boolean fill, String stage, Integer count, List<String> clubs, String round,
                String fallback, MonthDay qualificationDay, String country, List<City> cities, String league,
                boolean perSection) {
            this(source, competition, pyramid, level, topFlights, places, fill, stage, count, clubs, round, fallback,
                    qualificationDay, country, cities, league, perSection, null, null, null);
        }

        /** An edge read in one table (every source before ARG67-01b). */
        public Edge(String source, String competition, String pyramid, Integer level, boolean topFlights,
                List<Integer> places, boolean fill, String stage, Integer count, List<String> clubs, String round,
                String fallback, MonthDay qualificationDay, String country, List<City> cities, String league) {
            this(source, competition, pyramid, level, topFlights, places, fill, stage, count, clubs, round, fallback,
                    qualificationDay, country, cities, league, false);
        }

        /** An edge with no country and no city list (every source before CONT-06). */
        public Edge(String source, String competition, String pyramid, Integer level, boolean topFlights,
                List<Integer> places, boolean fill, String stage, Integer count, List<String> clubs, String round,
                String fallback, MonthDay qualificationDay) {
            this(source, competition, pyramid, level, topFlights, places, fill, stage, count, clubs, round, fallback,
                    qualificationDay, null, List.of(), null);
        }
    }

    /**
     * CONT-06: one city of an {@code INVITATION} edge's list (the Fairs Cup's trade-fair cities): its id (a places.json
     * id, matched against a club's town) and the clubs that belong to it as data ids (used while clubs carry no town).
     */
    public record City(String id, List<String> clubs) {
    }

    /** One record of {@code qualification.json}. */
    public record Rule(String to, int from, int until, MonthDay qualificationDay, List<Edge> edges,
            Set<String> constraints, List<String> excludeIfIn, String fallback, Integer count, boolean closed) {

        /** The edges of a source, in order. */
        public List<Edge> edges(String source) {
            List<Edge> out = new ArrayList<>();
            for (Edge e : edges) {
                if (source.equals(e.source())) {
                    out.add(e);
                }
            }
            return out;
        }

        /** The day the sources are read for the edition starting {@code startYear} (null: no day, the last finished). */
        public LocalDate qualificationDate(int startYear) {
            return qualificationDay != null ? qualificationDay.atYear(startYear) : null;
        }

        /** The day an edge's source is read: its own day, else the record's (null: the last finished). */
        public LocalDate qualificationDate(Edge e, int startYear) {
            return e.qualificationDay() != null ? e.qualificationDay().atYear(startYear) : qualificationDate(startYear);
        }
    }

    /**
     * What the graph reads from the world: each source as its last edition finished by the qualification day. A
     * competition id is a data id; {@code null} names the target itself (and, for a table, the target's own league).
     */
    public interface Outcomes {

        /** The winners of the competition's last edition finished by {@code by} (null: the last finished), or null. */
        Long holder(String competition, LocalDate by);

        /** The finalists of a cup's last finished edition, winner first (empty: none). */
        List<Long> finalists(String competition, LocalDate by);

        /** A league's last final table, top first ({@code competition} a league id; null: the target's league). */
        List<Long> table(String competition, LocalDate by);

        /** The last final table of the league at {@code level} of a pyramid, top first. */
        List<Long> table(String pyramid, int level, LocalDate by);

        /**
         * The clubs that reached {@code stage} of the competition's last finished edition, furthest first (the
         * holders first), by id on an equal run: {@code L16} the round with sixteen clubs left (counted back from the
         * final), {@code QF}, {@code SF}, {@code F}.
         */
        List<Long> reached(String competition, String stage, LocalDate by);

        /** The clubs entered in a competition's edition of the target's season (excludeIfIn). */
        Set<Long> entrants(String competition);

        /** A club by its data id (an invitation list), or null. */
        Long club(String dataId);

        /** A club's town (oneClubPerCity), or null. */
        String town(Long club);

        /**
         * CONT-05: the winner of {@code competition}'s edition that feeds the target ({@code WINNER_OF}); by default its
         * last finished edition's winner, as {@link #holder}. A continental world maps the edition by season keys.
         */
        default Long winnerOf(String competition, LocalDate by) {
            return holder(competition, by);
        }

        /**
         * CONT-06: the last final table of a country's top flight ({@code REGIONAL} with no competition of its own),
         * top first; empty by default (a world that does not hold the country's league).
         */
        default List<Long> topFlight(String country, LocalDate by) {
            return List.of();
        }

        /**
         * ARG67-01b: a league's last table by section (its zones), each top first, in section order ({@code perSection}
         * edges); by default one section, the whole {@link #table}.
         */
        default List<List<Long>> sections(String competition, LocalDate by) {
            return List.of(table(competition, by));
        }

        /**
         * ARG67-12: the goals of one {@code PLAYOFF} match: {@code stage} 0 the match, 1 its extra time (the goals of
         * the extra half-hours only), 2 the replay, 3 the penalty shoot-out (kicks scored). Returns {home goals, away
         * goals} for the {@code home} club named first; by default a goalless match, so every tie rule reaches its last
         * resort. A seeded world makes the result deterministic.
         */
        default int[] playOffGoals(Long home, Long away, int stage) {
            return new int[] { 0, 0 };
        }

        /** ARG67-12: a club's goals scored in the table it came from ({@code GOALS_FOR}); 0 by default. */
        default int goalsFor(Long club, LocalDate by) {
            return 0;
        }

        /**
         * ARG67-04: the final table of the league's season starting in {@code seasonYear} ({@code season} edges), top
         * first: a {@code pyramid} level's league when {@code pyramid} is given, else {@code competition}'s; by default
         * the last finished table (a world that keeps no seasons apart).
         */
        default List<Long> seasonTable(String competition, String pyramid, int level, int seasonYear) {
            return pyramid != null ? table(pyramid, level, null) : table(competition, null);
        }

        /**
         * ARG67-23: the winner of a league mini-tournament's edition of {@code seasonYear} and its final against the
         * champion ({@link MiniTournament}), or null while it is not decided or the world does not play it.
         */
        default Long seasonWinner(String competition, int seasonYear) {
            return null;
        }

        /**
         * ARG67-23: true while the world will still decide that edition (its league is played and the final is not);
         * false when it is decided or the world does not play it (then history's holders stand, D17).
         */
        default boolean seasonPending(String competition, int seasonYear) {
            return false;
        }
    }

    /**
     * ARG67-23: true for a {@code PLAYOFF} edge whose entrants come out of a league mini-tournament: it names a
     * {@code competition} and no table places (the Torneo de los 4 and its final against the champion); its winner is
     * that competition's edition of the edge's {@code season} ({@link #CURRENT} by default).
     */
    public static boolean miniPlayoff(Edge e) {
        return e != null && PLAYOFF.equals(e.source()) && e.competition() != null && e.pyramid() == null
                && (e.places() == null || e.places().isEmpty());
    }

    /** ARG67-23: the season a mini-tournament {@code PLAYOFF} edge reads for the target edition of {@code startYear}. */
    public static int miniSeason(Edge e, int startYear) {
        return PREVIOUS.equals(e.season()) ? startYear - 1 : startYear;
    }

    /** The clubs that qualify, in order, each with the edge that named it. */
    public record Result(Map<Long, Edge> picks) {

        public List<Long> clubs() {
            return new ArrayList<>(picks.keySet());
        }

        /** The clubs named by an edge of a source. */
        public Set<Long> by(String source) {
            Set<Long> out = new HashSet<>();
            picks.forEach((c, e) -> {
                if (source.equals(e.source())) {
                    out.add(c);
                }
            });
            return out;
        }
    }

    private Qualification() {
    }

    // ------------------------------------------------------------------------------------------------ resolving

    /**
     * Resolves a rule.
     *
     * @param startYear the target edition's start year (the qualification day's year)
     * @param eligible a club that can enter at all (an XI and a ground, a member of the cup's association)
     * @param limit at most this many clubs (0 or less: the rule's {@code count}, else no cap)
     */
    public static Result resolve(Rule rule, Outcomes world, int startYear, Predicate<Long> eligible, int limit) {
        int cap = limit > 0 ? limit : rule.count() != null ? rule.count() : Integer.MAX_VALUE;
        Map<Long, Edge> picks = new LinkedHashMap<>();
        Set<Long> excluded = new HashSet<>();
        for (String c : rule.excludeIfIn() != null ? rule.excludeIfIn() : List.<String>of()) {
            excluded.addAll(world.entrants(c));
        }
        Set<Long> withdrawn = new HashSet<>();
        Set<String> withdrawnSources = new HashSet<>();
        for (Edge e : rule.edges(WITHDRAWAL)) {
            for (String d : e.clubs() != null ? e.clubs() : List.<String>of()) {
                Long c = world.club(d);
                if (c != null) {
                    withdrawn.add(c);
                }
            }
            if (e.competition() != null) {
                withdrawnSources.add(e.competition());
            }
        }
        Set<String> towns = new HashSet<>();
        Set<String> invitedCities = new HashSet<>(); // CONT-06: one club per city across the rule's city edges
        boolean perCity = rule.constraints() != null && rule.constraints().contains(ONE_CLUB_PER_CITY);
        Predicate<Long> free = id -> id != null && !withdrawn.contains(id) && !picks.containsKey(id)
                && !excluded.contains(id) && eligible.test(id) && !(perCity && world.town(id) != null && towns.contains(world.town(id)));
        for (Edge e : rule.edges()) {
            if (picks.size() >= cap) {
                break;
            }
            String fallback = e.fallback() != null ? e.fallback() : rule.fallback() != null ? rule.fallback() : NONE;
            boolean walk = NEXT_PLACE.equals(fallback) || RUNNER_UP.equals(fallback);
            LocalDate by = rule.qualificationDate(e, startYear);
            List<Long> named = new ArrayList<>();
            String source = e.source() == null ? "" : e.source();
            boolean passedOn = false;
            if (WITHDRAWAL.equals(source) || (e.competition() != null && withdrawnSources.contains(e.competition()))) {
                continue;
            }
            switch (source) {
            case HOLDER: {
                Long h = world.holder(e.competition(), by);
                if (free.test(h)) {
                    named.add(h);
                }
                break;
            }
            case WINNER_OF: {
                Long w = world.winnerOf(e.competition(), by);
                if (free.test(w)) {
                    named.add(w);
                }
                break;
            }
            case CUP_WINNER: {
                List<Long> f = world.finalists(e.competition(), by);
                if (e.league() != null) { // ER66-03: only a club of that league; else the place passes down its table
                    Long w = f.isEmpty() ? null : f.get(0);
                    if (w == null || withdrawn.contains(w)) {
                        break;
                    }
                    if (free.test(w) && world.table(e.league(), by).contains(w)) {
                        named.add(w);
                        break;
                    }
                    for (Long c : world.table(e.league(), by)) {
                        if (free.test(c)) {
                            named.add(c);
                            passedOn = true;
                            break;
                        }
                    }
                    break;
                }
                for (int i = 0; i < f.size() && named.isEmpty() && (i == 0 || walk); i++) {
                    if (withdrawn.contains(f.get(i))) {
                        break; // the slot is empty, not passed on
                    }
                    if (free.test(f.get(i))) {
                        named.add(f.get(i));
                    }
                }
                break;
            }
            case CUP_RUNNER_UP_IF_DOUBLE: {
                List<Long> f = world.finalists(e.competition(), by);
                Edge winnerBy = f.isEmpty() ? null : picks.get(f.get(0));
                boolean elsewhere = winnerBy != null && !(CUP_WINNER.equals(winnerBy.source())
                        && java.util.Objects.equals(winnerBy.competition(), e.competition()));
                if (f.size() > 1 && (elsewhere || excluded.contains(f.get(0))) && free.test(f.get(1))) {
                    named.add(f.get(1));
                }
                break;
            }
            case LEAGUE_PLACE:
                if (e.season() != null && e.places() != null && !e.places().isEmpty() && !e.topFlights()) {
                    // ARG67-04: the places of the league's season the edge names (this year's or last year's)
                    int year = PREVIOUS.equals(e.season()) ? startYear - 1 : startYear;
                    List<Long> table = world.seasonTable(e.competition(), e.pyramid(), e.level() != null ? e.level() : 1,
                            year);
                    if (table.isEmpty() && e.clubs() != null) {
                        // ARG67-22: a season the world did not play (before the career's start, or a names-only league
                        // with no club list): the edge's named clubs are history's holders of its places (D17)
                        for (String d : e.clubs()) {
                            Long c = world.club(d);
                            if (free.test(c) && !named.contains(c)) {
                                named.add(c);
                            }
                        }
                        break;
                    }
                    named.addAll(places(e, e.places(), table, free, withdrawn, walk, cap - picks.size()));
                    break;
                }
                named.addAll(places(e, e.places(), world, by, free, withdrawn, walk, cap - picks.size()));
                break;
            case CHAMPION:
                named.addAll(places(e, List.of(1), world, by, free, withdrawn, walk, cap - picks.size()));
                break;
            case RUNNER_UP:
                named.addAll(places(e, List.of(2), world, by, free, withdrawn, walk, cap - picks.size()));
                break;
            case STAGE: {
                int want = e.count() != null ? e.count() : Integer.MAX_VALUE;
                for (Long c : world.reached(e.competition(), e.stage(), by)) {
                    if (named.size() >= want) {
                        break;
                    }
                    if (free.test(c) && !named.contains(c)) {
                        named.add(c);
                    }
                }
                break;
            }
            case INVITATION:
                if (e.cities() != null && !e.cities().isEmpty()) {
                    named.addAll(invited(e, world, by, free, invitedCities));
                    break;
                }
                // fall through: a named list of clubs
            case NOMINEE:
                for (String d : e.clubs() != null ? e.clubs() : List.<String>of()) {
                    Long c = world.club(d);
                    if (free.test(c) && !named.contains(c)) {
                        named.add(c);
                    }
                }
                break;
            case REGIONAL:
                named.addAll(regional(e, world, by, free));
                break;
            case FIXED: { // ARG67-12: no fallback, the named place is the club's
                for (String d : e.clubs() != null ? e.clubs() : List.<String>of()) {
                    Long c = world.club(d);
                    if (free.test(c) && !named.contains(c)) {
                        named.add(c);
                    }
                }
                if (e.places() != null && !e.places().isEmpty() && (e.competition() != null || e.pyramid() != null)) {
                    named.addAll(places(e, e.places(), world, by, free, withdrawn, false, cap - picks.size()));
                }
                break;
            }
            case PLAYOFF: {
                if (miniPlayoff(e)) { // ARG67-23: the mini-tournament's winner; history's holder where none is played
                    int season = miniSeason(e, startYear);
                    Long w = world.seasonWinner(e.competition(), season);
                    if (w == null && !world.seasonPending(e.competition(), season)) {
                        for (String d : e.clubs() != null ? e.clubs() : List.<String>of()) {
                            Long c = world.club(d);
                            if (free.test(c)) {
                                w = c;
                                break;
                            }
                        }
                    }
                    if (w != null && free.test(w)) {
                        named.add(w);
                    }
                    break;
                }
                Long w = playOff(e, world, by, free);
                if (w != null) {
                    named.add(w);
                }
                break;
            }
            default:
                break; // PYRAMID: the pyramid's moves; topFlights: the continental cups (later cards)
            }
            for (Long c : named) {
                if (picks.size() >= cap) {
                    break;
                }
                if (free.test(c)) {
                    picks.put(c, passedOn ? passedOnCopy(e) : e);
                    if (perCity && world.town(c) != null) {
                        towns.add(world.town(c));
                    }
                }
            }
        }
        return new Result(Collections.unmodifiableMap(picks));
    }

    /**
     * ARG67-24: the history lines (language keys) of the closed rows whose edges name the club and carry a story, in row
     * order, each once.
     */
    public static List<String> stories(List<Rule> rules, String clubDataId) {
        List<String> out = new ArrayList<>();
        for (Rule r : rules) {
            for (Edge e : r.edges()) {
                if (r.closed() && e.story() != null && clubDataId != null
                        && e.storyClubs() != null && e.storyClubs().contains(clubDataId) && !out.contains(e.story())) {
                    out.add(e.story());
                }
            }
        }
        return out;
    }

    /** ER66-03: the edge as a pass-on pick shows it: the same edge with {@link #PASSED_ON} as its fallback. */
    private static Edge passedOnCopy(Edge e) {
        return new Edge(e.source(), e.competition(), e.pyramid(), e.level(), e.topFlights(), e.places(), e.fill(),
                e.stage(), e.count(), e.clubs(), e.round(), PASSED_ON, e.qualificationDay(), e.country(), e.cities(),
                e.league(), e.perSection(), e.tieRule(), e.venue(), e.season(), e.story(), e.storyClubs());
    }

    /**
     * ARG67-12: a {@code PLAYOFF} edge's winner. The entrants are its free {@code clubs} (named), else the clubs at its
     * {@code places} of a table (ranked); the first two meet, the first hosting unless the venue rule is
     * {@code neutral}. One entrant alone takes the place, none leaves it empty. A level match goes by the tie rule:
     * {@code EXTRA_TIME} then the shoot-out, {@code REPLAY} (hosts swapped unless neutral) then the shoot-out,
     * {@code PENALTIES}, {@code GOALS_FOR} (the greater goals scored in the table wins); a last tie goes to the
     * first-named entrant.
     */
    static Long playOff(Edge e, Outcomes world, LocalDate by, Predicate<Long> free) {
        List<Long> in = new ArrayList<>();
        for (String d : e.clubs() != null ? e.clubs() : List.<String>of()) {
            Long c = world.club(d);
            if (free.test(c) && !in.contains(c)) {
                in.add(c);
            }
        }
        if (in.isEmpty() && e.places() != null && (e.competition() != null || e.pyramid() != null)) {
            List<Long> table = e.pyramid() != null ? world.table(e.pyramid(), e.level() != null ? e.level() : 1, by)
                    : world.table(e.competition(), by);
            for (Integer p : e.places()) {
                if (p != null && p >= 1 && p <= table.size() && free.test(table.get(p - 1))
                        && !in.contains(table.get(p - 1))) {
                    in.add(table.get(p - 1));
                }
            }
        }
        if (in.size() < 2) {
            return in.isEmpty() ? null : in.get(0);
        }
        Long a = in.get(0);
        Long b = in.get(1);
        String rule = e.tieRule() != null ? e.tieRule() : PENALTIES;
        int[] g = world.playOffGoals(a, b, 0);
        if (g[0] != g[1]) {
            return g[0] > g[1] ? a : b;
        }
        switch (rule) {
        case EXTRA_TIME: {
            int[] x = world.playOffGoals(a, b, 1);
            if (x[0] != x[1]) {
                return x[0] > x[1] ? a : b;
            }
            break;
        }
        case REPLAY: {
            boolean neutral = VENUE_NEUTRAL.equals(e.venue());
            int[] r = neutral ? world.playOffGoals(a, b, 2) : world.playOffGoals(b, a, 2);
            int ga = neutral ? r[0] : r[1];
            int gb = neutral ? r[1] : r[0];
            if (ga != gb) {
                return ga > gb ? a : b;
            }
            break;
        }
        case GOALS_FOR:
            return world.goalsFor(b, by) > world.goalsFor(a, by) ? b : a;
        default:
            break;
        }
        int[] k = world.playOffGoals(a, b, 3);
        return k[1] > k[0] ? b : a;
    }

    /**
     * CONT-06: an {@code INVITATION} edge with a city list (the Fairs Cup): down the edge's table, the best-placed free
     * club of each listed city whose city has no club yet; a club already in a higher cup ({@code excludeIfIn}) is not
     * free, so its city falls to the next club of that city. At most {@code count} clubs (null: one per city).
     */
    private static List<Long> invited(Edge e, Outcomes world, LocalDate by, Predicate<Long> free, Set<String> taken) {
        Map<Long, String> byClub = new HashMap<>();
        Set<String> ids = new HashSet<>();
        for (City c : e.cities()) {
            if (c == null || c.id() == null) {
                continue;
            }
            ids.add(c.id());
            for (String d : c.clubs() != null ? c.clubs() : List.<String>of()) {
                Long id = world.club(d);
                if (id != null) {
                    byClub.putIfAbsent(id, c.id());
                }
            }
        }
        List<Long> table = e.pyramid() != null ? world.table(e.pyramid(), e.level() != null ? e.level() : 1, by)
                : world.table(e.competition(), by);
        int want = e.count() != null ? e.count() : Integer.MAX_VALUE;
        List<Long> out = new ArrayList<>();
        for (Long club : table) {
            if (out.size() >= want) {
                break;
            }
            String town = world.town(club);
            String city = town != null && ids.contains(town) ? town : byClub.get(club);
            if (city == null || taken.contains(city) || !free.test(club)) {
                continue;
            }
            taken.add(city);
            out.add(club);
        }
        return out;
    }

    /**
     * CONT-06: a {@code REGIONAL} edge's clubs (the Mitropa Cup's national slots): the top {@code count} free clubs (one
     * when unset) of the edge's table, or of its country's top flight ({@link Outcomes#topFlight}) when it names none.
     */
    private static List<Long> regional(Edge e, Outcomes world, LocalDate by, Predicate<Long> free) {
        List<Long> table = e.pyramid() != null ? world.table(e.pyramid(), e.level() != null ? e.level() : 1, by)
                : e.competition() != null ? world.table(e.competition(), by) : world.topFlight(e.country(), by);
        int want = e.count() != null ? e.count() : 1;
        List<Long> out = new ArrayList<>();
        for (Long club : table) {
            if (out.size() >= want) {
                break;
            }
            if (free.test(club) && !out.contains(club)) {
                out.add(club);
            }
        }
        return out;
    }

    /**
     * A {@code LEAGUE_PLACE} edge's clubs: the clubs at its places; with a fallback, a taken place passes to the next
     * free club down the table, so the edge names as many clubs as it has places; {@code fill}: from its first place
     * down the table until {@code room} is used.
     */
    private static List<Long> places(Edge e, List<Integer> places, Outcomes world, LocalDate by,
            Predicate<Long> free, Set<Long> withdrawn, boolean walk, int room) {
        if (e.topFlights() || places == null || places.isEmpty()) {
            return List.of();
        }
        if (e.perSection() && e.pyramid() == null && !e.fill()) { // ARG67-01b: the places of each zone in turn
            List<Long> out = new ArrayList<>();
            for (List<Long> section : world.sections(e.competition(), by)) {
                for (Long c : places(e, places, section, free, withdrawn, walk, room)) {
                    if (!out.contains(c)) {
                        out.add(c);
                    }
                }
            }
            return out;
        }
        List<Long> table = e.pyramid() != null ? world.table(e.pyramid(), e.level() != null ? e.level() : 1, by)
                : world.table(e.competition(), by);
        return places(e, places, table, free, withdrawn, walk, room);
    }

    /** One table's clubs at a {@code LEAGUE_PLACE} edge's places, as the method above describes. */
    private static List<Long> places(Edge e, List<Integer> places, List<Long> table, Predicate<Long> free,
            Set<Long> withdrawn, boolean walk, int room) {
        List<Long> out = new ArrayList<>();
        int first = Integer.MAX_VALUE;
        for (Integer p : places) {
            first = Math.min(first, p);
        }
        if (e.fill() || walk) {
            int want = e.fill() ? room : places.size();
            int used = 0; // CONT-05: a withdrawn club uses its place up (the slot stays empty)
            for (int i = Math.max(0, first - 1); i < table.size() && out.size() + used < want; i++) {
                if (withdrawn.contains(table.get(i))) {
                    used++;
                } else if (free.test(table.get(i))) {
                    out.add(table.get(i));
                }
            }
            return out;
        }
        for (Integer p : places) {
            if (p != null && p >= 1 && p <= table.size() && free.test(table.get(p - 1))) {
                out.add(table.get(p - 1));
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ data

    /**
     * The FA Cup's exemptions as the code had them before the graph (F13, {@link CupEntry}): the holders, the clubs of
     * last season's last sixteen (furthest first), topped up from the target's league table. Used by a cup with no
     * record for the season (the Scottish Cup, a test world with no data).
     */
    public static Rule defaultExemptions() {
        return new Rule(null, Integer.MIN_VALUE, Integer.MAX_VALUE, null,
                List.of(new Edge(HOLDER, null, null, null, false, null, false, null, null, null, null, null, null),
                        new Edge(STAGE, null, null, null, false, null, false, "L" + CupEntry.EXEMPT_LAST, null, null,
                                null, null, null),
                        new Edge(LEAGUE_PLACE, null, null, null, false, List.of(1), true, null, null, null, null,
                                null, null)),
                Set.of("notAlreadyIn"), List.of(), NONE, CupEntry.EXEMPT_COUNT, false);
    }

    /** The record for the target's season starting {@code startYear} (the latest {@code from} that covers it), or null. */
    public static Rule at(String to, int startYear) {
        if (to == null) {
            return null;
        }
        Rule found = null;
        for (Rule r : rules()) {
            if (to.equals(r.to()) && r.from() <= startYear && startYear <= r.until()
                    && (found == null || r.from() >= found.from())) {
                found = r;
            }
        }
        return found;
    }

    /** ARG67-10: every target's record for the season starting {@code startYear} (the latest {@code from} per target). */
    public static List<Rule> rulesAt(int startYear) {
        Map<String, Rule> found = new LinkedHashMap<>();
        for (Rule r : rules()) {
            if (r.to() != null && r.from() <= startYear && startYear <= r.until()
                    && (!found.containsKey(r.to()) || r.from() >= found.get(r.to()).from())) {
                found.put(r.to(), r);
            }
        }
        return new ArrayList<>(found.values());
    }

    /**
     * ARG67-01b: the target's earliest record (the first season its graph covers), or null; a season with no record
     * of its own reads it.
     */
    public static Rule first(String to) {
        Rule found = null;
        for (Rule r : to != null ? rules() : List.<Rule>of()) {
            if (to.equals(r.to()) && (found == null || r.from() < found.from())) {
                found = r;
            }
        }
        return found;
    }

    /** Parses one record. */
    public static Rule parse(JsonValue v) {
        return parse(v::get);
    }

    /** Parses one record from its fields (a JSON object's, a loaded record's). */
    static Rule parse(Function<String, JsonValue> field) {
        List<Edge> edges = new ArrayList<>();
        for (JsonValue e = child(field.apply("edges")); e != null; e = e.next) {
            edges.add(edge(e));
        }
        String until = str(field.apply("until"));
        MonthDay md = monthDay(str(field.apply("qualificationDay")));
        JsonValue count = field.apply("count");
        JsonValue closed = field.apply("closed");
        return new Rule(str(field.apply("to")), TieRules.seasonYear(str(field.apply("from"))),
                until != null ? TieRules.seasonYear(until) : Integer.MAX_VALUE, md, edges,
                new HashSet<>(strings(field.apply("constraints"))), strings(field.apply("excludeIfIn")),
                str(field.apply("fallback")), count != null && count.isNumber() ? count.asInt() : null,
                closed != null && closed.isBoolean() && closed.asBoolean());
    }

    private static Edge edge(JsonValue e) {
        List<Integer> places = new ArrayList<>();
        for (JsonValue p = child(e.get("places")); p != null; p = p.next) {
            places.add(p.asInt());
        }
        JsonValue level = e.get("level");
        JsonValue count = e.get("count");
        return new Edge(source(e.getString("source", null)), e.getString("competition", null), e.getString("pyramid", null),
                level != null && level.isNumber() ? level.asInt() : null, e.getBoolean("topFlights", false), places,
                e.getBoolean("fill", false), e.getString("stage", null),
                count != null && count.isNumber() ? count.asInt() : null, strings(e.get("clubs")),
                e.getString("round", null), e.getString("fallback", null),
                monthDay(e.getString("qualificationDay", null)), e.getString("country", null), cities(e.get("cities")),
                e.getString("league", null), e.getBoolean("perSection", false), e.getString("tieRule", null),
                e.getString("venue", null), e.getString("season", null), e.getString("story", null), strings(e.get("storyClubs")));
    }

    /** CONT-06: an edge's city list ({@code [{id, clubs}]}), empty when absent. */
    private static List<City> cities(JsonValue list) {
        List<City> out = new ArrayList<>();
        for (JsonValue c = child(list); c != null; c = c.next) {
            if (c.isObject()) {
                out.add(new City(c.getString("id", null), strings(c.get("clubs"))));
            }
        }
        return out;
    }

    /**
     * CONT-05: a source as written: the upper-case name, or the design's lower-case word ({@code champion},
     * {@code cup-winner}, {@code runner-up}, {@code winner-of}, {@code withdrawal}, {@code holder}).
     */
    static String source(String raw) {
        if (raw == null || raw.equals(raw.toUpperCase(java.util.Locale.ROOT))) {
            return raw;
        }
        return raw.toUpperCase(java.util.Locale.ROOT).replace('-', '_');
    }

    /** A {@code MM-DD} day, or null. */
    private static MonthDay monthDay(String day) {
        if (day == null || !day.matches("\\d{2}-\\d{2}")) {
            return null;
        }
        try {
            int month = Integer.parseInt(day.substring(0, 2));
            int dom = Integer.parseInt(day.substring(3));
            return MonthDay.of(month, dom); // SEASON-WINDOW-OK: the data's own MM-DD day, not a season window
        } catch (java.time.DateTimeException ex) {
            return null;
        }
    }

    private static String str(JsonValue v) {
        return v != null && v.isString() ? v.asString() : null;
    }

    private static List<String> strings(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue x = child(list); x != null; x = x.next) {
            out.add(x.asString());
        }
        return out;
    }

    private static JsonValue child(JsonValue list) {
        return list != null && list.isArray() ? list.child : null;
    }

    /** Test hook: the records, over the data (null: the data). */
    static volatile List<Rule> testRules;

    /** Test hook: replaces every record with these (JSON array text; null clears the hook). */
    static void testRules(String json) {
        if (json == null) {
            testRules = null;
            return;
        }
        List<Rule> out = new ArrayList<>();
        for (JsonValue v = new JsonReader().parse(json).child; v != null; v = v.next) {
            out.add(parse(v));
        }
        testRules = out;
    }

    private static final Map<GameData, List<Rule>> CACHE = Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static List<Rule> rules() {
        List<Rule> forTest = testRules;
        if (forTest != null) {
            return forTest;
        }
        DatabaseLoader loader = DatabaseLoader.getInstance();
        GameData data = loader != null ? loader.getGameData() : null;
        if (data == null) {
            return List.of();
        }
        return CACHE.computeIfAbsent(data, d -> {
            List<Rule> out = new ArrayList<>();
            for (DataRecord r : d.records("qualification", null)) {
                out.add(parse(r::raw));
            }
            return out;
        });
    }
}
