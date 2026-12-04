package com.rndmodgames.futtoboru.screens;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.menu.GameScreenId;

/**
 * SCHED-TAGS (playtest 2026-12-03): the derby/cup badges on the Schedule, the Calendar and the Home next-match widget
 * build and draw with no error and without spilling past the panel, at 1280x720 and 2560x1440. The badge code path
 * (classify every fixture, lay a themed badge out when it is a derby or a cup tie) runs for the real autumn save as the
 * screens are built, so a broken badge would surface here even on a fresh window size.
 */
@Tag("slow")
class FixtureTagsLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };

    @Test
    void theTaggedScreensRenderSound() {
        for (int[] window : WINDOWS) {
            openScreen(window[0], window[1]);
            for (GameScreenId id : new GameScreenId[] { GameScreenId.HOME, GameScreenId.SCHEDULE,
                    GameScreenId.CALENDAR }) {
                open(id);
                assertSound(id + " at " + window[0] + "x" + window[1]);
            }
        }
    }
}
