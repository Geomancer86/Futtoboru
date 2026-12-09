package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/** WATCH-QOL: the "next incident" search over the event log and the jump the watch screen runs to it. */
class NextIncidentTest {

    private static final int HZ = 30;

    @Test
    void incidentsAreGoalsDisputesInjuriesSendingsOffAndPenalties() {
        for (MatchEventType t : new MatchEventType[] { MatchEventType.GOAL, MatchEventType.DISPUTED_GOAL,
                MatchEventType.INJURY, MatchEventType.SENDING_OFF, MatchEventType.PENALTY }) {
            assertTrue(NextIncident.isIncident(t), t.name());
        }
        for (MatchEventType t : new MatchEventType[] { MatchEventType.SHOT, MatchEventType.SAVE, MatchEventType.FOUL,
                MatchEventType.PASS, MatchEventType.HALF_TIME, MatchEventType.KICK_OFF, MatchEventType.CORNER }) {
            assertFalse(NextIncident.isIncident(t), t.name());
        }
        assertFalse(NextIncident.isIncident(null));
    }

    @Test
    void theSearchFindsTheFirstIncidentFromAnIndex() {
        MatchEventLog log = new MatchEventLog(HZ, 45, -1, 0);
        log.add(10, MatchEventType.KICK_OFF, 0, -1, -1, 0, 0, 0);
        log.add(200, MatchEventType.SHOT, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0);
        log.add(400, MatchEventType.INJURY, 1, MatchEvent.ref(1, 3), -1, 0, 0, 0);
        log.add(500, MatchEventType.FOUL, 1, MatchEvent.ref(1, 4), -1, 0, 0, 0);
        log.add(900, MatchEventType.GOAL, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0);
        assertEquals(2, NextIncident.next(log, 0));
        assertEquals(2, NextIncident.next(log, 2));
        assertEquals(4, NextIncident.next(log, 3));
        assertEquals(-1, NextIncident.next(log, 5), "none logged yet");
        assertEquals(-1, NextIncident.next(null, 0));
        assertEquals(2, NextIncident.next(log, -4));
    }

    /** MATCH-UX-3: the transport bar's Next incident lands on the next key event's tick, and Highlights/Full toggles */
    @Test
    void nextIncidentJumpsToTheNextKeyEventTick() {
        MatchEventLog log = new MatchEventLog(HZ, 45, -1, 0);
        log.add(10, MatchEventType.KICK_OFF, 0, -1, -1, 0, 0, 0);
        log.add(200, MatchEventType.SHOT, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0);
        log.add(400, MatchEventType.INJURY, 1, MatchEvent.ref(1, 3), -1, 0, 0, 0);
        log.add(900, MatchEventType.GOAL, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0);
        assertEquals(400, NextIncident.nextTick(log, 0));
        assertEquals(900, NextIncident.nextTick(log, 400), "strictly after the tick it is on");
        assertEquals(-1, NextIncident.nextTick(log, 900));
        assertEquals(-1, NextIncident.nextTick(null, 0));
        assertEquals(MatchEventLevel.FULL, TransportBar.toggled(MatchEventLevel.KEY));
        assertEquals(MatchEventLevel.KEY, TransportBar.toggled(MatchEventLevel.EXTENDED));
    }

    @Test
    void theButtonWorksOnlyWhileTheMatchIsOnScreen() {
        assertTrue(NextIncident.canJump(false, false, false, false, ClipPlayback.Phase.LIVE, false));
        assertTrue(NextIncident.canJump(false, false, false, false, ClipPlayback.Phase.JUMP, false), "between clips");
        assertFalse(NextIncident.canJump(false, false, false, false, ClipPlayback.Phase.LEAD_IN, false));
        assertFalse(NextIncident.canJump(true, false, false, false, ClipPlayback.Phase.LIVE, false), "pre-match");
        assertFalse(NextIncident.canJump(false, true, false, false, ClipPlayback.Phase.LIVE, false), "skipping");
        assertFalse(NextIncident.canJump(false, false, true, false, ClipPlayback.Phase.LIVE, false), "full time");
        assertFalse(NextIncident.canJump(false, false, false, true, ClipPlayback.Phase.LIVE, false), "replay");
        assertFalse(NextIncident.canJump(false, false, false, false, ClipPlayback.Phase.LIVE, true), "panel open");
    }

