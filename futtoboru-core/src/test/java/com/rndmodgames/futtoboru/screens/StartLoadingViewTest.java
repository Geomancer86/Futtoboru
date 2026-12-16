package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.system.newgame.StartRun;
import com.rndmodgames.futtoboru.ui.LoadingPanel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-LOADING: the loading view of a new career's start: the why line over a bar, the stage in words and "Days: 31 of
 * 107" fit 960x540 and 1280x720; the stage and the bar move as the build tells its stages (no window needed).
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class StartLoadingViewTest extends SaveScreenHarness {

    @Test
    void theViewNamesEachStageAndFits() {
        String why = LanguageModLoader.format("start_loading_why", "Liverpool");
        for (int[] size : new int[][] { { 960, 540 }, { 1280, 720 } }) {
            StartRun run = new StartRun();
            AtomicInteger polls = new AtomicInteger();
            SaveLoadingView view = new SaveLoadingView("load_building_world", why, run, polls::incrementAndGet, null);
            try {
                view.resize(size[0], size[1]);
                String where = size[0] + "x" + size[1];
                view.render(1 / 60f);
                assertEquals(LanguageModLoader.getValue(StartRun.SETUP), view.panel().stepText(), where);
                assertInside(view.stage(), view.panel(), where);
                float setup = view.panel().fraction();

                run.day(31, 107, LocalDate.of(1965, 2, 1));
                view.render(1 / 60f);
                assertEquals(LanguageModLoader.getValue(StartRun.CLOSE_SEASON), view.panel().stepText(), where);
                assertEquals("Days: 31 of 107", view.panel().countText(), where);
                assertTrue(view.panel().fraction() > setup, where + ": the bar moved");
                assertInside(view.stage(), view.panel(), where);
                float days = view.panel().fraction();

                run.stage(StartRun.DESK);
                view.render(1 / 60f);
                assertEquals(LanguageModLoader.getValue(StartRun.DESK), view.panel().stepText(), where);
                assertEquals("", view.panel().countText(), where);
                assertTrue(view.panel().fraction() > days, where + ": the bar moved again");
                assertEquals(3, polls.get(), where + ": each frame polls the worker");
            } finally {
                view.dispose();
            }
        }
    }

    @Test
    void theRunAdvancesThroughNamedStages() {
        StartRun run = new StartRun();
        List<String> seen = new ArrayList<>();
        seen.add(run.currentKey());
        run.stage(StartRun.CLOSE_SEASON);
        run.day(0, 10, LocalDate.of(1888, 4, 1));
        seen.add(run.currentKey());
        float f0 = run.fraction();
        run.day(10, 10, LocalDate.of(1888, 4, 11));
        assertTrue(run.fraction() > f0);
        run.stage(StartRun.DESK);
        seen.add(run.currentKey());
        run.finish();
        assertEquals(List.of(StartRun.SETUP, StartRun.CLOSE_SEASON, StartRun.DESK), seen);
        assertEquals(1f, run.fraction());
        for (String key : seen) {
            assertTrue(!LanguageModLoader.getValue(key).isBlank() && !LanguageModLoader.getValue(key).contains("{"), key);
        }
    }

    private static void assertInside(Stage stage, LoadingPanel panel, String where) {
        stage.act(0f);
        Vector2 at = panel.localToStageCoordinates(new Vector2(0, 0));
        assertTrue(at.x >= -1f && at.y >= -1f && at.x + panel.getWidth() <= stage.getWidth() + 1f
                && at.y + panel.getHeight() <= stage.getHeight() + 1f, where + ": the panel at " + at);
    }
}
