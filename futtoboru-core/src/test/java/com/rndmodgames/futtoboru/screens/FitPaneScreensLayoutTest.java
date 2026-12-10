package com.rndmodgames.futtoboru.screens;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * FIX-FITPANE (D31): the eight most used screens on the v0.6.1 autumn save, in the real game screen at 1280x720 (smoke), 1920x1080 and 2560x1440 (a
 * 1920x1080 window at 200%) and 1280x720: nothing past the window, nothing clipped by the content panel's fit pane or a
 * list pane (the harness's pane check), every button listens, no error. Every failing screen is listed in one failure.
 */
@Tag("slow")
class FitPaneScreensLayoutTest extends SaveScreenHarness {

    private static final int[][] FIT_SIZES = { { 1280, 720 }, { 1920, 1080 }, { 2560, 1440 } };
    private static final GameScreenId[] SCREENS = { GameScreenId.HOME, GameScreenId.MAIN_SQUAD, GameScreenId.SCHEDULE,
            GameScreenId.FINANCES, GameScreenId.CANDIDATES, GameScreenId.JOB_BOARD, GameScreenId.COMMITTEE,
            GameScreenId.TRAINING };

    @Test
    void theMostUsedScreensFitThePanel() {
        List<String> failures = new ArrayList<>();
        for (int[] size : FIT_SIZES) {
            String at = " at " + size[0] + "x" + size[1];
            for (GameScreenId id : SCREENS) {
                application.getSession().navigation().reset();
                openScreen(size[0], size[1]);
                try {
                    open(id);
                    assertSound(id + at);
                } catch (AssertionError e) {
                    failures.add(e.getMessage());
                }
            }
            application.getSession().navigation().reset();
            openScreen(size[0], size[1]);
            try {
                screen.menuManager.openTeamSheet();
                frame();
                assertSound("team sheet" + at);
            } catch (AssertionError e) {
                failures.add(e.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            throw new AssertionError(failures.size() + " screen(s) do not fit:\n" + String.join("\n", failures));
        }
    }
}
