package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.TickProfile;
import com.rndmodgames.futtoboru.match.ecs.ai.AiParams;

/** E-19e: perception and decision rates by distance to the ball, for the clock nobody watches. */
class AiBandsTest {

    private static final String JSON = "[{\"use\": \"watched\", \"tickHz\": 30, \"ballSubsteps\": 2,"
            + " \"thinkEveryTicks\": 3},"
            + "{\"use\": \"unwatched\", \"tickHz\": 15, \"ballSubsteps\": 4, \"thinkEveryTicks\": 2,"
            + " \"tuning\": {\"ai.wShot\": 1.2},"
            + " \"aiBands\": [{\"withinM\": 15, \"every\": 1}, {\"withinM\": 30, \"every\": 3}, {\"every\": 6}]}]";

    @Test
    void theDataSetsTheBandsOnTheLowClockOnly() {
        TickProfiles t = TickProfiles.parse(JSON);
        PhysicsParams low = t.apply(new PhysicsParams(), t.unwatched(null));
        assertArrayEquals(new double[] { 15, 30 }, low.ai.bandWithinM);
        assertArrayEquals(new int[] { 1, 3, 6 }, low.ai.bandEvery);
        assertEquals(1.2, low.ai.wShot, 0);
        PhysicsParams base = new PhysicsParams();
        assertSame(base, t.apply(base, t.watched()), "the watched clock is the engine's own params: not one bit moves");
        assertFalse(base.ai.banded());
    }

    @Test
    void aManThinksByHisDistanceToTheBall() {
        AiParams p = TickProfiles.parse(JSON).apply(new PhysicsParams(), new TickProfile(15, 4, 2)).ai;
        assertEquals(1, p.bandEvery(14.9 * 14.9));
        assertEquals(1, p.bandEvery(15 * 15));
        assertEquals(3, p.bandEvery(20 * 20));
        assertEquals(6, p.bandEvery(31 * 31));
    }

    @Test
    void farMenThinkOneOccasionInMAndStaySpreadOverTheTicks() {
        int every = 2;
        int men = 22;
        int m = 3;
        int[] perMan = new int[men];
        int min = Integer.MAX_VALUE;
        int max = 0;
        for (long tick = 0; tick < 6000; tick++) {
            int thinking = 0;
            for (int i = 0; i < men; i++) {
                if ((tick + i) % every == 0 && AiParams.bandThinks(tick, i, every, m)) {
                    perMan[i]++;
                    thinking++;
                }
            }
            if (tick >= every * m) {
                min = Math.min(min, thinking);
                max = Math.max(max, thinking);
            }
        }
        for (int i = 0; i < men; i++) {
            assertEquals(1000, perMan[i], "one think occasion in three, man " + i);
        }
        assertTrue(max - min <= 2, "even over the ticks: " + min + ".." + max);
        assertTrue(AiParams.bandThinks(7, 3, 2, 1), "a near man uses every occasion");
    }

    @Test
    void badBandsAreRefused() {
        PhysicsParams p = new PhysicsParams();
        assertThrows(IllegalArgumentException.class,
                () -> p.withAiBands(new double[] { 30, 15 }, new int[] { 1, 2, 3 }));
        assertThrows(IllegalArgumentException.class, () -> p.withAiBands(new double[] { 15 }, new int[] { 1 }));
        assertThrows(IllegalArgumentException.class, () -> p.withAiBands(new double[] { 15 }, new int[] { 1, 0 }));
    }
}
