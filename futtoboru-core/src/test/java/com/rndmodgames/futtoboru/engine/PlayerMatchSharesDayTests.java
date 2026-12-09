package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * PERF-2: on the ECS engine the player's match (not watched) is computed as the day's first task beside the other
 * matches instead of alone before them. The same seed must play the same game, byte for byte in the save (every
 * result, scorer, event log, letter and its order and id), as Match Result then Continue did: in one call
 * ({@link FuttoboruGameEngine#playMatchAndContinue()}) and split as the top bar plays it (the day computed on a worker).
 */
@Tag("slow")
class PlayerMatchSharesDayTests extends BaseTest {

    static final long SEED = 1888L;
    /** The instant engine until the eve of the League's first Saturday, then the ECS engine for three (8, 15, 22 Sep). */
    static final LocalDate ECS_FROM = LocalDate.of(1888, 9, 7);
    static final LocalDate UNTIL = LocalDate.of(1888, 9, 23);

    enum Way { BEFORE_THE_DAY, ONE_CALL, SPLIT }

    @AfterAll
    static void restore() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void sharingTheDayPlaysTheSameGameAsPlayingTheMatchFirst() throws Exception {
        Played before = play(Way.BEFORE_THE_DAY);
        Played oneCall = play(Way.ONE_CALL);
        Played split = play(Way.SPLIT);
        assertTrue(before.playerMatchDays > 0, "the player had matches to play");
        assertTrue(split.shared > 0, "the player's match shared a day's pool on " + split.shared + " of "
                + split.playerMatchDays + " days");
        assertEquals(before.save, oneCall.save, "one call");
        assertEquals(before.save, split.save, "split");
    }

    record Played(String save, int playerMatchDays, int shared) {
    }

    private static Played play(Way way) throws Exception {
        MatchEngines.select(MatchEngine.INSTANT);
        FullSeasonTests.SeasonRun run = new FullSeasonTests.SeasonRun();
        ExecutorService worker = Executors.newSingleThreadExecutor();
        int playerMatchDays = 0;
        int shared = 0;
        try {
            run.newGame(SEED);
            FuttoboruGameEngine engine = run.engine;
            for (int press = 0; press < 400 && run.save.getGameDate().toLocalDate().isBefore(UNTIL); press++) {
                if (!run.save.getGameDate().toLocalDate().isBefore(ECS_FROM)) {
                    MatchEngines.select(MatchEngine.ECS);
                }
                int action = engine.getNextGameAction();
                if (action == FuttoboruGameEngine.DRAW_ACTION) {
                    run.readDrawMessages();
                    continue;
                }
                if (action != FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                    engine.continueGame();
                    continue;
                }
                playerMatchDays++;
                switch (way) {
                case BEFORE_THE_DAY:
                    engine.getMatchResult();
                    engine.continueGame();
                    break;
                case ONE_CALL:
                    engine.playMatchAndContinue();
                    break;
                default:
                    FuttoboruGameEngine.DayAdvance day = engine.startDay(engine.startMatchResult());
                    shared += day.player != null ? 1 : 0;
                    engine.finishDay(day, day.needsCompute() ? worker.submit(day::compute).get() : List.of());
                    break;
                }
            }
            return new Played(SaveCodec.encode(run.save, "perf2", LocalDateTime.of(2000, 1, 1, 0, 0)),
                    playerMatchDays, shared);
        } finally {
            worker.shutdownNow();
            MatchEngines.reset();
            DatabaseLoader.resetDatabaseLoaderInstance();
        }
    }
}