    /** At Full the jump runs past the shots and fouls, stops on the injury with a key lead-in, then plays on live. */
    @Test
    void theJumpStopsOnTheNextIncidentAtFull() {
        Script s = new Script(List.of(ev(300, MatchEventLevel.EXTENDED, false), ev(700, MatchEventLevel.FULL, false),
                ev(1500, MatchEventLevel.KEY, true), ev(2400, MatchEventLevel.KEY, true)), 3000);
        ClipPlayback p = new ClipPlayback(MatchEventLevel.FULL, HZ);
        s.run(100, p);
        assertEquals(ClipPlayback.Phase.LIVE, p.phase(), "Full plays every tick");
        assertTrue(p.jumpToIncident(s));
        assertTrue(p.incidentJump());
        while (!p.afterJumpTick(s)) {
            s.step();
        }
        assertEquals(1500, s.tick(), "the world stops on the incident's tick");
        assertEquals(1500, p.target());
        assertEquals(ClipPlayback.Phase.LEAD_IN, p.phase());
        assertEquals(ClipPlayback.leadTicks(MatchEventLevel.KEY, HZ), p.leadIn());
        assertFalse(p.incidentJump());
        p.leadInDone();
        s.run(50, p);
        assertEquals(ClipPlayback.Phase.LIVE, p.phase(), "Full goes on live after the clip");
    }

    /** At Key, a jump between clips turns into a jump to the next incident; the level's clips go on after it. */
    @Test
    void aJumpBetweenClipsGoesOnToTheIncident() {
        Script s = new Script(List.of(ev(600, MatchEventLevel.KEY, false), ev(1800, MatchEventLevel.KEY, true),
                ev(2600, MatchEventLevel.KEY, false)), 3000);
        ClipPlayback p = new ClipPlayback(MatchEventLevel.KEY, HZ);
        p.start(s);
        assertEquals(ClipPlayback.Phase.JUMP, p.phase());
        assertTrue(p.jumpToIncident(s));
        while (!p.afterJumpTick(s)) {
            s.step();
        }
        assertEquals(1800, p.target(), "the key event at 600 is passed over");
        assertEquals(ClipPlayback.Phase.LEAD_IN, p.phase());
        p.leadInDone();
        s.run(ClipPlayback.afterTicks(MatchEventLevel.KEY, HZ) + 1, p);
        assertEquals(ClipPlayback.Phase.JUMP, p.phase(), "back to the level's own clips");
        while (!p.afterJumpTick(s)) {
            s.step();
        }
        assertEquals(2600, p.target());
    }

    @Test
    void noIncidentLeftEndsTheJumpAtFullTimeAndNoneStartsAfter() {
        Script s = new Script(List.of(ev(300, MatchEventLevel.EXTENDED, false)), 1000);
        ClipPlayback p = new ClipPlayback(MatchEventLevel.FULL, HZ);
        s.run(10, p);
        assertTrue(p.jumpToIncident(s));
        while (!p.afterJumpTick(s)) {
            s.step();
        }
        assertTrue(s.finished());
        assertEquals(ClipPlayback.Phase.LIVE, p.phase());
        assertFalse(p.incidentJump());
        assertFalse(p.jumpToIncident(s), "nothing to run on to after full time");
    }

    private static Ev ev(long tick, MatchEventLevel level, boolean incident) {
        return new Ev(tick, level, incident);
    }

    private record Ev(long tick, MatchEventLevel level, boolean incident) {
    }

    /** A scripted match: one tick per step, each event logged when its tick comes. */
    private static final class Script implements ClipPlayback.Feed {
        private final List<Ev> all;
        private final long end;
        private final List<Ev> logged = new ArrayList<>();
        private long tick;

        Script(List<Ev> all, long end) {
            this.all = all;
            this.end = end;
        }

        void step() {
            if (!finished()) {
                tick++;
            }
            while (logged.size() < all.size() && all.get(logged.size()).tick() <= tick) {
                logged.add(all.get(logged.size()));
            }
        }

        /** live frames: n ticks, the playback told after each */
        void run(int n, ClipPlayback p) {
            for (int i = 0; i < n; i++) {
                step();
                p.afterLive(this);
            }
        }

        @Override
        public long tick() {
            return tick;
        }

        @Override
        public boolean finished() {
            return tick >= end;
        }

        @Override
        public int events() {
            return logged.size();
        }

        @Override
        public long eventTick(int i) {
            return logged.get(i).tick();
        }

        @Override
        public MatchEventLevel eventLevel(int i) {
            return logged.get(i).level();
        }

        @Override
        public boolean incident(int i) {
            return logged.get(i).incident();
        }
    }
}
