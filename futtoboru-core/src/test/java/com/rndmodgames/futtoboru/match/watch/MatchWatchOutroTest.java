package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** ANIM-04: when the watch screen starts the full-time scene. */
class MatchWatchOutroTest {

    @Test
    void startsOnlyAtFullTimeOnce() {
        assertFalse(MatchWatchView.outroDue(false, false, false, false, false), "not before full time");
        assertTrue(MatchWatchView.outroDue(false, true, false, false, false));
        assertFalse(MatchWatchView.outroDue(true, true, false, false, false), "only once");
    }

    @Test
    void waitsForReplaysAndNeverFollowsASkip() {
        assertFalse(MatchWatchView.outroDue(false, true, false, true, false), "after the replay");
        assertFalse(MatchWatchView.outroDue(false, true, false, false, true), "after the pending goal replay");
        assertFalse(MatchWatchView.outroDue(false, true, true, false, false), "skipping to the result");
    }
}
