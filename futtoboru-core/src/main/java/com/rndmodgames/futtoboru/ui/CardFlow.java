package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.SnapshotArray;

/**
 * RES-01: a page of cards that uses the width it is given. The cards keep their own readable width (prose wraps at
 * {@code text.wrap}, about 70 characters); this container sets them side by side in as many equal columns as fit, each
 * card going under the shortest column (masonry), and in one column when the width is that of a 1280x720 window. It asks
 * for the width of one column, so it never widens a screen, and its height follows the width it is laid out at.
 */
public class CardFlow extends WidgetGroup {

    private final float gap;
    private float laidOutHeight = -1f;
    private float laidOutFor = -1f;

    public CardFlow(float gap) {
        this.gap = gap;
        setTransform(false);
    }

    /** adds a card; returns this, to chain */
    public CardFlow with(Actor card) {
        addActor(card);
        return this;
    }

    private static float prefW(Actor a) {
        return a instanceof Layout ? ((Layout) a).getPrefWidth() : a.getWidth();
    }

    private static float prefH(Actor a) {
        return a instanceof Layout ? ((Layout) a).getPrefHeight() : a.getHeight();
    }

    private float columnCap = Float.MAX_VALUE;

    /**
     * RES-03b: a column is at most {@code cap} wide (a card wider than that is narrowed to it, down to its own minimum
     * width), so a page with one wide card still gets two or three columns where the window is wide.
     */
    public CardFlow columnCap(float cap) {
        this.columnCap = cap;
        return this;
    }

    private float columnWidth() {
        float widest = 0f;
        for (int i = 0; i < getChildren().size; i++) {
            Actor a = getChildren().get(i);
            if (a.isVisible()) {
                widest = Math.max(widest, prefW(a));
            }
        }
        if (widest > columnCap) {
            widest = Math.max(columnCap, getMinWidth());
        }
        return widest;
    }

    /** how many columns of {@code columnWidth} fit in {@code width} (at least one) */
    static int columnsFor(float width, float columnWidth, float gap) {
        if (columnWidth <= 0f) {
            return 1;
        }
        return Math.max(1, (int) Math.floor((width + gap + 0.01f) / (columnWidth + gap)));
    }

    /** RES-04: from this stage width a page may use a third (and, from 3000, a fourth) column */
    public static final float WIDE_FROM = 2000f;
    static final float FOUR_FROM = 3000f;
    /** the narrowest column the extra columns may shrink the cards to (their own minimum applies too) */
    static final float NARROW_COLUMN = 560f;

    private int moreColumns(float width, int cols, float gap) {
        if (width < WIDE_FROM) {
            return cols;
        }
        int max = width >= FOUR_FROM ? 4 : 3;
        float floor = Math.max(getMinWidth(), NARROW_COLUMN);
        int more = cols;
        while (more < max && (width - more * gap) / (more + 1) >= floor) {
            more++;
        }
        return more;
    }

    @Override
    public float getPrefWidth() {
        return columnWidth();
    }

    @Override
    public float getMinWidth() {
        float widest = 0f;
        for (int i = 0; i < getChildren().size; i++) {
            Actor a = getChildren().get(i);
            if (a.isVisible() && a instanceof Layout) {
                widest = Math.max(widest, ((Layout) a).getMinWidth());
            }
        }
        return widest;
    }

    @Override
    public float getPrefHeight() {
        float width = getWidth() > 0f ? getWidth() : getPrefWidth();
        return laidOutHeight >= 0f && laidOutFor == width ? laidOutHeight : place(width, false);
    }

    /** the height the cards need at {@code width}; {@code put} also places them */
    private float place(float width, boolean put) {
        SnapshotArray<Actor> children = getChildren();
        float colW = columnWidth();
        int cols = columnsFor(width, colW, gap);
        int fit = cols;
        cols = moreColumns(width, cols, gap);
        int shown = 0;
        for (int i = 0; i < children.size; i++) {
            shown += children.get(i).isVisible() ? 1 : 0;
        }
        if (shown > 0 && cols > shown) { // UXP-23: two cards share the width in two columns, not two of three
            cols = shown;
        }
        if (cols > fit) { // RES-04: extra columns narrow the cards to an equal share of the width
            colW = (width - (cols - 1) * gap) / cols;
        } else if (cols > 1) { // UXP-05: the columns share the whole width, so the page has no empty strip on its right
            colW = Math.max(colW, (width - (cols - 1) * gap) / cols);
        }
        // a lone column may be as wide as the cards want (a card wider than the others keeps its own width)
        float[] fill = new float[cols];
        float top = getHeight();
        for (int i = 0; i < children.size; i++) {
            Actor a = children.get(i);
            if (!a.isVisible()) {
                continue;
            }
            int at = 0;
            for (int c = 1; c < cols; c++) {
                if (fill[c] < fill[at] - 0.01f) {
                    at = c;
                }
            }
            float h = prefH(a);
            if (put) {
                float w = cols == 1 ? Math.min(prefW(a), Math.max(width, getMinWidth())) : colW;
                a.setBounds(at * (colW + gap), top - fill[at] - h, w, h);
            }
            fill[at] += h + gap;
        }
        float tallest = 0f;
        for (float f : fill) {
            tallest = Math.max(tallest, f);
        }
        return Math.max(0f, tallest - gap);
    }

    @Override
    public void layout() {
        float width = getWidth() > 0f ? getWidth() : getPrefWidth();
        float needed = place(width, false);
        if (needed != laidOutHeight || width != laidOutFor) {
            boolean changed = needed != laidOutHeight;
            laidOutHeight = needed;
            laidOutFor = width;
            if (changed) {
                invalidateHierarchy(); // the height depends on the width the parent gave: ask it for the new height
            }
        }
        for (int i = 0; i < getChildren().size; i++) {
            Actor a = getChildren().get(i);
            if (a instanceof Layout) {
                ((Layout) a).validate();
            }
        }
        place(width, true);
    }
}
