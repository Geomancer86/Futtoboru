package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.CupSeam65;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * CUP65-02: the 1965-66 FA Cup has its own neutral grounds: Wembley for the final, and the two grounds the 1966
 * semi-finals were played at (Burnden Park, Villa Park). The League Cup's two-leg final needs none.
 */
@Tag("slow") // D111: 5 s, over the 2 s of a per-merge test
class Cup65VenuesTests {

    @Test
    void theFaCupOf1965HasItsOwnGroundsAndTheLeagueCupNone() {
        CupSeam65 seam = CupSeam65.start("liverpool", false);
        try {
            NeutralVenues.Rules rules = NeutralVenues.rulesFor("fa-cup", 1965);
            assertNotNull(rules);
            assertEquals("[wembley]", rules.groundsFor("final").toString());
            assertEquals("[burnden-park, villa-park]", rules.groundsFor("semi-final").toString());
            assertNotNull(DatabaseLoader.getInstance().getGroundByDataId("wembley"));
            assertNull(NeutralVenues.rulesFor("football-league-cup", 1965), "two-leg final: no neutral ground");
        } finally {
            seam.finish();
        }
    }
}
