package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.holiday.CommitteeHoliday;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * FIX-SAVE-RACE (D31): an autosave reads the game on the save worker (FIX-SAVE-HANG-a); nothing that changes the game
 * may run meanwhile (ScottishSeasonBotTest: ConcurrentModificationException in SaveCodec.collect while the day loop
 * went on). Here the worker is held half way through the encode and the committee's next holiday press, the window's
 * other day driver beside Continue, is asked for on the game thread: it waits until the file is written, and the
 * autosave loads back as the game it was when saved.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class SaveRaceTests {

    private static Futtoboru application;

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        application = new Futtoboru(SeasonMemo.SEED);
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterEach
    void noHook() {
        SaveJob.stepHookForTests = null;
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aHolidayPressWaitsForTheAutosaveAndTheSaveLoadsAsTheGameItWas() throws Exception {
        SaveGame game = NewGameFixture.newGame(application);
        FuttoboruGameEngine engine = application.getGameEngine();
        Autosave autosave = engine.getAutosave();
        autosave.setEnabled(true);
        SaveLoadSystem.deleteSave(SaveLoadSystem.autosaveFile());
        CommitteeHoliday holiday = engine.startHoliday(CommitteeHoliday.Until.DATE,
                game.getGameDate().toLocalDate().plusDays(10));

        // the worker stops between the gathering pass and the file pass
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        SaveJob.stepHookForTests = key -> {
            if ("save_step_game".equals(key)) {
                held.countDown();
                try {
                    release.await(30, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };
        assertTrue(autosave.saveNow(game));
        assertTrue(held.await(30, TimeUnit.SECONDS), "the autosave reached its file pass");
        assertTrue(SaveJob.worldFrozen());
        GameFingerprint saved = GameFingerprint.of(game);

        // the game thread asks for the holiday's next press (the desk's letters and sheet, then the day)
        AtomicReference<Object> press = new AtomicReference<>();
        AtomicReference<Throwable> failed = new AtomicReference<>();
        Thread gameThread = new Thread(() -> {
            try {
                press.set(holiday.begin());
            } catch (Throwable t) {
                failed.set(t);
            }
        }, "test-game-thread");
        gameThread.start();
        gameThread.join(300);
        assertTrue(gameThread.isAlive(), "the press waits while the save reads the game");
        assertEquals(saved.toString(), GameFingerprint.of(game).toString(), "nothing changed during the save");

        release.countDown();
        assertTrue(autosave.awaitWrite(30_000));
        gameThread.join(60_000);
        assertFalse(gameThread.isAlive(), "the press goes on once the file is written");
        assertNull(failed.get());
        assertNull(autosave.getLastJob().error(), "the autosave was written");

        LoadResult result = SaveLoadSystem.loadGame(SaveLoadSystem.autosaveFile());
        SaveCodec.rebind(game); // FIX-CLUBREF: the live game keeps its own lookups
        assertTrue(result.isLoaded(), result.toString());
        assertEquals(new ArrayList<String>(), result.getProblems());
        assertEquals(saved.toString(), GameFingerprint.of(result.getGame()).toString(),
                "the autosave is the game as it was when saved");
    }
}
