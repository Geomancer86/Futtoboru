package com.rndmodgames.components;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.badlogic.gdx.scenes.scene2d.Actor;

import org.junit.jupiter.api.Test;

/** The producer's crash (2026-11-28): a hover event reached a scroll pane already taken off the screen. */
class AutoFocusScrollPaneTest {

    @Test
    void aPaneWithoutAStageIgnoresTheMouse() {
        Actor pane = new Actor();
        assertDoesNotThrow(() -> AutoFocusScrollPane.takeScrollFocus(null, pane));
        assertDoesNotThrow(() -> AutoFocusScrollPane.releaseScrollFocus(null, pane));
    }
}
