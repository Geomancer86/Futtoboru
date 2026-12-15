package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.PyramidSeason;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * C2-11 (COMPETITIONS_V2 2.3, D73): a cup's dated structure, from the {@code structure} blocks of its record
 * ({@code competitions.json}):
 *
 * <pre>
 * "structure": [ { "from": "1927-28", "pyramid": "england-fl", "qualifyingRounds": 5,
 *     "stages": [ { "rounds": "Q1-Q5", "draw": "regional" }, { "rounds": "1-F", "draw": "open" } ],
 *     "exemptRound": [ { "level": 1, "round": "3" }, { "level": 3, "round": "1" }, { "who": "holder", "round": "3" } ],
 *     "optIn": { "levels": [1], "decline": 5 } } ]
 * </pre>
 *
 * <ul>
 * <li><b>exemptRound</b>: the round a club enters by its level in the pyramid ({@link Leagues#levelOf}), its league
 * (data id) or as the holders; the latest round any rule gives wins; every other entrant enters at the first round
 * ({@code Q1} with qualifying rounds, else {@code 1}).</li>
 * <li><b>qualifyingRounds</b>: at most this many before the first round proper, fewer when the clubs entering there
 * would not fill them (placeholder rule, D30).</li>
 * <li><b>stages</b>: the draw of each round range: {@code open}, {@code regional} (north and south halves by the
 * town's latitude), {@code seeded} (the stronger half drawn against the weaker); {@code pots} and {@code fixed} draw
 * open until they are played.</li>
 * <li><b>optIn</b>: a cup a club may decline. AI clubs of the listed levels decide by prestige: the {@code decline}
 * clubs of highest stature stay out (placeholder, D30). The player's club always enters (his letter decides, Q5 A).</li>
 * </ul>
 * A cup with no block for a season (the FA Cup before 1927-28) and every legacy save ({@link TieRules#legacySave})
 * keep the path before this card: {@link CupEntry#next} and the generator's entry bracket.
 */
public final class CupStructure {

    /** The draw kinds of a stage. */
    public static final String OPEN = "open";
    public static final String REGIONAL = "regional";
    public static final String SEEDED = "seeded";

    /** One {@code exemptRound} rule: a level, a league or the holders, and the round they enter. */
    public record Exempt(Integer level, String league, boolean holder, String round) {
    }

    /** C2-12: the draw that fills a groups stage's sections by the clubs' level (top level first). */
    public static final String LEVEL = "level";
    /** C2-12: the stage kinds. */
    public static final String KNOCKOUT = "knockout";
    public static final String GROUPS = "groups";

    /**
     * One stage: a round range and its draw. C2-12: a {@code groups} stage ({@code rounds: "G"}) also names its
     * section size, legs, the most matches a club plays in a section ({@code maxMatches}, 0: no cap; a larger section
     * plays one leg), points and table order (null: 2-1-0 and goal average), how many of each section go on
     * ({@code qualify}) and the knockout round they enter ({@code then}; null: as the qualifiers fill a bracket).
     */
    public record Stage(String rounds, String draw, String kind, int groupSize, int legs, int maxMatches,
            int[] points, List<String> order, int qualify, String then) {

        /** A knockout stage: a round range and its draw. */
        public Stage(String rounds, String draw) {
            this(rounds, draw, KNOCKOUT, 0, 1, 0, null, null, 0, null);
        }

        public boolean groups() {
            return GROUPS.equals(kind);
        }
    }

    private final int qualifyingRounds;
    private final String pyramid;
    private final List<Stage> stages;
    private final List<Exempt> exempt;
    private final List<Integer> optInLevels;
    private final int decline;
    private final boolean optIn;
    /** START65-12: the clubs (data ids) that stayed out in the season the block starts; AI clubs follow it then */
    private List<String> declined = List.of();
    /** START65-12: the first season of the block (the season its {@code declined} list is sourced for) */
    private int fromYear = Integer.MIN_VALUE;
    /** C2-13: the season this structure was read for (its qualification record), or {@code Integer.MIN_VALUE}. */
    private int startYear = Integer.MIN_VALUE;

    CupStructure(int qualifyingRounds, String pyramid, List<Stage> stages, List<Exempt> exempt, boolean optIn,
            List<Integer> optInLevels, int decline) {
        this.qualifyingRounds = Math.max(0, qualifyingRounds);
        this.pyramid = pyramid;
        this.stages = Collections.unmodifiableList(new ArrayList<>(stages));
        this.exempt = Collections.unmodifiableList(new ArrayList<>(exempt));
        this.optIn = optIn;
        this.optInLevels = Collections.unmodifiableList(new ArrayList<>(optInLevels));
        this.decline = Math.max(0, decline);
    }

    public int qualifyingRounds() {
        return qualifyingRounds;
    }

    public String pyramid() {
        return pyramid;
    }

    public List<Stage> stages() {
        return stages;
    }

    public List<Exempt> exempt() {
        return exempt;
    }

    public boolean optIn() {
        return optIn;
    }

    /** START65-12: the sourced decliners of the block's first season (club data ids), empty when none are listed */
    public List<String> declined() {
        return declined;
    }

    /** START65-12: true when the club (a level of the listed ones) is asked whether it enters */
    public boolean asks(Integer level) {
        return optIn && (optInLevels.isEmpty() || (level != null && optInLevels.contains(level)));
    }

    /** START65-12: true when {@code declined} is the sourced answer for this structure's season (historical mode) */
    public boolean sourcedSeason() {
        return !declined.isEmpty() && startYear == fromYear;
    }

    // ------------------------------------------------------------------------------------------------ reading

    /**
     * The structure of {@code cup} for the season starting {@code startYear} in {@code game}; null for a legacy save,
     * a cup with no data id or no block for that season.
     */
    public static CupStructure of(SaveGame game, Competition cup, int startYear) {
        if (TieRules.legacySave(game) || cup == null || cup.getDataId() == null) {
            return null;
        }
        return at(startYear, cup.getDataId());
    }

    /**
     * As {@link #of(SaveGame, Competition, int)} for an edition (its start date's season on the cup's calendar); null
     * for an edition from the data (the start season's list is drawn as the data has it), unless the data dates its
     * qualifying rounds (FA-QUAL65: they are played, each club entering at its round).
     */
    public static CupStructure of(SaveGame game, Competition cup, CompetitionEdition edition) {
        if (edition == null || edition.getStartDate() == null
                || (edition.getDataId() != null && !edition.hasSourcedQualifying())) {
            return null;
        }
        return of(game, cup, NationalCups.seasonOf(cup, edition.getStartDate().toLocalDate()));
    }

    /** The competition's block for the season starting {@code startYear}, the latest {@code from} that covers it. */
    public static CupStructure at(int startYear, String competition) {
        JsonValue blocks = competition != null ? blocks(competition) : null;
        if (blocks == null || !blocks.isArray()) {
            return null;
        }
        JsonValue found = null;
        int foundFrom = Integer.MIN_VALUE;
        for (JsonValue b = blocks.child; b != null; b = b.next) {
            int from = TieRules.seasonYear(b.getString("from", null));
            String until = b.getString("until", null);
            int to = until != null ? TieRules.seasonYear(until) : Integer.MAX_VALUE;
            if (from <= startYear && startYear <= to && from >= foundFrom) {
                found = b;
                foundFrom = from;
            }
        }
        if (found == null) {
            return null;
        }
        CupStructure s = parse(found);
        s.startYear = startYear;
        s.fromYear = foundFrom;
        return s;
    }

    static CupStructure parse(JsonValue b) {
        List<Stage> stages = new ArrayList<>();
        for (JsonValue s = child(b, "stages"); s != null; s = s.next) {
            stages.add(stage(s));
        }
        List<Exempt> exempt = new ArrayList<>();
        for (JsonValue e = child(b, "exemptRound"); e != null; e = e.next) {
            JsonValue level = e.get("level");
            exempt.add(new Exempt(level != null && level.isNumber() ? level.asInt() : null,
                    e.getString("league", null), "holder".equals(e.getString("who", null)),
                    e.getString("round", null)));
        }
        JsonValue opt = b.get("optIn");
        List<Integer> levels = new ArrayList<>();
        int decline = 0;
        boolean optIn = opt != null && (opt.isObject() || (opt.isBoolean() && opt.asBoolean()));
        if (opt != null && opt.isObject()) {
            for (JsonValue l = child(opt, "levels"); l != null; l = l.next) {
                levels.add(l.asInt());
            }
            decline = opt.getInt("decline", 0);
        }
        CupStructure out = new CupStructure(b.getInt("qualifyingRounds", 0), b.getString("pyramid", null), stages,
                exempt, optIn, levels, decline);
        List<String> declinedIds = new ArrayList<>();
        if (opt != null && opt.isObject()) {
            for (JsonValue d = child(opt, "declined"); d != null; d = d.next) {
                declinedIds.add(d.asString());
            }
        }
        out.declined = Collections.unmodifiableList(declinedIds);
        return out;
    }

    /** One stage from its data block (C2-12: a {@code groups} stage with its section fields). */
    static Stage stage(JsonValue s) {
        String kind = s.getString("kind", KNOCKOUT);
        if (!GROUPS.equals(kind)) {
            return new Stage(s.getString("rounds", null), s.getString("draw", OPEN));
        }
        int[] points = null;
        JsonValue p = s.get("points");
        if (p != null && p.isArray() && p.size == 3) {
            points = new int[] { p.getInt(0), p.getInt(1), p.getInt(2) };
        }
        List<String> order = null;
        JsonValue o = s.get("order");
        if (o != null && o.isArray()) {
            order = new ArrayList<>();
            for (JsonValue x = o.child; x != null; x = x.next) {
                order.add(x.asString());
            }
        }
        return new Stage(s.getString("rounds", "G"), s.getString("draw", OPEN), GROUPS,
                Math.max(2, s.getInt("groupSize", 4)), s.getInt("legs", 2) == 1 ? 1 : 2,
                Math.max(0, s.getInt("maxMatches", 0)), points, order, Math.max(1, s.getInt("qualify", 1)),
                s.getString("then", null));
    }

    /** C2-12: the edition's groups stage, or null when the cup is knockout only. */
    public Stage groupsStage() {
        for (Stage s : stages) {
            if (s.groups()) {
                return s;
            }
        }
        return null;
    }

    private static JsonValue child(JsonValue v, String key) {
        JsonValue x = v != null ? v.get(key) : null;
        return x != null && x.isArray() ? x.child : null;
    }

    // ------------------------------------------------------------------------------------------------ entry

    /**
     * The round token a club enters at: the latest any {@code exemptRound} rule gives it, or null (the first round).
     *
     * @param level the club's level in the structure's pyramid (null: none)
     * @param league the data id of the club's league (null: none)
     * @param holder true for last season's winner
     */
    public String entryToken(Integer level, String league, boolean holder) {
        String best = null;
        for (Exempt e : exempt) {
            boolean match = e.holder() ? holder
                    : e.level() != null ? level != null && e.level().equals(level)
                    : e.league() != null && e.league().equals(league);
            if (match && e.round() != null && (best == null || TieRules.roundOrder(e.round()) > TieRules.roundOrder(best))) {
                best = e.round();
            }
        }
        return best;
    }

    /** The bracket round (1 = the first) of a round token in an edition with {@code qualifying} qualifying rounds. */
    public static int bracketRound(String token, int qualifying) {
        if (token == null) {
            return 1;
        }
        String t = token.trim().toUpperCase(Locale.ROOT);
        try {
            if (t.startsWith("Q") && !"QF".equals(t)) {
                return Math.max(1, Math.min(qualifying, Integer.parseInt(t.substring(1))));
            }
            return qualifying + Math.max(1, Integer.parseInt(t));
        } catch (NumberFormatException e) {
            return 1; // QF/SF/F as an entry round: not used by any cup yet
        }
    }

    /**
     * The qualifying rounds an edition plays: the structure's at most, fewer when {@code firstRoundClubs} (the clubs
     * with no exemption) are too few to fill them (a round needs two clubs a tie: 2^n clubs for n rounds).
     */
    public int qualifyingFor(int firstRoundClubs) {
        int n = 0;
        while (n < qualifyingRounds && (long) firstRoundClubs >= (2L << n)) {
            n++;
        }
        return n;
    }

    /** A club's level in the structure's pyramid (any pyramid when it names none), or null outside it. */
    public Integer levelOf(SaveGame game, Club club) {
        League league = Leagues.of(game, club);
        if (league == null) {
            return null;
        }
        if (pyramid != null && !pyramid.equals(Leagues.pyramidOf(game, league))) {
            return null;
        }
        return Leagues.levelOf(game, league);
    }

    private static String leagueIdOf(SaveGame game, Club club) {
        League league = Leagues.of(game, club);
        return league != null ? league.getDataId() : null;
    }

    /**
     * The AI clubs that decline an opt-in cup: of the listed levels ({@code levels} empty: every club), the
     * {@code decline} of highest stature, by id on equal stature. Never the player's club. Empty unless {@code optIn}.
     */
    public List<Long> decliners(List<Club> eligible, Long playerClubId, Function<Club, Integer> level) {
        List<Club> candidates = new ArrayList<>();
        if (sourcedSeason()) { // START65-12: historical mode, the sourced decliners decline, every other club accepts
            List<Long> out = new ArrayList<>();
            for (Club c : eligible) {
                if (c != null && c.getId() != null && !c.getId().equals(playerClubId) && c.getDataId() != null
                        && declined.contains(c.getDataId())) {
                    out.add(c.getId());
                }
            }
            return out;
        }
        if (!optIn || decline <= 0) {
            return new ArrayList<>();
        }
        for (Club c : eligible) {
            if (c == null || c.getId() == null || c.getId().equals(playerClubId)) {
                continue;
            }
            Integer l = level.apply(c);
            if (optInLevels.isEmpty() || (l != null && optInLevels.contains(l))) {
                candidates.add(c);
            }
        }
        candidates.sort(Comparator.comparing((Club c) -> c.getStature() != null ? -c.getStature() : 0.0)
                .thenComparing(Club::getId));
        List<Long> out = new ArrayList<>();
        for (int i = 0; i < candidates.size() && i < decline; i++) {
            out.add(candidates.get(i).getId());
        }
        return out;
    }

    /**
     * The entry of the next edition: the eligible clubs ({@link CupEntry#eligibleClubs}) minus the opt-in
     * decliners; the exempt are those entering after the first round; the qualifying rounds sized to the rest.
     */
    public CupEntry.Entry entry(SaveGame game, Competition cup, CompetitionEdition last) {
        Qualification.Rule rule = cup != null && startYear != Integer.MIN_VALUE
                ? Qualification.at(cup.getDataId(), startYear) : null;
        return entry(game, cup, last, rule);
    }

    /**
     * C2-13: the entry with the cup's qualification record: its {@code HOLDER} edges name the holders the
     * {@code who: holder} rule exempts, an edge's {@code round} sets the round its clubs enter at (the latest wins), and
     * a {@code closed} record lets in only the clubs its edges name (a continental cup). Null: the holders are the last
     * edition's winners, as before the graph.
     */
    public CupEntry.Entry entry(SaveGame game, Competition cup, CompetitionEdition last, Qualification.Rule rule) {
        List<Club> eligible;
        if (rule != null && rule.closed()) {
            eligible = new ArrayList<>();
            for (Club c : game.getAllClubs()) {
                if (CupEntry.eligible(c) && !eligible.contains(c)) {
                    eligible.add(c);
                }
            }
            eligible.sort(Comparator.comparing(Club::getId));
        } else {
            eligible = CupEntry.eligibleClubs(game, cup, last);
        }
        java.util.Set<Long> ids = new java.util.HashSet<>();
        for (Club c : eligible) {
            ids.add(c.getId());
        }
        Qualification.Result graph = rule == null ? null
                : Qualification.resolve(rule, new QualificationWorld(game, cup != null ? cup.getDataId() : null, last,
                        null, null), startYear, ids::contains, 0);
        if (graph != null && rule.closed()) { // ARG67-10b: the board's route objective to this cup is settled by its entry
            com.rndmodgames.futtoboru.engine.committee.RouteGoals.settle(game, rule, startYear, graph.picks());
        }
        java.util.Set<Long> holders = new java.util.HashSet<>();
        if (graph == null) {
            if (last != null && last.getChampionsId() != null) {
                holders.add(last.getChampionsId());
            }
        } else {
            holders.addAll(graph.by(Qualification.HOLDER));
        }
        Club player = game.getCurrentClub();
        List<Long> out = decliners(eligible, player != null ? player.getId() : null, c -> levelOf(game, c));
        Map<Long, String> tokens = new LinkedHashMap<>();
        for (Club c : eligible) {
            if (out.contains(c.getId()) || (rule != null && rule.closed() && !graph.picks().containsKey(c.getId()))) {
                continue;
            }
            String token = entryToken(levelOf(game, c), leagueIdOf(game, c), holders.contains(c.getId()));
            Qualification.Edge edge = graph != null ? graph.picks().get(c.getId()) : null;
            if (edge != null && edge.round() != null
                    && (token == null || TieRules.roundOrder(edge.round()) > TieRules.roundOrder(token))) {
                token = edge.round();
            }
            tokens.put(c.getId(), token);
        }
        return entry(tokens);
    }

    /** The entry from each entrant's token (null: the first round), entrants by id. */
    public CupEntry.Entry entry(Map<Long, String> tokens) {
        int firstRound = 0;
        for (String t : tokens.values()) {
            if (t == null || bracketRound(t, qualifyingRounds) == 1) {
                firstRound++;
            }
        }
        int qualifying = qualifyingFor(firstRound);
        List<Long> entrants = new ArrayList<>(tokens.keySet());
        Collections.sort(entrants);
        List<Long> exempt = new ArrayList<>();
        for (Long id : entrants) {
            if (bracketRound(tokens.get(id), qualifying) > 1) {
                exempt.add(id);
            }
        }
        int places = qualifying > 0 ? Math.max(1, (firstRound + (1 << qualifying) - 1) >> qualifying) : 0;
        return new CupEntry.Entry(entrants, exempt, qualifying, places);
    }

    /**
     * Each entrant's bracket round in an edition drawn now: its token by its level, league and holder status today,
     * on the edition's qualifying rounds.
     */
    /**
     * FIX-L4-CUPS (L4-02): who gets the byes of a start season's data entry drawn without the structure (a list from
     * the data, no last tables in the save): first the clubs this structure exempts by level (the 1965-66 League Cup:
     * the First and Second Division), then the clubs of every level above the lowest one entered (the Third Division:
     * its first ten had the byes; who they were is last season's table, which the save does not hold, so drawn:
     * placeholder, D30). The lowest level entered plays the first round (the whole Fourth Division, as sourced).
     *
     * @return two lists, in the entrants' order
     */
    public List<List<Long>> byeTiers(SaveGame game, List<Long> entrants) {
        List<Long> first = new ArrayList<>();
        List<Long> next = new ArrayList<>();
        Map<Long, Integer> levels = new LinkedHashMap<>();
        int lowest = Integer.MIN_VALUE;
        for (Long id : entrants) {
            Club c = id != null ? game.getClubById(id) : null;
            Integer level = c != null ? levelOf(game, c) : null;
            if (c != null && bracketRound(entryToken(level, leagueIdOf(game, c), false), 0) > 1) {
                first.add(id);
            } else if (level != null) {
                levels.put(id, level);
                lowest = Math.max(lowest, level);
            }
        }
        if (first.isEmpty()) {
            return List.of(first, next); // no exemption by level: the byes stay a plain draw
        }
        for (Map.Entry<Long, Integer> e : levels.entrySet()) {
            if (e.getValue() < lowest) {
                next.add(e.getKey());
            }
        }
        return List.of(first, next);
    }

    public Map<Long, Integer> entryRounds(SaveGame game, CompetitionEdition edition, Long holder) {
        Map<Long, Integer> rounds = new LinkedHashMap<>();
        int qualifying = edition.getQualifyingRounds();
        for (Long id : edition.getParticipantClubsIds()) {
            Club c = game.getClubById(id);
            String token = c == null ? null
                    : entryToken(levelOf(game, c), leagueIdOf(game, c), id.equals(holder));
            rounds.put(id, bracketRound(token, qualifying));
        }
        // FA-QUAL65: a data edition's late entrants (the start season's qualifying field) come in at their round
        List<Long> late = edition.getLateEntryIds();
        List<String> lateRounds = edition.getLateEntryRounds();
        for (int i = 0; i < late.size() && i < lateRounds.size(); i++) {
            if (rounds.containsKey(late.get(i))) {
                rounds.put(late.get(i), bracketRound(lateRounds.get(i), qualifying));
            }
        }
        return rounds;
    }

    // ------------------------------------------------------------------------------------------------ draws

    /** The data token of bracket round {@code round}: Qn, then F/SF/QF counted back from the last round, else n. */
    public static String token(int round, int lastRound, int qualifying) {
        if (round <= qualifying) {
            return "Q" + round;
        }
        int back = lastRound - round;
        return back == 0 ? "F" : back == 1 ? "SF" : back == 2 ? "QF" : String.valueOf(round - qualifying);
    }

    /** The draw of a round token ({@link #OPEN} when no stage names it). */
    public String drawFor(String roundToken) {
        String kind = OPEN;
        for (Stage s : stages) {
            if (!s.groups() && s.rounds() != null && TieRules.roundIn(roundToken, s.rounds())) {
                kind = s.draw() != null ? s.draw() : OPEN;
            }
        }
        return kind;
    }

    /**
     * Orders {@code clubs} (already shuffled by the draw's own stream) so that each consecutive pair is a tie of the
     * draw {@code kind}: regional pairs within the north and south halves (latitude, unknown towns last), seeded pairs
     * one of the stronger half (smaller {@code strength}) with one of the weaker, home side drawn. Open as given.
     */
    public static List<Long> pair(String kind, List<Long> clubs, ToDoubleFunction<Long> latitude,
            ToDoubleFunction<Long> strength, RandomSource rng) {
        List<Long> in = new ArrayList<>(clubs);
        if (REGIONAL.equals(kind) && in.size() > 2) {
            List<Long> byNorth = new ArrayList<>(in);
            Map<Long, Double> lat = new HashMap<>();
            for (Long id : in) {
                lat.put(id, latitude.applyAsDouble(id));
            }
            byNorth.sort((a, b) -> {
                double x = lat.get(a);
                double y = lat.get(b);
                if (Double.isNaN(x) || Double.isNaN(y)) {
                    return Double.isNaN(x) == Double.isNaN(y) ? 0 : Double.isNaN(x) ? 1 : -1;
                }
                return Double.compare(y, x);
            });
            int half = in.size() / 2;
            half += half % 2; // even halves: no tie straddles north and south
            List<Long> north = new ArrayList<>(byNorth.subList(0, half));
            List<Long> south = new ArrayList<>(byNorth.subList(half, byNorth.size()));
            shuffle(north, rng);
            shuffle(south, rng);
            List<Long> out = new ArrayList<>(north);
            out.addAll(south);
            return out;
        }
        if (SEEDED.equals(kind) && in.size() > 2) {
            List<Long> byStrength = new ArrayList<>(in);
            Map<Long, Double> s = new HashMap<>();
            for (Long id : in) {
                s.put(id, strength.applyAsDouble(id));
            }
            byStrength.sort(Comparator.comparing(s::get)); // stable: equal strength keeps the drawn order
            int half = in.size() / 2;
            List<Long> seeds = new ArrayList<>(byStrength.subList(0, half));
            List<Long> others = new ArrayList<>(byStrength.subList(half, byStrength.size()));
            shuffle(seeds, rng);
            shuffle(others, rng);
            List<Long> out = new ArrayList<>();
            for (int i = 0; i < half; i++) {
                boolean seedHome = rng.nextBoolean();
                out.add(seedHome ? seeds.get(i) : others.get(i));
                out.add(seedHome ? others.get(i) : seeds.get(i));
            }
            return out;
        }
        return in;
    }

    private static void shuffle(List<Long> list, RandomSource rng) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            Long t = list.get(i);
            list.set(i, list.get(j));
            list.set(j, t);
        }
    }

    /** The latitude of a club's town (NaN when unknown), for the regional draw. */
    public static double latitude(SaveGame game, Long clubId) {
        Club c = game != null && clubId != null ? game.getClubById(clubId) : null;
        return c != null ? PyramidSeason.latitude(c.getDataId()) : Double.NaN;
    }

    /** A club's strength for the seeded draw: its level (top 1; none 99), then stature (smaller is stronger). */
    public double strength(SaveGame game, Long clubId) {
        Club c = game != null && clubId != null ? game.getClubById(clubId) : null;
        if (c == null) {
            return 1_000;
        }
        Integer level = levelOf(game, c);
        double stature = c.getStature() != null ? c.getStature() : 0;
        return (level != null ? level : 99) * 10 - Math.max(0, Math.min(9.99, stature / 10.0));
    }

    // ------------------------------------------------------------------------------------------------ data

    /** Test hook: a competition's {@code structure} blocks, over the data. */
    static volatile Map<String, JsonValue> testBlocks;

    /** Test hook: sets the {@code structure} blocks of one competition from JSON text (null clears every hook). */
    static void testBlocks(String competition, String json) {
        if (json == null) {
            testBlocks = null;
            return;
        }
        Map<String, JsonValue> m = testBlocks != null ? new HashMap<>(testBlocks) : new HashMap<>();
        m.put(competition, new JsonReader().parse(json));
        testBlocks = m;
    }

    private static JsonValue blocks(String competition) {
        Map<String, JsonValue> forTest = testBlocks;
        if (forTest != null && forTest.containsKey(competition)) {
            return forTest.get(competition);
        }
        DatabaseLoader loader = DatabaseLoader.getInstance();
        GameData data = loader != null ? loader.getGameData() : null;
        if (data != null) {
            DataRecord c = data.get(GameData.COMPETITION, competition);
            if (c != null) {
                return c.raw("structure");
            }
        }
        return null;
    }
}
