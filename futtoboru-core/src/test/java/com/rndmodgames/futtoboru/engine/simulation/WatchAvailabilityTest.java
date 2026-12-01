package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * BUG-04: Watch is offered only while Settings selects the new (beta) engine, and then plays on that engine; with
 * the instant engine there is no Watch (a watched match never contradicts the Settings choice).
 */
class WatchAvailabilityTest {

    @AfterEach
    void back() {
        MatchEngines.reset();
    }

    @Test
    void instantSelectedNoWatch() {
        MatchEngines.select(MatchEngine.INSTANT);
        assertFalse(MatchEngines.watchAvailable());
        assertFalse(MatchEngines.watchAvailable(null), "the default engine is instant: no Watch");
        assertFalse(MatchEngines.watchAvailable("anything"));
    }

    @Test
    void ecsSelectedWatchOnThatEngine() {
        MatchEngines.select(MatchEngine.ECS);
        assertTrue(MatchEngines.watchAvailable());
        assertEquals(MatchEngines.selectedId(), MatchEngines.watchEngine().id(), "watched on the selected engine");
    }
}
