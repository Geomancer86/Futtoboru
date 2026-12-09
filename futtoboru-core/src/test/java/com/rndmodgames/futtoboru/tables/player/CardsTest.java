package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** U-20: the attribute change as the squad list and the player screen show it beside the value. */
class CardsTest {

    @Test
    void changeDropsTheBracketsAndHidesNoChange() {
        assertEquals("+1.5", Cards.change("[+1.5]"));
        assertEquals("-12.0", Cards.change("[-12.0]"));
        assertEquals("", Cards.change("[=]"));
        assertEquals("", Cards.change("No historical data"));
        assertEquals("", Cards.change(""));
        assertEquals("", Cards.change(null));
    }
}
