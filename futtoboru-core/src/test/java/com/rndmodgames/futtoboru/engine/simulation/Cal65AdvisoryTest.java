package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * TAC65-12 (CAL-65 advisory): the real 1965 league results (England four divisions and Scotland two of 1965-66 on the
 * 1965-66 pack; CAL-65c: Argentina's 1965 Primera on the 1965 pack; reference data in test code only, D17) against the
 * instant result ({@link InstantMatchEngine}) and the ECS engine, on the same real home/away pairs with the pack's clubs
 * and squads. Per league: goals per game, H/D/A, the home goal share with the gap to real, and a score-line histogram
 * (winner's goals first, either side). Prints the table and writes {@code target/cal65.txt}. It reports only: it fails
 * on a crash or missing data, never on a number, and changes no engine number. Seeded; the instant side plays every
 * real fixture {@link #INSTANT_REPEATS} times, the ECS side a stride sample of {@link #ECS_CAP} fixtures per league on
 * the watched-tick path ({@code EcsMatchEngineAdapter.watch}, as the watch screen plays it; {@code
 * -Dcal65.ecsPath=unwatched} plays the unwatched path instead; with {@code screen} this test is skipped and
 * {@link #screenPathOnThe1965Leagues} runs; unset (the nightly) both run, TAC66-15).
 */
@Tag("slow")
class Cal65AdvisoryTest extends BaseTest {

    private static final long SEED = 1965L;
    /** placeholder (CAL-65c): instant replays of every real fixture. */
    private static final int INSTANT_REPEATS = Integer.getInteger("cal65.instantRepeats", 4);
    /** placeholder (CAL-65c): ECS fixtures per league; {@code -Dcal65.ecsCap=0} skips the ECS side. */
    private static final int ECS_CAP = Integer.getInteger("cal65.ecsCap", 120);
    private static final boolean ECS_WATCHED = !"unwatched".equals(System.getProperty("cal65.ecsPath", "watched"));
    /** CAL-65f: {@code -Dcal65.only="England first"} plays only the leagues whose label holds this text. */
    private static final String ONLY = System.getProperty("cal65.only", "");
    private static final String NL = System.lineSeparator();
    /** score-line buckets, winner's goals first: 0-0 .. 3-3, then 4-x and 5+ (the winner's goals). */
    private static final String[] LINES = { "0-0", "1-0", "1-1", "2-0", "2-1", "2-2", "3-0", "3-1", "3-2", "3-3",
            "4-x", "5+" };

    /** start season, then league label to results file. */
    private static final Map<String, Map<String, String>> PHASES = new LinkedHashMap<>();
    static {
        Map<String, String> uk = new LinkedHashMap<>();
        uk.put("England first", "results_1965-66_first.csv");
        uk.put("England second", "results_1965-66_second.csv");
        uk.put("England third", "results_1965-66_third.csv");
        uk.put("England fourth", "results_1965-66_fourth.csv");
        uk.put("Scotland first", "scottish_results_1965-66.csv");
        uk.put("Scotland second", "scottish_results_1965-66_second.csv");
        PHASES.put("1965-66", uk);
        Map<String, String> arg = new LinkedHashMap<>();
        arg.put("Argentina Primera", "results_1965_argentina.csv");
        PHASES.put("1965", arg);
    }

    /** CAL-65d: league label to its competition data id (the fixture's competition, as in a league match). */
    private static final Map<String, String> COMPETITIONS = Map.of("England first", "football-league",
            "England second", "football-league-second", "England third", "football-league-third", "England fourth",
            "football-league-fourth", "Scotland first", "scottish-league", "Scotland second", "scottish-league-second",
            "Argentina Primera", "argentine-primera-division");

    record Pairing(LocalDate date, String home, String away, int hg, int ag, String competition) {
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** TAC66-15: {@code -Dcal65.ecsPath=screen} (also the nightly default, when the property is not set). */
    private static boolean screenPath() {
        String p = System.getProperty("cal65.ecsPath");
        return p == null || "screen".equals(p);
    }

    /**
     * TAC66-15 (CAL-WATCH advisory): the path the watch screen takes ({@code startWatch}, the session ticked,
     * {@code finishWatch}) on a club's League fixtures of each league ({@code -Dcal65.fixtures}, 120 by default,
     * capped by the club's season): the matches whose record differs from the unwatched day loop (expected 0), then goals
     * per game, H/D/A and the score-line histogram with a scripted manager (chase from the 60th minute when behind, keep
     * the ball from the 75th when ahead). Writes {@code target/cal65-screen.txt}; fails only if the path crashes.
     */
    @Test
    void screenPathOnThe1965Leagues() throws Exception {
        Assumptions.assumeTrue(screenPath(), "cal65.ecsPath is not screen");
        int fixtures = Integer.getInteger("cal65.fixtures", 120);
        StringBuilder out = new StringBuilder();
        out.append(NL).append("CAL-WATCH advisory (TAC66-15): the watch screen's path, ").append(fixtures)
                .append(" League fixtures of one club per league; scripted manager = chase from 60' when behind, keep ")
                .append("the ball from 75' when ahead").append(NL);
        out.append(String.format(Locale.ROOT, "%-17s %-9s %6s %9s %7s %7s %7s %7s", "league", "run", "games",
                "mismatch", "g/game", "home%", "draw%", "away%"));
        for (String l : LINES) {
            out.append(String.format(Locale.ROOT, " %5s", l));
        }
        out.append(NL);
        StringBuilder detail = new StringBuilder();
        for (Map.Entry<String, Map<String, String>> phase : PHASES.entrySet()) {
            List<String> countries = "1965".equals(phase.getKey()) ? List.of("argentina") : List.of("england", "scotland");
            for (Map.Entry<String, String> e : phase.getValue().entrySet()) {
                if (!e.getKey().contains(ONLY)) {
                    continue;
                }
                String club = read(e.getValue(), COMPETITIONS.get(e.getKey())).get(0).home();
                Cal65ScreenPath.Result r = Cal65ScreenPath.league(e.getKey(), phase.getKey(), countries, club, fixtures);
                screenRow(out, e.getKey(), "unscripted", r.fixtures(), r.mismatches().size(), r.plain());
                screenRow(out, e.getKey(), "scripted", r.fixtures(), -1, r.scripted());
                r.mismatches().forEach(m -> detail.append("MISMATCH ").append(m).append(NL));
            }
        }
        String report = out.toString() + detail;
        System.out.println(report);
        Path target = Path.of("target");
        Files.createDirectories(target);
        Files.writeString(target.resolve("cal65-screen.txt"), report, StandardCharsets.UTF_8);
    }

    private static void screenRow(StringBuilder b, String league, String run, int games, int mismatches,
            List<int[]> scores) {
        double[] s = stats(scores);
        b.append(String.format(Locale.ROOT, "%-17s %-9s %6d %9s %7.2f %7.1f %7.1f %7.1f", league, run, games,
                mismatches < 0 ? "-" : String.valueOf(mismatches), s[0], s[1], s[2], s[3]));
        int[] counts = new int[LINES.length];
        for (int[] x : scores) {
            int hi = Math.max(x[0], x[1]);
            int lo = Math.min(x[0], x[1]);
            counts[hi >= 5 ? LINES.length - 1 : hi == 4 ? LINES.length - 2 : hi * (hi + 1) / 2 + lo]++;
        }
        double n = Math.max(1, scores.size());
        for (int c : counts) {
            b.append(String.format(Locale.ROOT, " %5.1f", 100 * c / n));
        }
        b.append(NL);
    }

    @Test
    void realInstantAndEcsOnThe1965Leagues() throws Exception {
        Assumptions.assumeFalse("screen".equals(System.getProperty("cal65.ecsPath")),
                "cal65.ecsPath=screen runs screenPathOnThe1965Leagues");
        StringBuilder out = new StringBuilder();
        StringBuilder hist = new StringBuilder();
        out.append(NL).append("CAL-65 advisory (TAC65-12, CAL-65c): 1965 leagues, real vs instant vs ECS; seed ")
                .append(SEED).append("; instant = every real fixture x ").append(INSTANT_REPEATS)
                .append("; ECS = stride sample of ").append(ECS_CAP).append(" fixtures per league on the ")
                .append(ECS_WATCHED ? "watched" : "unwatched").append(" path; gap columns = sim minus real")
                .append(NL);
        out.append(String.format(Locale.ROOT, "%-17s %-8s %6s %7s %7s %7s %7s %8s | %7s %7s %7s %7s %8s%n", "league",
                "source", "games", "g/game", "home%", "draw%", "away%", "homeGoal", "d g/g", "d home", "d draw",
                "d away", "d hShare"));
        hist.append(NL).append("Score lines, % of games (winner's goals first, either side)").append(NL);
        hist.append(String.format(Locale.ROOT, "%-17s %-8s", "league", "source"));
        for (String l : LINES) {
            hist.append(String.format(Locale.ROOT, " %5s", l));
        }
        hist.append(NL);
        for (Map.Entry<String, Map<String, String>> phase : PHASES.entrySet()) {
            if (phase.getValue().keySet().stream().noneMatch(k -> k.contains(ONLY))) {
                continue;
            }
            phase(phase.getKey(), phase.getValue(), out, hist);
        }
        String report = out.toString() + hist;
        System.out.println(report);
        Path target = Path.of("target");
        Files.createDirectories(target);
        Files.writeString(target.resolve("cal65.txt"), report, StandardCharsets.UTF_8);
    }

    /** One pack load: its leagues' real rows, then instant and ECS on the same pairs. */
    private static void phase(String startSeason, Map<String, String> leagues, StringBuilder out, StringBuilder hist)
            throws Exception {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason(startSeason);
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(SEED));
        RandomSource root = RandomSource.seeded(SEED);
        Map<String, Club> clubs = new HashMap<>();
        Map<String, TeamSheet> sheets = new HashMap<>();
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        Map<String, List<Pairing>> real = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : leagues.entrySet()) {
            if (!e.getKey().contains(ONLY)) {
                continue;
            }
            List<Pairing> pairs = read(e.getValue(), COMPETITIONS.get(e.getKey()));
            assertFalse(pairs.isEmpty(), "no results in " + e.getValue());
            real.put(e.getKey(), pairs);
            for (Pairing p : pairs) {
                for (String id : new String[] { p.home(), p.away() }) {
                    if (!clubs.containsKey(id)) {
                        Club c = DatabaseLoader.getInstance().getClubByDataId(id);
                        if (c == null) {
                            throw new IllegalStateException("no club " + id + " in " + e.getValue());
                        }
                        for (Player player : c.getPlayers()) {
                            if (player != null && player.getPerson() != null && player.getAcceleration() == null) {
                                attributes.generatePlayerAttributes(player, player.getPerson(),
                                        p.date().atStartOfDay(), root.fork("attributes:" + player.getPerson().getId()));
                            }
                        }
                        clubs.put(id, c);
                        sheets.put(id, TeamSelector.bestSheet(c.getId(), TeamSheets.available(c), null));
                    }
                }
            }
        }
        // CAL65-FIX: the ECS side plays as the game plays a match (the adapter: the era's Laws, ball and kit of the
        // fixture's day, the AI's talks and captains), not the 1888 engine
        EcsMatchEngineAdapter ecs = new EcsMatchEngineAdapter();
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (Map.Entry<String, List<Pairing>> e : real.entrySet()) {
                List<Pairing> pairs = e.getValue();
                List<int[]> realScores = pairs.stream().map(p -> new int[] { p.hg(), p.ag() }).toList();
                double[] r = stats(realScores);
                row(out, e.getKey(), "real", pairs.size(), r, null);
                histRow(hist, e.getKey(), "real", realScores);

                List<Future<int[]>> inst = new ArrayList<>();
                for (int rep = 0; rep < INSTANT_REPEATS; rep++) {
                    for (int i = 0; i < pairs.size(); i++) {
                        inst.add(pool.submit(play(pairs.get(i), clubs, sheets, root, "i" + rep + ":" + i, null)));
                    }
                }
                List<int[]> instScores = collect(inst);
                row(out, e.getKey(), "instant", instScores.size(), stats(instScores), r);
                histRow(hist, e.getKey(), "instant", instScores);

                if (ECS_CAP <= 0) {
                    continue;
                }
                List<Pairing> sample = new ArrayList<>();
                int step = Math.max(1, pairs.size() / ECS_CAP);
                for (int i = 0; i < pairs.size() && sample.size() < ECS_CAP; i += step) {
                    sample.add(pairs.get(i));
                }
                List<Future<int[]>> ecsRuns = new ArrayList<>();
                for (int i = 0; i < sample.size(); i++) {
                    ecsRuns.add(pool.submit(play(sample.get(i), clubs, sheets, root, "e:" + i, ecs)));
                }
                List<int[]> ecsScores = collect(ecsRuns);
                row(out, e.getKey(), "ECS", ecsScores.size(), stats(ecsScores), r);
                histRow(hist, e.getKey(), "ECS", ecsScores);
            }
        } finally {
            pool.shutdown();
        }
    }

    private static List<int[]> collect(List<Future<int[]>> fs) throws Exception {
        List<int[]> out = new ArrayList<>();
        for (Future<int[]> f : fs) {
            out.add(f.get());
        }
        return out;
    }

    /** One match on the instant result ({@code ecs == null}) or the ECS engine; the score, home first. */
    private static Callable<int[]> play(Pairing p, Map<String, Club> clubs, Map<String, TeamSheet> sheets,
            RandomSource root, String tag, EcsMatchEngineAdapter ecs) {
        Club home = clubs.get(p.home());
        Club away = clubs.get(p.away());
        String key = "cal65:" + tag + ":" + p.date() + ":" + p.home() + "-" + p.away();
        MatchWeather weather = MatchWeather.of(root, p.date(), MatchWeather.groundOf(home));
        InjuryRules rules = InjuryRules.current();
        RandomSource hurt = root.fork("injuries:" + key);
        MatchFixture f = new MatchFixture(key, home, away, p.date().atTime(15, 0), weather, false,
                sheets.get(p.home()), sheets.get(p.away()),
                MatchInjuries.roll(InstantMatchEngine.onField(sheets.get(p.home()), home), rules, hurt.fork("home")),
                MatchInjuries.roll(InstantMatchEngine.onField(sheets.get(p.away()), away), rules, hurt.fork("away")),
                rules, null, p.competition());
        RandomSource rng = root.fork("match:" + key);
        if (ecs == null) {
            return () -> {
                MatchOutcome o = new InstantMatchEngine().play(f, rng);
                return new int[] { o.homeGoals(), o.awayGoals() };
            };
        }
        return () -> {
            MatchOutcome o;
            if (ECS_WATCHED) {
                WatchedMatch w = ecs.watch(f, rng);
                w.playToEnd();
                o = w.outcome();
            } else {
                o = ecs.play(f, rng);
            }
            return new int[] { o.homeGoals(), o.awayGoals() };
        };
    }

    private static void row(StringBuilder b, String league, String source, int games, double[] s, double[] real) {
        b.append(String.format(Locale.ROOT, "%-17s %-8s %6d %7.2f %7.1f %7.1f %7.1f %8.3f", league, source, games, s[0],
                s[1], s[2], s[3], s[4]));
        if (real != null) {
            b.append(String.format(Locale.ROOT, " | %+7.2f %+7.1f %+7.1f %+7.1f %+8.3f", s[0] - real[0], s[1] - real[1],
                    s[2] - real[2], s[3] - real[3], s[4] - real[4]));
        }
        b.append(NL);
    }

    /** The score-line histogram row, % of games per bucket of {@link #LINES}. */
    private static void histRow(StringBuilder b, String league, String source, List<int[]> scores) {
        int[] counts = new int[LINES.length];
        for (int[] x : scores) {
            int hi = Math.max(x[0], x[1]);
            int lo = Math.min(x[0], x[1]);
            int idx;
            if (hi >= 5) {
                idx = LINES.length - 1;
            } else if (hi == 4) {
                idx = LINES.length - 2;
            } else {
                idx = hi * (hi + 1) / 2 + lo; // 0-0, 1-0, 1-1, 2-0, 2-1, 2-2, 3-0 ..
            }
            counts[idx]++;
        }
        b.append(String.format(Locale.ROOT, "%-17s %-8s", league, source));
        double n = Math.max(1, scores.size());
        for (int c : counts) {
            b.append(String.format(Locale.ROOT, " %5.1f", 100 * c / n));
        }
        b.append(NL);
    }

    /** goals/game, home %, draw %, away %, home goal share. */
    private static double[] stats(List<int[]> scores) {
        double n = Math.max(1, scores.size());
        double h = 0;
        double a = 0;
        double hw = 0;
        double d = 0;
        double aw = 0;
        for (int[] x : scores) {
            h += x[0];
            a += x[1];
            hw += x[0] > x[1] ? 1 : 0;
            d += x[0] == x[1] ? 1 : 0;
            aw += x[0] < x[1] ? 1 : 0;
        }
        return new double[] { (h + a) / n, 100 * hw / n, 100 * d / n, 100 * aw / n, h / Math.max(1, h + a) };
    }

    /** The finished games of a results file; a blank date is spread over the 1965-66 season. */
    private static List<Pairing> read(String file, String competition) throws IOException {
        Path csv = Path.of("../docs/data/" + file);
        if (!Files.exists(csv)) {
            csv = Path.of("docs/data/" + file);
        }
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        List<String[]> rows = new ArrayList<>();
        for (String line : lines.subList(1, lines.size())) {
            String[] c = line.split(",");
            if (c.length >= 5 && !c[3].isBlank() && !c[4].isBlank()) {
                rows.add(c);
            }
        }
        List<Pairing> out = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            String[] c = rows.get(i);
            LocalDate date = c[0].isBlank() ? LocalDate.of(1965, 8, 21).plusDays(i * 250L / rows.size())
                    : LocalDate.parse(c[0]);
            out.add(new Pairing(date, c[1], c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4]),
                    competition));
        }
        return out;
    }
}
