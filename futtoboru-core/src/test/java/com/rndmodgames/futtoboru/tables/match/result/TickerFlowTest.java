package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** PT1-11: when the result screen shows the minute ticker, and Skip / Space reaching the report. */
class TickerFlowTest {

    private static MinuteTicker ticker() {
        return new MinuteTicker(List.of(new MinuteTicker.Goal(12, true, "Goodall")));
    }

    @Test
    void playMatchStartsTheTickerAndSkipShowsTheReport() {
        TickerFlow flow = new TickerFlow();
        flow.playNext();
        flow.select(); // showLatestMatchResult picks the latest match after Play match
        assertTrue(flow.build(TickerFlowTest::ticker));
        flow.advance(1f); // the screen was re-parented in between: nothing drops the ticker
        assertTrue(flow.running());
        assertTrue(flow.skip());
        assertFalse(flow.running());
        assertFalse(flow.build(TickerFlowTest::ticker), "the rebuild after Skip shows the report");
        assertFalse(flow.skip(), "a second press has nothing to skip");
    }

    @Test
    void theWhistleShowsTheReport() {
        TickerFlow flow = new TickerFlow();
        flow.playNext();
        assertTrue(flow.build(TickerFlowTest::ticker));
        assertFalse(flow.advance(MinuteTicker.SECONDS / 2));
        assertTrue(flow.advance(MinuteTicker.SECONDS), "full time rebuilds the screen");
        assertFalse(flow.build(TickerFlowTest::ticker));
    }

    @Test
    void anotherVisitShowsTheReport() {
        TickerFlow flow = new TickerFlow();
        flow.playNext();
        assertTrue(flow.build(TickerFlowTest::ticker));
        // left mid-ticker, then back from Match History: the report, never the ticker again
        assertFalse(flow.build(TickerFlowTest::ticker));
        assertNull(flow.ticker());
    }

    @Test
    void unknownMinutesGoStraightToTheReport() {
        TickerFlow flow = new TickerFlow();
        flow.playNext();
        assertFalse(flow.build(() -> null));
        assertFalse(flow.skip());
    }
}
