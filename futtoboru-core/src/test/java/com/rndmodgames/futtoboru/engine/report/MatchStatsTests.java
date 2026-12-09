package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/** F-12: team stats from a scripted event log, the instant fallback, possession sums to 100. */
class MatchStatsTests {

    private static MatchEventLog script() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        log.add(0, MatchEventType.KICK_OFF, 0, MatchEvent.ref(0, 8), -1, 0, 0, 1);
        log.add(300, MatchEventType.SHOT, 0, MatchEvent.ref(0, 6), -1, 30, 2, 0);
        log.add(310, MatchEventType.SAVE, 1, MatchEvent.ref(1, 0), MatchEvent.ref(0, 6), 49, 1, 4);
        log.add(400, MatchEventType.SHOT, 0, MatchEvent.ref(0, 8), -1, 30, 2, 0);
        log.add(410, MatchEventType.GOAL, 0, MatchEvent.ref(0, 8), -1, 50, 0, 0);
        log.add(500, MatchEventType.SHOT, 1, MatchEvent.ref(1, 8), -1, -30, 2, 0);
        log.add(600, MatchEventType.FOUL, 1, MatchEvent.ref(1, 1), MatchEvent.ref(0, 8), 10, -5,
                MatchEvent.appeal(1, 1, false, -1, true, 3));
        log.add(700, MatchEventType.OFFSIDE_APPEAL, 1, MatchEvent.ref(0, 9), -1, 10, 5,
                MatchEvent.appeal(1, 1, false, -1, true, 0));
        log.add(800, MatchEventType.INJURY, 0, MatchEvent.ref(0, 3), MatchEvent.ref(1, 4), 0, 0, MatchEvent.KNOCK);
        log.add(900, MatchEventType.FULL_TIME, -1, -1, -1, 0, 0, 1);
        return log;
    }

    @Test
    void countsComeFromTheEvents() {
        MatchStats s = MatchStats.fromEvents(script(), null);
        assertEquals(2, s.value(Row.SHOTS, true));
        assertEquals(1, s.value(Row.SHOTS, false));
        assertEquals(1, s.value(Row.GOALS, true));
        assertEquals(0, s.value(Row.GOALS, false));
        assertEquals(2, s.value(Row.ON_TARGET, true)); // the save and the goal
        assertEquals(1, s.value(Row.SAVES, false));
        assertEquals(1, s.value(Row.FOULS, false));
        assertEquals(1, s.value(Row.CHARGES, false));
        assertEquals(1, s.value(Row.OFFSIDES, true));
        assertEquals(1, s.value(Row.INJURIES, true));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.CORNERS, true));
        assertFalse(s.goalsOnly());
    }

    @Test
    void possessionSumsToOneHundred() {
        MatchStats s = MatchStats.fromEvents(script(), null);
        assertEquals(100, s.value(Row.POSSESSION, true) + s.value(Row.POSSESSION, false));
        assertTrue(s.value(Row.POSSESSION, true) > 50, "home kept the ball most of the time");
        MatchStats empty = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), null);
        assertEquals(50, empty.value(Row.POSSESSION, true));
        assertEquals(100, MatchStats.share(7, 5) + (100 - MatchStats.share(7, 5)));
    }

    @Test
    void instantMatchHasGoalsOnly() {
        MatchStats s = MatchStats.instant(3, 1);
        assertEquals(3, s.value(Row.GOALS, true));
        assertEquals(1, s.value(Row.GOALS, false));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.SHOTS, true));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.POSSESSION, false));
        assertTrue(s.goalsOnly());
    }

    @Test
    void savedFormRoundTripsAndTheStoredStatsWin() {
        MatchStats live = MatchStats.fromEvents(script(), null);
        MatchStats back = MatchStats.decode(live.encode());
        for (Row r : Row.values()) {
            assertEquals(live.value(r, true), back.value(r, true));
            assertEquals(live.value(r, false), back.value(r, false));
        }
        assertEquals(null, MatchStats.decode("junk"));
        assertEquals(null, MatchStats.decode("T1:1,2"));
        com.rndmodgames.futtoboru.data.Match m = new com.rndmodgames.futtoboru.data.Match();
        m.setHomeGoals(0);
        m.setAwayGoals(0);
        assertTrue(MatchStats.of(m).goalsOnly(), "no stats, no events: the instant fallback");
        m.setStats(live.encode());
        assertEquals(live.value(Row.SHOTS, true), MatchStats.of(m).value(Row.SHOTS, true));
    }

    @Test
    void rowsAreEraAware() {
        assertTrue(MatchStats.rows(1888).contains(Row.CORNERS));
        assertFalse(MatchStats.rows(1860).contains(Row.CORNERS));
    }
}
