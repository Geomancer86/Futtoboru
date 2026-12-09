package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.BitSet;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.watch.ClipPlayback.Scripted;

/** MD-02d: which ticks the pitch shows for a scripted event list at key, extended and full. */
class ClipPlaybackTest {

    private static final int HZ = 30;
    private static final long END = 6000;
    private static final MatchEventLevel KEY = MatchEventLevel.KEY;
    private static final MatchEventLevel EXT = MatchEventLevel.EXTENDED;
    private static final MatchEventLevel FULL = MatchEventLevel.FULL;

    /** kick-off, a shot, a goal with a refused appeal and a save after it, half-time, a late shot, full time */
    private static final List<Scripted> EVENTS = List.of(
            new Scripted(1, KEY),
            new Scripted(1000, EXT),
            new Scripted(3000, KEY),
            new Scripted(3005, FULL),
            new Scripted(3100, EXT),
            new Scripted(4500, KEY),
            new Scripted(5500, EXT),
            new Scripted(END, KEY));

    /** A scripted match: one tick per step, each event logged when its tick comes. */
    private static final class Script implements ClipPlayback.Feed {
        private final List<Scripted> all;
        private long tick;
        private int logged;

        Script(List<Scripted> all) {
            this.all = all;
        }

        void step() {
            if (!finished()) {
                tick++;
            }
            while (logged < all.size() && all.get(logged).tick() <= tick) {
                logged++;
            }
        }

        @Override
        public long tick() {
            return tick;
        }

        @Override
        public boolean finished() {
            return tick >= END;
        }

        @Override
        public int events() {
            return logged;
        }

        @Override
        public long eventTick(int i) {
            return all.get(i).tick();
        }

        @Override
        public MatchEventLevel eventLevel(int i) {
            return all.get(i).level();
        }
    }

    /**
     * Drives the playback as the watch screen does (live ticks one by one, jumps run ahead, the lead-in shown from the
     * recording) and returns the ticks shown; {@code switches} changes the level when the world reaches a tick. Also
     * checks that every tick was simulated, whatever was shown.
     */
    private static BitSet drive(MatchEventLevel level, Map<Long, MatchEventLevel> switches) {
        Script feed = new Script(EVENTS);
        ClipPlayback pb = new ClipPlayback(level, HZ);
        BitSet shown = new BitSet();
        pb.start(feed);
        int guard = 0;
        while (!feed.finished()) {
            assertTrue(guard++ < 100_000, "the playback must reach full time");
            switch (pb.phase()) {
            case LIVE:
                feed.step();
                shown.set((int) feed.tick());
                pb.setLevel(switches.get(feed.tick()));
                pb.afterLive(feed);
                break;
            case JUMP:
                do {
                    feed.step();
                    pb.setLevel(switches.get(feed.tick()));
                } while (!pb.afterJumpTick(feed));
                for (long t = pb.target() - pb.leadIn() + 1; t <= pb.target(); t++) {
                    shown.set((int) t);
                }
                pb.leadInDone();
                break;
            default:
                throw new AssertionError("a lead-in is played and closed in the jump step");
            }
        }
        assertEquals(END, feed.tick(), "every tick is simulated at every level");
        return shown;
    }

    private static BitSet drive(MatchEventLevel level) {
        return drive(level, Map.of());
    }

    @Test
    void fullShowsEveryTick() {
        BitSet shown = drive(FULL);
        assertEquals(END, shown.cardinality());
        assertEquals(ClipPlayback.plannedTicks(EVENTS, FULL, HZ, END), shown);
    }

    @Test
    void keyShowsOnlyClipsAroundKeyEvents() {
        BitSet shown = drive(KEY);
        assertEquals(ClipPlayback.plannedTicks(EVENTS, KEY, HZ, END), shown);
        int lead = ClipPlayback.leadTicks(KEY, HZ);
        int after = ClipPlayback.afterTicks(KEY, HZ);
        assertEquals(240, lead, "8 s at 30 Hz (placeholder)");
        assertEquals(120, after, "4 s at 30 Hz (placeholder)");
        // kick-off: from the first tick to 4 s after
        assertTrue(shown.get(1));
        assertTrue(shown.get(1 + after));
        assertFalse(shown.get(2 + after));
        // the goal: 8 s up to it, 4 s after; the refused appeal inside the clip changes nothing
        assertFalse(shown.get(3000 - lead));
        assertTrue(shown.get(3000 - lead + 1));
        assertTrue(shown.get(3000 + after));
        assertFalse(shown.get(3000 + after + 1));
        // shots and saves are not shown at key
        assertFalse(shown.get(1000));
        assertFalse(shown.get(5500));
        // full time: the lead-up to the last tick
        assertTrue(shown.get((int) END));
        assertEquals(1 + after + (lead + after) * 2 + lead, shown.cardinality());
    }

