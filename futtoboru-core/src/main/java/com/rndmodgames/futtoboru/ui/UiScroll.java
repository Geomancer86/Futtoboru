package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.components.AutoFocusScrollPane;

/**
 * PT-A02: one scroll per screen, vertical only at 1280x720. The pane for a screen's content: no horizontal bar,
 * takes the wheel on hover and gives it back on exit (null-safe, see {@link AutoFocusScrollPane}), and the wheel
 * stops here: an outer pane never moves with it, so the page does not go diagonal (PT-E02). U-21: the game screen's
 * panel no longer scrolls at all ({@code UiScale.newFitPane}); a wide data table scrolls sideways inside itself
 * ({@link #both}).
 */
public final class UiScroll {

    private UiScroll() {
    }

    public static AutoFocusScrollPane vertical(Actor content) {
        return configure(new AutoFocusScrollPane(content, VisUI.getSkin().get(ScrollPaneStyle.class)));
    }

    /** the same with a given style (tests build it without a loaded skin) */
    public static AutoFocusScrollPane vertical(Actor content, ScrollPaneStyle style) {
        return configure(new AutoFocusScrollPane(content, style));
    }

    /** U-21: a wide data table (the squad): its own sideways bar as well, the wheel still scrolls down */
    public static AutoFocusScrollPane both(Actor content) {
        return wide(configure(new AutoFocusScrollPane(content, VisUI.getSkin().get(ScrollPaneStyle.class))));
    }

    /** the same with a given style (tests build it without a loaded skin) */
    public static AutoFocusScrollPane both(Actor content, ScrollPaneStyle style) {
        return wide(configure(new AutoFocusScrollPane(content, style)));
    }

    private static AutoFocusScrollPane wide(AutoFocusScrollPane pane) {
        pane.setScrollingDisabled(false, false);
        return pane;
    }

    private static AutoFocusScrollPane configure(AutoFocusScrollPane pane) {
        pane.setFadeScrollBars(false);
        pane.setScrollingDisabled(true, false);
        pane.setOverscroll(false, false);
        pane.setFlickScroll(false);
        pane.addListener(new InputListener() {
            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                event.stop(); // an outer pane must not take the same wheel step
                return false;
            }
        });
        return pane;
    }
}
