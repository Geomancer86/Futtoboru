package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** MATCH-UX-7 and MATCH-UX-10: the headline's words and life, and a click on a timeline mark, headless. */
class MatchHeadlineTest {

    private static final int HZ = 30;
    private static final long MINUTE = 60L * HZ;

    private static MatchEventLog log() {
        MatchEventLog log = new MatchEventLog(HZ, 45, 0, 0);
        log.add(10 * MINUTE, MatchEventType.GOAL, Team.HOME.ordinal(), 3, -1, 40, 0, 0);
        log.add(20 * MINUTE, MatchEventType.INJURY, Team.AWAY.ordinal(), 14, -1, 0, 0, MatchEvent.KNOCK);
        log.add(60 * MINUTE, MatchEventType.GOAL, Team.AWAY.ordinal(), 17, -1, -40, 0, 0);
        return log;
    }

    @Test
    void aGoalIsAHeadlineForFourSecondsThenItFadesAway() {
        MatchEventLog log = log();
        String words = MatchHeadline.textOf(log.get(0), "Ross");
        assertNotNull(words);
        assertTrue(words.contains("11"), words);
        assertNull(MatchHeadline.textOf(log.get(1), "Hunt"), "a knock is no headline");
        MatchHeadline h = new MatchHeadline();
        double t = log.get(0).tick() / (double) HZ;
        assertEquals(0f, h.alpha(t));
        h.show(words, t);
        assertEquals(words, h.text());
        assertEquals(1f, h.alpha(t + 3.9));
        assertTrue(h.alpha(t + 4.5) > 0f && h.alpha(t + 4.5) < 1f);
        assertEquals(0f, h.alpha(t + 5.1));
        h.show(null, t + 6); // nothing new: the line stays as it was
        assertEquals(0f, h.alpha(t + 6));
    }

    @Test
    void aClickOnAMarkFindsItsIncidentAndSkipsTheInterval() {
        MatchEventLog log = log();
        List<MatchTimeline.Mark> marks = MatchTimeline.marksOf(log, 99);
        float width = 900f;
        int span = MatchTimeline.spanMinutes(log, marks);
        float x = MatchTimeline.xOf(60, span, width);
        MatchTimeline.Mark hit = MatchTimeline.markAt(marks, span, width, x + 2f, 12f);
        assertNotNull(hit);
        assertEquals(60 * MINUTE, hit.tick());
        assertSame(marks.get(2), hit);
        assertNull(MatchTimeline.markAt(marks, span, width, MatchTimeline.xOf(40, span, width), 12f));
    }

    /** MATCH-UX-12: a push or a trip given, and the free kick it brings, are Full or Extended: the Key ticker prints neither */
    @Test
    void routineFreeKicksAreNotKeyEvents() {
        MatchEventLog log = new MatchEventLog(HZ, 45, 0, 0);
        log.add(5 * MINUTE, MatchEventType.FOUL, Team.HOME.ordinal(), 3, 20, 10, 0, MatchEvent.appeal(-1, -1, false, -1, true, 7));
        log.add(5 * MINUTE, MatchEventType.FREE_KICK, Team.AWAY.ordinal(), -1, -1, 10, 0, 0);
        log.add(6 * MINUTE, MatchEventType.GOAL, Team.AWAY.ordinal(), 17, -1, -40, 0, 0);
        assertTrue(!MatchTickerText.passes(com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel.KEY, log.get(0)));
        assertTrue(!MatchTickerText.passes(com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel.KEY, log.get(1)));
        assertTrue(MatchTickerText.passes(com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel.KEY, log.get(2)));
        assertTrue(MatchTickerText.passes(com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel.FULL, log.get(1)));
    }
}
