package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.ui.Scoreboard;

/** MATCH-UX-9: the clock stays over a replay, the intro gate is the result's model, percentages stay 0-100. */
class MatchUx9Test {

    @Test
    void replayKeepsTheClockAndAddsATag() {
        String line = Scoreboard.withReplayTag("2nd half, 55 min", "REPLAY");
        assertTrue(line.startsWith("2nd half, 55 min"));
        assertTrue(line.contains("REPLAY"));
    }

    @Test
    void introGateIsTheResultsModelAtTheMiddleDraw() {
        // the result draws 0.0..1.0; the expected gate is the same formula at 0.5, so it sits between both ends
        int low = MatchSimulator.gateFor(30000, 0.0, 1.0, 1.0);
        int mid = MatchSimulator.gateFor(30000, 0.5, 1.0, 1.0);
        int high = MatchSimulator.gateFor(30000, 1.0, 1.0, 1.0);
        assertEquals(22500, mid);
        assertTrue(low <= mid && mid <= high);
        assertEquals(18000, low);
    }

    @Test
    void panelPercentagesAreClampedAndMatchTheHalfTimeShare() {
        assertEquals("0%", StatPanels.valueText(-1, true));
        assertEquals("100%", StatPanels.valueText(140, true));
        assertEquals("48%", StatPanels.valueText(48, true));
        assertEquals("7", StatPanels.valueText(7, false));
    }
}
