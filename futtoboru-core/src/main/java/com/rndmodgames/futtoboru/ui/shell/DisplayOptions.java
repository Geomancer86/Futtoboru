package com.rndmodgames.futtoboru.ui.shell;

import java.util.List;

import com.badlogic.gdx.Graphics;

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
