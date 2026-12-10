package com.rndmodgames.futtoboru.engine.report;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.CRC32;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.cup.NeutralVenues;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.MatchWeather;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticInstructions;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.match.ecs.TickProfile;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * TAC-10 (Tactics Core section 5.5): the tactics ledger. Per club, per tactic, per season, a compact record of what the
 * system has done: matches, minutes in force, won / drawn / lost, goals for and against, split by half, by home and
 * away, by the ground (dry, wet, muddy, frozen) and the wind, by the opposing shape and passing game, by kind of match,
 * and, when the engine counted them (ECS), shots, passes found, corners, offsides and fouls; and the understanding of
 * the eleven (Cohesion) at the time.
 *
 * <p><b>Data and view only.</b> Nothing here feeds a match: {@link #afterMatch} is a pure function of the played match
 * and its frozen sheets (no draw), so results stay bit-identical. The aggregates live in {@link SaveGame#getTacticLedger()}
 * (packed text by club id), so they outlast the pruning of old matches' event logs, orders and snapshots; a save from
 * before the ledger is rebuilt on load from the matches that still hold their frozen sheets ({@link #backfill}).
 *
 * <p><b>A row</b> is one tactic as it stood: tactic id plus a content hash ({@link #hash}: shape, steps and notes, not
 * the name or date), so editing a tactic starts a new row whose {@link Row#from} names the row it was edited from. A
 * change of shape, style or instruction ordered during a match (the orders log, with its ticks) splits the match: the
 * minutes and the goals go to the tactic in force at their minute, while the match itself (played, won, drawn, lost,
 * the splits by opponent) counts for the tactic in force longest. Orders take hold at the next dead ball in play; the
 * ledger counts them from the minute they were given.
 *
 * <p>Packed form: {@code L1#m#row|row...} with {@code m} the club's matches counted and each row
 * {@code id~hash~from~shape~passing~name~season~last~key=a.b.c^key=a.b.c}; keys: {@code t} total, {@code m:L|C|F} kind
 * of match, {@code v:H|A}, {@code g:<surface>}, {@code w:<wind>}, {@code s:<opposing shape>}, {@code p:<opposing
 * style>}, each {@code {n, minutes, won, drawn, lost, goalsFor, goalsAgainst}}; {@code f} goals by half
 * {@code {for 1st, against 1st, for 2nd, against 2nd}}; {@code e} the counted rows {@code {matches, possession percent,
 * shots, on target, passes, found, corners, offsides, fouls, shots against}}; {@code c} the understanding
 * {@code {matches, sum of tenths}}. All numbers that decide a word are {@code placeholder} (D30).
 */
public final class TacticLedger {

    public static final int N = 0, MIN = 1, W = 2, D = 3, L = 4, GF = 5, GA = 6;
    /** the size of a {@code {n, minutes, ...}} bucket */
    static final int BUCKET = 7;
    static final int E_SIZE = 10;

    /** placeholder (D30): rows kept per club (the least used of the oldest seasons go first) */
    public static final int MAX_ROWS = 60;
    /** placeholder (D30): matches before a system is judged in words and stars */
    public static final int MIN_JUDGED = 3;
    /** placeholder (D30): team-matches of a system in the League before the papers print it */
    public static final int MIN_SYSTEM = 6;
    /** placeholder (D30): cuts of points-share percent (a win 1, a draw half) for the five words and stars */
    public static final double[] STAR_CUTS = { 30, 45, 55, 70 };

    private static final int MINUTES = 90;
    private static final String VERSION = "L1";

    /** One tactic as it stood, in one season, with its aggregates. */
    public static final class Row {
        private final String tacticId;
        private final String hash;
        private String from = "";
        private String name = "";
        private String shape = "";
        private String passing = "";
        private int season;
        private int last;
        private final TreeMap<String, long[]> buckets = new TreeMap<>();

        Row(String tacticId, String hash, int season) {
            this.tacticId = tacticId;
            this.hash = hash;
            this.season = season;
        }

        public String tacticId() {
            return tacticId;
        }

        /** the content hash of the tactic this row counts */
        public String hash() {
            return hash;
        }

        /** the hash of the row this one was edited from ("" for none) */
        public String from() {
            return from;
        }

        /** the name the secretary gave when it was played ("" for the default name) */
        public String name() {
            return name;
        }

        public String shape() {
            return shape;
        }

        /** the passing-game step id ("combination" when the tactic chose none) */
        public String passing() {
            return passing;
        }

        /** the season (the year it began in) */
        public int season() {
            return season;
        }

        /** the club match counter at its last update (orders the rows by recency) */
        public int last() {
            return last;
        }

        /** @return the bucket of {@code key}, all zero when the row has none (never null) */
        public long[] bucket(String key) {
            long[] b = buckets.get(key);
            return b != null ? b.clone() : new long[sizeOf(key)];
        }

        public boolean has(String key) {
            return buckets.containsKey(key);
        }

        /** @return the keys present, in order */
        public List<String> keys() {
            return new ArrayList<>(buckets.keySet());
        }

        /** the matches counted for this tactic */
        public long matches() {
            return bucket("t")[N];
        }

        long[] mutable(String key) {
            return buckets.computeIfAbsent(key, k -> new long[sizeOf(k)]);
        }
    }

    /** The club's rows as the save holds them. */
    private static final class Book {
        int matches;
        final List<Row> rows = new ArrayList<>();
    }

    /** One stretch of a match one tactic was in force. */
    record Segment(Tactic tactic, String hash, String editedFrom, int from, int to) {
        int minutes() {
            return Math.max(0, to - from);
        }
    }

    private TacticLedger() {
    }

    private static int sizeOf(String key) {
        return switch (key) {
            case "f" -> 4;
            case "e" -> E_SIZE;
            case "c" -> 2;
            default -> BUCKET;
        };
    }

    // ----------------------------------------------------------------------------------------------- identity

    /**
     * The content hash of a tactic: its shape, steps and notes (not its name or date, so renaming it keeps its row),
     * eight hex digits. Two equal tactics have one hash; any change of what it plays changes it.
     */
    public static String hash(Tactic tactic) {
        StringBuilder sb = new StringBuilder(tactic.getShape().label()).append('|');
        tactic.getSettings().forEach((k, v) -> sb.append(k).append('=').append(v).append(','));
        sb.append('|');
        tactic.getNotes().forEach((k, v) -> sb.append(k).append('=').append(v).append(','));
        if (!tactic.getRoles().isEmpty()) { // TAC66-09: a tactic with no roles hashes as before
            sb.append('|');
            tactic.getRoles().forEach((k, v) -> sb.append(k).append('=').append(v).append(','));
        }
        if (tactic.hasOffsets()) { // REV65-11: likewise, the discs moved off their spots
            sb.append("|@");
            tactic.getOffsets().forEach((k, v) -> sb.append(k).append('=').append(v).append(';'));
        }
        CRC32 crc = new CRC32();
        crc.update(sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        return String.format(java.util.Locale.ROOT, "%08x", crc.getValue());
    }

    /** The season a date belongs to: the year it began in (a season starts in the summer). */
    public static int seasonOf(LocalDate date) {
        if (date == null) {
            return 0;
        }
        return SeasonWindow.yearOf(date, java.time.Month.JULY); // ARG-PLAY-2
    }

    private static String passingOf(Tactic t) {
        String step = t.getStep(Tactic.PASSING);
        if (step != null) {
            return step;
        }
        TacticCatalogue.Setting s = catalogue().setting(Tactic.PASSING);
        return s != null ? s.defaultId() : "combination";
    }

    /** @return the bundle key of a passing game's name (a step of the catalogue), null when the catalogue has none */
    public static String passingLabelKey(String passingId) {
        TacticCatalogue.Step step = passingId == null ? null : catalogue().step(Tactic.PASSING, passingId);
        return step != null ? step.labelKey() : null;
    }

    private static TacticCatalogue cached;

    static synchronized TacticCatalogue catalogue() {
        if (cached == null) {
            cached = TacticCatalogue.loadDefault();
        }
        return cached;
    }

    // -------------------------------------------------------------------------------------------------- update

    /**
     * After a played match, before the men's cohesion is updated (both engines, every club, friendlies and practice
     * matches too): both sides' ledgers take the match.
     *
     * @param weather the ground and wind the match was played in (null: the splits by ground and wind are left out)
     */
    public static void afterMatch(SaveGame game, Match match, MatchWeather weather) {
        if (game == null || match == null || !Boolean.TRUE.equals(match.getIsPlayed()) || match.getHomeGoals() == null
                || match.getAwayGoals() == null) {
            return;
        }
        try {
            record(game, match, game.getClubById(match.getHomeClubId()), true, weather, true);
            record(game, match, game.getClubById(match.getAwayClubId()), false, weather, true);
        } catch (RuntimeException e) {
            Log.error(Log.ENGINE_MATCH, "TacticLedger", "Ledger skipped match " + match.getId() + ": " + e);
        }
    }

    /** The weather of a match as the simulators drew it (neutral venues have their own ground). */
    public static MatchWeather weatherOf(RandomSource root, Match match, Club home) {
        if (root == null || home == null || match == null) {
            return null;
        }
        String ground = NeutralVenues.isNeutral(match) && match.getVenue() != null ? match.getVenue()
                : MatchWeather.groundOf(home);
        return MatchWeather.of(root, match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null,
                ground);
    }

    private static void record(SaveGame game, Match match, Club club, boolean home, MatchWeather weather,
            boolean readCohesion) {
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        TeamSheet oppSheet = home ? match.getAwaySheet() : match.getHomeSheet();
        if (club == null || club.getId() == null || sheet == null) {
            return;
        }
        int gf = home ? match.getHomeGoals() : match.getAwayGoals();
        int ga = home ? match.getAwayGoals() : match.getHomeGoals();
        int length = length(match);
        int season = seasonOf(match.getMatchDateTime() != null ? match.getMatchDateTime().toLocalDate() : null);
        List<Segment> segments = segments(match, home, sheet.getTactic(), length, club, sheet);
        int dominant = 0;
        for (int i = 1; i < segments.size(); i++) {
            if (segments.get(i).minutes() > segments.get(dominant).minutes()) {
                dominant = i;
            }
        }

        Book book = load(game, club);
        book.matches++;
        Row[] rows = new Row[segments.size()];
        for (int i = 0; i < rows.length; i++) {
            rows[i] = rowFor(book, segments.get(i), season);
            rows[i].last = book.matches;
        }

        List<Integer> forMinutes = home ? match.getHomeGoalMinutes() : match.getAwayGoalMinutes();
        List<Integer> againstMinutes = home ? match.getAwayGoalMinutes() : match.getHomeGoalMinutes();
        boolean forKnown = forMinutes != null && forMinutes.size() == gf;
        boolean againstKnown = againstMinutes != null && againstMinutes.size() == ga;
        int[][] segFor = new int[segments.size()][3]; // goals for per segment, in the 1st half, in the 2nd
        int[][] segAgainst = new int[segments.size()][3];
        distribute(segments, forKnown ? forMinutes : null, gf, dominant, segFor);
        distribute(segments, againstKnown ? againstMinutes : null, ga, dominant, segAgainst);

        List<String> keys = new ArrayList<>();
        keys.add("t");
        keys.add("m:" + (match.getMatchType() != null && match.getMatchType() == Match.LEAGUE_MATCH ? "L"
                : match.getMatchType() != null && match.getMatchType() == Match.CUP_MATCH ? "C" : "F"));
        keys.add("v:" + (home ? "H" : "A"));
        if (weather != null) {
            keys.add("g:" + weather.surface().name());
            keys.add("w:" + weather.wind().name());
        }
        if (oppSheet != null) {
            Tactic o = oppSheet.getTactic();
            keys.add("s:" + o.getShape().label());
            keys.add("p:" + o.legacyStyle().name());
        }
        for (int i = 0; i < rows.length; i++) {
            for (String key : keys) {
                long[] b = rows[i].mutable(key);
                b[MIN] += segments.get(i).minutes();
                b[GF] += segFor[i][0];
                b[GA] += segAgainst[i][0];
                if (i == dominant) {
                    b[N]++;
                    b[gf > ga ? W : gf < ga ? L : D]++;
                }
            }
            long[] half = rows[i].mutable("f");
            half[0] += segFor[i][1];
            half[1] += segAgainst[i][1];
            half[2] += segFor[i][2];
            half[3] += segAgainst[i][2];
        }

        Row main = rows[dominant];
        MatchStats stats = MatchStats.of(match);
        if (stats != null && !stats.goalsOnly()) {
            long[] e = main.mutable("e");
            e[0]++;
            e[1] += Math.max(0, stats.value(MatchStats.Row.POSSESSION, home));
            e[2] += Math.max(0, stats.value(MatchStats.Row.SHOTS, home));
            e[3] += Math.max(0, stats.value(MatchStats.Row.ON_TARGET, home));
            e[4] += Math.max(0, stats.value(MatchStats.Row.PASSES, home));
            e[5] += Math.max(0, stats.value(MatchStats.Row.PASSES_FOUND, home));
            e[6] += Math.max(0, stats.value(MatchStats.Row.CORNERS, home));
            e[7] += Math.max(0, stats.value(MatchStats.Row.OFFSIDES, home));
            e[8] += Math.max(0, stats.value(MatchStats.Row.FOULS, home));
            e[9] += Math.max(0, stats.value(MatchStats.Row.SHOTS, !home));
        }
        if (readCohesion) {
            Cohesion.Reading reading = Cohesion.reading(game, club, sheet);
            long[] c = main.mutable("c");
            c[0]++;
            c[1] += Math.round(reading.side() * 10);
        }
        store(game, club, book);
    }

    /** Goals (all, 1st half, 2nd half) per segment: by their minute when known, else all to the dominant one. */
    private static void distribute(List<Segment> segments, List<Integer> minutes, int goals, int dominant,
            int[][] out) {
        if (minutes == null) {
            out[dominant][0] += goals;
            return;
        }
        for (Integer m : minutes) {
            int minute = m == null ? 0 : m;
            int at = segments.size() - 1;
            for (int i = 0; i < segments.size(); i++) {
                if (minute <= segments.get(i).to()) {
                    at = i;
                    break;
                }
            }
            out[at][0]++;
            out[at][minute <= MINUTES / 2 ? 1 : 2]++;
        }
    }

    private static int length(Match match) {
        Integer at = match.getAbandonedAtMinute();
        return at != null && at > 0 && at < MINUTES ? at : MINUTES;
    }

    /**
     * The tactics in force during the match, in order: the sheet's tactic, changed by the side's shape, style and
     * instruction orders at the minute of their tick (an unreadable log counts as no orders). Always at least one
     * segment, covering minutes 0..length.
     */
    static List<Segment> segments(Match match, boolean home, Tactic start, int length) {
        return segments(match, home, start, length, null, null);
    }

    /**
     * TAC-14: as above; a switch to the captain's book's chasing or holding plan (a TACTIC order) puts the library
     * tactic the book names in force, so its minutes and goals count under it.
     */
    static List<Segment> segments(Match match, boolean home, Tactic start, int length, Club club, TeamSheet sheet) {
        List<Segment> out = new ArrayList<>();
        List<MatchCommand> orders = new ArrayList<>();
        try {
            if (match.getOrders() != null && !match.getOrders().isBlank()) {
                for (MatchCommand c : MatchCommand.decode(match.getOrders())) {
                    if (c.side() == (home ? Team.HOME : Team.AWAY) && c.kind() != MatchCommand.Kind.TALK
                            && c.kind() != MatchCommand.Kind.SUBSTITUTE) {
                        orders.add(c);
                    }
                }
            }
        } catch (RuntimeException e) {
            orders.clear();
        }
        orders.sort(Comparator.comparingLong(MatchCommand::tick));
        long perMinute = 60L * TickProfile.decode(match.getTickProfile()).tickHz();
        Tactic current = start;
        String startHash = hash(start);
        String currentHash = startHash;
        int from = 0;
        for (MatchCommand c : orders) {
            Tactic next = apply(current, c, start, club, sheet);
            String nextHash = hash(next);
            if (nextHash.equals(currentHash)) {
                continue;
            }
            int minute = (int) Math.max(0, Math.min(length, c.tick() / perMinute));
            if (minute > from) {
                out.add(new Segment(current, currentHash, currentHash.equals(startHash) ? null : startHash, from,
                        minute));
                from = minute;
            }
            current = next;
            currentHash = nextHash;
        }
        out.add(new Segment(current, currentHash, currentHash.equals(startHash) ? null : startHash, from, length));
        return out;
    }

    private static Tactic apply(Tactic t, MatchCommand c, Tactic start, Club club, TeamSheet sheet) {
        switch (c.kind()) {
            case TACTIC -> {
                if (c.arg() == com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook.PLAN) {
                    return start;
                }
                Tactic plan = com.rndmodgames.futtoboru.engine.tactics.CaptainsBooks.planOfSlot(club, sheet, c.arg());
                return plan != null ? plan : t;
            }
            case SHAPE -> {
                TeamShape shape = TeamShape.fromLabel(Shape.values()[c.arg()].label());
                if (shape == null) {
                    return t;
                }
                Tactic n = t.copy();
                n.setShape(shape);
                return n;
            }
            case STYLE -> {
                Tactic n = t.copy();
                n.setLegacyStyle(TeamStyle.values()[c.arg()] == TeamStyle.DRIBBLING ? ClubStyle.DRIBBLING
                        : ClubStyle.COMBINATION);
                return n;
            }
            case INSTRUCTION -> {
                return TacticInstructions.withInstruction(t, TeamInstruction.values()[c.arg()]);
            }
            case STEP -> { // TAC66-14: the step ordered in play counts under the tactic it makes
                return com.rndmodgames.futtoboru.engine.tactics.TacticSteps.withSteps(t,
                        com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.loadDefault(), List.of(c.arg()));
            }
            default -> {
                return t;
            }
        }
    }

    private static Row rowFor(Book book, Segment s, int season) {
        String id = s.tactic().getId() != null ? clean(s.tactic().getId()) : Tactic.DEFAULT_ID;
        for (Row r : book.rows) {
            if (r.tacticId.equals(id) && r.hash.equals(s.hash()) && r.season == season) {
                return r;
            }
        }
        Row row = new Row(id, s.hash(), season);
        row.name = clean(s.tactic().getName());
        row.shape = s.tactic().getShape().label();
        row.passing = passingOf(s.tactic());
        row.from = s.editedFrom() != null ? s.editedFrom() : editedFromOf(book, id, s.hash());
        book.rows.add(row);
        return row;
    }

    /** The row of the same tactic id used most recently with another content: what this one was edited from. */
    private static String editedFromOf(Book book, String id, String hash) {
        Row best = null;
        for (Row r : book.rows) {
            if (r.tacticId.equals(id) && !r.hash.equals(hash) && (best == null || r.last > best.last)) {
                best = r;
            }
        }
        return best != null ? best.hash : "";
    }

    // ------------------------------------------------------------------------------------------------- reading

    /** @return the club's rows, this season first then by recency (never null) */
    public static List<Row> rows(SaveGame game, Club club) {
        if (game == null || club == null) {
            return new ArrayList<>();
        }
        List<Row> rows = new ArrayList<>(load(game, club).rows);
        rows.sort(Comparator.comparingInt((Row r) -> r.season).reversed().thenComparing(
                Comparator.comparingInt((Row r) -> r.last).reversed()));
        return rows;
    }

    /** @return the seasons the club has rows for, newest first */
    public static List<Integer> seasons(List<Row> rows) {
        List<Integer> out = new ArrayList<>();
        for (Row r : rows) {
            if (!out.contains(r.season)) {
                out.add(r.season);
            }
        }
        out.sort(Comparator.reverseOrder());
        return out;
    }

    /**
     * The rows of {@code season} (negative: every season) with one entry per tactic content: the seasons' buckets of
     * one tactic id and hash added together, most matches first.
     */
    public static List<Row> grouped(List<Row> rows, int season) {
        Map<String, Row> by = new LinkedHashMap<>();
        for (Row r : rows) {
            if (season >= 0 && r.season != season) {
                continue;
            }
            Row g = by.get(r.tacticId + "~" + r.hash);
            if (g == null) {
                g = new Row(r.tacticId, r.hash, r.season);
                g.from = r.from;
                g.name = r.name;
                g.shape = r.shape;
                g.passing = r.passing;
                g.last = r.last;
                by.put(r.tacticId + "~" + r.hash, g);
            }
            g.season = Math.max(g.season, r.season);
            g.last = Math.max(g.last, r.last);
            for (Map.Entry<String, long[]> e : r.buckets.entrySet()) {
                long[] into = g.mutable(e.getKey());
                for (int i = 0; i < into.length; i++) {
                    into[i] += e.getValue()[i];
                }
            }
        }
        List<Row> out = new ArrayList<>(by.values());
        out.sort(Comparator.comparingLong(Row::matches).reversed());
        return out;
    }

    /** @return the share of points a bucket won, 0..100 (a win 1, a draw half), or -1 when it has no matches */
    public static double share(long[] bucket) {
        return bucket[N] <= 0 ? -1 : 100.0 * (bucket[W] + bucket[D] / 2.0) / bucket[N];
    }

    /** @return goals per 90 minutes of {@code index} (GF or GA) in a bucket, or -1 when it has no minutes */
    public static double per90(long[] bucket, int index) {
        return bucket[MIN] <= 0 ? -1 : 90.0 * bucket[index] / bucket[MIN];
    }

    /** One system of the League: a shape with a passing game, over all its clubs, this season, League matches. */
    public record SystemLine(String shape, String passing, long matches, long won, long drawn, long lost,
            long goalsFor, long goalsAgainst) {
        public double share() {
            return matches <= 0 ? 0 : 100.0 * (won + drawn / 2.0) / matches;
        }
    }

    /**
     * Which systems are winning in {@code league} in {@code season}: every club's League matches by shape and passing
     * game, those with {@link #MIN_SYSTEM} team-matches or more, the best share of points first.
     */
    public static List<SystemLine> leagueSystems(SaveGame game, League league, int season) {
        Map<String, long[]> sums = new LinkedHashMap<>();
        Map<String, String[]> names = new LinkedHashMap<>();
        if (game == null || league == null || league.getLeagueClubs() == null) {
            return new ArrayList<>();
        }
        for (Club club : league.getLeagueClubs()) {
            for (Row r : rows(game, club)) {
                if (r.season != season || !r.has("m:L")) {
                    continue;
                }
                String key = r.shape + "/" + r.passing;
                long[] into = sums.computeIfAbsent(key, k -> new long[BUCKET]);
                names.putIfAbsent(key, new String[] { r.shape, r.passing });
                long[] b = r.bucket("m:L");
                for (int i = 0; i < BUCKET; i++) {
                    into[i] += b[i];
                }
            }
        }
        List<SystemLine> out = new ArrayList<>();
        for (Map.Entry<String, long[]> e : sums.entrySet()) {
            long[] b = e.getValue();
            if (b[N] >= MIN_SYSTEM) {
                String[] n = names.get(e.getKey());
                out.add(new SystemLine(n[0], n[1], b[N], b[W], b[D], b[L], b[GF], b[GA]));
            }
        }
        out.sort(Comparator.comparingDouble(SystemLine::share).reversed().thenComparing(
                Comparator.comparingLong(SystemLine::matches).reversed()));
        return out;
    }

    // ------------------------------------------------------------------------------------------------ backfill

    /**
     * A save from before the ledger: builds every club's ledger from the matches it still holds with their frozen
     * sheets, oldest first (best effort: a match whose orders were pruned counts for the sheet's tactic alone, and the
     * men's understanding at the time is not known). Does nothing when the save already has a ledger.
     *
     * @param root the game's root source, for the ground and wind of each match (null: those splits are left out)
     * @return the number of club-matches counted
     */
    public static int backfill(SaveGame game, RandomSource root) {
        if (game == null || !game.getTacticLedger().isEmpty() || game.getAllClubs() == null) {
            return 0;
        }
        int counted = 0;
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getId() == null || club.getPlayedMatches() == null) {
                continue;
            }
            List<Match> played = new ArrayList<>(club.getPlayedMatches());
            played.removeIf(m -> m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getHomeGoals() == null
                    || m.getAwayGoals() == null || m.getMatchDateTime() == null);
            played.sort(Comparator.comparing(Match::getMatchDateTime));
            for (Match m : played) {
                boolean home = club.getId().equals(m.getHomeClubId());
                if (!home && !club.getId().equals(m.getAwayClubId())) {
                    continue;
                }
                try {
                    record(game, m, club, home, weatherOf(root, m, game.getClubById(m.getHomeClubId())), false);
                    counted++;
                } catch (RuntimeException e) {
                    Log.error(Log.ENGINE_MATCH, "TacticLedger", "Backfill skipped match " + m.getId() + ": " + e);
                }
            }
        }
        return counted;
    }

    // -------------------------------------------------------------------------------------------------- packing

    private static String clean(String s) {
        return s == null ? "" : s.replaceAll("[|~^=.#;\\r\\n]", " ").trim();
    }

    private static Book load(SaveGame game, Club club) {
        Book book = new Book();
        String text = game.getTacticLedger().get(String.valueOf(club.getId()));
        if (text == null || !text.startsWith(VERSION + "#")) {
            return book;
        }
        try {
            String[] parts = text.split("#", 3);
            book.matches = Integer.parseInt(parts[1]);
            if (parts.length < 3 || parts[2].isEmpty()) {
                return book;
            }
            for (String rowText : parts[2].split("\\|")) {
                String[] f = rowText.split("~", -1);
                Row row = new Row(f[0], f[1], Integer.parseInt(f[6]));
                row.from = f[2];
                row.shape = f[3];
                row.passing = f[4];
                row.name = f[5];
                row.last = Integer.parseInt(f[7]);
                if (f.length > 8 && !f[8].isEmpty()) {
                    for (String entry : f[8].split("\\^")) {
                        int eq = entry.indexOf('=');
                        String key = entry.substring(0, eq);
                        String[] nums = entry.substring(eq + 1).split("\\.");
                        long[] b = new long[sizeOf(key)];
                        for (int i = 0; i < b.length && i < nums.length; i++) {
                            b[i] = Long.parseLong(nums[i]);
                        }
                        row.buckets.put(key, b);
                    }
                }
                book.rows.add(row);
            }
        } catch (RuntimeException e) {
            Log.error(Log.ENGINE_MATCH, "TacticLedger", "Unreadable ledger of club " + club.getId() + ": " + e);
            return new Book();
        }
        return book;
    }

    private static void store(SaveGame game, Club club, Book book) {
        if (book.rows.size() > MAX_ROWS) {
            book.rows.sort(Comparator.comparingInt((Row r) -> r.season).reversed().thenComparing(
                    Comparator.comparingLong(Row::matches).reversed()));
            while (book.rows.size() > MAX_ROWS) {
                book.rows.remove(book.rows.size() - 1);
            }
        }
        StringBuilder sb = new StringBuilder(VERSION).append('#').append(book.matches).append('#');
        boolean firstRow = true;
        for (Row r : book.rows) {
            sb.append(firstRow ? "" : "|");
            firstRow = false;
            sb.append(r.tacticId).append('~').append(r.hash).append('~').append(r.from).append('~').append(r.shape)
                    .append('~').append(r.passing).append('~').append(r.name).append('~').append(r.season).append('~')
                    .append(r.last).append('~');
            boolean first = true;
            for (Map.Entry<String, long[]> e : r.buckets.entrySet()) {
                sb.append(first ? "" : "^").append(e.getKey()).append('=');
                first = false;
                long[] b = e.getValue();
                for (int i = 0; i < b.length; i++) {
                    sb.append(i == 0 ? "" : ".").append(b[i]);
                }
            }
        }
        game.getTacticLedger().put(String.valueOf(club.getId()), sb.toString());
    }
}
