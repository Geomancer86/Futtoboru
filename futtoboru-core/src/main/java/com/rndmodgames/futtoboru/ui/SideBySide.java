package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.kotcrab.vis.ui.widget.VisTable;

/**
 * FIX-FITPANE (D31): two columns that sit side by side when the panel is wide enough and stack, the second under the
 * first, when it is not (a 1920x1080 window at 200% gives a 960x540 stage, whose content panel is ~650 wide).
 *
 * <p>The game's content panel is a fit pane ({@code UiScale.newFitPane}): it gives a screen exactly its own width and
 * clips whatever is wider. A screen of two fixed columns (the month and the friendly form, the eleven and the tactics)
 * pinned its minimum width to the sum of both and was cut off at 960x540. This table asks only for the wider column's
 * minimum, and lays the two out side by side whenever their minimums and the gap fit the width it is given.
 */
public class SideBySide extends VisTable {

    private final Actor first;
    private final Actor second;
    private final float gap;
    private final float secondWidth;
    private final boolean growFirst;
    /** null until the first layout */
    private Boolean stacked;

    /**
     * @param first       the left (or top) column
     * @param second      the right (or bottom) column
     * @param gap         the space between them
     * @param secondWidth the right column's fixed width side by side (0: its own preferred width)
     * @param growFirst   side by side, the left column takes the width left over
     */
    public SideBySide(Actor first, Actor second, float gap, float secondWidth, boolean growFirst) {
        this.first = first;
        this.second = second;
        this.gap = gap;
        this.secondWidth = secondWidth;
        this.growFirst = growFirst;
        top().left();
        arrange(false);
    }

    /** true while the second column sits under the first */
    public boolean isStacked() {
        return Boolean.TRUE.equals(stacked);
    }

    private void arrange(boolean stack) {
        if (stacked != null && stacked == stack) {
            return;
        }
        stacked = stack;
        clearChildren();
        Cell<Actor> a = add(first).top().left();
        if (stack) {
            a.growX();
            row();
            Cell<Actor> b = add(second).top().left().growX().padTop(gap);
            if (secondWidth > 0) {
                b.maxWidth(rightWidth);
            }
        } else {
            if (growFirst) {
                a.grow();
            }
            Cell<Actor> b = add(second).top().left().padLeft(gap);
            if (secondWidth > 0) {
                b.width(rightWidth);
            }
        }
    }

    /** the right column's width side by side, read at each layout (its content may grow after it is added) */
    private final Value rightWidth = new Value() {
        @Override
        public float get(Actor context) {
            return Math.max(secondWidth, minOf(second));
        }
    };

    /** the width both need side by side */
    public float sideBySideWidth() {
        float right = secondWidth > 0 ? rightWidth.get(null) : minOf(second);
        return minOf(first) + gap + right + getPadLeft() + getPadRight();
    }

    @Override
    public float getMinWidth() {
        return Math.max(minOf(first), minOf(second)) + getPadLeft() + getPadRight();
    }

    @Override
    public void layout() {
        float width = getWidth();
        if (width > 0) {
            boolean stack = width + 0.5f < sideBySideWidth();
            if (stacked == null || stack != stacked) {
                arrange(stack);
                invalidateHierarchy(); // the height changes with the arrangement: the parents measure again
            }
        }
        super.layout();
    }

    /** an actor's narrowest; a pane that never scrolls sideways (which asks for none) needs its content's */
    private static float minOf(Actor a) {
        if (a instanceof ScrollPane && ((ScrollPane) a).isScrollingDisabledX()
                && ((ScrollPane) a).getActor() instanceof Layout) {
            return ((Layout) ((ScrollPane) a).getActor()).getMinWidth() + ((ScrollPane) a).getScrollBarWidth();
        }
        return a instanceof Layout ? ((Layout) a).getMinWidth() : a.getWidth();
    }
}
