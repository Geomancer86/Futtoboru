package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * E19-SOAK (FUT-03 E-06 card 4): the whole 1888-89 season headless with every fixture (League, FA Cup, friendlies, AI
 * clubs' too) played by the ECS engine, on the {@link FullSeasonTests.SeasonRun} machinery. Checks, per seed:
 * <ul>
 * <li>timing: wall time per match (the run's wall time over the matches played; day processing and the new game
 * included) and per match day (the wall time of a day with matches: its matches and its day loop) against the E-19 budget (1 s per match, MATCH_ENGINE_ECS.md
 * section E-19, GAP_1.0 row 24): {@code budget=} reads the wall figure. Advisory unless {@code -De19.strict=true}.
 * DAY-PERF: the CPU figures (Java-thread CPU over the run / matches; {@code main_} the test's thread with the day loop,
 * {@code pool_} MatchSimulator's day pool) are information only, labelled with {@code pool_threads}: the pool runs up to
 * processors - 1 threads (31 on WORKSTATION's 16 cores / 32 threads), and a match's thread CPU time grows with the
 * threads busy beside it (hyper-thread pairs billed in full, shared caches, all-core clocks): the cut-down run measured
 * ~3.4-3.6 s CPU per match on the pool (also ~3.4 s with 15 threads) against ~2.0 s with one match at a time
 * ({@code -DargLine=-XX:ActiveProcessorCount=2}: no pool). {@code -DargLine=-XX:ActiveProcessorCount=<n>} sizes the
 * pool to n - 1. The day loop without the matches is ~20-25 ms a game day ({@code E19-SOAK steps}, printed after the
 * summary line);</li>
 * <li>every fixture played and every result stored; goals, H/D/A and the biggest wins against the E-20 bands
 * (advisory: calibration belongs to FUT-03);</li>
 * <li>no exception and no logged error; determinism: the same seed played twice gives the same results and table;</li>
 * <li>the save at the end encodes and loads back equal ({@link SoakTests#checkSaveRoundTrip}).</li>
 * </ul>
 * Prints one machine-readable line per seed starting {@code E19-SOAK } (key=value, space separated) and writes them to
 * {@code target/e19-soak.txt}. GATE-36: the same line, prefixed with the ECS soak's pass word, becomes the first line of
 * {@code target/soak-report-ecs.txt} ({@code soak (ecs): all seeds green | E19-SOAK ...} or
 * {@code soak (ecs): FIRST FAILING ... | E19-SOAK ...}; {@code tools/dev/ecs_gate.py} reads it); the lines SoakTests'
 * ECS run wrote there stay below, and its failure keeps the prefix FIRST FAILING.
 * Tag {@code soak} and {@code -De19.soak=true}: runs only on Jenkins, in the daily verdict's Soak stage after the ECS
 * SoakTests run (not in the {@code -Psoak} run itself, which would write the report before SoakTests overwrites it).
 * A cut-down local check (the season opens 1 April; the League's first Saturday is day 160):
 * {@code -Dtest=EcsSeasonE19SoakTests -De19.soak=true -De19.days=190}.
 *
 * <pre>
 * -De19.seeds=1888,1889 (default; each played twice)  -De19.days=0 (whole season) | N (stop after N game days)  -De19.strict=false
 * </pre>
 */
@Tag("soak")
@Tag("slow")
@EnabledIfSystemProperty(named = "e19.soak", matches = "true")
class EcsSeasonE19SoakTests extends BaseTest {

    /** E-19 budget: ms per match headless (MATCH_ENGINE_ECS.md section E-19), held against the wall figure (DAY-PERF). */
    static final long BUDGET_MS_PER_MATCH = 1000;
    /** E-20 bands (MATCH_ENGINE_ECS.md section 7, 1888-89 reference): goals +-0.25, home +-5 pp, draw +-4 pp. */
    static final double GOALS = 4.45;
    static final double GOALS_BAND = 0.25;
    static final double HOME = 59;
    static final double HOME_BAND = 5;
    static final double DRAW = 17;
    static final double DRAW_BAND = 4;
    /** 1888-89 reference: biggest League margin 8, 10 of 132 games won by 5 or more (7.6 %). */
    static final int BIGGEST_REF = 8;
    static final double BIG5_REF = 7.6;
    static final LocalDateTime SEASON_END = LocalDateTime.of(1889, 7, 1, 0, 0);
    /** ECS-SOAK2: two seed sets by default (1888 as before, and 1889); the gate's first line covers them all. */
    static final String DEFAULT_SEEDS = FullSeasonTests.SEED + "," + (FullSeasonTests.SEED + 1);
    static final Path SUMMARY = Paths.get("target", "e19-soak.txt");
    /** GATE-36 reads the ECS soak verdict from this file's first line. */
    static final Path ECS_REPORT = Paths.get("target", "soak-report-ecs.txt");
    /** MatchSimulator's day pool threads are named {@code match-day-N}. */
    static final String POOL_THREAD = "match-day-";

    @AfterAll
    static void restore() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aWholeSeasonOnTheEcsEngine() throws IOException {
        int dayLimit = Integer.getInteger("e19.days", 0);
        boolean strict = Boolean.getBoolean("e19.strict");
        List<String> lines = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        for (String s : System.getProperty("e19.seeds", DEFAULT_SEEDS).split(",")) {
            long seed = Long.parseLong(s.trim());
            Summary first = run(seed, dayLimit, true);
            Summary second = run(seed, dayLimit, false);
            first.deterministic = first.exception == null && second.exception == null
                    && first.fingerprint.equals(second.fingerprint);
            first.check(dayLimit, strict);
            lines.add(first.line(seed, dayLimit));
            System.out.println(lines.get(lines.size() - 1));
            System.out.println(first.topSteps(10));
            for (String f : first.failures) {
                failures.add("seed " + seed + ": " + f);
            }
        }
        Files.createDirectories(SUMMARY.getParent());
        Files.write(SUMMARY, lines, StandardCharsets.UTF_8);
        Files.write(ECS_REPORT, gateReport(Files.exists(ECS_REPORT) ? Files.readAllLines(ECS_REPORT,
                StandardCharsets.UTF_8) : List.of(), lines, failures.isEmpty()), StandardCharsets.UTF_8);
        assertTrue(failures.isEmpty(), String.join(FullSeasonTests.NL, failures));
    }

    /**
     * GATE-36: the ECS soak report with the E19 lines on top. First line: the pass word ({@code all seeds green} only
     * when this run passed and SoakTests' ECS run, if it wrote {@code previous}, did too), then the E19 summary lines
     * joined by " | "; below, SoakTests' lines as they were.
     */
    static List<String> gateReport(List<String> previous, List<String> e19Lines, boolean e19Passed) {
        if (!previous.isEmpty() && previous.get(0).contains(" | E19-SOAK ")) {
            previous = previous.subList(1, previous.size()); // an earlier E19 run's top line (a local re-run)
        }
        String prevFirst = previous.isEmpty() ? null : previous.get(0);
        boolean prevGreen = prevFirst == null || prevFirst.contains("all seeds green");
        String word;
        if (e19Passed && prevGreen) {
            word = "soak (ecs): all seeds green";
        } else if (!prevGreen) {
            word = prevFirst.contains("FIRST FAILING") ? prevFirst : "soak (ecs): FIRST FAILING " + prevFirst;
        } else {
            word = "soak (ecs): FIRST FAILING E19-SOAK" + firstFailingSeed(e19Lines);
        }
        List<String> out = new ArrayList<>();
        out.add(word + " | " + String.join(" | ", e19Lines));
        out.addAll(previous);
        return out;
    }

    /** ECS-SOAK2: {@code " seed=N"} of the first E19 line that failed, or "" when none says so. */
    static String firstFailingSeed(List<String> e19Lines) {
        for (String line : e19Lines) {
            if (line.contains(" result=FAIL")) {
                for (String part : line.split(" ")) {
                    if (part.startsWith("seed=")) {
                        return " " + part;
                    }
                }
            }
        }
        return "";
    }

    /** One season on the ECS engine; {@code full}: also measure and check the save (the second run only gives its results). */
    static Summary run(long seed, int dayLimit, boolean full) {
        Summary sum = new Summary();
        Map<Long, Long> cpu0 = threadCpuNanos();
        Map<Long, Long> pool0 = threadCpuNanos(true);
        long main0 = ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime();
        long t0 = System.nanoTime();
        MatchEngines.select(MatchEngine.ECS);
        FullSeasonTests.SeasonRun run = null;
        try {
            Map<String, Long> steps = sum.steps;
            run = FullSeasonTests.SeasonRun.play(seed, GameData::loadDefault, dayLimit,
                    (name, nanos) -> steps.merge(name, nanos, Long::sum));
            sum.wallMs = (System.nanoTime() - t0) / 1_000_000;
            sum.cpuMs = cpuSinceNanos(cpu0) / 1_000_000;
            sum.poolCpuMs = cpuSinceNanos(pool0, true) / 1_000_000;
            sum.mainCpuMs = (ManagementFactory.getThreadMXBean().getCurrentThreadCpuTime() - main0) / 1_000_000;
            sum.read(run);
            if (full) {
                try {
                    SoakTests.checkSaveRoundTrip("seed " + seed, run.save);
                    sum.saveLoaded = true;
                } catch (AssertionError | RuntimeException e) {
                    sum.failures.add("save: " + e.getMessage());
                }
            }
        } catch (AssertionError | RuntimeException e) {
            sum.wallMs = (System.nanoTime() - t0) / 1_000_000;
            sum.cpuMs = cpuSinceNanos(cpu0) / 1_000_000;
            sum.exception = e.getClass().getSimpleName();
            sum.failures.add("exception: " + e);
        } finally {
            MatchEngines.reset();
            DatabaseLoader.resetDatabaseLoaderInstance();
        }
        return sum;
    }

    /** CPU time of every live Java thread by thread id (the main thread and the day's match pool; not GC or JIT). */
    static Map<Long, Long> threadCpuNanos() {
        return threadCpuNanos(false);
    }

    /** DAY-PERF: {@code poolOnly}: only the day's match pool threads (MatchSimulator's {@code match-day-N}). */
    static Map<Long, Long> threadCpuNanos(boolean poolOnly) {
        ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        Map<Long, Long> out = new HashMap<>();
        if (!bean.isThreadCpuTimeSupported()) {
            return out;
        }
        if (!bean.isThreadCpuTimeEnabled()) {
            bean.setThreadCpuTimeEnabled(true);
        }
        for (long id : bean.getAllThreadIds()) {
            if (poolOnly) {
                java.lang.management.ThreadInfo info = bean.getThreadInfo(id);
                if (info == null || !info.getThreadName().startsWith(POOL_THREAD)) {
                    continue;
                }
            }
            long t = bean.getThreadCpuTime(id);
            if (t >= 0) {
                out.put(id, t);
            }
        }
        return out;
    }

    /** Java-thread CPU spent since {@code before} (threads started since count from zero; threads gone are lost). */
    static long cpuSinceNanos(Map<Long, Long> before) {
        return cpuSinceNanos(before, false);
    }

    static long cpuSinceNanos(Map<Long, Long> before, boolean poolOnly) {
        long sum = 0;
        for (Map.Entry<Long, Long> e : threadCpuNanos(poolOnly).entrySet()) {
            sum += e.getValue() - before.getOrDefault(e.getKey(), 0L);
        }
        return sum;
    }

    /** What one run measured. */
    static final class Summary {
        long wallMs;
        long cpuMs;
        /**
         * DAY-PERF: CPU of the test's own thread (the day loop, the new game, and any match played on it) and of the
         * match pool's threads (the ECS engine on a parallel day; on a hyper-threaded core a thread's CPU time runs
         * slower than one match alone on a core).
         */
        long mainCpuMs;
        long poolCpuMs;
        int days;
        int matches;
        int league;
        int cup;
        int friendly;
        int leagueGoals;
        int home;
        int draw;
        int away;
        int biggest;
        int big5;
        int unplayed;
        int unstored;
        int errors;
        boolean tableAddsUp = true;
        boolean saveLoaded;
        boolean deterministic;
        String exception;
        String fingerprint = "";
        List<String> failures = new ArrayList<>();
        List<String> advisories = new ArrayList<>();
        /** DAY-PERF: each day step's total wall time (ns) over the run (matches.compute: the day's ECS matches). */
        Map<String, Long> steps = new HashMap<>();

        /** DAY-PERF: the {@code n} costliest day steps, as ms per game day. */
        String topSteps(int n) {
            StringBuilder out = new StringBuilder("E19-SOAK steps (ms per game day):");
            steps.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(n)
                    .forEach(e -> out.append(' ').append(e.getKey()).append('=').append(String.format(Locale.ROOT,
                            "%.1f", e.getValue() / 1e6 / Math.max(1, days))));
            return out.toString();
        }

        void read(FullSeasonTests.SeasonRun run) {
            days = run.days;
            errors = run.errors.size();
            if (errors > 0) {
                failures.add(errors + " logged errors, first: " + run.errors.get(0));
            }
            LocalDate today = run.save.getGameDate().toLocalDate();
            Map<Long, Match> all = new TreeMap<>();
            for (Club c : run.save.getAllClubs()) {
                for (Match m : c.getPlayedMatches()) {
                    if (m.getMatchDateTime() != null && m.getMatchDateTime().isBefore(SEASON_END)) {
                        all.putIfAbsent(m.getId(), m);
                    }
                }
                for (Match m : c.getScheduledMatches()) {
                    if (m.getMatchDateTime() != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                            && m.getMatchDateTime().toLocalDate().isBefore(today)) {
                        unplayed++;
                    }
                }
            }
            StringBuilder fp = new StringBuilder();
            java.util.Set<LocalDate> playedOn = new java.util.HashSet<>();
            for (Match m : all.values()) {
                matches++;
                playedOn.add(m.getMatchDateTime().toLocalDate());
                if (m.getHomeGoals() == null || m.getAwayGoals() == null) {
                    unstored++;
                    continue;
                }
                int h = m.getHomeGoals();
                int a = m.getAwayGoals();
                fp.append(m.getId()).append(' ').append(m.getMatchDateTime()).append(' ').append(m.getHomeClubId())
                        .append('v').append(m.getAwayClubId()).append(' ').append(h).append('-').append(a).append(';');
                Integer type = m.getMatchType();
                if (type != null && type == Match.LEAGUE_MATCH) {
                    league++;
                    leagueGoals += h + a;
                    home += h > a ? 1 : 0;
                    draw += h == a ? 1 : 0;
                    away += h < a ? 1 : 0;
                    biggest = Math.max(biggest, Math.abs(h - a));
                    big5 += Math.abs(h - a) >= 5 ? 1 : 0;
                } else if (type != null && type == Match.CUP_MATCH) {
                    cup++;
                } else {
                    friendly++;
                }
            }
            if (!run.cutShort && run.leagueEdition != null) {
                int points = 0;
                for (LeagueStandingRow row : run.leagueEdition.getFinalStandings()) {
                    points += row.getPoints();
                    fp.append('|').append(row.getClubId()).append(':').append(row.getPoints());
                }
                int expected = 0;
                var rules = run.league.getRulesOrDefault();
                for (Match m : run.leagueMatches) {
                    expected += m.getHomeGoals().equals(m.getAwayGoals()) ? 2 * rules.getPointsForDraw()
                            : rules.getPointsForWin() + rules.getPointsForLoss();
                }
                tableAddsUp = points == expected;
            }
            fingerprint = fp.toString();
            matchDays = playedOn.size();
            long nanos = 0;
            for (LocalDate d : playedOn) {
                nanos += run.dayNanos.getOrDefault(d, 0L);
            }
            matchDaysWallMs = nanos / 1_000_000;
        }

        double pct(int n) {
            return league == 0 ? 0 : 100.0 * n / league;
        }

        double goalsPerGame() {
            return league == 0 ? 0 : leagueGoals / (double) league;
        }

        /** DAY-PERF: days with at least one match played (the match days of the run). */
        int matchDays;
        /** DAY-PERF: wall time of those days' presses (their matches and the rest of the day's loop). */
        long matchDaysWallMs;
        /** DAY-PERF: the processors the JVM sees and the day pool's size (MatchSimulator: processors - 1, at least 2). */
        int processors = Runtime.getRuntime().availableProcessors();

        int poolThreads() {
            return Math.max(2, processors - 1);
        }

        long wallPerMatch() {
            return matches == 0 ? 0 : wallMs / matches;
        }

        long wallPerMatchDay() {
            return matchDays == 0 ? 0 : matchDaysWallMs / matchDays;
        }

        long cpuPerMatch() {
            return matches == 0 ? 0 : cpuMs / matches;
        }

        boolean overBudget() {
            return wallPerMatch() > BUDGET_MS_PER_MATCH;
        }

        boolean goalsInBand() {
            return Math.abs(goalsPerGame() - GOALS) <= GOALS_BAND;
        }

        boolean hdaInBand() {
            return Math.abs(pct(home) - HOME) <= HOME_BAND && Math.abs(pct(draw) - DRAW) <= DRAW_BAND;
        }

        void check(int dayLimit, boolean strict) {
            if (unplayed > 0) {
                failures.add(unplayed + " fixtures dated before today left unplayed");
            }
            if (unstored > 0) {
                failures.add(unstored + " played matches without a stored result");
            }
            if (matches == 0) {
                failures.add("no match played");
            }
            if (dayLimit <= 0 && league != 132) {
                failures.add("league matches " + league + " (132 expected)");
            }
            if (!tableAddsUp) {
                failures.add("table points do not add up from the results");
            }
            if (!deterministic) {
                failures.add("the same seed twice gave different results or table");
            }
            if (exception == null && !saveLoaded && failures.stream().noneMatch(f -> f.startsWith("save:"))) {
                failures.add("save not checked");
            }
            if (overBudget()) {
                String msg = "wall " + wallPerMatch() + " ms per match, budget " + BUDGET_MS_PER_MATCH;
                if (strict) {
                    failures.add(msg);
                } else {
                    advisories.add(msg);
                }
            }
        }

        String line(long seed, int dayLimit) {
            return String.format(Locale.ROOT,
                    "E19-SOAK seed=%d mode=%s engine=ecs days=%d matches=%d league=%d cup=%d friendly=%d"
                            + " wall_s=%.1f match_days=%d wall_ms_per_match=%d wall_ms_per_match_day=%d budget_ms=%d"
                            + " budget_basis=wall budget=%s cpu_info_s=%.1f cpu_info_ms_per_match=%d"
                            + " main_cpu_info_ms_per_match=%d pool_cpu_info_ms_per_match=%d pool_threads=%d"
                            + " processors=%d"
                            + " goals=%.2f goals_ref=%.2f goals_band=%s hda=%.1f/%.1f/%.1f hda_ref=59/17/24 hda_band=%s"
                            + " biggest=%d biggest_ref=%d big5_pct=%.1f big5_ref=%.1f unplayed=%d unstored=%d errors=%d"
                            + " exception=%s deterministic=%s save=%s result=%s",
                    seed, dayLimit > 0 ? "days" + dayLimit : "full", days, matches, league, cup, friendly,
                    wallMs / 1000.0, matchDays, wallPerMatch(), wallPerMatchDay(), BUDGET_MS_PER_MATCH,
                    overBudget() ? "OVER" : "OK", cpuMs / 1000.0, cpuPerMatch(),
                    matches == 0 ? 0 : mainCpuMs / matches, matches == 0 ? 0 : poolCpuMs / matches, poolThreads(),
                    processors, goalsPerGame(), GOALS,
                    goalsInBand() ? "IN" : "OUT", pct(home), pct(draw), pct(away), hdaInBand() ? "IN" : "OUT",
                    biggest, BIGGEST_REF, pct(big5), BIG5_REF, unplayed, unstored, errors,
                    exception == null ? "none" : exception, deterministic ? "yes" : "no",
                    saveLoaded ? "loaded" : "failed", failures.isEmpty() ? "PASS" : "FAIL");
        }
    }
}
