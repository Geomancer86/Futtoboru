package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.TrainingGrid;
import com.rndmodgames.futtoboru.engine.training.TrainingGrids;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.TrainingScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TR-2 (headless, D46): the week grid on the Training page at 1280x720 and 2560x1440: a morning and an afternoon a
 * day (or the match-day line), a pace each, the day's forecast and its why line, all inside the panel; then the
 * secretary sets a second session on a free afternoon and applies it to every week, and the club's grid holds it.
 */
@Tag("slow")
class TrainingGridLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };
    private static final float EDGE = 1f;

    private TrainingScreenTable page() {
        List<TrainingScreenTable> pages = visible(stage().getRoot(), TrainingScreenTable.class);
        if (pages.isEmpty()) {
            fail("the Training page table is not on the stage");
        }
        return pages.get(0);
    }

    private static float[] stageSpan(Actor a) {
        float left = a.localToStageCoordinates(new Vector2(0, 0)).x;
        float right = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
        return new float[] { left, right };
    }

    @Test
    void theGridShowsEveryDayItsForecastAndWhyAndFitsAtBothSizes() {
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            String where = size[0] + "x" + size[1];
            String shown = text(stage().getRoot());
            for (int d = 0; d < ClubTraining.DAYS; d++) {
                assertNotNull(find("gridWhy_" + d), where + ": the why line of day " + d);
                boolean cells = find("gridAm_" + d) != null && find("gridPm_" + d) != null
                        && find("gridAmPace_" + d) != null && find("gridPmPace_" + d) != null;
                assertTrue(cells || shown.contains(LanguageModLoader.getValue("training_grid_match_day")),
                        where + ": day " + d + " has its two cells or is a match day");
            }
            assertTrue(shown.contains(LanguageModLoader.getValue("training_grid_am")), where);
            assertNotNull(find("gridEveryWeek"), where);
            assertNotNull(find("gridThisWeek"), where);
            TrainingScreenTable page = page();
            float[] area = stageSpan(page);
            List<String> offenders = new ArrayList<>();
            for (Actor a : visible(page, Actor.class)) {
                if (a == page || a.getWidth() <= 0 || a.getHeight() <= 0) {
                    continue;
                }
                float[] span = stageSpan(a);
                if (span[0] < area[0] - EDGE || span[1] > area[1] + EDGE) {
                    offenders.add(describe(a) + " spans " + Math.round(span[0]) + ".." + Math.round(span[1])
                            + " outside " + Math.round(area[0]) + ".." + Math.round(area[1]));
                }
            }
            if (!offenders.isEmpty()) {
                fail(where + ": the grid spills past its panel:\n  " + String.join("\n  ", offenders));
            }
            assertSound("grid at " + where);
        }
    }

    @Test
    void anAfternoonSetAndAppliedToEveryWeekIsTheClubsGrid() {
        Club mine = game.getCurrentClub();
        openScreen(BOTH[0][0], BOTH[0][1]);
        open(GameScreenId.TRAINING);
        int day = -1;
        for (int d = 0; d < ClubTraining.DAYS && day < 0; d++) {
            VisSelectBox<String> pm = find("gridPm_" + d);
            if (pm != null && !pm.isDisabled() && pm.getSelectedIndex() == 0) {
                day = d;
            }
        }
        assertTrue(day >= 0, "a free afternoon to fill");
        VisSelectBox<String> pm = find("gridPm_" + day);
        int walking = -1;
        String label = LanguageModLoader.getValue("training_activity_walking");
        for (int i = 0; i < pm.getItems().size; i++) {
            if (pm.getItems().get(i).equals(label)) {
                walking = i;
            }
        }
        assertTrue(walking > 0, "the afternoon offers a walk");
        pm.setSelectedIndex(walking);
        frame();
        assertTrue(text(stage().getRoot()).contains(LanguageModLoader.getValue("training_grid_unsaved")),
                "the change waits to be set");
        assertNull(mine.getTraining() == null ? null : mine.getTraining().getGrid(), "nothing set yet");
        pressAndFrame(find("gridEveryWeek"));
        TrainingGrid grid = mine.getTraining().getGrid();
        assertNotNull(grid, "the standing grid");
        assertEquals("walking", grid.pm(day), "the afternoon walk, every week");
        assertTrue(mine.getTraining().isChosen(), "the club's own week");
        VisSelectBox<String> after = find("gridPm_" + day);
        assertEquals(walking, after.getSelectedIndex(), "the page shows it");
        assertEquals("walking", TrainingGrids.standing(mine, game.getGameDate().getYear(),
                TrainingRules.of(application.getSession().database())).pm(day));
        assertTrue(text(stage().getRoot()).contains(LanguageModLoader.getValue("training_grid_why_pm_runs"))
                || text(stage().getRoot()).contains(LanguageModLoader.getValue("training_grid_why_eve")),
                "the why line names the second session");
        assertSound("grid applied");
    }
}
