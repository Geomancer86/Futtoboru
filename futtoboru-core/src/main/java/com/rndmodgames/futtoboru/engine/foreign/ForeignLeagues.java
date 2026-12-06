package com.rndmodgames.futtoboru.engine.foreign;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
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
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG-AI (producer 5 Dec): the Argentine league as an AI-only league in the background of any career that does not
 * play it, as the Scottish League is AI-only in England (SCO-1890). Its real seasons (1893 to 1950 so far, as researched) come from
 * {@code foreign/argentina.csv} (the results and printed tables of docs/data/*_argentina.csv, played back on their
 * dates); after the last real year the same member clubs (those of that year) play simulated seasons by rule, labelled generated (D65),
 * until research replaces each season.
 * <p>
 * Nothing is saved: a season is a pure function of the game's seed and its year (clubs, fixtures and scores are drawn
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

    private static final String RESOURCE = "/" + ENTRY.resource();
    private static final Map<String, String> NAMES = new LinkedHashMap<>();
    private static final Map<String, List<NameSpan>> SPANS = new LinkedHashMap<>();
    private static final Map<Integer, List<Result>> REAL = new TreeMap<>();
    private static final Map<Integer, List<Row>> REAL_TABLES = new TreeMap<>();
    private static final Map<Integer, List<Result>> REAL_PLAYOFFS = new TreeMap<>();
    private static boolean loaded;
    private static final Map<String, Season> CACHE = new ConcurrentHashMap<>();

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
     * @param year      the calendar year (Argentina's season is the calendar year)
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

    // ------------------------------------------------------------------------------------------------ the question

    /**
     * @return true when this game shows the league as background: it is 1893 or later and the game has no Argentine
     *         league of its own (an Argentine career plays it for real)
     */
    public static boolean runs(SaveGame game) {
        if (game == null || game.getGameDate() == null || game.getGameDate().getYear() < FIRST_YEAR) {
            return false;
        }
        for (League l : Leagues.all(game)) {
            if (ARGENTINA.equals(Leagues.declaredIdOf(game, l))) {
                return false;
            }
        }
        return true;
    }

    /** @return the years whose season has opened by {@code today}, oldest first */
    public static List<Integer> yearsOn(LocalDate today, long seed) {
        List<Integer> out = new ArrayList<>();
        for (int y = FIRST_YEAR; y <= LAST_YEAR && y <= today.getYear(); y++) {
            if (!today.isBefore(season(seed, y).opening())) {
                out.add(y);
            }
        }
        return out;
    }

    /** @return the last season of real results (the last year of the resource); later seasons are generated by rule */
    public static synchronized int lastRealYear() {
        load();
        return REAL.isEmpty() ? FIRST_YEAR - 1 : ((TreeMap<Integer, List<Result>>) REAL).lastKey();
    }

    /** A club's name in force from {@code from} to {@code to} (inclusive; null = on), from the club's nameHistory. */
    private record NameSpan(int from, Integer to, String name) {
    }

    /** @return the name a club bore in {@code year} (its nameHistory), else its usual display name */
    public static synchronized String clubName(String id, int year) {
        load();
        String best = null;
        int bestFrom = Integer.MIN_VALUE;
        for (NameSpan s : SPANS.getOrDefault(id, List.of())) {
            if (s.from() <= year && (s.to() == null || year <= s.to()) && s.from() > bestFrom) {
                best = s.name();
                bestFrom = s.from();
            }
        }
        return best != null ? best : clubName(id);
    }

    /** @return the display name of a club of the league */
    public static synchronized String clubName(String id) {
        load();
        return NAMES.getOrDefault(id, id);
    }

    // ------------------------------------------------------------------------------------------------ seasons

    /** @return the season of {@code year} (1893 or later) for a game of this seed */
    public static Season season(long seed, int year) {
        load();
        if (REAL.containsKey(year)) {
            return CACHE.computeIfAbsent("real:" + year, k -> real(year));
        }
        if (year <= lastRealYear()) {
            return new Season(year, false, List.of(), List.of(), List.of(), List.of());
        }
        String key = seed + ":" + year;
        Season made = CACHE.get(key); // not computeIfAbsent: a season is made from the one before it
        if (made == null) {
            made = generated(seed, year);
            CACHE.put(key, made);
        }
        return made;
    }

    /** @return the table on {@code today}: the printed one once the season is over, else the matches played so far */
    public static List<Row> tableOn(Season season, LocalDate today) {
        if (!season.finalRows().isEmpty() && !today.isBefore(season.closing())) {
            return season.finalRows();
        }
        return table(season.clubs(), season.results(), today);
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
        List<Result> out = new ArrayList<>();
        for (int y : yearsOn(to, seed)) {
            for (Result r : season(seed, y).matches()) {
                if (!r.date().isBefore(from) && r.date().isBefore(to)) { // the paper's week: [from, to), as WeeklyPaper's other sections
                    out.add(r);
                }
            }
        }
        return out;
    }

    /** @return the season whose last match falls after {@code from} and up to {@code to}, or null (its champions are news) */
    public static Season endedBetween(long seed, LocalDate from, LocalDate to) {
        for (int y : yearsOn(to, seed)) {
            Season s = season(seed, y);
            if (!s.matches().isEmpty() && !s.closing().isBefore(from) && s.closing().isBefore(to)) {
                return s;
            }
        }
        return null;
    }

    /** Most result lines the paper prints for the league in one week. */
    public static final int PAPER_LINES = 6;

    /**
     * The paper's lines about the league for the week after {@code from} up to {@code to}: its results (a simulated
     * season's marked as such) and, in the week its season ended, its champions. Wording from {@code text}
     * ({@code paper_abroad_*}), filled by position.
     */
    public static List<String> weekLines(long seed, LocalDate from, LocalDate to, java.util.function.Function<String, String> text) {
        List<String> lines = new ArrayList<>();
        String league = fill(text.apply(ENTRY.textKey()));
        for (Result r : between(seed, from, to)) {
            if (lines.size() >= PAPER_LINES) {
                break;
            }
            boolean sim = season(seed, r.date().getYear()).generated();
            lines.add(fill(text.apply("paper_abroad_row"), league, clubName(r.home(), r.date().getYear()),
                    r.homeGoals(), r.awayGoals(), clubName(r.away(), r.date().getYear())) + (sim ? fill(text.apply("paper_abroad_sim")) : ""));
        }
        Season ended = endedBetween(seed, from, to);
        if (ended != null && ended.champion() != null) {
            lines.add(fill(text.apply("paper_abroad_champions"), clubName(ended.champion(), ended.year()), league, ended.year())
                    + (ended.generated() ? fill(text.apply("paper_abroad_sim")) : ""));
        }
        return lines;
    }

    private static String fill(String pattern, Object... args) {
        String out = pattern;
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------------ real seasons

    private static Season real(int year) {
        List<Result> results = new ArrayList<>(REAL.get(year));
        results.sort(Comparator.comparing(Result::date));
        List<Result> playoffs = new ArrayList<>(REAL_PLAYOFFS.getOrDefault(year, List.of()));
        playoffs.sort(Comparator.comparing(Result::date));
        List<Row> rows = REAL_TABLES.getOrDefault(year, List.of());
        List<String> clubs = new ArrayList<>();
        for (Row r : rows) {
            clubs.add(r.club());
        }
        return new Season(year, false, clubs, Collections.unmodifiableList(results), Collections.unmodifiableList(playoffs),
                rows);
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        loaded = true;
        try (InputStream in = ForeignLeagues.class.getResourceAsStream(RESOURCE)) {
            if (in == null) {
                Log.error(Log.DATA_LOADING, "ForeignLeagues", "no " + RESOURCE);
                return;
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split(",", -1);
                switch (f[0]) {
                case "n" -> NAMES.put(f[1], line.substring(line.indexOf(',', 2) + 1));
                case "y" -> SPANS.computeIfAbsent(f[1], k -> new ArrayList<>()).add(new NameSpan(Integer.parseInt(f[2]),
                        f[3].isEmpty() ? null : Integer.valueOf(f[3]), line.split(",", 5)[4]));
                case "m" -> REAL.computeIfAbsent(Integer.parseInt(f[1]), k -> new ArrayList<>()).add(result(f));
                case "p" -> REAL_PLAYOFFS.computeIfAbsent(Integer.parseInt(f[1]), k -> new ArrayList<>()).add(result(f));
                case "t" -> REAL_TABLES.computeIfAbsent(Integer.parseInt(f[1]), k -> new ArrayList<>())
                        .add(new Row(Integer.parseInt(f[2]), f[3], Integer.parseInt(f[4]), Integer.parseInt(f[5]),
                                Integer.parseInt(f[6]), Integer.parseInt(f[7]), Integer.parseInt(f[8]),
                                Integer.parseInt(f[9]), Integer.parseInt(f[10])));
                default -> {
                }
                }
            }
        } catch (IOException | RuntimeException e) {
            Log.error(Log.DATA_LOADING, "ForeignLeagues", "cannot read " + RESOURCE + ": " + e);
        }
    }

    private static Result result(String[] f) {
        return new Result(LocalDate.parse(f[2]), f[3], f[4], Integer.parseInt(f[5]), Integer.parseInt(f[6]));
    }

    // ------------------------------------------------------------------------------------------------ generated

    /** The members of a generated season: the clubs of the season before. */
    private static Season generated(long seed, int year) {
        Season before = season(seed, year - 1);
        List<String> clubs = new ArrayList<>(before.clubs());
        RandomSource rng = RandomSource.seeded(seed).fork("foreign:" + ARGENTINA + ":" + year);
        // strength: last season's points per game, pulled halfway to the middle (0.25..0.75)
        Map<String, Double> strength = new LinkedHashMap<>();
        for (Row r : before.finalRows().isEmpty() ? table(before.clubs(), before.results(), LocalDate.MAX)
                : before.finalRows()) {
            double ppg = r.played() == 0 ? 1.0 : r.points() / (2.0 * r.played());
            strength.put(r.club(), 0.25 + 0.5 * Math.min(1.0, ppg));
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
            LocalDate day = LocalDate.of(year, 4, 23).with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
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
                    day = day.plusWeeks(1);
                    ring.add(1, ring.remove(m - 1));
                }
            }
        }
        List<Row> rows = table(clubs, results, LocalDate.MAX);
        return new Season(year, true, clubs, Collections.unmodifiableList(results), List.of(), rows);
    }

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
                .comparingInt((Map.Entry<String, int[]> e) -> -(2 * e.getValue()[1] + e.getValue()[2]))
                .thenComparingDouble(e -> -average(e.getValue()))
                .thenComparingInt(e -> -e.getValue()[4])
                .thenComparing(Map.Entry::getKey));
        List<Row> out = new ArrayList<>();
        int pos = 0;
        for (Map.Entry<String, int[]> e : list) {
            int[] v = e.getValue();
            out.add(new Row(++pos, e.getKey(), v[0], v[1], v[2], v[3], v[4], v[5], 2 * v[1] + v[2]));
        }
        return out;
    }

    private static double average(int[] v) {
        return v[5] == 0 ? v[4] * 1000.0 : (double) v[4] / v[5];
    }
}
