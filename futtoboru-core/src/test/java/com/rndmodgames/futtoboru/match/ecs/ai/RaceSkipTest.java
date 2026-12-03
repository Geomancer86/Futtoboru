package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

/**
 * PERF-1: {@link AiGeometry#raceCannotBeat} only skips margins that could not lower the running minimum, so a scan
 * with the skip returns the same bits as the full scan (here on random pitch-sized races, near-ties included).
 */
class RaceSkipTest {

    private static final double START = 0.15, REACH = 0.9, SPEED = 6.5;

    private static double margin(double q2, double ball) {
        return START + Math.max(0, Math.sqrt(q2) - REACH) / SPEED - ball;
    }

    @Test
    void aSkippedMarginNeverBeatsTheBest() {
        SplittableRandom r = new SplittableRandom(1888);
        int skipped = 0;
        for (int k = 0; k < 200_000; k++) {
            double q = r.nextDouble() * 60;
            double q2 = q * q;
            double ball = r.nextDouble() * 4;
            double m = margin(q2, ball);
            // a best right at the margin, a hair either side of it, or anywhere
            double best = switch (k % 4) {
                case 0 -> m;
                case 1 -> Math.nextUp(m);
                case 2 -> Math.nextDown(m);
                default -> -2 + r.nextDouble() * 12;
            };
            if (AiGeometry.raceCannotBeat(q2, START - ball, best, REACH, SPEED)) {
                skipped++;
                assertTrue(!(m < best), "skipped a margin " + m + " below best " + best);
            }
        }
        assertTrue(skipped > 10_000, "the skip should fire on far men: " + skipped);
    }

    @Test
    void theFirstManIsNeverSkipped() {
        assertEquals(false, AiGeometry.raceCannotBeat(1e6, START, AiGeometry.INF, REACH, SPEED));
        assertEquals(false, AiGeometry.raceCannotBeat(1e6, START, Double.POSITIVE_INFINITY, REACH, SPEED));
    }
}
