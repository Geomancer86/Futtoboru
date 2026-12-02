package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CrowdLayoutTest {

    @Test
    void emptyGroundHasNoFigures() {
        for (int s = 0; s < 3; s++) {
            assertEquals(0, CrowdLayout.standFill(s, 0, 10000), 1e-12);
        }
    }

    @Test
    void fullGroundFillsTheMainSideAndLeavesTheNearLineThin() {
        assertEquals(1.0, CrowdLayout.standFill(CrowdLayout.MAIN, 10000, 10000), 1e-12);
        assertEquals(0.85, CrowdLayout.standFill(CrowdLayout.END, 10000, 10000), 1e-12);
        assertEquals(0.55, CrowdLayout.standFill(CrowdLayout.NEAR, 10000, 10000), 1e-12);
        assertEquals(1.0, CrowdLayout.standFill(CrowdLayout.MAIN, 99999, 10000), 1e-12, "oversold is still full");
    }

    @Test
    void mainSideFillsFirstAndMoreTicketsNeverEmptyAStand() {
        for (int s = 0; s < 3; s++) {
            double last = -1;
            for (int a = 0; a <= 10000; a += 500) {
                double f = CrowdLayout.standFill(s, a, 10000);
                assertTrue(f >= last);
                last = f;
            }
        }
        assertTrue(CrowdLayout.standFill(CrowdLayout.MAIN, 4000, 10000) > CrowdLayout.standFill(CrowdLayout.END, 4000, 10000));
        assertTrue(CrowdLayout.standFill(CrowdLayout.END, 4000, 10000) > CrowdLayout.standFill(CrowdLayout.NEAR, 4000, 10000));
    }

    @Test
    void sameTicketsFillASmallGroundMoreThanABigOne() {
        assertTrue(CrowdLayout.groundFill(3000, 4000) > CrowdLayout.groundFill(3000, 12000));
        assertEquals(CrowdLayout.groundFill(8000, 0), CrowdLayout.groundFill(8000, CrowdLayout.FALLBACK_CAPACITY), 0,
                "unknown capacity falls back");
    }

    @Test
    void neutralVenueUsesTheVenuesCapacity() {
        com.rndmodgames.futtoboru.data.Stadium home = new com.rndmodgames.futtoboru.data.Stadium();
        home.setCapacity(5000);
        com.rndmodgames.futtoboru.data.Stadium venue = new com.rndmodgames.futtoboru.data.Stadium();
        venue.setCapacity(25000);
        java.util.function.Function<String, com.rndmodgames.futtoboru.data.Stadium> grounds = id -> venue;
        assertEquals(25000, CrowdLayout.groundCapacity(true, "oval", grounds, home));
        assertEquals(5000, CrowdLayout.groundCapacity(false, "oval", grounds, home));
        assertEquals(5000, CrowdLayout.groundCapacity(true, "oval", id -> null, home), "unknown venue: home ground");
        assertEquals(0, CrowdLayout.groundCapacity(false, null, grounds, null));
    }
}
