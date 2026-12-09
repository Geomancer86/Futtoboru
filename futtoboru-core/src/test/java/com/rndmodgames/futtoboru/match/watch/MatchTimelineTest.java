package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** FUT-03 D-13: the timeline's marks, places and colours from the event log, headless. */
class MatchTimelineTest {

    private static final int HZ = 30;
    private static final long MINUTE = 60L * HZ;

    private static MatchEventLog log() {
        MatchEventLog log = new MatchEventLog(HZ, 45, 0, 0);
        log.add(10 * MINUTE, MatchEventType.GOAL, Team.HOME.ordinal(), 3, -1, 40, 0, 0);
        log.add(20 * MINUTE, MatchEventType.SHOT, Team.AWAY.ordinal(), 3, -1, 40, 0, 0);
        log.add(30 * MINUTE, MatchEventType.INJURY, Team.AWAY.ordinal(), 14, -1, 0, 0, 1);
        log.add(45 * MINUTE, MatchEventType.HALF_TIME, Team.HOME.ordinal(), -1, -1, 0, 0, 0);
        log.add(60 * MINUTE, MatchEventType.SENDING_OFF, Team.HOME.ordinal(), 5, -1, 0, 0, 0);
        log.add(70 * MINUTE, MatchEventType.GOAL, Team.AWAY.ordinal(), 17, -1, -40, 0, 0);
        return log;
    }

    @Test
    void marksAreGoalsCardsInjuriesAndTheInterval() {
        List<MatchTimeline.Mark> marks = MatchTimeline.marksOf(log(), 99);
        assertEquals(5, marks.size()); // the shot is not marked
        assertEquals(MatchTimeline.Kind.GOAL, marks.get(0).kind());
        assertEquals(Team.HOME, marks.get(0).side());
        assertEquals(MatchTimeline.Kind.INJURY, marks.get(1).kind());
        assertEquals(MatchTimeline.Kind.HALF_TIME, marks.get(2).kind());
        assertNull(marks.get(2).side());
        assertEquals(MatchTimeline.Kind.CARD, marks.get(3).kind());
        assertEquals(Team.AWAY, marks.get(4).side());
    }

    @Test
    void onlyTheEventsShownSoFarAreMarked() {
        assertEquals(1, MatchTimeline.marksOf(log(), 2).size()); // the goal and the shot
        assertTrue(MatchTimeline.marksOf(log(), 0).isEmpty());
    }

    @Test
    void placesRunAlongTheRule() {
        MatchEventLog log = log();
        int span = MatchTimeline.spanMinutes(log, MatchTimeline.marksOf(log, 99));
        assertEquals(90, span);
        assertEquals(0f, MatchTimeline.xOf(0, span, 300f));
        assertEquals(150f, MatchTimeline.xOf(45, span, 300f));
        assertEquals(300f, MatchTimeline.xOf(90, span, 300f));
        assertEquals(300f, MatchTimeline.xOf(120, span, 300f)); // never off the end
    }

    @Test
    void coloursComeFromTheTheme() {
        for (MatchTimeline.Kind k : MatchTimeline.Kind.values()) {
            assertTrue(MatchTimeline.colourToken(k).startsWith("ticker."), k.name());
        }
        assertTrue(MatchTimeline.marks(MatchEventType.GOAL));
        assertTrue(!MatchTimeline.marks(MatchEventType.SHOT));
    }
}
