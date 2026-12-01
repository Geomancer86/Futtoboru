package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

    @Test
    void skipShowsThePlayingLineUntilTheMatchIsOver() {
        assertTrue(MatchWatchView.showsSkipLine(true, false));
        assertFalse(MatchWatchView.showsSkipLine(true, true));
        assertFalse(MatchWatchView.showsSkipLine(false, false));
        assertFalse(MatchWatchView.showsSkipLine(false, true));
    }

    @Test
    void skippingRedrawsThePitchFrozenNotBlack() {
        assertEquals(0.0, MatchWatchView.viewerFrameSeconds(true, 0.016f), 0.0); // drawn, no time passes
        assertEquals(0.016, MatchWatchView.viewerFrameSeconds(false, 0.016f), 1e-6);
        assertEquals(0.1, MatchWatchView.viewerFrameSeconds(false, 0.5f), 1e-6); // capped
    }
}
