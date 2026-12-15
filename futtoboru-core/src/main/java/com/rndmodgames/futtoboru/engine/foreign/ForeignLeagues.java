package com.rndmodgames.futtoboru.engine.foreign;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-AI (producer 5 Dec): the Argentine league as an AI-only league in the background of any career that does not
 * play it, as the Scottish League is AI-only in England (SCO-1890). Its real seasons (1893 to 1966 so far, as researched) come from
 * {@code foreign/argentina.csv} (the results and printed tables of docs/data/*_argentina.csv, played back on their
 * dates); after the last real year the same member clubs (those of that year) play simulated seasons by rule, labelled generated (D65),
 * until research replaces each season.
 * <p>
 * W65-06 (D73): every league of the manifest {@code foreign/leagues.json} runs the same way; each API call names its
 * league id (the overloads without one are Argentina's). A league's season cache and its RNG fork carry its id
 * ({@code foreign:<league>:<year>}, the name Argentina always used, so its seasons do not change).
 * <p>
 * W65-09 (D73): a league whose manifest entry has {@code relegation.mode swap} changes members between generated seasons:
 * the bottom {@code count} of the season before leave and as many seeded picks from its pool (and clubs relegated
 * earlier) come in ({@code seed.fork("world:swap:<league>:<year ended>")}). Closed membership stays the default.
 * <p>
 * Nothing is saved: a season is a pure function of the game's seed, its league and its year (clubs, fixtures and scores are drawn
 * from {@code seed.fork("foreign:...")}, a generated season's strengths from the table of the season before), and what
 * the player sees is that season cut at the game's date. So no save version moves, the paper and the screen agree,
 * and a game loaded on any day shows the same league.
 */
public final class ForeignLeagues {

    /** The data id of the Argentine league's competition (season-1893 pack); its entry in {@code foreign/leagues.json}. */
    public static final String ARGENTINA = "argentine-primera-division";
    /** Argentina's manifest entry (W65-05): country, resource, first year and name key come from it. */
    private static final ForeignLeagueManifest.Entry ENTRY = manifestEntry();
    /** The country of the league (its data id). */
    public static final String ARGENTINA_COUNTRY = ENTRY.country();
    /** The first season the league runs in the background of another country's career. */
    public static final int FIRST_YEAR = ENTRY.firstYear();
    /** The last season shown (a career cannot run past it; a bound for the loops). */
    public static final int LAST_YEAR = 2100;

    /** W65-06: the manifest in force; null = the game's ({@link #useManifest} lets a test run on its own) */
    private static List<ForeignLeagueManifest.Entry> manifest;
    /** each league's data, by league id, read on first use */
    private static final Map<String, Data> DATA = new LinkedHashMap<>();

    private ForeignLeagues() {
    }

    private static ForeignLeagueManifest.Entry manifestEntry() {
        ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(ARGENTINA);
        if (e == null) {
            throw new IllegalStateException("no " + ARGENTINA + " in " + ForeignLeagueManifest.RESOURCE);
        }
        return e;
    }

    /** One played match. */
    public record Result(LocalDate date, String home, String away, int homeGoals, int awayGoals) {
    }

    /** One row of a table. */
    public record Row(int pos, String club, int played, int won, int drawn, int lost, int goalsFor, int goalsAgainst,
            int points) {
    }

    /**
     * One season of the league.
     *
     * @param year      the start year (a CY season is its calendar year; an AM/SJ season "1965" is 1965-66, W65-08)
     * @param generated true when the season is made by rule, not from sources
     * @param clubs     the member clubs' data ids
     * @param results   every league match of the season, by date
     * @param playoffs  the play-off matches that decided a tie on points (1897, 1898), by date; not in the table
     * @param finalRows the table at the end of the season (the printed one for a real season)
     */
    public record Season(int year, boolean generated, List<String> clubs, List<Result> results, List<Result> playoffs,
            List<Row> finalRows) {

        /** every match, play-offs included, by date */
        public List<Result> matches() {
            List<Result> all = new ArrayList<>(results);
            all.addAll(playoffs);
            all.sort(Comparator.comparing(Result::date));
            return all;
        }

        public LocalDate opening() {
            return results.isEmpty() ? LocalDate.of(year, 4, 23) : results.get(0).date();
        }

        public LocalDate closing() {
            LocalDate last = opening();
            for (Result r : matches()) {
                last = r.date().isAfter(last) ? r.date() : last;
            }
            return last;
        }

        /** the champion club's data id (top of the final table) */
        public String champion() {
            return finalRows.isEmpty() ? null : finalRows.get(0).club();
        }
    }

    // ------------------------------------------------------------------------------------------------ the manifest

    /**
     * W65-06, for tests: run on {@code entries} instead of the game's manifest ({@code null} = back to the game's).
     * Drops every league's loaded data and cached seasons.
     */
    public static synchronized void useManifest(List<ForeignLeagueManifest.Entry> entries) {
        manifest = entries;
        DATA.clear();
    }

    /** @return the manifest in force */
    private static synchronized List<ForeignLeagueManifest.Entry> manifest() {
        return manifest != null ? manifest : ForeignLeagueManifest.entries();
    }

    /** @return the league ids of the manifest in force, in its order */
    public static List<String> leagues() {
        List<String> out = new ArrayList<>();
        for (ForeignLeagueManifest.Entry e : manifest()) {
            out.add(e.id());
        }
        return out;
    }

    /** C2-18d: @return the manifest entries that are levels of this pyramid, in manifest order */
    static List<ForeignLeagueManifest.Entry> pyramidLevels(String pyramidId) {
        List<ForeignLeagueManifest.Entry> out = new ArrayList<>();
        for (ForeignLeagueManifest.Entry e : manifest()) {
            if (e.pyramid() != null && e.pyramid().id().equals(pyramidId)) {
                out.add(e);
            }
        }
        return out;
    }

    /** @return the manifest entry of a league (of the manifest in force) */
    public static ForeignLeagueManifest.Entry entry(String league) {
        return data(league).entry;
    }

    private static synchronized Data data(String league) {
        Data d = DATA.get(league);
        if (d == null) {
            ForeignLeagueManifest.Entry e = ForeignLeagueManifest.find(manifest(), league);
            if (e == null) {
                throw new IllegalArgumentException("no foreign league " + league + " in the manifest");
            }
            d = new Data(e);
            DATA.put(league, d);
        }
        return d;
    }

    // ------------------------------------------------------------------------------------------------ the question

    /**
     * @return true when this game shows the league as background: it is 1893 or later and the game has no Argentine
     *         league of its own (an Argentine career plays it for real)
     */
    public static boolean runs(SaveGame game) {
        return runs(game, ARGENTINA);
    }

    /**
     * @return true when this game shows {@code league} as background: its first year has come, the game has no
     *         league of that id of its own (a career in that country plays it for real) and its league detail
     *         (LD-03, {@link com.rndmodgames.futtoboru.system.newgame.LeagueDetail}) is above Names; C2-16: and its
     *         dated depth ({@link LeagueDepth}) for the season on the game's date is {@code digest}
     */
    public static boolean runs(SaveGame game, String league) {
        if (game == null || game.getGameDate() == null || game.getGameDate().getYear() < entry(league).firstYear()) {
            return false;
        }
        if (!com.rndmodgames.futtoboru.system.newgame.LeagueDetail.of(game, league).background()) {
            return false;
        }
        for (League l : Leagues.all(game)) {
            if (league.equals(Leagues.declaredIdOf(game, l))) {
                return false;
            }
        }
        // ARG65-05: a career that builds the league itself (its competition is in the game, its founding script
        // not yet run on day one) is not shown the digest of the same league: one source per league
        if (game.getAllLeagues() != null) {
            for (com.rndmodgames.futtoboru.data.Competition c : game.getAllLeagues()) {
                if (c != null && league.equals(c.getDataId())) {
                    return false;
                }
            }
        }
        return LeagueDepth.of(league, seasonOn(league, game.getGameDate().toLocalDate())) == LeagueDepth.DIGEST;
    }

    /** C2-16: @return the start year of the season of {@code league} on {@code date} (an AM/SJ league before its opening: the year before) */
    public static int seasonOn(String league, LocalDate date) {
        ForeignLeagueManifest.Entry e = entry(league);
        int y = date.getYear();
        return e.spansYears() && date.isBefore(e.rules().opening(y)) ? y - 1 : y;
    }

    /** @return the ids of the manifest's leagues this game shows as background, in manifest order */
    public static List<String> running(SaveGame game) {
        List<String> out = new ArrayList<>();
        for (String id : leagues()) {
            if (runs(game, id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** @return the years whose season has opened by {@code today}, oldest first */
    public static List<Integer> yearsOn(LocalDate today, long seed) {
        return yearsOn(ARGENTINA, today, seed);
    }

    /** @return the years of {@code league} whose season has opened by {@code today}, oldest first */
    public static List<Integer> yearsOn(String league, LocalDate today, long seed) {
        List<Integer> out = new ArrayList<>();
        for (int y = entry(league).firstYear(); y <= LAST_YEAR && y <= today.getYear(); y++) {
            if (!today.isBefore(opening(league, season(league, seed, y)))) {
                out.add(y);
            }
        }
        return out;
    }

    /** @return the last season of real results (the last year of the resource); later seasons are generated by rule */
    public static int lastRealYear() {
        return lastRealYear(ARGENTINA);
    }

    /** @return the last season of real results of {@code league}; later seasons are generated by rule */
    public static int lastRealYear(String league) {
        return data(league).lastRealYear();
    }

    /** A club's name in force from {@code from} to {@code to} (inclusive; null = on), from the club's nameHistory. */
    private record NameSpan(int from, Integer to, String name) {
    }

    /** @return the name a club bore in {@code year} (its nameHistory), else its usual display name */
    public static String clubName(String id, int year) {
        return clubName(ARGENTINA, id, year);
    }

    /** @return the name a club of {@code league} bore in {@code year}, else its usual display name */
    public static String clubName(String league, String id, int year) {
        return data(league).clubName(id, year);
    }

    /** @return the display name of a club of the league */
    public static String clubName(String id) {
        return data(ARGENTINA).clubName(id);
    }

    // ------------------------------------------------------------------------------------------------ seasons

    /** @return the season of {@code year} (1893 or later) for a game of this seed */
    public static Season season(long seed, int year) {
        return season(ARGENTINA, seed, year);
    }

    /** @return the season of {@code year} of {@code league} for a game of this seed */
    public static Season season(String league, long seed, int year) {
        return data(league).season(seed, year);
    }

    /**
     * W65-08: the opening of a season of {@code league}: its first match, else (a season with no match) the day the
     * manifest's opening rule gives for its start year.
     */
    public static LocalDate opening(String league, Season season) {
        return season.results().isEmpty() ? entry(league).rules().opening(season.year()) : season.opening();
    }

    /** @return the table on {@code today}: the printed one once the season is over, else the matches played so far */
    public static List<Row> tableOn(Season season, LocalDate today) {
        return tableOn(ARGENTINA, season, today);
    }

    /** @return the table of a season of {@code league} on {@code today}, the league's points and tie-break (W65-08) */
    public static List<Row> tableOn(String league, Season season, LocalDate today) {
        if (!season.finalRows().isEmpty() && !today.isBefore(season.closing())) {
            return season.finalRows();
        }
        return table(season.clubs(), season.results(), today, entry(league).rules());
    }

    /** @return true when the season's last match is on or before {@code today} */
    public static boolean over(Season season, LocalDate today) {
        return !season.matches().isEmpty() && !today.isBefore(season.closing());
    }

    /** @return the matches of the season played on or before {@code today}, oldest first */
    public static List<Result> playedOn(Season season, LocalDate today) {
        List<Result> out = new ArrayList<>();
        for (Result r : season.matches()) {
            if (!r.date().isAfter(today)) {
                out.add(r);
            }
        }
        return out;
    }

    /** @return the matches (of every shown season) played after {@code from} and up to {@code to}, with their season */
    public static List<Result> between(long seed, LocalDate from, LocalDate to) {
        return between(ARGENTINA, seed, from, to);
    }

    /** @return the matches of {@code league} (every shown season) played in [from, to) */
    public static List<Result> between(String league, long seed, LocalDate from, LocalDate to) {
        List<Result> out = new ArrayList<>();
        for (int y : yearsOn(league, to, seed)) {
            for (Result r : season(league, seed, y).matches()) {
                if (!r.date().isBefore(from) && r.date().isBefore(to)) { // the paper's week: [from, to), as WeeklyPaper's other sections
                    out.add(r);
                }
            }
        }
        return out;
    }

    /** @return the season whose last match falls after {@code from} and up to {@code to}, or null (its champions are news) */
    public static Season endedBetween(long seed, LocalDate from, LocalDate to) {
        return endedBetween(ARGENTINA, seed, from, to);
    }

    /** @return the season of {@code league} whose last match falls in [from, to), or null */
    public static Season endedBetween(String league, long seed, LocalDate from, LocalDate to) {
        for (int y : yearsOn(league, to, seed)) {
            Season s = season(league, seed, y);
            if (!s.matches().isEmpty() && !s.closing().isBefore(from) && s.closing().isBefore(to)) {
                return s;
            }
        }
        return null;
    }

    /** Most result lines the paper prints from abroad in one week, all leagues together (W65-06). */
    public static final int PAPER_LINES = 6;

    /**
     * The paper's lines about the league for the week after {@code from} up to {@code to}: its results (a simulated
     * season's marked as such) and, in the week its season ended, its champions. Wording from {@code text}
     * ({@code paper_abroad_*}), filled by position.
     */
    public static List<String> weekLines(long seed, LocalDate from, LocalDate to, java.util.function.Function<String, String> text) {
        return weekLines(List.of(ARGENTINA), seed, from, to, text);
    }

    /**
     * W65-06: the paper's foreign column for the week [from, to) over {@code leagues}: at most {@link #PAPER_LINES}
     * result lines in all, taken from each league in turn (so one busy league does not crowd the others out), then
     * each league's champions in the week its season ended.
     */
    public static List<String> weekLines(List<String> leagues, long seed, LocalDate from, LocalDate to,
            java.util.function.Function<String, String> text) {
        List<List<String>> results = new ArrayList<>();
        List<String> champions = new ArrayList<>();
        for (String id : leagues) {
            String league = fill(text.apply(entry(id).textKey()));
            List<String> rows = new ArrayList<>();
            // W65-08: a match belongs to its season (an AM/SJ season's spring matches fall in the year after its key)
            for (int y : yearsOn(id, to, seed)) {
                for (Edition ed : editions(id, seed, y)) { // ER66-06: a split year's both tournaments
                    Season s = ed.season();
                    for (Result r : s.matches()) {
                        if (rows.size() >= PAPER_LINES || r.date().isBefore(from) || !r.date().isBefore(to)) {
                            continue;
                        }
                        rows.add(fill(text.apply("paper_abroad_row"), league, clubName(id, r.home(), y), r.homeGoals(),
                                r.awayGoals(), clubName(id, r.away(), y)) + (s.generated() ? fill(text.apply("paper_abroad_sim")) : ""));
                    }
                    if (ed.competition().equals(id) || ed.season() == season(id, seed, y)) {
                        continue; // the year's main season: its champions come from endedBetween below
                    }
                    if (!s.matches().isEmpty() && s.champion() != null && !s.closing().isBefore(from)
                            && s.closing().isBefore(to)) {
                        champions.add(fill(text.apply("paper_abroad_champions"), clubName(id, s.champion(), y),
                                league, entry(id).seasonLabel(y)) + (s.generated() ? fill(text.apply("paper_abroad_sim")) : ""));
                    }
                }
            }
            results.add(rows);
            Season ended = endedBetween(id, seed, from, to);
            if (ended != null && ended.champion() != null) {
                champions.add(fill(text.apply("paper_abroad_champions"), clubName(id, ended.champion(), ended.year()),
                        league, entry(id).seasonLabel(ended.year()))
                        + (ended.generated() ? fill(text.apply("paper_abroad_sim")) : ""));
            }
        }
        List<String> lines = new ArrayList<>();
        for (int i = 0; lines.size() < PAPER_LINES; i++) {
            boolean any = false;
            for (List<String> rows : results) {
                if (i < rows.size() && lines.size() < PAPER_LINES) {
                    lines.add(rows.get(i));
                    any = true;
                }
            }
            if (!any) {
                break;
            }
        }
        lines.addAll(champions);
        return lines;
    }

    private static String fill(String pattern, Object... args) {
        String out = pattern;
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ one league

    /** One league's sourced seasons and names (its resource, read once) and its cache of seasons. */
    private static final class Data {

        private final ForeignLeagueManifest.Entry entry;
        private final String resource;
        private final Map<String, String> names = new LinkedHashMap<>();
        private final Map<String, List<NameSpan>> spans = new LinkedHashMap<>();
        private final TreeMap<Integer, List<Result>> real = new TreeMap<>();
        private final Map<Integer, List<Row>> realTables = new TreeMap<>();
        private final Map<Integer, List<Result>> realPlayoffs = new TreeMap<>();
        private boolean loaded;
        /** the seasons made so far: {@code real:<year>} and {@code <seed>:<year>}, this league's own map */
        private final Map<String, Season> cache = new ConcurrentHashMap<>();

        Data(ForeignLeagueManifest.Entry entry) {
            this.entry = entry;
            this.resource = "/" + entry.resource();
        }

        synchronized int lastRealYear() {
            load();
            // W65-07: a year with a printed table but no dated match (most early South American seasons) is real too
            int last = entry.firstYear() - 1;
            if (!real.isEmpty()) {
                last = Math.max(last, real.lastKey());
            }
            for (int y : realTables.keySet()) {
                last = Math.max(last, y);
            }
            return last;
        }

        synchronized String clubName(String id, int year) {
            load();
            String best = null;
            int bestFrom = Integer.MIN_VALUE;
            for (NameSpan s : spans.getOrDefault(id, List.of())) {
                if (s.from() <= year && (s.to() == null || year <= s.to()) && s.from() > bestFrom) {
                    best = s.name();
                    bestFrom = s.from();
                }
            }
            return best != null ? best : clubName(id);
        }

        synchronized String clubName(String id) {
            load();
            return names.getOrDefault(id, id);
        }

        Season season(long seed, int year) {
            synchronized (this) {
                load();
            }
            if (real.containsKey(year) || realTables.containsKey(year)) {
                return cache.computeIfAbsent("real:" + year, k -> real(year));
            }
            if (year <= lastRealYear()) {
                return new Season(year, false, List.of(), List.of(), List.of(), List.of());
            }
            String key = seed + ":" + year;
            Season made = cache.get(key); // not computeIfAbsent: a season is made from the one before it
            if (made == null) {
                made = generated(seed, year);
                cache.put(key, made);
            }
            return made;
        }

        private Season real(int year) {
            List<Result> results = new ArrayList<>(real.getOrDefault(year, List.of()));
            results.sort(Comparator.comparing(Result::date));
            List<Result> playoffs = new ArrayList<>(realPlayoffs.getOrDefault(year, List.of()));
            playoffs.sort(Comparator.comparing(Result::date));
            List<Row> rows = realTables.getOrDefault(year, List.of());
            List<String> clubs = new ArrayList<>();
            for (Row r : rows) {
                clubs.add(r.club());
            }
            if (rows.isEmpty()) { // W65-07: no printed table, the clubs of its matches (a generated season starts from them)
                for (Result r : results) {
                    if (!clubs.contains(r.home())) {
                        clubs.add(r.home());
                    }
                    if (!clubs.contains(r.away())) {
                        clubs.add(r.away());
                    }
                }
            }
            return new Season(year, false, clubs, Collections.unmodifiableList(results),
                    Collections.unmodifiableList(playoffs), rows);
        }

        private void load() {
            if (loaded) {
                return;
            }
            loaded = true;
            try (InputStream in = ForeignLeagues.class.getResourceAsStream(resource)) {
                if (in == null) {
                    Log.error(Log.DATA_LOADING, "ForeignLeagues", "no " + resource);
                    return;
                }
                BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                    if (line.isBlank() || line.startsWith("#")) {
                        continue;
                    }
                    String[] f = line.split(",", -1);
                    switch (f[0]) {
                    case "n" -> names.put(f[1], line.substring(line.indexOf(',', 2) + 1));
                    case "y" -> spans.computeIfAbsent(f[1], k -> new ArrayList<>()).add(new NameSpan(Integer.parseInt(f[2]),
                            f[3].isEmpty() ? null : Integer.valueOf(f[3]), line.split(",", 5)[4]));
                    case "m" -> real.computeIfAbsent(Integer.parseInt(f[1]), k -> new ArrayList<>()).add(result(f));
                    case "p" -> realPlayoffs.computeIfAbsent(Integer.parseInt(f[1]), k -> new ArrayList<>()).add(result(f));
                    case "t" -> realTables.computeIfAbsent(Integer.parseInt(f[1]), k -> new ArrayList<>())
                            .add(new Row(Integer.parseInt(f[2]), f[3], Integer.parseInt(f[4]), Integer.parseInt(f[5]),
                                    Integer.parseInt(f[6]), Integer.parseInt(f[7]), Integer.parseInt(f[8]),
                                    Integer.parseInt(f[9]), Integer.parseInt(f[10])));
                    default -> {
                    }
                    }
                }
            } catch (IOException | RuntimeException e) {
                Log.error(Log.DATA_LOADING, "ForeignLeagues", "cannot read " + resource + ": " + e);
            }
            for (ForeignLeagueManifest.PoolClub c : entry.relegation().pool()) { // W65-09: the pool's own names
                if (c.name() != null) {
                    names.putIfAbsent(c.id(), c.name());
                }
            }
        }

        /**
         * W65-09: the swap at the end of {@code before}: its bottom {@code count} leave {@code clubs} and as many seeded
         * picks come in from the outside clubs (the pool, then clubs relegated in earlier swaps; never one just sent
         * down). Fewer come in (and so fewer leave) when the outside runs short; at least two members stay.
         *
         * @return the clubs that came in
         */
        private List<String> swap(long seed, Season before, List<Row> beforeRows, List<String> clubs) {
            ForeignLeagueManifest.Relegation rel = entry.relegation();
            int n = Math.min(rel.count(), Math.max(0, clubs.size() - 2));
            List<String> down = new ArrayList<>();
            for (int i = beforeRows.size() - 1; i >= 0 && down.size() < n; i--) {
                down.add(beforeRows.get(i).club());
            }
            List<String> outside = new ArrayList<>();
            for (ForeignLeagueManifest.PoolClub c : rel.pool()) {
                if (!clubs.contains(c.id()) && !outside.contains(c.id())) {
                    outside.add(c.id());
                }
            }
            // clubs relegated in earlier swaps: members of a season since the last real one, not of the one ended
            for (int y = Math.max(entry.firstYear(), lastRealYear()); y < before.year(); y++) {
                for (String c : season(seed, y).clubs()) {
                    if (!clubs.contains(c) && !outside.contains(c)) {
                        outside.add(c);
                    }
                }
            }
            RandomSource rng = RandomSource.seeded(seed).fork(swapForkName(entry.id(), before.year()));
            for (int i = outside.size() - 1; i > 0; i--) {
                Collections.swap(outside, i, rng.nextInt(i + 1));
            }
            int moves = Math.min(down.size(), outside.size());
            List<String> up = new ArrayList<>(outside.subList(0, moves));
            clubs.removeAll(down.subList(0, moves));
            clubs.addAll(up);
            return up;
        }

        /** The members of a generated season: the clubs of the season before. */
        private Season generated(long seed, int year) {
            Season before = season(seed, year - 1);
            List<String> clubs = new ArrayList<>(before.clubs());
            List<String> arrivals = new ArrayList<>();
            if (entry.pyramid() != null) { // C2-18d: the pyramid's links move clubs at the year end
                List<String> next = PyramidWorld.rollover(entry.pyramid().id(), seed, year - 1).get(entry.pyramid().level());
                if (next != null && !next.isEmpty()) {
                    for (String c : next) {
                        if (!clubs.contains(c)) {
                            arrivals.add(c);
                        }
                    }
                    clubs.retainAll(next); // the members that stay keep their order, the arrivals follow
                    clubs.addAll(arrivals);
                }
            }
            RandomSource rng = RandomSource.seeded(seed).fork(forkName(entry.id(), year));
            // strength: last season's points per game, pulled halfway to the middle (0.25..0.75)
            Map<String, Double> strength = new LinkedHashMap<>();
            ForeignLeagueManifest.Rules rules = entry.rules();
            List<Row> beforeRows = before.finalRows().isEmpty()
                    ? table(before.clubs(), before.results(), LocalDate.MAX, rules) : before.finalRows();
            for (Row r : beforeRows) {
                double ppg = r.played() == 0 ? 1.0 : r.points() / ((double) rules.pointsWin() * r.played());
                strength.put(r.club(), 0.25 + 0.5 * Math.min(1.0, ppg));
            }
            for (String up : arrivals) {
                strength.putIfAbsent(up, PROMOTED_STRENGTH);
            }
            if (entry.relegation().swaps()) { // W65-09: the bottom clubs swap with the pool
                for (String up : swap(seed, before, beforeRows, clubs)) {
                    strength.put(up, PROMOTED_STRENGTH);
                }
            }
            List<Result> results = new ArrayList<>();
            int n = clubs.size();
            if (n >= 2) {
                // circle method, double round robin, one round a Sunday from the first one on or after 23 April
                List<String> ring = new ArrayList<>(clubs);
                for (int i = ring.size() - 1; i > 0; i--) { // Fisher-Yates on the season's own stream
                    Collections.swap(ring, i, rng.nextInt(i + 1));
                }
                if (n % 2 == 1) {
                    ring.add(null);
                }
                int m = ring.size();
                // W65-08: the opening and round day from the manifest (CY default: the Sunday on or after 23 April)
                LocalDate day = rules.opening(year);
                // ER66-06: a split year's first tournament opens in March and plays twice a week (Sunday, Wednesday)
                Split split = split(entry.id(), year);
                if (split != null) {
                    day = split.firstOpening(year);
                }
                int roundNo = 0;
                for (int leg = 0; leg < 2; leg++) {
                    for (int round = 0; round < m - 1; round++) {
                        for (int i = 0; i < m / 2; i++) {
                            String a = ring.get(i);
                            String b = ring.get(m - 1 - i);
                            if (a == null || b == null) {
                                continue;
                            }
                            boolean flip = ((round + i) % 2 == 0) == (leg == 0);
                            String home = flip ? a : b;
                            String away = flip ? b : a;
                            double sh = strength.getOrDefault(home, 0.5);
                            double sa = strength.getOrDefault(away, 0.5);
                            results.add(new Result(day, home, away,
                                    goals(rng, 1.5 * (1.0 + (sh - sa)) * 1.15), goals(rng, 1.5 * (1.0 + (sa - sh)))));
                        }
                        day = split == null ? day.plusWeeks(1) : day.plusDays(roundNo % 2 == 0 ? 3 : 4);
                        roundNo++;
                        ring.add(1, ring.remove(m - 1));
                    }
                }
            }
            List<Row> rows = table(clubs, results, LocalDate.MAX, rules);
            return new Season(year, true, clubs, Collections.unmodifiableList(results), List.of(), rows);
        }

        /**
         * ER66-06: the second tournament of a split year (the Nacional): the first tournament's top
         * {@link Split#secondClubs()} play one round, all against all, on Sundays from its opening. Strength from the
         * first tournament's table; its own stream ({@code foreign:<league>:<year>:<competition>}).
         */
        Season second(long seed, int year) {
            Split split = split(entry.id(), year);
            if (split == null) {
                return null;
            }
            String key = seed + ":" + year + ":" + split.second();
            Season made = cache.get(key); // not computeIfAbsent: making it reads the first tournament (same map)
            if (made == null) {
                made = makeSecond(seed, year, split);
                cache.put(key, made);
            }
            return made;
        }

        /**
         * ARG67-06: the second tournament's clubs as the qualification rule names them from the first tournament's
         * table (cut into its zones, as the places of a table are dealt to zones) and the rule's invited clubs by data
         * id; an invited club the digest world does not hold enters as a name (no squad).
         */
        private List<String> entrants(Qualification.Rule rule, Split split, int year, List<Row> firstRows) {
            List<String> ids = new ArrayList<>();
            for (Row r : firstRows) {
                ids.add(r.club());
            }
            int zones = Math.max(1, split.firstZones(year));
            Qualification.Outcomes world = new Qualification.Outcomes() {
                @Override
                public Long holder(String competition, LocalDate by) {
                    return null;
                }

                @Override
                public List<Long> finalists(String competition, LocalDate by) {
                    return List.of();
                }

                @Override
                public List<Long> table(String competition, LocalDate by) {
                    List<Long> out = new ArrayList<>();
                    if (split.first().equals(competition)) {
                        for (int i = 0; i < firstRows.size(); i++) {
                            out.add((long) i);
                        }
                    }
                    return out;
                }

                @Override
                public List<Long> table(String pyramid, int level, LocalDate by) {
                    return List.of();
                }

                @Override
                public List<List<Long>> sections(String competition, LocalDate by) {
                    List<List<Long>> out = new ArrayList<>();
                    if (split.first().equals(competition)) {
                        for (int z = 0; z < zones; z++) {
                            List<Long> zone = new ArrayList<>();
                            for (int i = z; i < firstRows.size(); i += zones) {
                                zone.add((long) i);
                            }
                            out.add(zone);
                        }
                    }
                    return out;
                }

                @Override
                public List<Long> reached(String competition, String stage, LocalDate by) {
                    // ARG67-05a: the digest plays no Torneo Regional: each group of its entry row is won by its first
                    // club, group A first (placeholder, D30). ARG67-22: the groups are the game's own
                    // (SplitYear.regionalGroups: invitations and LEAGUE_PLACE edges); "first" is the club of the
                    // earliest edge of the row, then the group's order
                    if (!Qualification.GROUP_WINNERS.equals(stage)) {
                        return List.of();
                    }
                    Qualification.Rule regional = Qualification.at(competition, year);
                    if (regional == null) {
                        return List.of();
                    }
                    com.rndmodgames.futtoboru.engine.season.RegionalBracket bracket = com.rndmodgames.futtoboru.engine
                            .season.RegionalBracket.at(competition, year);
                    if (bracket != null) { // ARG67-28: a staged knockout: history's winners take their ties (D17)
                        return bracket.historyWinners(bracket.entrants(regional, d -> club(d),
                                new java.util.LinkedHashMap<>()), d -> club(d));
                    }
                    Map<Long, Qualification.Edge> picks = new java.util.LinkedHashMap<>();
                    Map<String, List<Long>> groups = com.rndmodgames.futtoboru.engine.season.SplitYear
                            .regionalGroups(regional, year, d -> club(d), this, picks);
                    List<Long> out = new ArrayList<>();
                    for (List<Long> g : groups.values()) {
                        Long best = null;
                        for (Long c : g) {
                            if (best == null || regional.edges().indexOf(picks.get(c)) < regional.edges()
                                    .indexOf(picks.get(best))) {
                                best = c;
                            }
                        }
                        if (best != null) {
                            out.add(best);
                        }
                    }
                    return out;
                }

                @Override
                public java.util.Set<Long> entrants(String competition) {
                    return java.util.Set.of();
                }

                @Override
                public Long club(String dataId) {
                    int at = ids.indexOf(dataId);
                    if (at < 0) {
                        ids.add(dataId);
                        at = ids.size() - 1;
                    }
                    return (long) at;
                }

                @Override
                public String town(Long club) {
                    return null;
                }
            };
            List<String> out = new ArrayList<>();
            for (Long c : Qualification.resolve(rule, world, year, id -> true, 0).clubs()) {
                String id = ids.get(c.intValue());
                out.add(id);
                if (c >= firstRows.size()) {
                    interiorName(id);
                }
            }
            return out;
        }

        /** the club's name from the game data when this league's own names lack it */
        private synchronized void interiorName(String id) {
            com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance();
            com.rndmodgames.futtoboru.data.Club data = db != null ? db.getClubByDataId(id) : null;
            if (data != null && data.getName() != null) {
                names.putIfAbsent(id, data.getName());
            }
        }

        private Season makeSecond(long seed, int year, Split split) {
            Season first = season(seed, year);
            ForeignLeagueManifest.Rules rules = entry.rules();
            List<Row> firstRows = first.finalRows().isEmpty()
                    ? table(first.clubs(), first.results(), LocalDate.MAX, rules) : first.finalRows();
            List<String> clubs = new ArrayList<>();
            Map<String, Double> strength = new LinkedHashMap<>();
            Map<String, Row> byClub = new LinkedHashMap<>();
            for (Row r : firstRows) {
                byClub.put(r.club(), r);
            }
            // ARG67-06: the same dated rows as a full-depth career (Qualification of the second competition); a year with
            // no row keeps the first tournament's top secondClubs
            Qualification.Rule rule = Qualification.at(split.second(), year);
            if (rule == null) {
                rule = Qualification.first(split.second());
            }
            if (rule != null) {
                clubs.addAll(entrants(rule, split, year, firstRows));
            } else {
                for (Row r : firstRows) {
                    if (clubs.size() >= split.secondClubs()) {
                        break;
                    }
                    clubs.add(r.club());
                }
            }
            for (String c : clubs) {
                Row r = byClub.get(c);
                if (r == null) { // an interior club not in the digest world: a name, no table behind it (placeholder, D30)
                    strength.put(c, PROMOTED_STRENGTH);
                    continue;
                }
                double ppg = r.played() == 0 ? 1.0 : r.points() / ((double) rules.pointsWin() * r.played());
                strength.put(c, 0.25 + 0.5 * Math.min(1.0, ppg));
            }
            RandomSource rng = RandomSource.seeded(seed).fork(forkName(entry.id(), year) + ":" + split.second());
            List<Result> results = new ArrayList<>();
            if (clubs.size() >= 2) {
                List<String> ring = new ArrayList<>(clubs);
                for (int i = ring.size() - 1; i > 0; i--) {
                    Collections.swap(ring, i, rng.nextInt(i + 1));
                }
                if (ring.size() % 2 == 1) {
                    ring.add(null);
                }
                int m = ring.size();
                for (int round = 0; round < m - 1; round++) {
                    LocalDate day = split.secondRoundDay(year, round, m - 1);
                    for (int i = 0; i < m / 2; i++) {
                        String a = ring.get(i);
                        String b = ring.get(m - 1 - i);
                        if (a == null || b == null) {
                            continue;
                        }
                        boolean flip = (round + i) % 2 == 0;
                        String home = flip ? a : b;
                        String away = flip ? b : a;
                        double sh = strength.getOrDefault(home, 0.5);
                        double sa = strength.getOrDefault(away, 0.5);
                        results.add(new Result(day, home, away,
                                goals(rng, 1.5 * (1.0 + (sh - sa)) * 1.15), goals(rng, 1.5 * (1.0 + (sa - sh)))));
                    }
                    ring.add(1, ring.remove(m - 1));
                }
            }
            List<Row> rows = table(clubs, results, LocalDate.MAX, rules);
            return new Season(year, true, Collections.unmodifiableList(clubs), Collections.unmodifiableList(results),
                    List.of(), rows);
        }
    }

    // ------------------------------------------------------------------------------------------------ split years

    /**
     * ER66-06 (ERA_RULES_1966_1972 5, Q-ER66-7): from {@code from} the league plays two competitions a year, each with
     * its own id, table and champion: the Argentine Metropolitano (3 March - 6 August 1967, es Wikipedia) and Nacional
     * (8 September - 17 December 1967, 16 clubs, one round). Openings are the 1967 days (placeholder for later years,
     * D30); the Metropolitano's zones and final are played as one table. In the AI digest the Nacional's entrants are the
     * year's {@code qualification.json} rows (ARG67-06: the Metropolitano's places per zone, the table dealt into
     * {@link #firstZones} zones, plus the interior clubs by name from data); a year with no row takes the table's top
     * {@link #secondClubs}.
     */
    public record Split(int from, String first, String second, int secondClubs, Opening firstOpening,
            Opening secondOpening, String finalGroundClub, List<StageBlock> firstStages,
            List<StageBlock> secondStages) {
        // finalGroundClub = the club data id whose ground hosts the first tournament's final (null: the best
        // non-finalist's); ARG67-13: firstStages/secondStages = each tournament's dated stage list (the split block's
        // `stages`), which SplitYear plays in order; a year no block covers plays the default list

        /** the stage kinds a split tournament is played in */
        public static final String ZONES = "zones";
        public static final String SEMI_FINALS = "semi-finals";
        public static final String FINAL = "final";
        public static final String ROUND_ROBIN = "round-robin";
        public static final String PLAYOFF = "playoff";
        /** ARG67-14: one semi-final tie (the second zone's winner v the first zone's runner-up; the first zone's winner goes straight to the final) */
        public static final String SEMI_FINAL = "semi-final";
        /** ARG67-14: a small league of the clubs at one place of the table (the 1970 Petit Torneo), its best go on */
        public static final String MINI_LEAGUE = "mini-league";

        /**
         * One stage of a tournament (ARG67-13).
         *
         * @param kind     {@link #ZONES}, {@link #SEMI_FINALS}, {@link #SEMI_FINAL}, {@link #FINAL}, {@link #ROUND_ROBIN},
         *                 {@link #MINI_LEAGUE} or {@link #PLAYOFF}
         * @param zones    zones: how many zones the clubs split into (snake by the year before's table)
         * @param qualify  zones: how many of each zone go on to the knock-out; mini-league: how many go on
         * @param clubs    round-robin, zones (the whole tournament's), mini-league: how many clubs play (0: not printed)
         * @param position playoff: the table position it decides (1: the title, 2: second place); mini-league: the
         *                 table place of its first club
         * @param legs     playoff, round-robin, zones: matches between each two clubs (1, or 2 home and away)
         * @param members  zones (ARG67-15): the club data ids of each zone as printed (one list per zone; empty: dealt
         *                 in a snake by entry order); a listed club outside the world or the field is skipped
         * @param pairs    semi-finals/semi-final/final (ARG67-16): the printed pairings, home first, as "A1-B2" (zone
         *                 letter and final place) or "SF1" (the winner of the first semi-final); empty: the default shape
         * @param tie      semi-finals/semi-final/final: {@link #TIE_TABLE} (default, also {@code goals-for}), or {@link #TIE_EXTRA_TIME}, {@link #TIE_REPLAY}, {@link #TIE_PENALTIES} joined by {@code +}
         * @param venue    semi-finals/semi-final/final: {@link #VENUE_NEUTRAL}, or null for the first club's ground
         * @param days     semi-finals/final (PACK-ARG67Z): the printed day of each tie as {@code MM-dd}, in the order of
         *                 the stage's pairings (empty: the default spacing after the zones)
         * @param grounds  semi-finals/final (PACK-ARG67Z): the club data id whose ground hosts each tie, in the order of
         *                 the pairings ("" or missing: none printed, the stage's default ground)
         */
        public record Stage(String kind, int zones, int qualify, int clubs, int position, int legs,
                List<List<String>> members, List<String> pairs, String tie, String venue, List<String> days,
                List<String> grounds) {
            public Stage(String kind, int zones, int qualify, int clubs, int position, int legs,
                    List<List<String>> members, List<String> pairs, String tie, String venue) {
                this(kind, zones, qualify, clubs, position, legs, members, pairs, tie, venue, List.of(), List.of());
            }

            public Stage(String kind, int zones, int qualify, int clubs, int position, int legs,
                    List<List<String>> members) {
                this(kind, zones, qualify, clubs, position, legs, members, List.of(), null, null);
            }

            /** @return the printed day {@code MM-dd} of the {@code i}-th tie, or null */
            public String dayOf(int i) {
                return days != null && i < days.size() && !days.get(i).isEmpty() ? days.get(i) : null;
            }

            /** @return the club data id hosting the {@code i}-th tie, or null when none is printed */
            public String groundOf(int i) {
                return grounds != null && i < grounds.size() && !grounds.get(i).isEmpty() ? grounds.get(i) : null;
            }

            public Stage(String kind, int zones, int qualify, int clubs, int position, int legs) {
                this(kind, zones, qualify, clubs, position, legs, List.of());
            }
        }

        /** ARG67-16 tie rule: a drawn match goes to the club higher in the table (the default, placeholder) */
        public static final String TIE_TABLE = "table";
        /** ARG67-16 tie rule: a level match is settled by kicks from the mark (the shoot-out of the cup) */
        public static final String TIE_PENALTIES = "penalties";
        /** FIX-KO-TIES tie rule: thirty more minutes first; words join with {@code +}, e.g. {@code extra-time+penalties} */
        public static final String TIE_EXTRA_TIME = "extra-time";
        /** FIX-KO-TIES tie rule: a replay a week on at the same ground */
        public static final String TIE_REPLAY = "replay";
        /** ARG67-16 venue: the knock-out match is played on a neutral ground */
        public static final String VENUE_NEUTRAL = "neutral";

        /** the stages of the years {@code from}..{@code until} */
        public record StageBlock(int from, int until, List<Stage> stages) {
        }

        private static List<Stage> in(List<StageBlock> blocks, int year) {
            for (StageBlock b : blocks) {
                if (year >= b.from() && year <= b.until()) {
                    return b.stages();
                }
            }
            return null;
        }

        /** the first tournament's stages in {@code year}: zones, then the knock-out (the 1967 shape when no block covers it) */
        public List<Stage> firstStages(int year) {
            List<Stage> s = in(firstStages, year);
            return s != null ? s : List.of(new Stage(ZONES, 2, 2, 0, 0, 0),
                    new Stage(SEMI_FINALS, 0, 0, 0, 0, 0), new Stage(FINAL, 0, 0, 0, 0, 0));
        }

        /** the second tournament's stages in {@code year}: one round robin of {@link #secondClubs()} unless a block says more */
        public List<Stage> secondStages(int year) {
            List<Stage> s = in(secondStages, year);
            return s != null ? s : List.of(new Stage(ROUND_ROBIN, 0, 0, secondClubs, 0, 0));
        }

        /** @return the stage of that kind in the first tournament of {@code year}, or null */
        public Stage first(int year, String kind) {
            return find(firstStages(year), kind);
        }

        /** @return the stage of that kind in the second tournament of {@code year}, or null */
        public Stage second(int year, String kind) {
            return find(secondStages(year), kind);
        }

        private static Stage find(List<Stage> list, String kind) {
            for (Stage s : list) {
                if (s.kind().equals(kind)) {
                    return s;
                }
            }
            return null;
        }

        /** @return the first tournament's zones in {@code year} (1: one table) */
        public int firstZones(int year) {
            Stage z = first(year, ZONES);
            return z != null ? Math.max(1, z.zones()) : 1;
        }

        /** @return the second tournament's zones in {@code year} (ARG67-14; 0: one table) */
        public int secondZones(int year) {
            Stage z = second(year, ZONES);
            return z != null ? Math.max(1, z.zones()) : 0;
        }

        /** @return the second tournament's clubs in {@code year} (its round robin's, else {@link #secondClubs()}) */
        public int secondClubs(int year) {
            Stage r = second(year, ROUND_ROBIN);
            if (r == null) {
                r = second(year, ZONES); // ARG67-14: a zoned Nacional names its whole field on the zones stage
            }
            return r != null && r.clubs() > 0 ? r.clubs() : secondClubs;
        }

        /**
         * One tournament's printed opening: its default day and the dated days of the years that print one.
         *
         * @param month   the default month (a year with no printed day reuses it, placeholder, D30)
         * @param day     the default day
         * @param printed year to {month, day}
         */
        public record Opening(int month, int day, Map<Integer, int[]> printed) {

            /** @return the opening's {month, day} in {@code year} */
            int[] of(int year) {
                return printed.getOrDefault(year, new int[] { month, day });
            }
        }

        /** @return the first round day (a Sunday) of the first tournament of {@code year} */
        public LocalDate firstOpening(int year) {
            int[] d = firstOpening.of(year);
            return LocalDate.of(year, d[0], d[1])
                    .with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY));
        }

        /** @return the first round day (a Sunday) of the second tournament of {@code year} */
        public LocalDate secondOpening(int year) {
            int[] d = secondOpening.of(year);
            return LocalDate.of(year, d[0], d[1])
                    .with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY));
        }

        /**
         * ER66-06c: the day of round {@code round} (from 0) of the second tournament of {@code year} that plays
         * {@code rounds} rounds: a Sunday a week, or Sunday and Wednesday when the Sundays would run past 22 December
         * (the October openings of 1971 and 1972; the year's calendar turns on 1 January: placeholder, D30).
         */
        public LocalDate secondRoundDay(int year, int round, int rounds) {
            LocalDate open = secondOpening(year);
            if (!open.plusWeeks(Math.max(0, rounds - 1L)).isAfter(LocalDate.of(year, 12, 22))) {
                return open.plusWeeks(round);
            }
            return open.plusWeeks(round / 2).plusDays(round % 2 == 0 ? 0 : 3);
        }
    }

    /** One competition's season inside a league's year (a split year has two). */
    public record Edition(String competition, Season season) {

        /** @return the champion club's data id (top of the edition's final table) */
        public String champion() {
            return season.champion();
        }
    }

    /** @return the league's split from {@code year} on, or null when the year plays one competition */
    public static Split split(String league, int year) {
        ForeignLeagueManifest.Entry e = ForeignLeagueManifest.entry(league);
        Split s = e == null ? null : e.split();
        return s != null && year >= s.from() ? s : null;
    }

    /**
     * FIX-ARGREV-07 (D31): the league whose split year plays this competition (the Primera for the Metropolitano and
     * the Nacional), or null when the competition is no split tournament. A split tournament is played inside its
     * league's edition, never as a league of its own (no founding, no empty table).
     */
    public static String splitLeagueOf(String competitionDataId) {
        if (competitionDataId == null) {
            return null;
        }
        for (ForeignLeagueManifest.Entry e : ForeignLeagueManifest.entries()) {
            Split s = e.split();
            if (s != null && (competitionDataId.equals(s.first()) || competitionDataId.equals(s.second()))) {
                return e.id();
            }
        }
        return null;
    }

    /**
     * ER66-06: the competitions of {@code league}'s year: one edition (the league's own id) in a single-tournament year;
     * from a split year, the first (Metropolitano, the year's {@link #season}) and the second (Nacional), each crowned.
     * A split year inside the real data (research not yet split) keeps its real season as the first.
     */
    public static List<Edition> editions(String league, long seed, int year) {
        Split s = split(league, year);
        Season first = season(league, seed, year);
        if (s == null) {
            return List.of(new Edition(league, first));
        }
        return List.of(new Edition(s.first(), first), new Edition(s.second(), data(league).second(seed, year)));
    }

    private static Result result(String[] f) {
        return new Result(LocalDate.parse(f[2]), f[3], f[4], Integer.parseInt(f[5]), Integer.parseInt(f[6]));
    }

    // ------------------------------------------------------------------------------------------------ generated

    /** @return the RNG fork of a generated season: {@code foreign:<league>:<year>} (Argentina's name since ARG-AI) */
    static String forkName(String league, int year) {
        return "foreign:" + league + ":" + year;
    }

    /** W65-09: the RNG fork of the swap at the end of a season: {@code world:swap:<league>:<year ended>} */
    static String swapForkName(String league, int year) {
        return "world:swap:" + league + ":" + year;
    }

    /** W65-09: the strength of a club come up from the pool, below the middle ({@code placeholder}, D30) */
    static final double PROMOTED_STRENGTH = 0.35;

    /** Poisson goals (Knuth), the mean kept above a floor so no side is shut out for ever. */
    private static int goals(RandomSource rng, double mean) {
        double limit = Math.exp(-Math.max(0.3, mean));
        double p = 1.0;
        int k = 0;
        do {
            k++;
            p *= rng.nextDouble();
        } while (p > limit && k < 15);
        return k - 1;
    }

    // ------------------------------------------------------------------------------------------------ tables

    /** The table of the matches up to {@code today}: points (2 a win, 1 a draw), then goal average, goals for, name. */
    public static List<Row> table(List<String> clubs, List<Result> results, LocalDate today) {
        return table(clubs, results, today, DEFAULT_RULES);
    }

    /** ARG-AI's table rules: 2 points a win, 1 a draw, goal average. */
    private static final ForeignLeagueManifest.Rules DEFAULT_RULES = ForeignLeagueManifest.Rules.defaults(ForeignLeagueManifest.CY);

    /**
     * W65-08: the table of the matches up to {@code today} by a league's rules: points (its win and draw), then goal
     * average or goal difference (its tie-break), goals for, name.
     */
    public static List<Row> table(List<String> clubs, List<Result> results, LocalDate today, ForeignLeagueManifest.Rules rules) {
        Map<String, int[]> t = new LinkedHashMap<>(); // p w d l gf ga
        for (String c : clubs) {
            t.put(c, new int[6]);
        }
        for (Result r : results) {
            if (r.date().isAfter(today) || !t.containsKey(r.home()) || !t.containsKey(r.away())) {
                continue;
            }
            int[] h = t.get(r.home());
            int[] a = t.get(r.away());
            h[0]++;
            a[0]++;
            h[4] += r.homeGoals();
            h[5] += r.awayGoals();
            a[4] += r.awayGoals();
            a[5] += r.homeGoals();
            if (r.homeGoals() > r.awayGoals()) {
                h[1]++;
                a[3]++;
            } else if (r.homeGoals() < r.awayGoals()) {
                a[1]++;
                h[3]++;
            } else {
                h[2]++;
                a[2]++;
            }
        }
        List<Map.Entry<String, int[]>> list = new ArrayList<>(t.entrySet());
        list.sort(Comparator
                .comparingInt((Map.Entry<String, int[]> e) -> -rules.points(e.getValue()[1], e.getValue()[2]))
                .thenComparingDouble(e -> rules.goalDifference() ? -(e.getValue()[4] - e.getValue()[5]) : -average(e.getValue()))
                .thenComparingInt(e -> -e.getValue()[4])
                .thenComparing(Map.Entry::getKey));
        List<Row> out = new ArrayList<>();
        int pos = 0;
        for (Map.Entry<String, int[]> e : list) {
            int[] v = e.getValue();
            out.add(new Row(++pos, e.getKey(), v[0], v[1], v[2], v[3], v[4], v[5], rules.points(v[1], v[2])));
        }
        return out;
    }

    private static double average(int[] v) {
        return v[5] == 0 ? v[4] * 1000.0 : (double) v[4] / v[5];
    }
}
