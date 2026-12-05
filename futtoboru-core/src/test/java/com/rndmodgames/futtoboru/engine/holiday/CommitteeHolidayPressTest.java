package com.rndmodgames.futtoboru.engine.holiday;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.simulation.MatchOutcome;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * PACE-2: the holiday's progress dialog plays a match day's matches on a worker thread
 * ({@link CommitteeHoliday#begin()}, {@link CommitteeHoliday.Press#compute()} elsewhere,
 * {@link CommitteeHoliday#finish(CommitteeHoliday.Press, List)}) so the window keeps painting; the same save ends
 * byte for byte where {@link CommitteeHoliday#step()} takes it, on the ECS engine, over days with matches.
 */
@Tag("slow") // nine days of the autumn 1888 save on the ECS engine, three times
class CommitteeHolidayPressTest extends BaseTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final int DAYS = 9;
    private static final LocalDateTime SAVED_AT = LocalDateTime.of(1900, 1, 1, 0, 0);

    @AfterAll
    static void finish() {
        MatchEngines.reset();
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void pressesWithTheMatchesOnAWorkerEndWhereStepEnds() throws Exception {
        MatchEngines.select(MatchEngine.ECS);
        String stepped = play(false);
        String pressed = play(true);
        String again = play(false);
        assertEquals(stepped, again, "control: the same save stepped twice ends the same");
        assertEquals(stepped, pressed, "presses with the matches on a worker end where step() ends");
    }

    private String play(boolean onWorker) throws IOException, InterruptedException, ExecutionException {
        SaveGame game = load();
        NewGameFixture.bind(application, game);
        CommitteeHoliday holiday = application.getGameEngine().startHoliday(CommitteeHoliday.Until.DATE,
                game.getGameDate().toLocalDate().plusDays(DAYS));
        int computed = 0;
        if (onWorker) {
            ExecutorService worker = Executors.newSingleThreadExecutor();
            try {
                while (!holiday.finished()) {
                    CommitteeHoliday.Press press = holiday.begin();
                    if (press == null) {
                        break;
                    }
                    List<MatchOutcome> outcomes = List.of();
                    if (press.needsCompute()) {
                        outcomes = worker.submit(press::compute).get();
                        computed++;
                    }
                    holiday.finish(press, outcomes);
                }
            } finally {
                worker.shutdown();
            }
            assertTrue(computed > 0, "a match day was computed on the worker");
        } else {
            while (holiday.step() == null) {
                // one day a step
            }
        }
        assertEquals(CommitteeHoliday.End.REACHED, holiday.end());
        assertEquals(DAYS, holiday.days());
        return SaveCodec.encode(game, "pace", SAVED_AT);
    }

    private static SaveGame load() throws IOException {
        String text;
        try (InputStream raw = CommitteeHolidayPressTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        return result.getGame();
    }
}
