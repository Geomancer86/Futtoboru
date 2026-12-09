package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.SnapshotArray;

/**
 * REV65-12 (D31): a row of widgets (a label and its chips) that wraps onto more rows when the width it is given is less
 * than the sum of its children, measured at layout time. Callers used to guess the break from each chip's preferred
 * width while building, before the font scale reached the buttons, so a row of nine chips asked for 947 px and pushed
 * the tactics screen sideways at 960x540. It asks for no more minimum width than its widest child, and grows down.
 */
public class WrapRow extends WidgetGroup {

    private final float gap;
    private final float rowGap;
    private float laidOutHeight = -1f;
    private float laidOutFor = -1f;

    public WrapRow(float gap) {
        this(gap, gap);
    }

    public WrapRow(float gap, float rowGap) {
        this.gap = gap;
        this.rowGap = rowGap;
        setTransform(false);
    }

    /** adds a child at the end; returns this, to chain */
    public WrapRow with(Actor child) {
        addActor(child);
        return this;
    }

    private static float prefW(Actor a) {
        return a instanceof Layout ? ((Layout) a).getPrefWidth() : a.getWidth();
    }

    private static float prefH(Actor a) {
        return a instanceof Layout ? ((Layout) a).getPrefHeight() : a.getHeight();
    }

    @Override
    public float getPrefWidth() {
        float sum = 0f;
        int n = 0;
        for (Actor a : getChildren()) {
            if (a.isVisible()) {
                sum += prefW(a) + (n++ > 0 ? gap : 0f);
            }
        }
        return sum;
    }

    @Override
    public float getMinWidth() {
        float widest = 0f;
        for (Actor a : getChildren()) {
            if (a.isVisible()) {
                widest = Math.max(widest, prefW(a));
            }
        }
        return widest;
    }

    @Override
    public float getPrefHeight() {
        float width = getWidth() > 0f ? getWidth() : getPrefWidth();
        return laidOutHeight >= 0f && laidOutFor == width ? laidOutHeight : place(width, false);
    }

    /** the height the children need at {@code width}; {@code put} also places them (rows from the top) */
    private float place(float width, boolean put) {
        SnapshotArray<Actor> children = getChildren();
        float total = 0f;
        float rowH = 0f;
        float x = 0f;
        int inRow = 0;
        int rowStart = 0;
        float[] heights = new float[children.size];
        for (int i = 0; i < children.size; i++) {
            Actor a = children.get(i);
            heights[i] = a.isVisible() ? prefH(a) : 0f;
        }
        float top = getHeight();
        for (int i = 0; i <= children.size; i++) {
            boolean end = i == children.size;
            float w = end || !children.get(i).isVisible() ? 0f : prefW(children.get(i));
            boolean wrap = !end && inRow > 0 && x + gap + w > width + 0.01f;
            if (end || wrap) {
                if (put) {
                    float cx = 0f;
                    for (int k = rowStart; k < i; k++) {
                        Actor a = children.get(k);
                        if (!a.isVisible()) {
                            continue;
                        }
                        float aw = prefW(a);
                        a.setBounds(cx, top - rowH + (rowH - heights[k]) / 2f, aw, heights[k]);
                        cx += aw + gap;
                    }
                    top -= rowH + rowGap;
                }
                total += rowH + (total > 0f && rowH > 0f ? rowGap : 0f);
                if (end) {
                    break;
                }
                rowStart = i;
                rowH = 0f;
                x = 0f;
                inRow = 0;
            }
            if (!children.get(i).isVisible()) {
                continue;
            }
            x += (inRow > 0 ? gap : 0f) + w;
            rowH = Math.max(rowH, heights[i]);
            inRow++;
        }
        return total;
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
                invalidateHierarchy(); // the rows depend on the width the parent gave: ask it for the new height
            }
        }
        for (Actor a : getChildren()) {
            if (a instanceof Layout) {
                ((Layout) a).validate();
            }
        }
        place(width, true);
    }
}
