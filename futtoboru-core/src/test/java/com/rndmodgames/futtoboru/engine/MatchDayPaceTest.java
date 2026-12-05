package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACE-2 (Season 2.5 R6): wall time of a match day of the 1888-89 season on the ECS engine (the default), every AI
 * match unwatched, headless. Plays a seeded game to {@code -Dpace.days} (default 175: the League's first Saturdays are
 * from day 160) and prints one {@code PACE-2} line per match day (matches, wall ms) plus the day steps' totals.
 * Advisory (a loaded box or Jenkins agent swings the wall time several fold): with {@code -Dpace.strict=true} it fails
 * when a League day averages above {@code -Dpace.maxMs} (default 2000 ms, the PACE-2 target). {@code -Dpace.warm=false}
 * skips the ECS warm-up ({@code EcsWarmUp}) that the game starts when a career opens.
 */
@Tag("slow")
class MatchDayPaceTest extends BaseTest {

    @AfterAll
    static void restore() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aMatchDayIsQuick() {
        int days = Integer.getInteger("pace.days", 175);
        long maxMs = Long.getLong("pace.maxMs", 2000);
        Map<String, Long> steps = new HashMap<>();
        MatchEngines.select(MatchEngine.ECS);
        if (Boolean.parseBoolean(System.getProperty("pace.warm", "true"))) {
            com.rndmodgames.futtoboru.engine.simulation.EcsWarmUp.start(); // as MainGameScreen does on opening a game
        }
        FullSeasonTests.SeasonRun run;
        try {
            run = FullSeasonTests.SeasonRun.play(FullSeasonTests.SEED, GameData::loadDefault, days,
                    (name, nanos) -> steps.merge(name, nanos, Long::sum));
        } finally {
            MatchEngines.reset();
        }
        Map<LocalDate, Integer> matchesOn = new TreeMap<>();
        Map<Long, Match> seen = new HashMap<>();
        for (Club c : run.save.getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (m.getMatchDateTime() != null && seen.putIfAbsent(m.getId(), m) == null) {
                    matchesOn.merge(m.getMatchDateTime().toLocalDate(), 1, Integer::sum);
                }
            }
        }
        long total = 0;
        long worst = 0;
        int n = 0;
        for (Map.Entry<LocalDate, Integer> e : matchesOn.entrySet()) {
            long ms = run.dayNanos.getOrDefault(e.getKey(), 0L) / 1_000_000;
            System.out.println("PACE-2 day " + e.getKey() + " matches=" + e.getValue() + " wall_ms=" + ms);
            if (e.getValue() >= 4) { // a League day (friendly-only days are one or two matches)
                total += ms;
                worst = Math.max(worst, ms);
                n++;
            }
        }
        StringBuilder top = new StringBuilder("PACE-2 steps (ms total):");
        steps.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(12)
                .forEach(s -> top.append(' ').append(s.getKey()).append('=')
                        .append(String.format(Locale.ROOT, "%.0f", s.getValue() / 1e6)));
        System.out.println(top);
        long avg = n == 0 ? 0 : total / n;
        System.out.println("PACE-2 summary busy_days=" + n + " avg_ms=" + avg + " worst_ms=" + worst
                + " processors=" + Runtime.getRuntime().availableProcessors());
        assertTrue(n > 0, "no League day reached in " + days + " days");
        assertTrue(!Boolean.getBoolean("pace.strict") || avg <= maxMs,
                "a match day took " + avg + " ms on average (limit " + maxMs + ")");
    }
}
