package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.CalibrationBands.Real;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics;

class CalibrationBandsTest {

    @Test
    void bandOfCsvLines() {
        Real r = CalibrationBands.of(List.of("date,home_id,away_id,home_goals,away_goals,attendance,source",
                "1888-09-08,a,b,3,1,1,x", "1888-09-08,c,d,0,0,1,x", "1888-09-08,e,f,1,2,1,x", "1888-09-08,g,h,2,2,1,x"));
        assertEquals(4, r.matches());
        assertEquals(2.75, r.goalsPerGame(), 1e-9);
        assertEquals(25.0, r.homePct(), 1e-9);
        assertEquals(50.0, r.drawPct(), 1e-9);
        assertEquals(25.0, r.awayPct(), 1e-9);
        assertNull(CalibrationBands.of(List.of("date,home_goals,away_goals")));
        assertNull(CalibrationBands.of(List.of()));
    }

    @Test
    void tolerancesAreD55() {
        Real r = new Real(10, 3.0, 50, 20, 30);
        assertTrue(CalibrationBands.goalsIn(3.4, r));
        assertFalse(CalibrationBands.goalsIn(3.45, r));
        assertTrue(CalibrationBands.shareIn(45, 50));
        assertFalse(CalibrationBands.shareIn(44.9, 50));
        assertEquals("OUT", CalibrationBands.mark(false));
    }

    @Test
    void fileNamesFollowTheSeason() {
        assertEquals("results_1888-89.csv", CalibrationBands.fileName(1888, false));
        assertNull(CalibrationBands.fileName(1888, true));
        assertEquals("results_1891-92.csv", CalibrationBands.fileName(1891, false));
        assertEquals("results_1892-93_first.csv", CalibrationBands.fileName(1892, false));
        assertEquals("results_1892-93_second.csv", CalibrationBands.fileName(1892, true));
    }

    @Test
    void realSeasonsRead() throws Exception {
        var docs = DriftMetrics.findDocsData();
        if (docs == null) {
            return;
        }
        for (int y = 1888; y <= 1892; y++) {
            Real r = CalibrationBands.read(docs, y, false);
            assertNotNull(r, "season " + y);
            assertEquals(100.0, r.homePct() + r.drawPct() + r.awayPct(), 1e-6);
            assertTrue(r.goalsPerGame() > 2 && r.goalsPerGame() < 5, "goals " + r.goalsPerGame());
        }
        assertNotNull(CalibrationBands.read(docs, 1892, true));
    }
}
