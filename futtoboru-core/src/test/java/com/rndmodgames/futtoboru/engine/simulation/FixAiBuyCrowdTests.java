package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** FIX-AIBUY: the recorded crowd is the tickets sold (and the holders), not a second draw over them. */
class FixAiBuyCrowdTests {

    @Test
    void theSalesCountIsTheCrowdAndTheDrawIsNotAsked() {
        assertEquals(8123, MatchSimulator.crowd(8123, () -> {
            throw new AssertionError("the draw must not run when tickets were sold");
        }));
    }

    @Test
    void aMatchNobodySoldTicketsForKeepsTheDraw() {
        assertEquals(4000, MatchSimulator.crowd(null, () -> 4000));
        assertEquals(4000, MatchSimulator.crowd(0, () -> 4000));
    }
}
