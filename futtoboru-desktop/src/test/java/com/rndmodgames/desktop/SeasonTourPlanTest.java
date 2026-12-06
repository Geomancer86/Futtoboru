package com.rndmodgames.desktop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import org.junit.jupiter.api.Test;

/** ARG-PLAYTOUR: the season tour's properties and its pure rules. */
class SeasonTourPlanTest {

    @Test
    void noPropertyKeepsTheDefaultTour() {
        Properties props = new Properties();
        props.setProperty("futtoboru.playthrough.seed", "1888");
        props.setProperty(SeasonTourPlan.CLUB, "  ");
        assertNull(SeasonTourPlan.from(props));
    }

    @Test
    void readsSeasonClubAndUntil() {
        Properties props = new Properties();
        props.setProperty(SeasonTourPlan.START_SEASON, "1893");
        props.setProperty(SeasonTourPlan.CLUB, "lomas-athletic");
        props.setProperty(SeasonTourPlan.UNTIL, "1894-01-05");
        SeasonTourPlan plan = SeasonTourPlan.from(props);
        assertEquals("1893", plan.startSeason);
        assertEquals("lomas-athletic", plan.club);
        assertEquals(LocalDate.of(1894, 1, 5), plan.until);
        assertEquals(SeasonTourPlan.DEFAULT_REPORT_DIR, plan.reportDir);
    }

    @Test
    void aBadUntilFailsWithThePropertyName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> SeasonTourPlan.parseUntil("5/1/1894"));
        assertTrue(e.getMessage().contains(SeasonTourPlan.UNTIL));
        assertNull(SeasonTourPlan.parseUntil(""));
    }

    @Test
    void untilIsInclusive() {
        LocalDate until = LocalDate.of(1894, 1, 5);
        assertFalse(SeasonTourPlan.reached(LocalDate.of(1894, 1, 4), until));
        assertTrue(SeasonTourPlan.reached(until, until));
        assertTrue(SeasonTourPlan.reached(LocalDate.of(1894, 2, 1), until));
        assertTrue(SeasonTourPlan.reached(LocalDate.of(1893, 1, 1), null));
    }

    @Test
    void shotsAtEachMonthStart() {
        assertTrue(SeasonTourPlan.newMonth(null, LocalDate.of(1893, 1, 1)));
        assertFalse(SeasonTourPlan.newMonth(LocalDate.of(1893, 1, 1), LocalDate.of(1893, 1, 31)));
        assertTrue(SeasonTourPlan.newMonth(LocalDate.of(1893, 1, 31), LocalDate.of(1893, 2, 1)));
        assertTrue(SeasonTourPlan.newMonth(LocalDate.of(1893, 12, 31), LocalDate.of(1894, 12, 1)));
    }

    @Test
    void namesAndCounts() {
        assertEquals("003-1893-05-league-detail.png", SeasonTourPlan.shotFile(3, "1893-05", "LEAGUE_DETAIL"));
        Map<String, Integer> counts = new HashMap<>();
        assertEquals("none", SeasonTourPlan.counts(counts));
        SeasonTourPlan.count(counts, "MARRON_NOTICE");
        SeasonTourPlan.count(counts, "LEAGUE_DRAW");
        SeasonTourPlan.count(counts, "MARRON_NOTICE");
        SeasonTourPlan.count(counts, null);
        assertEquals("LEAGUE_DRAW=1, MARRON_NOTICE=2, untyped=1", SeasonTourPlan.counts(counts));
    }
}
