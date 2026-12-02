package com.rndmodgames.components;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.SnapshotArray;

/**
 * PT1-02: cards in as many columns as the width gives (at least one), wrapping onto more rows. Each card is
 * {@code cardWidth} wide (narrower when even one column has less room) and the cards of a row share the tallest
 * card's height (at least {@code minCardHeight}). It never asks for more width than one card, so it never makes its
 * parent scroll sideways; it grows down instead.
 */
public class FlowGrid extends WidgetGroup {

    private final float cardWidth;
    private final float minCardHeight;
    private final float gap;
    private float laidOutHeight = -1f;

    public FlowGrid(float cardWidth, float minCardHeight, float gap) {
        this.cardWidth = cardWidth;
        this.minCardHeight = minCardHeight;
        this.gap = gap;
    }

    /** the columns that fit in {@code width} (at least one) */
    public static int columns(float width, float cardWidth, float gap) {
        return Math.max(1, (int) Math.floor((width + gap) / (cardWidth + gap)));
    }

    public int columns() {
        return columns(getWidth(), cardWidth, gap);
    }

    private float cardWidthIn(float width) {
        return width > 0f ? Math.min(cardWidth, width) : cardWidth;
    }

    @Override
    public float getPrefWidth() {
        return cardWidth;
    }

    @Override
    public float getMinWidth() {
        return 0f;
    }

    @Override
    public float getPrefHeight() {
        return laidOutHeight >= 0f ? laidOutHeight : rowsHeight(getWidth(), false);
    }

    /** the height of the rows at this width; {@code place} also positions the cards */
    private float rowsHeight(float width, boolean place) {
        SnapshotArray<Actor> children = getChildren();
        int columns = columns(width, cardWidth, gap);
        float w = cardWidthIn(width);
        float total = 0f;
        float[] heights = new float[children.size];
        for (int i = 0; i < children.size; i++) {
            Actor child = children.get(i);
            child.setWidth(w);
            if (child instanceof Layout) {
                ((Layout) child).validate();
                heights[i] = Math.max(minCardHeight, ((Layout) child).getPrefHeight());
            } else {
                heights[i] = Math.max(minCardHeight, child.getHeight());
            }
        }
        int rows = (children.size + columns - 1) / columns;
        float[] rowHeight = new float[rows];
        for (int i = 0; i < children.size; i++) {
            rowHeight[i / columns] = Math.max(rowHeight[i / columns], heights[i]);
        }
        for (int r = 0; r < rows; r++) {
            total += rowHeight[r] + (r > 0 ? gap : 0f);
        }
        if (place) {
            float top = getHeight();
            for (int r = 0; r < rows; r++) {
                top -= rowHeight[r];
                for (int c = 0; c < columns; c++) {
                    int i = r * columns + c;
                    if (i >= children.size) {
                        break;
                    }
                    Actor child = children.get(i);
                    child.setBounds(c * (w + gap), top, w, rowHeight[r]);
                    if (child instanceof Layout) {
                        ((Layout) child).validate();
                    }
                }
                top -= gap;
            }
        }
        return total;
    }

    @Override
    public void layout() {
        float needed = rowsHeight(getWidth(), false);
        if (needed != laidOutHeight) {
            // the rows depend on the width the parent gave: ask it for the new height
            laidOutHeight = needed;
            invalidateHierarchy();
        }
        rowsHeight(getWidth(), true);
    }
}
