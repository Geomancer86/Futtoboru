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
        assertEquals(1.0, CrowdLayout.standFill(CrowdLayout.END, 10000, 10000), 1e-12);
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
        assertTrue(CrowdLayout.standFill(CrowdLayout.END, 4000, 10000) > CrowdLayout.standFill(CrowdLayout.MAIN, 4000, 10000),
                "the ends are packed first");
        assertTrue(CrowdLayout.standFill(CrowdLayout.MAIN, 4000, 10000) > CrowdLayout.standFill(CrowdLayout.NEAR, 4000, 10000));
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

    @Test
    void unknownCapacityFallsBackToTheNominal8000() {
        assertEquals(8000, CrowdLayout.FALLBACK_CAPACITY);
        assertEquals(0.5, CrowdLayout.groundFill(4000, 0), 1e-12);
    }

    @Test
    void rowsDrawnFollowTheFillAndAFewFansStillShowARow() {
        assertEquals(0, CrowdLayout.rows(14, 0));
        assertEquals(0, CrowdLayout.rows(14, 0.03));
        assertEquals(1, CrowdLayout.rows(14, 0.04), "min one row above 3%");
        assertEquals(7, CrowdLayout.rows(14, 0.5));
        assertEquals(14, CrowdLayout.rows(14, 1));
        assertEquals(3, CrowdLayout.rows(6, 0.5));
        int last = 0;
        for (double f = 0; f <= 1.0001; f += 0.05) {
            int r = CrowdLayout.rows(14, f);
            assertTrue(r >= last);
            last = r;
        }
    }

    @Test
    void sectionsCheerTheirOwnSideAndGroanMutedAtTheOther() {
        double homeEnd = CrowdLayout.homeShareAt(-60, 52.5, false);
        double awayPocket = CrowdLayout.homeShareAt(60, 52.5, false);
        assertEquals(0.8, CrowdLayout.reaction(0.8, true, homeEnd), 1e-12);
        assertEquals(-0.4, CrowdLayout.reaction(0.8, false, homeEnd), 1e-12, "muted groan");
        assertEquals(0.8, CrowdLayout.reaction(0.8, false, awayPocket), 1e-12, "the away pocket cheers its goal");
        assertTrue(CrowdLayout.reaction(0.8, true, awayPocket) < 0);
        assertEquals(0.2, CrowdLayout.homeShareAt(10, 52.5, true), 1e-12, "neutral: split by half");
        assertEquals(0.8, CrowdLayout.homeShareAt(-10, 52.5, true), 1e-12);
    }
}
