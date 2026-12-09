package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input;
import com.rndmodgames.futtoboru.ui.UiScale;

/** D-11: the Esc menu of the watch screen: its rows, key hints, keys and where it sits (headless layout). */
class PauseMenuTest {

    @Test
    void mainPageIsResumeSkipSettingsWithKeyHints() {
        var rows = PauseMenu.rows(PauseMenu.Page.MAIN);
        assertEquals(3, rows.size());
        assertEquals(PauseMenu.RESUME, rows.get(0).id());
        assertEquals(PauseMenu.SKIP, rows.get(1).id());
        assertEquals(PauseMenu.SETTINGS, rows.get(2).id());
        for (var row : rows) {
            assertTrue(!row.hint().isEmpty(), row.id() + " shows its key");
            assertTrue(PauseMenu.buttonText("Word", row.hint()).endsWith("[" + row.hint() + "]"));
        }
        assertEquals("Word", PauseMenu.buttonText("Word", ""));
    }

    @Test
    void keysPressTheButtons() {
        assertEquals(PauseMenu.RESUME, PauseMenu.idForKey(PauseMenu.Page.MAIN, Input.Keys.ESCAPE));
        assertEquals(PauseMenu.RESUME, PauseMenu.idForKey(PauseMenu.Page.MAIN, Input.Keys.SPACE));
        assertEquals(PauseMenu.SKIP, PauseMenu.idForKey(PauseMenu.Page.MAIN, Input.Keys.ENTER));
        assertEquals(PauseMenu.SETTINGS, PauseMenu.idForKey(PauseMenu.Page.MAIN, Input.Keys.T));
        assertNull(PauseMenu.idForKey(PauseMenu.Page.MAIN, Input.Keys.Q));
        assertEquals(PauseMenu.BACK, PauseMenu.idForKey(PauseMenu.Page.SETTINGS, Input.Keys.ESCAPE));
        assertEquals(PauseMenu.NAMES, PauseMenu.idForKey(PauseMenu.Page.SETTINGS, Input.Keys.L));
        assertEquals(4.0, PauseMenu.speedOf(PauseMenu.idForKey(PauseMenu.Page.SETTINGS, Input.Keys.NUM_4)));
        assertEquals(0.0, PauseMenu.speedOf(PauseMenu.NAMES));
    }

    @Test
    void menuIsCentredOverThePitchInsideTheWindow() {
        int[][] windows = { { 1280, 720 }, { 2560, 1440 } };
        for (int[] w : windows) {
            float scale = UiScale.fitToWindow(2f, w[0], w[1]);
            float worldW = w[0] / scale;
            float worldH = w[1] / scale;
            float ticker = Math.min(worldW / 3f, 360f);
            float[] at = PauseMenu.position(worldW, worldH, ticker, 220f, 160f);
            assertTrue(at[0] >= 0 && at[0] + 220f <= worldW - ticker + 1f, "inside the pitch at " + w[0]);
            assertTrue(at[1] >= 0 && at[1] + 160f <= worldH + 1f, "inside the window at " + w[0]);
            assertEquals((worldW - ticker) / 2f, at[0] + 110f, 1f);
        }
        float[] tiny = PauseMenu.position(100f, 50f, 80f, 220f, 160f);
        assertEquals(0f, tiny[0], 0f);
        assertEquals(0f, tiny[1], 0f);
    }
}
