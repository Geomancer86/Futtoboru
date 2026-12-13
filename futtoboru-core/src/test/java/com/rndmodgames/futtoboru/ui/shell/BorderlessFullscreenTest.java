package com.rndmodgames.futtoboru.ui.shell;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * FULLSCREEN-2X: a first run on a display large enough for an exact 2x starts borderless at the display's size, a
 * smaller display keeps the window, and a window mode the player applied is never overridden.
 */
class BorderlessFullscreenTest {

    @Test
    void largeDisplaysFitAnExactDouble() {
        assertTrue(DisplayOptions.fitsExactDouble(2560, 1440));
        assertTrue(DisplayOptions.fitsExactDouble(3840, 2160));
        assertTrue(DisplayOptions.fitsExactDouble(3440, 1440));
        assertFalse(DisplayOptions.fitsExactDouble(1920, 1080));
        assertFalse(DisplayOptions.fitsExactDouble(2560, 1377));
        assertFalse(DisplayOptions.fitsExactDouble(2560, 1080));
    }

    @Test
    void borderlessAtTheDisplaySizeGivesAnExactDoubleAndTheMaximizedWindowDoesNot() {
        assertEquals(1f, UiScale.autoScale(1f, 1f, 2560, 1440)); // RES-01: 1440p at 100% keeps 1x
        assertEquals(2f, UiScale.autoScale(1f, 1f, 3840, 2160));
        // the problem: a maximized window on 2560x1440 loses the taskbar and falls back to 1x
        assertEquals(1f, UiScale.autoScale(1f, 1f, 2560, 1377));
        assertEquals(2f, UiScale.fitToWindow(2f, 2560, 1440));
    }

    @Test
    void aFirstRunOnALargeDisplayStartsBorderlessAndSavesIt() {
        assertTrue(DisplayOptions.startBorderless(null, null, 2560, 1440));
        assertTrue(DisplayOptions.startBorderless(null, null, 3840, 2160));
        // an old automatic "disabled" (written as a default, not chosen) does not count as a choice
        assertTrue(DisplayOptions.startBorderless("disabled", null, 2560, 1440));
        assertTrue(DisplayOptions.saveAutoPick(null, true));
        assertFalse(DisplayOptions.saveAutoPick("enabled", true));
        assertFalse(DisplayOptions.saveAutoPick(null, false));
    }

    @Test
    void aSmallDisplayStaysWindowed() {
        assertFalse(DisplayOptions.startBorderless(null, null, 1920, 1080));
        assertFalse(DisplayOptions.startBorderless("disabled", null, 1366, 768));
        assertFalse(DisplayOptions.startBorderless(null, null, 2560, 1377));
    }

    @Test
    void anExplicitChoiceIsRespected() {
        // the player went back to a window: a large display does not override it
        assertFalse(DisplayOptions.startBorderless("disabled", "enabled", 2560, 1440));
        assertFalse(DisplayOptions.startBorderless("disabled", "enabled", 3840, 2160));
        // the player picked borderless on a small display: kept
        assertTrue(DisplayOptions.startBorderless("enabled", "enabled", 1920, 1080));
        assertTrue(DisplayOptions.startBorderless("enabled", null, 1920, 1080));
    }

    @Test
    void applyBorderlessDropsTheFrameAndFillsTheDisplay() {
        RecordingGraphics graphics = new RecordingGraphics(2560, 1440, 2560, 1377);
        DisplayOptions.applyBorderless(graphics);
        assertEquals(Boolean.TRUE, graphics.undecorated);
        assertEquals(2560, graphics.windowW);
        assertEquals(1440, graphics.windowH);
    }

    @Test
    void applyBorderlessKeepsAWindowAlreadyAtTheDisplaySize() {
        RecordingGraphics graphics = new RecordingGraphics(2560, 1440, 2560, 1440);
        DisplayOptions.applyBorderless(graphics);
        assertEquals(Boolean.TRUE, graphics.undecorated);
        assertEquals(0, graphics.windowW, "no second resize at start");
    }

    @Test
    void applyBorderlessIsANoOpWithoutADisplay() {
        RecordingGraphics graphics = new RecordingGraphics(0, 0, 1280, 720);
        DisplayOptions.applyBorderless(graphics);
        assertEquals(null, graphics.undecorated);
        DisplayOptions.applyBorderless(null);
    }

    private static final class RecordingGraphics extends MockGraphics {
        private final Graphics.DisplayMode mode;
        private final int width;
        private final int height;
        Boolean undecorated;
        int windowW;
        int windowH;

        RecordingGraphics(int displayW, int displayH, int width, int height) {
            this.mode = displayW > 0 ? new Graphics.DisplayMode(displayW, displayH, 60, 32) { } : null;
            this.width = width;
            this.height = height;
        }

        @Override
        public Graphics.DisplayMode getDisplayMode() {
            return mode;
        }

        @Override
        public int getWidth() {
            return width;
        }

        @Override
        public int getHeight() {
            return height;
        }

        @Override
        public boolean isFullscreen() {
            return false;
        }

        @Override
        public void setUndecorated(boolean value) {
            undecorated = value;
        }

        @Override
        public boolean setWindowedMode(int w, int h) {
            windowW = w;
            windowH = h;
            return true;
        }
    }
}
