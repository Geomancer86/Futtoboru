package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * UI-SCHED (playtest 2026-12-03): the Schedule and the Calendar screens are built from one shared layout
 * ({@code MonthView.page}) and must fit the panel with nothing running off the side, at 1280x720 and 2560x1440.
 *
 * <p>The screen checks of {@link SaveScreenHarness#assertFits} skip actors inside a scroll pane, so content clipped
 * sideways inside the one vertical scroll (the colour legend used to be a single ever-widening row) slipped through.
 * This test looks inside the scroll: every label must stay within its pane's left and right edges.
 */
@Tag("slow")
class ScheduleCalendarLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };
    private static final float EDGE = 2f;

    @Test
    void theScheduleAndCalendarFitThePanelAtBothSizes() {
        for (int[] window : WINDOWS) {
            openScreen(window[0], window[1]);
            for (GameScreenId id : new GameScreenId[] { GameScreenId.SCHEDULE, GameScreenId.CALENDAR }) {
                open(id);
                String where = id + " at " + window[0] + "x" + window[1];
                assertScrolledContentFits(where);
                assertSound(where); // fits (outside the scroll), buttons listen, no Log.error
            }
        }
    }

    /** every visible label inside a scroll pane stays within that pane's left and right edges (no sideways overflow) */
    private void assertScrolledContentFits(String where) {
        List<String> findings = new ArrayList<>();
        for (ScrollPane pane : SaveScreenHarness.visible(stage().getRoot(), ScrollPane.class)) {
            float paneLeft = pane.localToStageCoordinates(new Vector2(0, 0)).x;
            float paneRight = pane.localToStageCoordinates(new Vector2(pane.getWidth(), 0)).x;
            for (Label label : SaveScreenHarness.visible(pane, Label.class)) {
                if (label.getWidth() <= 0) {
                    continue;
                }
                float left = label.localToStageCoordinates(new Vector2(0, 0)).x;
                float right = label.localToStageCoordinates(new Vector2(label.getWidth(), 0)).x;
                if (left < paneLeft - EDGE || right > paneRight + EDGE) {
                    findings.add("label '" + label.getText() + "' spans " + Math.round(left) + ".." + Math.round(right)
                            + " of the pane " + Math.round(paneLeft) + ".." + Math.round(paneRight));
                }
            }
        }
        assertTrue(findings.isEmpty(), where + ": content past the panel:\n  " + String.join("\n  ", findings));
    }
}
