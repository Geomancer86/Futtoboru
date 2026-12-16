package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;

/** A-02: the per-minute state-hash trail and the first-bad-minute reporter. */
@Tag("slow") // D111: 2.2 s, over the 2 s of a per-merge test
class StateTrailTest {

    private static StateTrail trail(int hz, long... hashes) {
        StateTrail t = new StateTrail(hz);
        for (long h : hashes) {
            t.add(h);
        }
        return t;
    }

    @Test
    void firstDivergenceNamesTheFirstDifferingMinute() {
        StateTrail a = trail(30, 1, 2, 3, 4);
        assertEquals(-1, StateTrail.firstDivergence(a, trail(30, 1, 2, 3, 4)));
        assertNull(StateTrail.report(a, trail(30, 1, 2, 3, 4)));
        assertEquals(2, StateTrail.firstDivergence(a, trail(30, 1, 2, 9, 4)));
        assertEquals(0, StateTrail.firstDivergence(a, trail(30, 7, 2, 3, 4)));
        assertEquals(3, StateTrail.firstDivergence(a, trail(30, 1, 2, 3)), "a missing minute differs");
        assertEquals(0, StateTrail.firstDivergence(a, trail(15, 1, 2, 3, 4)), "another clock");
        String r = StateTrail.report(a, trail(30, 1, 2, 0xabc, 4));
        assertTrue(r.startsWith("first bad minute 2: abc, expected 3"), r);
        assertTrue(r.contains("last good minute 1"), r);
        assertTrue(StateTrail.report(a, trail(30, 1, 2, 3)).contains("first bad minute 3: missing"));
    }

    @Test
    void encodeRoundTripsEveryBit() {
        StateTrail a = trail(15, 0, -1L, 0x8000000000000000L, 0x6b5eda80ffc22bc7L);
        String text = a.encode();
        assertTrue(text.startsWith("tickHz=15\n0 0\n1 ffffffffffffffff\n"), text);
        StateTrail b = StateTrail.decode("# comment\n" + text + "\n");
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertEquals(0x6b5eda80ffc22bc7L, b.at(3));
        assertThrows(IllegalArgumentException.class, () -> StateTrail.decode("0 1\n"));
        assertThrows(IllegalArgumentException.class, () -> StateTrail.decode("tickHz=30\n1 1\n"));
        assertThrows(IndexOutOfBoundsException.class, () -> b.at(4));
    }

    @Test
    void theTrailGrowsBeyondItsFirstCapacity() {
        StateTrail t = new StateTrail(30);
        for (int i = 0; i < 300; i++) {
            t.add(i);
        }
        assertEquals(300, t.size());
        assertEquals(299, t.at(299));
    }

    private static EcsMatchInput shortMatch() {
        return new EcsMatchInput("trail", new UniformPitch(Surface.WET, 0.6), 0.0, 3);
    }

    private static RandomSource rng() {
        return RandomSource.seeded(1888L).fork("match:trail");
    }

    @Test
    void aMatchRecordsKickOffAndEveryMinuteAndEndsOnTheFinalHash() {
        EcsMatchEngine engine = new EcsMatchEngine();
        StateTrails.Run run = StateTrails.play(engine, shortMatch(), rng());
        assertEquals(7, run.trail().size(), "kick-off + two 3-minute halves");
        assertEquals(30, run.trail().tickHz());
        assertEquals(run.result().finalStateHash(), run.trail().at(6));
        assertEquals(run.result(), engine.play(shortMatch(), rng()), "recording the trail moves no bit");
        assertEquals(-1, StateTrails.firstBadMinute(run, StateTrails.play(engine, shortMatch(), rng())));
    }

    @Test
    void twoRunsThatPartAreReportedAtTheFirstBadMinute() {
        EcsMatchEngine engine = new EcsMatchEngine();
        StateTrails.Run good = StateTrails.play(engine, shortMatch(), rng());
        long minute2 = 2L * 60 * engine.params().tickHz;
        StateTrails.Run bad = StateTrails.play(engine, shortMatch(), rng(), minute2, world -> {
            for (Entity e : world.engine().getEntitiesFor(Families.all(BallComponent.class))) {
                e.getComponent(BallComponent.class).x += 1e-9;
            }
        });
        assertEquals(3, StateTrails.firstBadMinute(good, bad), "nudged after minute 2, so minute 3 is the first bad");
        String r = StateTrails.report(good, bad);
        assertTrue(r.startsWith("first bad minute 3:"), r);
    }
}
