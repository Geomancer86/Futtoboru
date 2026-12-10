package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.viewport.Viewport;

/**
 * The game's stage: the mouse wheel always scrolls the innermost scroll pane under the pointer that can scroll
 * (playtest 4 Dec, sitting 3, bug 2: "the scroll wheel stops working randomly").
 *
 * <p>Scroll panes took the wheel on mouse enter and gave it back on exit. Two ways that failed: (1) a screen rebuilt
 * its content under a still mouse (most clicks do), the pane holding the wheel left the stage, and no enter came until
 * the mouse moved out and in again; (2) a sideways table inside the page pane: enter/exit bubble up from every child,
 * so moving between rows handed the wheel to the outer pane, which had nothing to scroll. Here each wheel step picks its
 * pane fresh from what is under the pointer, so neither can happen.
 */
public class UiStage extends Stage {

    private final Vector2 tmp = new Vector2();

    public UiStage(Viewport viewport) {
        super(viewport);
    }

    /** LOAD-H3: a stage drawn with another stage's batch (not disposed with this one) */
    public UiStage(Viewport viewport, Batch batch) {
        super(viewport, batch);
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        if (Gdx.input != null) {
            tmp.set(Gdx.input.getX(), Gdx.input.getY());
            screenToStageCoordinates(tmp);
            routeWheel(this, hit(tmp.x, tmp.y, true));
        }
        return super.scrolled(amountX, amountY);
    }

    /**
     * Give the wheel to the innermost pane, from {@code under} up, that can scroll (down, or else sideways). If none
     * can, the innermost pane at all; with no pane under the pointer, leave the focus alone (a dialog's list, say).
     */
    static void routeWheel(Stage stage, Actor under) {
        ScrollPane first = null;
        for (Actor a = under; a != null; a = a.getParent()) {
            if (a instanceof ScrollPane pane) {
                if (first == null) {
                    first = pane;
                }
                if (canScroll(pane)) {
                    stage.setScrollFocus(pane);
                    return;
                }
            }
        }
        if (first != null) {
            stage.setScrollFocus(first);
        }
    }

    static boolean canScroll(ScrollPane pane) {
        return (pane.isScrollY() && pane.getMaxY() > 0) || (pane.isScrollX() && pane.getMaxX() > 0);
    }
}
