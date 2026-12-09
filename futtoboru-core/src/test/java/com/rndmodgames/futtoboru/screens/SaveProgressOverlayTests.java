package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveJob;
import com.rndmodgames.futtoboru.ui.LoadingPanel;
import com.rndmodgames.futtoboru.ui.SaveProgressOverlay;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SAVE-HANG-a (D31): on the game screen a save written on the save worker shows the shared progress bar and its
 * step ("Writing the clubs...") over the whole window at 1280x720, takes every click, holds the day until the file is
 * in place, then leaves; a real save reports every step and writes a loadable file.
 */
@org.junit.jupiter.api.Tag("slow")
class SaveProgressOverlayTests extends SaveScreenHarness {

    @TempDir
    Path folder;

    @AfterEach
    void defaultFolder() {
        SaveLoadSystem.setGameFolder(harnessFolder);
    }

    private static SaveJob heldJob(CountDownLatch release) {
        return SaveJob.start(SaveLoadSystem.AUTOSAVE_TITLE_KEY, SaveLoadSystem.saveStepKeys(), j -> {
            j.begin("save_step_gathering");
            j.begin("save_step_clubs");
            release.await(20, TimeUnit.SECONDS);
            return null;
        });
    }

    @Test
    void anAutosaveShowsTheBarAndStepOverTheGameAndTakesEveryClick() throws Exception {
        openScreen(1280, 720);
        CountDownLatch release = new CountDownLatch(1);
        SaveJob job = heldJob(release);
        try {
            for (int i = 0; i < 200 && job.begunKeys().size() < 2; i++) {
                Thread.sleep(5);
            }
            frame(); // the menu bar sees the running save and puts its overlay up
            SaveProgressOverlay overlay = find(SaveProgressOverlay.NAME);
            assertNotNull(overlay, "the save overlay is up while the autosave is written");
            Stage stage = stage();
            overlay.validate();
            LoadingPanel panel = overlay.panel();
            assertEquals(LanguageModLoader.getValue("save_step_clubs"), panel.stepText(), "the step running is named");
            Vector2 at = panel.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(at.x >= 0 && at.y >= 0 && at.x + panel.getWidth() <= stage.getWidth() + EPS
                    && at.y + panel.getHeight() <= stage.getHeight() + EPS, "the panel fits the window: " + at);
            assertSame(overlay, stage.hit(stage.getWidth() / 2f, 10f, true), "a click anywhere lands on the overlay");
            assertSame(overlay, stage.hit(10f, stage.getHeight() - 10f, true));
            List<String> all = new ArrayList<>();
            UxWalkerTest.check(stage, "1280x720 save overlay", all);
            List<String> mine = new ArrayList<>();
            for (String f : all) {
                if (f.contains("overlap")) {
                    continue; // the overlay covers the screen by design: its text lies over the screen's
                }
                if (f.contains("save-overlay") || f.contains("loading")
                        || f.contains(LanguageModLoader.getValue("save_step_clubs"))) {
                    mine.add(f);
                }
            }
            assertTrue(mine.isEmpty(), String.join("\n", mine));
        } finally {
            release.countDown();
        }
        assertTrue(job.await(10_000));
        frame();
        assertNull(find(SaveProgressOverlay.NAME), "the overlay leaves when the file is written");
        noErrors("save overlay");
    }

    @Test
    void theDayWaitsForTheSave() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        SaveJob job = heldJob(release);
        LocalDateTime before = game.getGameDate();
        Thread day = new Thread(() -> engine().continueGame(), "test-day");
        try {
            day.start();
            boolean waiting = false;
            for (int i = 0; i < 400 && !waiting; i++) {
                Thread.sleep(5);
                for (StackTraceElement e : day.getStackTrace()) {
                    waiting |= "awaitIdle".equals(e.getMethodName());
                }
            }
            assertTrue(waiting, "the day waits on the save");
            Thread.sleep(100);
            assertEquals(before, game.getGameDate(), "the date does not move while the save is written");
        } finally {
            release.countDown();
        }
        assertTrue(job.await(10_000));
        day.join(30_000);
        assertTrue(!day.isAlive(), "the day goes on once the save is done");
    }

    @Test
    void aRealSaveReportsEveryStepAndWritesALoadableFile() throws Exception {
        openScreen(1280, 720);
        SaveLoadSystem.setGameFolder(folder.toFile());
        AtomicInteger done = new AtomicInteger();
        SaveJob job = SaveLoadSystem.startSave(game, "overlay test");
        SaveProgressOverlay.show(stage(), job, j -> done.incrementAndGet());
        for (int i = 0; i < 3000 && done.get() == 0; i++) {
            screen.render(1 / 60f);
            if (!job.isDone()) {
                Thread.sleep(5);
            }
        }
        assertEquals(1, done.get(), "the continuation ran once, on the render thread");
        assertNull(job.error());
        assertEquals("futtoboru-save", job.threadName());
        assertEquals(SaveLoadSystem.saveStepKeys(), job.begunKeys(), "every step reported, in order");
        File file = job.file();
        assertNotNull(file);
        assertEquals(LoadResult.Status.OK,
                SaveLoadSystem.readSummary(file, SaveLoadSystem.readSaveText(file)).getStatus());
        assertTrue(game.getIsSaved());
        assertNull(find(SaveProgressOverlay.NAME));
        noErrors("real save");
    }
}
