package com.rndmodgames.components;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.kotcrab.vis.ui.widget.VisSelectBox;

/**
 * PT1-02: a select box that fits the width its cell gives it. The selected item ends with "..." when it is longer
 * (libGDX does that), and the open list is no wider than the room left to the right edge of the stage (never less
 * than the box itself), so a long country or town name never pushes anything off the screen.
 */
public class FitSelectBox<T> extends VisSelectBox<T> {

    private final Vector2 tmp = new Vector2();

    @Override
    protected SelectBox.SelectBoxScrollPane<T> newScrollPane() {
        return new SelectBox.SelectBoxScrollPane<T>(this) {
            @Override
            public float getPrefWidth() {
                return listWidth(super.getPrefWidth());
            }
        };
    }

    /** the open list's width: its own, at most the room to the stage's right edge, at least the box */
    float listWidth(float pref) {
        Stage stage = getStage();
        if (stage == null) {
            return pref;
        }
        float left = localToStageCoordinates(tmp.set(0, 0)).x;
        return Math.min(pref, Math.max(getWidth(), stage.getWidth() - left));
    }
}
