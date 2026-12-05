package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * QOL2-U4: the Schedule and the Calendar are one Fixtures screen. In the month view no label leaves its day cell and
 * the whole month (a six-week one too) sits inside the panel without scrolling; the old CALENDAR id opens the same
 * screen; the List view builds. At 1280x720 and 2560x1440.
 */
@Tag("slow")
class FixturesMergedLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };
    private static final String GRID = "fixtures.month.grid";
    private static final float EDGE = 2f;

    @Test
    void theMonthFitsAndNoLabelLeavesItsCell() {
        for (int[] window : WINDOWS) {
            openScreen(window[0], window[1]);
            open(GameScreenId.SCHEDULE);
            // December 1888 is a six-week month (it starts on a Saturday): the worst case for the height
            for (int i = 0; i < 2; i++) {
                pressAndFrame(button("calendar_next"));
            }
            String where = "month view at " + window[0] + "x" + window[1];
            assertMonthFits(where);
            assertSound(where);
            pressAndFrame(button("cal4_view_list"));
            assertSound("list view at " + window[0] + "x" + window[1]);
            assertNotNull(button("cal4_view_month"), "the way back to the month");
        }
    }

    @Test
    void theOldCalendarIdOpensFixtures() {
        openScreen(1280, 720);
        screen.menuManager.setActiveMainScreen(GameScreenId.CALENDAR);
        frame();
        assertEquals(GameScreenId.SCHEDULE, current());
        assertNotNull(button("cal4_view_list"), "the Month / List toggle is on it");
    }

    private void assertMonthFits(String where) {
        Actor grid = find(GRID);
        assertNotNull(grid, where + ": the month grid");
        ScrollPane pane = null;
        for (Actor a = grid; a != null; a = a.getParent()) {
            if (a instanceof ScrollPane) {
                pane = (ScrollPane) a;
                break;
            }
        }
        assertNotNull(pane, where + ": the grid is in the screen's scroll");
        float top = grid.localToStageCoordinates(new Vector2(0, grid.getHeight())).y;
        float bottom = grid.localToStageCoordinates(new Vector2(0, 0)).y;
        float paneBottom = pane.localToStageCoordinates(new Vector2(0, 0)).y;
        float paneTop = pane.localToStageCoordinates(new Vector2(0, pane.getHeight())).y;
        assertTrue(bottom >= paneBottom - EDGE && top <= paneTop + EDGE, where + ": the month grid " + Math.round(bottom)
                + ".." + Math.round(top) + " must sit inside the panel " + Math.round(paneBottom) + ".."
                + Math.round(paneTop));

        List<String> findings = new ArrayList<>();
        for (Label label : SaveScreenHarness.visible(grid, Label.class)) {
            if (label.getWidth() <= 0) {
                continue;
            }
            Actor cell = label;
            while (cell.getParent() != null && cell.getParent() != grid) {
                cell = cell.getParent();
            }
            if (cell == label) {
                continue; // a weekday name: the grid's own child
            }
            float l = label.localToStageCoordinates(new Vector2(0, 0)).x;
            float r = label.localToStageCoordinates(new Vector2(label.getWidth(), 0)).x;
            float b = label.localToStageCoordinates(new Vector2(0, 0)).y;
            float t = label.localToStageCoordinates(new Vector2(0, label.getHeight())).y;
            float cl = cell.localToStageCoordinates(new Vector2(0, 0)).x;
            float cr = cell.localToStageCoordinates(new Vector2(cell.getWidth(), 0)).x;
            float cb = cell.localToStageCoordinates(new Vector2(0, 0)).y;
            float ct = cell.localToStageCoordinates(new Vector2(0, cell.getHeight())).y;
            if (l < cl - EDGE || r > cr + EDGE || b < cb - EDGE || t > ct + EDGE) {
                findings.add("'" + label.getText() + "' " + Math.round(l) + ".." + Math.round(r) + " x "
                        + Math.round(b) + ".." + Math.round(t) + " outside its cell " + Math.round(cl) + ".."
                        + Math.round(cr) + " x " + Math.round(cb) + ".." + Math.round(ct));
            }
        }
        assertTrue(findings.isEmpty(), where + ": labels outside their cell:\n  " + String.join("\n  ", findings));
    }
}
