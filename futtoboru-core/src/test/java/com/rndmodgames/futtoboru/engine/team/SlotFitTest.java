package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;

/** TB-03: the five fit bands cut the team sheet's own place factor. */
class SlotFitTest {

    @Test
    void aFullBackInTheCentreForwardSlotIsUnsuitedAndAtHomeIsNatural() {
        assertEquals(1, SlotFit.band(Position.FULL_BACK, Position.CENTRE_FORWARD));
        assertEquals(5, SlotFit.band(Position.FULL_BACK, Position.FULL_BACK));
        assertEquals(1, SlotFit.band(Position.GOALKEEPER, Position.CENTRE_FORWARD));
    }

    @Test
    void theBandFollowsTheSharedFactor() {
        for (Position natural : Position.values()) {
            for (Position slot : Position.values()) {
                double f = TeamRatings.fit(natural, slot);
                int band = SlotFit.band(natural, slot);
                assertEquals(f >= 1.0 ? 5 : f >= 0.93 ? 4 : f >= 0.85 ? 3 : f >= 0.8 ? 2 : 1, band,
                        natural + " in " + slot);
            }
        }
        assertEquals(3, SlotFit.band(null, Position.STRIKER));
        assertEquals(0, SlotFit.band(Position.STRIKER, null));
        assertEquals("tac_fit_4", SlotFit.wordKey(4));
    }
}
