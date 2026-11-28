package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** U-21: the watch screen lays itself out again when the window changes size, even if no resize reached it. */
class MatchWatchViewLayoutTest {

    @Test
    void maximizedOrRestoredWindowNeedsARefit() {
        assertTrue(MatchWatchView.needsRefit(1280, 720, 1920, 1009)); // maximized
        assertTrue(MatchWatchView.needsRefit(1920, 1009, 1280, 720)); // restored
        assertTrue(MatchWatchView.needsRefit(-1, -1, 1280, 720)); // never laid out
    }

    @Test
    void sameSizeOrMinimizedDoesNot() {
        assertFalse(MatchWatchView.needsRefit(1280, 720, 1280, 720));
        assertFalse(MatchWatchView.needsRefit(1280, 720, 0, 0)); // minimized
    }
}
