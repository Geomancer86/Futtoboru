package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.simulation.MatchOutcome;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;

/**
 * PT1-13: a Continue that hung the window. Plays the seeded 1888-89 game headless from the new game to the end of
 * October 1888 the way the top bar does (Match Result on match days, the draws read, the day in its two parts, the
 * "Continue to next event" checks after each day), times every step of every day, prints the costliest steps and
 * days, and holds the render thread's share of each day to a budget. The ECS engine's match outcomes run on the
 * worker in the game (MainGameMenuTable, BusyWork), so they are reported apart ("worker.") and not held to it.
 * {@code -Dpt113.engine=ecs} measures the ECS engine (minutes), {@code -Dpt113.until=1888-04-20} a shorter run.
 */
@Tag("slow")
class DayStepTimingTest extends BaseTest {

    static final long SEED = 1888L;
    static final LocalDate UNTIL = LocalDate.parse(System.getProperty("pt113.until", "1888-10-31"));
    /** No day's render-thread work (all its steps, the bar's checks included) may cost more than this. */
    static final long DAY_BUDGET_MS = 500;
    /** The first presses pay for class loading and JIT; not measured. */
    static final int WARM_UP_DAYS = 5;
    static final String WORKER = "worker.";

    @AfterAll
    static void restore() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    record DayCost(LocalDate day, long renderNanos, long workerNanos, Map<String, Long> steps) {
    }

    @Test
    void noDayToOctober1888HoldsTheRenderThreadPastTheBudget() {
        // the game's default engine unless asked; this machine's Settings may name the ECS one
        MatchEngines.select(System.getProperty("pt113.engine", MatchEngine.INSTANT));
        FullSeasonTests.SeasonRun run = new FullSeasonTests.SeasonRun();
        run.newGame(SEED);
        FuttoboruGameEngine engine = run.engine;

        Map<String, Long> today = new LinkedHashMap<>();
        engine.setStepClock((name, nanos) -> today.merge(name, nanos, Long::sum));
        Map<String, long[]> totals = new HashMap<>(); // name -> {sum, max, count}
        List<DayCost> days = new ArrayList<>();
        java.util.Set<Object> baseline = engine.attentionSnapshot();
        int presses = 0;
        try {
            while (run.save.getGameDate().toLocalDate().isBefore(UNTIL) && presses++ < 1000) {
                LocalDate date = run.save.getGameDate().toLocalDate();
                today.clear();
                long start = System.nanoTime();
                int action = timed(today, "bar.nextAction", engine::getNextGameAction);
                if (action == FuttoboruGameEngine.DRAW_ACTION) {
                    run.readDrawMessages();
                } else if (action == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    FuttoboruGameEngine.PlayerMatch m = timed(today, "match.player", engine::startMatchResult);
                    if (m != null) {
                        MatchOutcome o = timed(today, m.slow() ? WORKER + "match.player" : "match.player",
                                m::compute);
                        timed(today, "match.player", () -> {
                            engine.finishMatchResult(m, o);
                            return 0;
                        });
                    }
                }
                FuttoboruGameEngine.DayAdvance day = engine.startDay();
                List<MatchOutcome> outcomes = day.needsCompute() ? timed(today, WORKER + "matches", day::compute)
                        : List.of();
                engine.finishDay(day, outcomes);
                timed(today, "bar.autoStop", () -> engine.autoAdvanceStopReason(baseline));
                long total = System.nanoTime() - start;
                long worker = today.entrySet().stream().filter(e -> e.getKey().startsWith(WORKER))
                        .mapToLong(Map.Entry::getValue).sum();
                if (presses > WARM_UP_DAYS) {
                    days.add(new DayCost(date, total - worker, worker, new LinkedHashMap<>(today)));
                    for (Map.Entry<String, Long> e : today.entrySet()) {
                        long[] t = totals.computeIfAbsent(e.getKey(), k -> new long[3]);
                        t[0] += e.getValue();
                        t[1] = Math.max(t[1], e.getValue());
                        t[2]++;
                    }
                }
            }
        } finally {
            engine.setStepClock(null);
            MatchEngines.reset();
        }

        StringBuilder report = new StringBuilder("PT1-13 day steps (" + System.getProperty("pt113.engine",
                MatchEngine.INSTANT) + "), " + days.size() + " days to " + UNTIL + ":\n");
        totals.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue()[1], a.getValue()[1])).limit(12)
                .forEach(e -> report.append("  ").append(e.getKey()).append(": max ").append(ms(e.getValue()[1]))
                        .append(" ms, mean ").append(ms(e.getValue()[0] / Math.max(1, e.getValue()[2])))
                        .append(" ms\n"));
        // DAY-PERF: the same steps by their total cost, as mean ms per game day (where the season's CPU goes)
        report.append(" by total, ms per game day:\n");
        totals.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0])).limit(15)
                .forEach(e -> report.append("  ").append(e.getKey()).append(": ").append(String.format(
                        java.util.Locale.ROOT, "%.2f", e.getValue()[0] / 1e6 / Math.max(1, days.size())))
                        .append('\n'));
        report.append("  all steps: ").append(String.format(java.util.Locale.ROOT, "%.2f",
                days.stream().mapToLong(DayCost::renderNanos).sum() / 1e6 / Math.max(1, days.size())))
                .append(" ms per game day (render thread)\n");
        days.sort((a, b) -> Long.compare(b.renderNanos, a.renderNanos));
        for (DayCost d : days.subList(0, Math.min(5, days.size()))) {
            report.append("  day ").append(d.day).append(": render thread ").append(ms(d.renderNanos))
                    .append(" ms, worker ").append(ms(d.workerNanos)).append(" ms, top ");
            d.steps.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(3)
                    .forEach(e -> report.append(e.getKey()).append('=').append(ms(e.getValue())).append(' '));
            report.append('\n');
        }
        Log.info(Log.ENGINE_GAME, "DayStepTimingTest", report.toString());

        assertTrue(!days.isEmpty() && !run.save.getGameDate().toLocalDate().isBefore(UNTIL),
                "the game reached " + UNTIL + ": " + run.save.getGameDate());
        long worst = days.get(0).renderNanos;
        assertTrue(ms(worst) <= DAY_BUDGET_MS, "a day held the render thread " + ms(worst) + " ms (budget "
                + DAY_BUDGET_MS + ")\n" + report);
    }

    private static <T> T timed(Map<String, Long> today, String name, java.util.function.Supplier<T> work) {
        long start = System.nanoTime();
        try {
            return work.get();
        } finally {
            today.merge(name, System.nanoTime() - start, Long::sum);
        }
    }

    private static long ms(long nanos) {
        return nanos / 1_000_000L;
    }
}
