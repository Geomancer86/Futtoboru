package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.rndmodgames.components.AutoFocusScrollPane;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** PT-A02: the one scroll of a screen is vertical only, and its focus handling needs no stage. */
class UiScrollTest {

    @BeforeAll
    static void fakeApp() { // a scroll pane's flick listener reads Gdx.app; nothing else is used
        Gdx.app = (Application) java.lang.reflect.Proxy.newProxyInstance(Application.class.getClassLoader(),
                new Class<?>[] { Application.class }, (proxy, method, args) -> null);
    }

    @AfterAll
    static void dropApp() {
        Gdx.app = null;
    }

    @Test
    void scrollsOnlyVertically() {
        AutoFocusScrollPane pane = UiScroll.vertical(new Actor(), new ScrollPaneStyle());
        assertTrue(pane.isScrollingDisabledX());
        assertFalse(pane.isScrollingDisabledY());
        assertFalse(pane.getFadeScrollBars());
    }

    @Test
    void focusIsNullSafe() {
        AutoFocusScrollPane pane = UiScroll.vertical(new Actor(), new ScrollPaneStyle());
        assertDoesNotThrow(() -> AutoFocusScrollPane.takeScrollFocus(null, pane));
        assertDoesNotThrow(() -> AutoFocusScrollPane.releaseScrollFocus(null, pane));
    }

    @Test
    void wideTableScrollsBothWays() {
        AutoFocusScrollPane pane = UiScroll.both(new Actor(), new ScrollPaneStyle());
        assertFalse(pane.isScrollingDisabledX());
        assertFalse(pane.isScrollingDisabledY());
    }

    /** U-21: the game screen's panel gives a too-wide screen exactly its own size: no sideways scroll at 1280x720 */
    @Test
    void fitPaneSqueezesWideContentToItsWidth() {
        Widget wide = new Widget() {
            @Override
            public float getPrefWidth() {
                return 2000f;
            }

            @Override
            public float getPrefHeight() {
                return 300f;
            }
        };
        ScrollPane pane = new ScrollPane(wide, new ScrollPaneStyle());
        UiScale.fit(pane);
        assertEquals(0f, pane.getMinWidth()); // the panel's cell can shrink it to the space left by the menu
        pane.setSize(1000f, 600f);
        pane.layout();
        assertEquals(1000f, wide.getWidth());
        assertEquals(600f, wide.getHeight());
        assertEquals(0f, pane.getMaxX());
    }
}
