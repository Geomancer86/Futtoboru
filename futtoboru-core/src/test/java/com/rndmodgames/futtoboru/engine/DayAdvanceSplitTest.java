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
 * PT1-13: the top bar plays a day in parts (startDay on the render thread, the ECS outcomes on a worker, finishDay on
 * the render thread) and the player's match likewise. The same seed must play the same game as the one-call
 * continueGame()/getMatchResult(): every match's score, scorers and event log, the date and every club's balance.
 * The first match days of 1888 on the ECS engine (the days that hung the window), the days before on the instant one.
 */
@Tag("slow")
class DayAdvanceSplitTest extends BaseTest {

    static final long SEED = 1888L;
    /** The ECS engine plays from this day; the first friendlies of the 1888 game are on 14 April. */
    static final LocalDate ECS_FROM = LocalDate.of(1888, 4, 13);
    static final LocalDate UNTIL = LocalDate.of(1888, 4, 16);

    @AfterAll
    static void restore() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theSplitDayPlaysTheSameGameAsOneCall() throws Exception {
        List<String> oneCall = play(false);
        List<String> split = play(true);
        assertTrue(oneCall.stream().anyMatch(l -> l.startsWith("match")), "matches were played: " + oneCall);
        assertEquals(oneCall, split);
    }

    private static List<String> play(boolean split) throws Exception {
        MatchEngines.select(MatchEngine.INSTANT);
        FullSeasonTests.SeasonRun run = new FullSeasonTests.SeasonRun();
        run.newGame(SEED);
        FuttoboruGameEngine engine = run.engine;
        ExecutorService worker = Executors.newSingleThreadExecutor();
        int ecsMatches = 0;
        try {
            for (int press = 0; press < 100 && run.save.getGameDate().toLocalDate().isBefore(UNTIL); press++) {
                if (!run.save.getGameDate().toLocalDate().isBefore(ECS_FROM)) {
                    MatchEngines.select(MatchEngine.ECS);
                }
                int action = engine.getNextGameAction();
                if (action == FuttoboruGameEngine.DRAW_ACTION) {
                    run.readDrawMessages();
                } else if (action == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    if (split) {
                        FuttoboruGameEngine.PlayerMatch m = engine.startMatchResult();
                        if (m != null) {
                            engine.finishMatchResult(m, worker.submit(m::compute).get());
                        }
                    } else {
                        engine.getMatchResult();
                    }
                }
                if (split) {
                    FuttoboruGameEngine.DayAdvance day = engine.startDay();
                    if (day.needsCompute()) {
                        ecsMatches++;
                        engine.finishDay(day, worker.submit(day::compute).get());
                    } else {
                        engine.finishDay(day, List.of());
                    }
                } else {
                    engine.continueGame();
                }
            }
        } finally {
            worker.shutdownNow();
            MatchEngines.reset();
        }
        if (split) {
            assertTrue(ecsMatches > 0, "a day's ECS matches were computed off the calling thread");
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