    @Test
    void extendedAddsShotsAndSavesWithShorterClips() {
        BitSet shown = drive(EXT);
        assertEquals(ClipPlayback.plannedTicks(EVENTS, EXT, HZ, END), shown);
        int lead = ClipPlayback.leadTicks(EXT, HZ);
        int after = ClipPlayback.afterTicks(EXT, HZ);
        assertTrue(shown.get(1000));
        assertTrue(shown.get(1000 - lead + 1));
        assertFalse(shown.get(1000 - lead));
        assertTrue(shown.get(5500 + after));
        // the goal's clip runs on into the save's (3100 - lead < 3000 + after): one clip, no jump between
        for (int t = 3000 - lead + 1; t <= 3100 + after; t++) {
            assertTrue(shown.get(t), "tick " + t);
        }
        assertFalse(shown.get(2000));
        assertTrue(shown.cardinality() > drive(KEY).cardinality());
    }

    @Test
    void aSwitchTakesEffectFromTheNextEvent() {
        // extended -> key inside the shot's clip: the clip ends as planned, the save at 3100 gets no clip of its own
        BitSet toKey = drive(EXT, Map.of(1001L, KEY));
        int extAfter = ClipPlayback.afterTicks(EXT, HZ);
        assertTrue(toKey.get(1000 + extAfter));
        assertFalse(toKey.get(1000 + extAfter + 1));
        assertTrue(toKey.get(3000 + ClipPlayback.afterTicks(KEY, HZ)));
        assertFalse(toKey.get(3100 + ClipPlayback.afterTicks(KEY, HZ) + 1));
        assertFalse(toKey.get(5500));

        // key -> full during the jump after kick-off: from then on every tick shows
        BitSet toFull = drive(KEY, Map.of(500L, FULL));
        assertFalse(toFull.get(400));
        for (int t = 501; t <= END; t++) {
            assertTrue(toFull.get(t), "tick " + t);
        }

        // full -> key in open play: the next thing shown is the next key event's clip
        BitSet fullToKey = drive(FULL, Map.of(2000L, KEY));
        assertTrue(fullToKey.get(2000));
        assertFalse(fullToKey.get(2001));
        assertTrue(fullToKey.get(3000));
    }

    @Test
    void theCardIsDueOnlyWhenPlayWasReallySkipped() {
        Script feed = new Script(EVENTS);
        ClipPlayback pb = new ClipPlayback(KEY, HZ);
        pb.start(feed);
        assertEquals(ClipPlayback.Phase.JUMP, pb.phase(), "nothing at tick 0: jump to the kick-off");
        feed.step();
        assertTrue(pb.afterJumpTick(feed));
        assertEquals(ClipPlayback.Phase.LIVE, pb.phase(), "a one-tick lead-in is no lead-in");
        assertFalse(pb.skippedTicks());
        while (pb.phase() == ClipPlayback.Phase.LIVE) {
            feed.step();
            pb.afterLive(feed);
        }
        assertEquals(ClipPlayback.Phase.JUMP, pb.phase());
        long from = feed.tick();
        assertFalse(pb.cardDue(from + ClipPlayback.leadTicks(KEY, HZ)), "within a lead-in nothing is skipped yet");
        assertTrue(pb.cardDue(from + ClipPlayback.leadTicks(KEY, HZ) + 1));
        do {
            feed.step();
        } while (!pb.afterJumpTick(feed));
        assertEquals(ClipPlayback.Phase.LEAD_IN, pb.phase());
        assertEquals(3000, pb.target());
        assertEquals(ClipPlayback.leadTicks(KEY, HZ), pb.leadIn());
        assertTrue(pb.cardDue(feed.tick()));
        assertEquals(3000 - ClipPlayback.leadTicks(KEY, HZ) + 1, pb.resumeTick());
        pb.leadInDone();
        assertEquals(ClipPlayback.Phase.LIVE, pb.phase());
        assertFalse(pb.cardDue(feed.tick()));
    }
}
