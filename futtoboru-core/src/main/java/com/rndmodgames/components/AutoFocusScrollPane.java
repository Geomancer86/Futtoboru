package com.rndmodgames.components;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;

/**
 * Auto Focus Scroll Pane v1
 *
 *  - Automatically lets the user scroll a panel without the need to click on it first
 *
 * Source: https://stackoverflow.com/questions/63432420/how-to-make-a-libgdx-scrollpane-scroll-without-clicking-on-it-first
 *
 * @author https://stackoverflow.com/users/5288316/nicolas
 *
 */
public class AutoFocusScrollPane extends VisScrollPane {

    public AutoFocusScrollPane(VisTable table) {

        super(table);
        addFocusListener();
    }

    /** Any content, an explicit style (the vertical helper in {@code ui.UiScroll}; also lets tests build one without VisUI). */
    public AutoFocusScrollPane(Actor content, ScrollPaneStyle style) {

        super(content, style);
        addFocusListener();
    }

    private void addFocusListener() {

        addListener(new InputListener() {

            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                takeScrollFocus(getStage(), AutoFocusScrollPane.this);
            }

            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                releaseScrollFocus(getStage(), AutoFocusScrollPane.this);
            }
        });
    }

    /**
     * The mouse entered the pane. A pane already taken off the screen (the screen changed under the mouse) has no
     * stage: nothing to do (the producer's crash, 2026-11-28: a Home card button, then the mouse moved).
     */
    public static void takeScrollFocus(Stage stage, Actor pane) {
        if (stage != null) {
            stage.setScrollFocus(pane);
        }
    }

    /** The mouse left the pane: give the scroll focus back only if this pane still has it. */
    public static void releaseScrollFocus(Stage stage, Actor pane) {
        if (stage != null && stage.getScrollFocus() == pane) {
            stage.setScrollFocus(null);
        }
    }
}
