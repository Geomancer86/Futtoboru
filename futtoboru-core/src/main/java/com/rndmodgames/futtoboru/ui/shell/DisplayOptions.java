package com.rndmodgames.futtoboru.ui.shell;

import java.util.List;

import com.badlogic.gdx.Graphics;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * SET-QOL (MP-02): VSync and the frame limit of the Display tab. The desktop launcher reads the saved values before
 * the window opens; Settings applies them live through {@link #apply}. Pure logic apart from {@code apply}.
 */
public final class DisplayOptions {

    /** the frame limits offered, in frames per second; 0 is unlimited */
    public static final List<String> FRAME_LIMITS = List.of("30", "60", "120", "0");
    /** unlimited: VSync (on by default) still holds the game to the monitor's refresh rate */
    public static final String DEFAULT_FRAME_LIMIT = "0";
    public static final boolean DEFAULT_VSYNC = true;

    private DisplayOptions() {
    }

    /** a saved frame limit: one of {@link #FRAME_LIMITS}, the default when null or unknown */
    public static String frameLimit(String saved) {
        String s = saved == null ? null : saved.trim();
        return s != null && FRAME_LIMITS.contains(s) ? s : DEFAULT_FRAME_LIMIT;
    }

    /** a saved VSync switch ("enabled" / "disabled", or "true" / "false"); on when null or unknown */
    public static boolean vsync(String saved) {
        if (saved == null) {
            return DEFAULT_VSYNC;
        }
        String s = saved.trim();
        return !("disabled".equalsIgnoreCase(s) || "false".equalsIgnoreCase(s));
    }

    /**
     * @return the foreground frame rate to ask for: the limit when one is set; unlimited with VSync on is the
     *         monitor's refresh rate (as before SET-QOL); 0 (no sleep) when both are off
     */
    public static int foregroundFps(String frameLimit, boolean vsync, int refreshRate) {
        int limit = Integer.parseInt(frameLimit(frameLimit));
        if (limit > 0) {
            return limit;
        }
        return vsync && refreshRate > 0 ? refreshRate : 0;
    }

    // ------------------------------------------------------------------ FULLSCREEN-2X: borderless on large displays

    /** the smallest display that gives the interface an exact 2x (twice the 1280x720 design size, D18) */
    public static final int EXACT_DOUBLE_WIDTH = 2 * UiScale.MIN_LOGICAL_WIDTH;
    public static final int EXACT_DOUBLE_HEIGHT = 2 * UiScale.MIN_LOGICAL_HEIGHT;

    /**
     * @return true when a borderless window at the display's size keeps the 1280x720 design pixels at 2x
     *         (2560x1440, 3840x2160); a maximized window there loses the taskbar's height and falls back to 1x
     */
    public static boolean fitsExactDouble(int displayWidth, int displayHeight) {
        return displayWidth >= EXACT_DOUBLE_WIDTH && displayHeight >= EXACT_DOUBLE_HEIGHT;
    }

    /**
     * The window mode to open with. A saved "enabled" (the player's, or an earlier run's own pick) is borderless; a
     * mode the player applied in Settings ({@code chosen}) is never overridden; otherwise a display large enough for
     * an exact 2x starts borderless and a smaller one keeps the window.
     *
     * @param savedFullscreen the saved fullscreen preference ("enabled" / "disabled" / null)
     * @param chosen          the saved "the player chose the window mode" marker ("enabled" or null)
     */
    public static boolean startBorderless(String savedFullscreen, String chosen, int displayWidth, int displayHeight) {
        if ("enabled".equals(savedFullscreen)) {
            return true;
        }
        if ("enabled".equals(chosen)) {
            return false;
        }
        return fitsExactDouble(displayWidth, displayHeight);
    }

    /** @return true when the first-run pick must be saved (borderless picked, not yet saved) */
    public static boolean saveAutoPick(String savedFullscreen, boolean borderless) {
        return borderless && !"enabled".equals(savedFullscreen);
    }

    /**
     * Borderless fullscreen in use now: an undecorated window at the display's size (the window is centred, so it
     * lands on the monitor's corner). No-op without graphics or a display mode (headless).
     */
    public static void applyBorderless(Graphics graphics) {
        if (graphics == null) {
            return;
        }
        Graphics.DisplayMode mode;
        try {
            mode = graphics.getDisplayMode();
        } catch (RuntimeException e) {
            mode = null;
        }
        if (mode == null || mode.width <= 0 || mode.height <= 0) {
            return;
        }
        boolean wasFullscreen = graphics.isFullscreen();
        graphics.setUndecorated(true);
        if (wasFullscreen || graphics.getWidth() != mode.width || graphics.getHeight() != mode.height) {
            graphics.setWindowedMode(mode.width, mode.height);
        }
    }

    /** puts VSync and the frame limit in use at once (no-op without graphics) */
    public static void apply(Graphics graphics, boolean vsync, String frameLimit) {
        if (graphics == null) {
            return;
        }
        int refresh = 0;
        try {
            refresh = graphics.getDisplayMode() != null ? graphics.getDisplayMode().refreshRate : 0;
        } catch (RuntimeException e) {
            refresh = 0; // headless or no monitor: unlimited stays unlimited
        }
        graphics.setVSync(vsync);
        graphics.setForegroundFPS(foregroundFps(frameLimit, vsync, refresh));
    }
}
