package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.kotcrab.vis.ui.widget.VisScrollPane;

/**
 * U-03a / D18: one UI scale for every {@link Stage}. The scale is applied with
 * {@link ScreenViewport#setUnitsPerPixel(float)}, so skin, fonts, theme pads and hit-testing grow together and the
 * layout keeps working in "design pixels" (1280x720 at 1x).
 *
 * <p>Only integer steps (1x, 2x): the skin atlas is filtered {@code Nearest}, so 1.25x or 1.5x would blur or shimmer.
 * {@link #AUTO} (the default) follows the monitor's OS content scale rounded to 1 or 2 (Windows 200% gives 2x), else
 * 2x when the window still leaves {@value #MIN_LOGICAL_WIDTH}x{@value #MIN_LOGICAL_HEIGHT} logical pixels.
 *
 * <p>PT1-03: whatever the setting (Auto or a fixed 2x), the scale in use never leaves fewer than the 1280x720 design
 * pixels the screens are laid out for: a maximized 2560x1377 window (2560x1440 monitor, taskbar) or a 1280x720 window
 * on a 200% monitor gets 1x, else the game screen ran past the bottom and right edges.
 *
 * <p>Every screen builds its stage with {@code new Stage(UiScale.newViewport())} and calls
 * {@link #updateStageViewport(Stage, int, int)} from {@code resize}. Content that may not fit at 2x goes in
 * {@link #addOverflowScroll(Stage, Actor)} (or one of the overflow scroll panes) instead of {@code setFillParent}.
 */
public final class UiScale {

    /** stored setting meaning "follow the monitor and the window" (the default) */
    public static final float AUTO = 0f;

    /** the fixed steps offered in Settings next to Auto */
    public static final float[] PRESET_SCALES = {1f, 2f};

    /** D18: smallest supported window, in window pixels */
    public static final int MIN_WIDTH = 1280;
    public static final int MIN_HEIGHT = 720;
    public static final String DEFAULT_RESOLUTION = MIN_WIDTH + "x" + MIN_HEIGHT;

    /** PT1-03: a scale is used only when the window keeps this logical size (the 1280x720 design size, D18) */
    public static final int MIN_LOGICAL_WIDTH = MIN_WIDTH;
    public static final int MIN_LOGICAL_HEIGHT = MIN_HEIGHT;

    /** RES-01: the logical size the screens are designed for (1080p at 1x, 4K at 2x) */
    public static final int TARGET_LOGICAL_WIDTH = 1920;
    public static final int TARGET_LOGICAL_HEIGHT = 1080;

    /** RES-01: from this logical width a list shows the extra columns it has room for (1280 collapses back) */
    public static final int WIDE_LOGICAL_WIDTH = 1600;

    /** the saved setting: {@link #AUTO} or one of {@link #PRESET_SCALES} */
    private static float setting = AUTO;

    /** the monitor's OS content scale (2.0 at Windows 200%), set by the desktop launcher; 1 when unknown */
    private static float systemScale = 1f;

    private UiScale() {
    }

    public static boolean isAuto(float stored) {
        return stored <= 0f;
    }

    /** the saved setting: {@link #AUTO} or a fixed step */
    public static float getSetting() {
        return setting;
    }

    /** sets the setting; anything that is not Auto snaps to the nearest integer step */
    public static void setSetting(float stored) {
        setting = normalize(stored);
    }

    /** {@link #AUTO} for Auto (zero, negative, unparsable), else the nearest step of {@link #PRESET_SCALES} */
    public static float normalize(float stored) {
        if (isAuto(stored) || Float.isNaN(stored)) {
            return AUTO;
        }
        return stored >= 1.5f ? 2f : 1f;
    }

    public static float getSystemScale() {
        return systemScale;
    }

    public static void setSystemScale(float scale) {
        systemScale = scale > 0f && !Float.isNaN(scale) ? scale : 1f;
    }

