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
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * TAC65-12 (CAL-65 advisory): the real 1965-66 league results (England four divisions, Scotland two; reference data in
 * test code only, D17) against the instant result ({@link InstantMatchEngine}) and the ECS engine, on the same real
 * home/away pairs with the 1965-66 pack's clubs and squads. Prints goals per game, H/D/A and the home goal share per
 * league with the gap to real. It reports only: it fails on a crash or missing data, never on a number, and changes no
 * engine number. Seeded; the instant side plays every real fixture {@link #INSTANT_REPEATS} times, the ECS side a
 * stride sample of {@link #ECS_CAP} fixtures per league (at the unwatched tick profile, as an unwatched result runs).
 */
@Tag("slow")
class Cal65AdvisoryTest extends BaseTest {

    private static final long SEED = 1965L;
    private static final int INSTANT_REPEATS = 4;
    private static final int ECS_CAP = 200;
    private static final String NL = System.lineSeparator();

    private static final Map<String, String> LEAGUES = new LinkedHashMap<>();
    static {
        LEAGUES.put("England first", "results_1965-66_first.csv");
        LEAGUES.put("England second", "results_1965-66_second.csv");
        LEAGUES.put("England third", "results_1965-66_third.csv");
        LEAGUES.put("England fourth", "results_1965-66_fourth.csv");
        LEAGUES.put("Scotland first", "scottish_results_1965-66.csv");
        LEAGUES.put("Scotland second", "scottish_results_1965-66_second.csv");
    }

    record Pairing(LocalDate date, String home, String away, int hg, int ag) {
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void realInstantAndEcsOnThe196566Leagues() throws Exception {
        DatabaseLoader.chooseStartSeason("1965-66");
        DatabaseLoader.load(GameData.loadDefault(), RandomSource.seeded(SEED));
        RandomSource root = RandomSource.seeded(SEED);
        Map<String, Club> clubs = new HashMap<>();
        Map<String, TeamSheet> sheets = new HashMap<>();
        PlayerAttributeGenerator attributes = new PlayerAttributeGenerator();
        Map<String, List<Pairing>> real = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : LEAGUES.entrySet()) {
            List<Pairing> pairs = read(e.getValue());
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
        StringBuilder out = new StringBuilder();
        out.append(NL).append("CAL-65 advisory (TAC65-12): 1965-66 leagues, real vs instant vs ECS; seed ").append(SEED)
                .append("; instant = every real fixture x ").append(INSTANT_REPEATS).append("; ECS = stride sample of ")
                .append(ECS_CAP).append(" fixtures per league (capped, slow); gap columns = sim minus real").append(NL);
        out.append(String.format(Locale.ROOT, "%-16s %-8s %6s %7s %7s %7s %7s %8s | %7s %7s %7s %7s %8s%n", "league",
                "source", "games", "g/game", "home%", "draw%", "away%", "homeGoal", "d g/g", "d home", "d draw",
                "d away", "d hShare"));
        TickProfiles ticks = TickProfiles.loadDefault();
        EcsMatchEngine ecs = new EcsMatchEngine(ticks.apply(new PhysicsParams(), ticks.unwatched(null)));
        int threads = Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (Map.Entry<String, List<Pairing>> e : real.entrySet()) {
                List<Pairing> pairs = e.getValue();
                double[] r = stats(pairs.stream().map(p -> new int[] { p.hg(), p.ag() }).toList());
                row(out, e.getKey(), "real", pairs.size(), r, null);

                List<Future<int[]>> inst = new ArrayList<>();
                for (int rep = 0; rep < INSTANT_REPEATS; rep++) {
                    for (int i = 0; i < pairs.size(); i++) {
                        inst.add(pool.submit(play(pairs.get(i), clubs, sheets, root, "i" + rep + ":" + i, null)));
                    }
                }
                row(out, e.getKey(), "instant", inst.size(), stats(collect(inst)), r);

                List<Pairing> sample = new ArrayList<>();
                int step = Math.max(1, pairs.size() / ECS_CAP);
                for (int i = 0; i < pairs.size() && sample.size() < ECS_CAP; i += step) {
                    sample.add(pairs.get(i));
                }
                List<Future<int[]>> ecsRuns = new ArrayList<>();
                for (int i = 0; i < sample.size(); i++) {
                    ecsRuns.add(pool.submit(play(sample.get(i), clubs, sheets, root, "e:" + i, ecs)));
                }
                row(out, e.getKey(), "ECS", ecsRuns.size(), stats(collect(ecsRuns)), r);
            }
        } finally {
            pool.shutdown();
        }
        System.out.println(out);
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
            RandomSource root, String tag, EcsMatchEngine ecs) {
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
                rules);
        RandomSource rng = root.fork("match:" + key);
        if (ecs == null) {
            return () -> {
                MatchOutcome o = new InstantMatchEngine().play(f, rng);
                return new int[] { o.homeGoals(), o.awayGoals() };
            };
        }
        EcsMatchEngineAdapter.Eleven h = EcsMatchEngineAdapter.Eleven.of(f.homeSheet(), home, f);
        EcsMatchEngineAdapter.Eleven a = EcsMatchEngineAdapter.Eleven.of(f.awaySheet(), away, f);
        return () -> {
            EcsMatchEngine.Live live = ecs.start(
                    EcsMatchEngineAdapter.input(f, h, a, EcsMatchEngineAdapter.tossOf(f, rng)), rng);
            while (!live.finished()) {
                live.tick();
            }
            EcsMatchResult r = live.result();
            return new int[] { r.homeGoals(), r.awayGoals() };
        };
    }

    private static void row(StringBuilder b, String league, String source, int games, double[] s, double[] real) {
        b.append(String.format(Locale.ROOT, "%-16s %-8s %6d %7.2f %7.1f %7.1f %7.1f %8.3f", league, source, games, s[0],
                s[1], s[2], s[3], s[4]));
        if (real != null) {
            b.append(String.format(Locale.ROOT, " | %+7.2f %+7.1f %+7.1f %+7.1f %+8.3f", s[0] - real[0], s[1] - real[1],
                    s[2] - real[2], s[3] - real[3], s[4] - real[4]));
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

    /** the finished games of a results file; a blank date (the English files) is spread over the 1965-66 season */
    private static List<Pairing> read(String file) throws IOException {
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
            out.add(new Pairing(date, c[1], c[2], Integer.parseInt(c[3]), Integer.parseInt(c[4])));
        }
        return out;
    }
}
