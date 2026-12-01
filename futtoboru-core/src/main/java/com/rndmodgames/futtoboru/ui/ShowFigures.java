package com.rndmodgames.futtoboru.ui;

/**
 * R-FUT-D19: words by default, figures beside them when the "Show figures" setting is on. Loaded from the
 * preferences at start-up ({@code PreferencesManager.getShowFigures}); the Settings toggle (DESK-01d) sets it.
 */
public final class ShowFigures {

    private static volatile boolean on;

    private ShowFigures() {
    }

    /** @return true when screens show the figure beside the word */
    public static boolean isOn() {
        return on;
    }

    public static void set(boolean show) {
        on = show;
    }
}
