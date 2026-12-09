package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Widget;

/** REV65-12: a row wraps onto more rows at the width it is given and asks only for its widest child. */
class WrapRowTest {

    private static Widget box(float w, float h) {
        return new Widget() {
            @Override
            public float getPrefWidth() {
                return w;
            }

            @Override
            public float getPrefHeight() {
                return h;
            }
        };
    }

    @Test
    void wrapsAtItsWidthAndAsksForTheWidestChild() {
        WrapRow row = new WrapRow(10f, 5f);
        for (int i = 0; i < 4; i++) {
            row.addActor(box(100f, 20f));
        }
        assertEquals(430f, row.getPrefWidth(), 0.01f);
        assertEquals(100f, row.getMinWidth(), 0.01f);
        row.setSize(430f, 20f);
        row.validate();
        assertEquals(20f, row.getPrefHeight(), 0.01f, "one row when it fits");
        row.setSize(230f, 50f);
        row.invalidate();
        row.validate();
        assertEquals(45f, row.getPrefHeight(), 0.01f, "two rows of two at 230");
        float maxRight = 0f;
        for (var a : row.getChildren()) {
            maxRight = Math.max(maxRight, a.getX() + a.getWidth());
        }
        assertTrue(maxRight <= 230.01f, "no child past the width: " + maxRight);
    }
}
