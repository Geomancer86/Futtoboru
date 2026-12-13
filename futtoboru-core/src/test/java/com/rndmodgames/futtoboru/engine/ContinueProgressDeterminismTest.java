package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * CT-01: the progress sink only observes. The seeded first days of 1888 (instant engine, then the ECS engine from
 * the first friendlies, its outcomes computed on a worker as the top bar does) play the same game with a sink
 * attached as without: every match's score, scorers and event log, the date and every club's balance. The sink also
 * saw the days and the ECS fixtures.
 */
@Tag("slow")
class ContinueProgressDeterminismTest extends BaseTest {

    static final long SEED = 1888L;
    static final LocalDate ECS_FROM = LocalDate.of(1888, 4, 13);
    static final LocalDate UNTIL = LocalDate.of(1888, 4, 16);

    @AfterAll
    static void restore() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aContinueWithTheSinkAttachedPlaysTheSameGameAsWithout() throws Exception {
        List<String> without = play(null);
        ContinueProgress sink = new ContinueProgress();
        List<String> with = play(sink);
        assertTrue(without.stream().anyMatch(l -> l.startsWith("match")), "matches were played: " + without);
        assertEquals(without, with);
        ContinueProgress.Snapshot s = sink.snapshot();
        assertTrue(s.daysDone() > 0, "the sink saw days end");
        assertTrue(s.feed().stream().anyMatch(e -> e.kind() == ContinueProgress.Kind.RESULT),
                "the sink saw fixtures finish");
        long planned = s.feed().stream().filter(e -> e.kind() == ContinueProgress.Kind.PLANNED).count();
        assertTrue(planned > 0, "the sink saw fixtures planned");
    }

    private static List<String> play(ContinueProgress sink) throws Exception {
        MatchEngines.select(MatchEngine.INSTANT);
        FullSeasonTests.SeasonRun run = new FullSeasonTests.SeasonRun();
        run.newGame(SEED);
        FuttoboruGameEngine engine = run.engine;
        if (sink != null) {
            engine.setProgress(sink);
            sink.beginRun(0);
        }
        ExecutorService worker = Executors.newSingleThreadExecutor();
        try {
            for (int press = 0; press < 100 && run.save.getGameDate().toLocalDate().isBefore(UNTIL); press++) {
                if (!run.save.getGameDate().toLocalDate().isBefore(ECS_FROM)) {
                    MatchEngines.select(MatchEngine.ECS);
                }
                int action = engine.getNextGameAction();
                if (action == FuttoboruGameEngine.DRAW_ACTION) {
                    run.readDrawMessages();
                } else if (action == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    FuttoboruGameEngine.PlayerMatch m = engine.startMatchResult();
                    if (m != null) {
                        engine.finishMatchResult(m, worker.submit(m::compute).get());
                    }
                }
                FuttoboruGameEngine.DayAdvance day = engine.startDay();
                if (day.needsCompute()) {
                    engine.finishDay(day, worker.submit(day::compute).get());
                } else {
                    engine.finishDay(day, List.of());
                }
            }
        } finally {
            worker.shutdownNow();
            MatchEngines.reset();
        }
        List<String> out = new ArrayList<>();
        out.add("date " + run.save.getGameDate());
        for (Club c : run.save.getAllClubs()) {
            out.add("club " + c.getDataId() + " " + c.getClubBalance());
            for (Match m : c.getPlayedMatches()) {
                if (c.getId().equals(m.getHomeClubId())) {
                    out.add("match " + m.getId() + " " + m.getMatchDateTime() + " " + m.getHomeGoals() + "-"
                            + m.getAwayGoals() + " " + m.getHomeScorerIds() + " " + m.getAwayScorerIds() + " "
                            + m.getEngineVersion() + " " + (m.getEventLog() != null ? m.getEventLog().hashCode() : 0));
                }
            }
        }
        return out;
    }
}
