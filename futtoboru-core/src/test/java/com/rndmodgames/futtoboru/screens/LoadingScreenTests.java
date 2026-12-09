package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.ui.LoadingOverlay;
import com.rndmodgames.futtoboru.ui.LoadingPanel;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-LOADING: the loading overlay ("Building the world...") fits 960x540 and 1280x720, is drawn one frame before the
 * work starts, runs the steps a budget per frame and gives the screen back when the steps are done.
 */
class LoadingScreenTests extends SaveScreenHarness {

    private static final int[][] LOADING_SIZES = { { 960, 540 }, { 1280, 720 } };

    @Test
    void theOverlayFitsTheWindowAndNamesTheStep() throws Exception {
        List<String> findings = new ArrayList<>();
        for (int[] size : LOADING_SIZES) {
            MenuScreen menu = new MenuScreen(application);
            try {
                menu.show();
                menu.resize(size[0], size[1]);
                menu.render(1 / 60f);
                Stage stage = stageOf(menu);
                LoadProgress steps = new LoadProgress().add("load_step_seasons", () -> { }).add("load_step_clubs", () -> { });
                LoadingOverlay overlay = LoadingOverlay.create(ShellSkin.acquire(), "load_building_world", steps, () -> { });
                stage.addActor(overlay);
                stage.act(1 / 60f);
                overlay.validate();
                overlay.layout();
                String where = size[0] + "x" + size[1] + " loading overlay";
                LoadingPanel panel = overlay.panel();
                assertEquals(LanguageModLoader.getValue("load_step_seasons"), panel.stepText(), where);
                Rectangle r = new Rectangle(panel.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0)).x,
                        panel.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0)).y, panel.getWidth(),
                        panel.getHeight());
                assertTrue(r.x >= 0 && r.y >= 0 && r.x + r.width <= stage.getWidth() + 1f
                        && r.y + r.height <= stage.getHeight() + 1f, where + ": " + r + " in " + stage.getWidth() + "x"
                        + stage.getHeight());
                List<String> all = new ArrayList<>();
                UxWalkerTest.check(stage, where, all);
                for (String f : all) {
                    if (f.contains("loading") || f.contains(LanguageModLoader.getValue("load_building_world"))
                            || f.contains(LanguageModLoader.getValue("load_step_seasons"))) {
                        findings.add(f);
                    }
                }
            } finally {
                menu.dispose();
            }
        }
        assertTrue(findings.isEmpty(), String.join("\n", findings));
    }

    @Test
    void theOverlayIsDrawnBeforeTheWorkAndRunsItInStepsThenLeaves() throws Exception {
        MenuScreen menu = new MenuScreen(application);
        try {
            menu.show();
            menu.resize(1280, 720);
            menu.render(1 / 60f);
            Stage stage = stageOf(menu);
            AtomicInteger ran = new AtomicInteger();
            AtomicInteger thenRan = new AtomicInteger();
            LoadProgress steps = new LoadProgress();
            for (int i = 0; i < 3; i++) {
                steps.add("load_step_world", () -> {
                    ran.incrementAndGet();
                    try {
                        Thread.sleep(60); // more than the frame budget: one step per frame
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
            LoadingOverlay.run(stage, ShellSkin.acquire(), "load_building_world", steps, thenRan::incrementAndGet);
            assertNotNull(stage.getRoot().findActor(LoadingOverlay.NAME), "the overlay is up at once");
            stage.act(1 / 60f);
            assertEquals(0, ran.get(), "the first frame only draws the overlay");
            stage.act(1 / 60f);
            assertEquals(1, ran.get(), "a frame runs steps until its budget is used");
            assertEquals(0, thenRan.get());
            stage.act(1 / 60f);
            assertEquals(2, ran.get());
            stage.act(1 / 60f);
            assertEquals(3, ran.get());
            assertEquals(1, thenRan.get(), "the work after the load runs once, when the steps are done");
            assertNull(stage.getRoot().findActor(LoadingOverlay.NAME), "the overlay leaves");
        } finally {
            menu.dispose();
        }
    }

    @Test
    void theKeysDoNotReachTheScreenUnderTheOverlay() throws Exception {
        MenuScreen menu = new MenuScreen(application);
        try {
            menu.show();
            menu.resize(1280, 720);
            menu.render(1 / 60f);
            Stage stage = stageOf(menu);
            LoadProgress steps = new LoadProgress().add("load_step_world", () -> { });
            LoadingOverlay.run(stage, ShellSkin.acquire(), "load_building_world", steps, () -> { });
            Actor overlay = stage.getRoot().findActor(LoadingOverlay.NAME);
            assertNotNull(overlay);
            assertTrue(stage.getKeyboardFocus() == overlay, "the overlay has the keys until the load is done");
            assertFalse(steps.finished());
        } finally {
            menu.dispose();
        }
    }

    /** FIX-NEWCAREER-LOAD: New Career answers within one frame (the overlay is up), and each stage of the way is timed */
    @Test
    void pressingNewCareerShowsTheOverlayAtOnceAndTimesTheWay() throws Exception {
        MenuScreen menu = new MenuScreen(application);
        try {
            menu.show();
            menu.resize(1280, 720);
            menu.render(1 / 60f);
            Stage stage = stageOf(menu);
            TextButton button = findButton(stage.getRoot(), LanguageModLoader.getValue("menu_new_career"));
            assertNotNull(button, "the New Career button");
            long t0 = System.nanoTime();
            press(button);
            assertNotNull(stage.getRoot().findActor(LoadingOverlay.NAME), "the overlay is up the moment New Career is pressed");
            long pressMs = (System.nanoTime() - t0) / 1_000_000;
            StringBuilder timings = new StringBuilder("press " + pressMs + " ms");
            for (int frame = 0; frame < 2000 && stage.getRoot().findActor(LoadingOverlay.NAME) != null; frame++) {
                long f0 = System.nanoTime();
                stage.act(1 / 60f);
                long ms = (System.nanoTime() - f0) / 1_000_000;
                if (ms > 100) {
                    timings.append(", frame ").append(frame).append(' ').append(ms).append(" ms");
                }
            }
            long s0 = System.nanoTime();
            var builder = new com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder(application);
            var options = builder.seasons();
            timings.append(", seasons list ").append((System.nanoTime() - s0) / 1_000_000).append(" ms");
            s0 = System.nanoTime();
            for (var o : options) {
                com.rndmodgames.futtoboru.system.newgame.HonestyShare.of(
                        application.getSession().database().getGameData(), o.season().getDataId());
            }
            timings.append(", honesty x").append(options.size()).append(' ').append((System.nanoTime() - s0) / 1_000_000).append(" ms");
            s0 = System.nanoTime();
            NewCareerScreen career = new NewCareerScreen(application, new Stage());
            career.show();
            career.render(1 / 60f);
            timings.append(", screen build+first frame ").append((System.nanoTime() - s0) / 1_000_000).append(" ms");
            System.out.println("NEWCAREER-TIMING " + timings);
            assertNull(stage.getRoot().findActor(LoadingOverlay.NAME), "the world is built and the overlay left");
            assertTrue(pressMs < 500, "pressing draws nothing heavy: " + pressMs + " ms");
        } finally {
            menu.dispose();
        }
    }

    private static TextButton findButton(com.badlogic.gdx.scenes.scene2d.Actor a, String text) {
        if (a instanceof TextButton && text.equals(((TextButton) a).getText().toString())) {
            return (TextButton) a;
        }
        if (a instanceof com.badlogic.gdx.scenes.scene2d.Group) {
            for (com.badlogic.gdx.scenes.scene2d.Actor c : ((com.badlogic.gdx.scenes.scene2d.Group) a).getChildren()) {
                TextButton found = findButton(c, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Stage stageOf(Object screen) throws ReflectiveOperationException {
        Field f = screen.getClass().getDeclaredField("stage");
        f.setAccessible(true);
        return (Stage) f.get(screen);
    }
}