    /**
     * the scale in use now: the fixed step, or what Auto picks for this monitor and window; never more than the
     * window can hold at {@value #MIN_LOGICAL_WIDTH}x{@value #MIN_LOGICAL_HEIGHT} logical pixels (PT1-03)
     */
    public static float currentScale() {
        if (!isAuto(setting)) {
            if (Gdx.graphics == null) {
                return setting;
            }
            return fitToWindow(setting, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        }
        return currentAutoScale();
    }

    /**
     * PT1-03: {@code scale}, lowered to the largest integer step that still leaves the window
     * {@value #MIN_LOGICAL_WIDTH}x{@value #MIN_LOGICAL_HEIGHT} logical pixels (never below 1x); unchanged without a
     * window size (0 when minimized).
     */
    public static float fitToWindow(float scale, int width, int height) {
        if (width <= 0 || height <= 0) {
            return scale;
        }
        float fitting = Math.max(1f, Math.min(width / MIN_LOGICAL_WIDTH, height / MIN_LOGICAL_HEIGHT));
        return Math.min(scale, fitting);
    }

    /** RES-01: the window's width in design pixels at the scale in use (the design floor without a window) */
    public static int logicalWidth() {
        if (Gdx.graphics == null || Gdx.graphics.getWidth() <= 0) {
            return MIN_LOGICAL_WIDTH;
        }
        return Math.round(Gdx.graphics.getWidth() / currentScale());
    }

    /** RES-01: true when the window leaves {@value #WIDE_LOGICAL_WIDTH} design pixels or more: lists add their wide columns */
    public static boolean isWide() {
        return logicalWidth() >= WIDE_LOGICAL_WIDTH;
    }

    /** what Auto picks for this monitor and window right now (1 without a window, e.g. headless tests) */
    public static float currentAutoScale() {
        if (Gdx.graphics == null || Gdx.graphics.getWidth() <= 0 || Gdx.graphics.getHeight() <= 0) {
            return 1f;
        }
        float backBufferScale = Gdx.graphics.getBackBufferWidth() / (float) Gdx.graphics.getWidth();
        return autoScale(systemScale, backBufferScale, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    /**
     * Auto: the monitor's OS scale rounded to 1 or 2 (a 2880x1800 laptop at Windows 200% gives 2x); on a 100% monitor
     * 2x only when the window is 3840x2160 or more (RES-01: 1080p and 1440p keep 1x). A monitor scale of 2 or more gives 2x when the window keeps {@value #MIN_LOGICAL_WIDTH}x
     * {@value #MIN_LOGICAL_HEIGHT} logical pixels at 2x, else 1x (PT1-03: {@link #fitToWindow}).
     *
     * @param systemScale     the monitor's OS content scale (1 = 100%)
     * @param backBufferScale back-buffer pixels per window unit: 2 on macOS Retina, where the OS already scales the
     *                        window and the OS scale must not be applied twice; 1 on Windows and Linux
     * @param width           window width in window units (what {@code resize} gets)
     * @param height          window height in window units
     */
    public static float autoScale(float systemScale, float backBufferScale, int width, int height) {
        float notYetApplied = systemScale / Math.max(1f, backBufferScale);
        if (Math.round(notYetApplied) >= 2) {
            return fitToWindow(2f, width, height);
        }
        // RES-01: on a 100% monitor 2x only when it still leaves the 1920x1080 target (a 4K window), so a 2560x1440 monitor
        // at 100% keeps 1x (2560x1440 logical) instead of a 1280x720 layout
        return width / 2 >= TARGET_LOGICAL_WIDTH && height / 2 >= TARGET_LOGICAL_HEIGHT ? 2f : 1f;
    }

    /** a {@link ScreenViewport} at the current scale; use for every UI stage */
    public static ScreenViewport newViewport() {
        ScreenViewport viewport = new ScreenViewport();
        apply(viewport);
        return viewport;
    }

    public static void apply(ScreenViewport viewport) {
        viewport.setUnitsPerPixel(1f / currentScale());
    }

    /** call from {@code Screen.resize}: re-reads the scale (Auto depends on the window) and updates the viewport */
    public static void updateStageViewport(Stage stage, int width, int height) {
        Viewport viewport = stage.getViewport();
        if (viewport instanceof ScreenViewport) {
            apply((ScreenViewport) viewport);
        }
        viewport.update(width, height, true);
    }

    /**
     * A scroll pane that scrolls only when its content is larger than the (scaled) window, both ways. It never uses
     * {@code setScale}, so it is safe with the viewport zoom. The content must not use {@code setFillParent(true)}:
     * the pane gives it at least its own size, so the content still fills and aligns as before when it fits.
     */
    public static VisScrollPane newOverflowScrollPane(Actor content) {
        VisScrollPane scroll = new OverflowScrollPane(content);
        scroll.setFadeScrollBars(false);
        scroll.setOverscroll(false, false);
        scroll.setFlickScroll(false);
        return scroll;
    }

    /**
     * FIX-SETTINGS-960: the overflow pane's vertical bar takes its width from the viewport, so content that is exactly
     * as wide as the pane (a fixed-width window, {@code add(x).width(960)} in a 960 stage) became 8 px wider than the
     * viewport the moment the bar appeared and the whole screen scrolled sideways. The pane now lets a fixed top-level
     * cell shrink ({@link UiFit#relax}) and, when the content's minimum width fits beside the bar, lays it out at the
     * viewport width instead of scrolling sideways. Content that really is wider still scrolls.
     */
    static final class OverflowScrollPane extends VisScrollPane {
        private boolean userDisabledX;
        private boolean userDisabledY;
        private boolean autoDisabledX;

        OverflowScrollPane(Actor content) {
            super(content);
        }

        @Override
        public void setScrollingDisabled(boolean x, boolean y) {
            userDisabledX = x;
            userDisabledY = y;
            super.setScrollingDisabled(x || autoDisabledX, y);
        }

        @Override
        public void layout() {
            Actor content = getActor();
            if (!userDisabledX && content instanceof com.badlogic.gdx.scenes.scene2d.ui.Table table) {
                float bg = getStyle() != null && getStyle().background != null
                        ? getStyle().background.getLeftWidth() + getStyle().background.getRightWidth() : 0f;
                float bar = getScrollBarWidth();
                float usable = getWidth() - bg - bar;
                // a fixed-width cell that fits the pane but not the pane less its bar gives up just the bar's width
                for (com.badlogic.gdx.scenes.scene2d.ui.Cell<?> cell : table.getCells()) {
                    com.badlogic.gdx.scenes.scene2d.ui.Value min = cell.getMinWidthValue();
                    com.badlogic.gdx.scenes.scene2d.ui.Value pref = cell.getPrefWidthValue();
                    if (min instanceof com.badlogic.gdx.scenes.scene2d.ui.Value.Fixed
                            && pref instanceof com.badlogic.gdx.scenes.scene2d.ui.Value.Fixed) {
                        float w = pref.get(null) + cell.getPadLeft() + cell.getPadRight();
                        if (w > usable && w <= getWidth() - bg + 0.01f && min.get(null) >= pref.get(null)) {
                            cell.minWidth(Math.max(0f, pref.get(null) - (w - usable)));
                            table.invalidate();
                        }
                    }
                }
                boolean fits = table.getMinWidth() <= usable + 0.01f;
                if (fits != autoDisabledX) {
                    autoDisabledX = fits;
                    super.setScrollingDisabled(userDisabledX || autoDisabledX, userDisabledY);
                }
            }
            super.layout();
        }
    }

    /**
     * U-21: the game screen's content panel. The content gets exactly the panel's size, never more: nothing scrolls
     * sideways at 1280x720 (PT-A02); a screen that is taller scrolls inside itself ({@link UiScroll}), a wide data table
     * (the squad) scrolls sideways inside itself ({@link UiScroll#both}). What is still too wide is clipped by the pane.
     */
    public static VisScrollPane newFitPane(Actor content) {
        VisScrollPane pane = newOverflowScrollPane(content);
        fit(pane);
        return pane;
    }

    /** makes {@code pane} a fit pane (see {@link #newFitPane(Actor)}): both directions off */
    public static void fit(ScrollPane pane) {
        pane.setScrollingDisabled(true, true);
    }

    /** the screen root: {@code content} fills the stage and scrolls when it does not fit (instead of fill-parent) */
    public static VisScrollPane addOverflowScroll(Stage stage, Actor content) {
        VisScrollPane scroll = newOverflowScrollPane(content);
        scroll.setFillParent(true);
        stage.addActor(scroll);
        return scroll;
    }

    /** "100%", "200%" */
    public static String formatPercent(float scale) {
        return Math.round(scale * 100f) + "%";
    }

    /**
     * A saved "WIDTHxHEIGHT" as a window size of at least {@value #MIN_WIDTH}x{@value #MIN_HEIGHT} (D18); a missing,
     * malformed or smaller value (an old "640x480") gives the default 1280x720.
     */
    public static int[] windowSize(String resolution) {
        if (resolution != null) {
            String[] parts = resolution.trim().toLowerCase().split("x");
            if (parts.length == 2) {
                try {
                    int width = Integer.parseInt(parts[0].trim());
                    int height = Integer.parseInt(parts[1].trim());
                    if (width >= MIN_WIDTH && height >= MIN_HEIGHT) {
                        return new int[] {width, height};
                    }
                } catch (NumberFormatException malformed) {
                    // the default below
                }
            }
        }
        return new int[] {MIN_WIDTH, MIN_HEIGHT};
    }

    /** {@link #windowSize(String)} as "WIDTHxHEIGHT" */
    public static String sanitizeResolution(String resolution) {
        int[] size = windowSize(resolution);
        return size[0] + "x" + size[1];
    }
}
