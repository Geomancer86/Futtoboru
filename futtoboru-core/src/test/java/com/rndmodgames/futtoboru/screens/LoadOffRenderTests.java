package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.system.ProgressSource;
import com.rndmodgames.futtoboru.ui.LoadingPanel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * LOAD-H1: the splash keeps drawing while a build step runs on its own thread, and its bar names the step and what it
 * has counted ("People: 12,400 of 31,000"); a save loading on its worker shows the loading view instead of the screen.
 */
@org.junit.jupiter.api.Tag("slow")
class LoadOffRenderTests extends SaveScreenHarness {

    private static final int[][] SPLASH_SIZES = { { 960, 540 }, { 1280, 720 } };

    @Test
    void theCountReadsAsWords() {
        assertEquals("People: 12,400 of 31,000",
                LoadingPanel.countText(new LoadProgress.Count("load_count_people", 12_400, 31_000)));
        assertEquals("", LoadingPanel.countText(null));
    }

    @Test
    void theSplashDrawsWhileAStepRunsOffTheRenderThreadAndShowsItsCount() throws Exception {
        for (int[] size : SPLASH_SIZES) {
            CountDownLatch started = new CountDownLatch(1);
            CountDownLatch release = new CountDownLatch(1);
            LoadProgress steps = new LoadProgress().addBackground("load_step_people", () -> {
                LoadProgress.count("load_count_people", 12_400, 31_000);
                started.countDown();
                try {
                    release.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            SplashScreen splash = new SplashScreen(application, steps);
            try {
                splash.show();
                splash.resize(size[0], size[1]);
                splash.render(1 / 60f); // draws, then starts the step on its thread
                assertTrue(started.await(5, TimeUnit.SECONDS));
                for (int i = 0; i < 3; i++) {
                    long t = System.nanoTime();
                    splash.render(1 / 60f);
                    assertTrue((System.nanoTime() - t) / 1_000_000L < 250, "a frame waited on the step");
                }
                String where = size[0] + "x" + size[1] + " splash";
                LoadingPanel panel = splash.loadPanel();
                assertEquals(LanguageModLoader.getValue("load_step_people"), panel.stepText(), where);
                assertEquals("People: 12,400 of 31,000", panel.countText(), where);
                assertInside(splash.stage(), panel, where);
                assertFalse(steps.finished());
                release.countDown();
                long deadline = System.currentTimeMillis() + 5_000;
                while (!steps.finished() && System.currentTimeMillis() < deadline) {
                    splash.render(1 / 60f);
                }
                assertTrue(steps.finished(), where + ": the step was collected");
            } finally {
                release.countDown();
                splash.dispose();
            }
        }
    }

    @Test
    void theSaveLoadingViewFitsAndNamesTheBuildStep() {
        ProgressSource progress = new ProgressSource() {
            @Override
            public float fraction() {
                return 0.4f;
            }

            @Override
            public String currentKey() {
                return "load_step_seasons";
            }

            @Override
            public LoadProgress.Count progressCount() {
                return new LoadProgress.Count("load_count_seasons", 3, 80);
            }
        };
        for (int[] size : SPLASH_SIZES) {
            AtomicInteger polls = new AtomicInteger();
            SaveLoadingView view = new SaveLoadingView(progress, polls::incrementAndGet);
            try {
                view.resize(size[0], size[1]);
                view.render(1 / 60f);
                String where = size[0] + "x" + size[1] + " save loading view";
                assertEquals(1, polls.get(), where + ": each frame polls the load");
                assertEquals(LanguageModLoader.getValue("load_step_seasons"), view.panel().stepText(), where);
                assertEquals("Seasons: 3 of 80", view.panel().countText(), where);
                assertInside(view.stage(), view.panel(), where);
            } finally {
                view.dispose();
            }
        }
    }

    @Test
    void aHeldScreenIsNotDrawnUntilItIsReleased() {
        Futtoboru game = new Futtoboru(7L);
        AtomicInteger screenFrames = new AtomicInteger();
        AtomicInteger viewFrames = new AtomicInteger();
        AtomicInteger viewDisposed = new AtomicInteger();
        game.setScreen(new ScreenAdapter() {
            @Override
            public void render(float delta) {
                screenFrames.incrementAndGet();
            }
        });
        game.render();
        assertEquals(1, screenFrames.get());
        game.holdScreen(new ScreenAdapter() {
            @Override
            public void render(float delta) {
                viewFrames.incrementAndGet();
            }

            @Override
            public void dispose() {
                viewDisposed.incrementAndGet();
            }
        });
        assertTrue(game.isScreenHeld());
        game.render();
        game.render();
        assertEquals(1, screenFrames.get(), "the held screen is not drawn while the save loads");
        assertEquals(2, viewFrames.get());
        game.releaseScreen();
        assertFalse(game.isScreenHeld());
        assertEquals(1, viewDisposed.get());
        game.render();
        assertEquals(2, screenFrames.get(), "the screen is drawn again");
    }

    private static void assertInside(Stage stage, LoadingPanel panel, String where) {
        stage.act(0f);
        Vector2 at = panel.localToStageCoordinates(new Vector2(0, 0));
        assertTrue(at.x >= -1f && at.y >= -1f && at.x + panel.getWidth() <= stage.getWidth() + 1f
                && at.y + panel.getHeight() <= stage.getHeight() + 1f,
                where + ": the panel at " + at + " " + panel.getWidth() + "x" + panel.getHeight() + " in "
                        + stage.getWidth() + "x" + stage.getHeight());
    }
}
