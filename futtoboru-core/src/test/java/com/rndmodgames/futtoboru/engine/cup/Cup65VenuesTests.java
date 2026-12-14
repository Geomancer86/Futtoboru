package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.CupSeam65;

/**
 * CUP65-02 (open card): a 1965-66 FA Cup has no neutral grounds of its own, so it reads the latest earlier season's
 * (1888-89: Bramall Lane and Crewe for the semi-finals, Kennington Oval for the final). This pins what the game does
 * today so the card's fix (Wembley, the 1966 semi-final grounds, in the 1965-66 season data) re-pins it knowingly.
 */
class Cup65VenuesTests {

    @Test
    void theFaCupOf1965ReadsTheOldestGroundsUntilTheSeasonHasItsOwn() {
        CupSeam65 seam = CupSeam65.start("liverpool", false);
        try {
            NeutralVenues.Rules rules = NeutralVenues.rulesFor("fa-cup", 1965);
            assertNotNull(rules);
            assertEquals("[kennington-oval]", rules.groundsFor("final").toString());
        } finally {
            seam.finish();
        }
    }
}
