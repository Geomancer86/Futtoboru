package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.simulation.TacticSweepStats.Flag;
import com.rndmodgames.futtoboru.engine.simulation.TacticSweepStats.Interval;

/** TAC-12: the sweep's statistics on synthetic data (CI, Wilson, the luck band and the flags). */
class TacticSweepStatsTest {

    private static double[] sample(long seed, int n, double mean, double sd) {
        Random r = new Random(seed);
        double[] x = new double[n];
        for (int i = 0; i < n; i++) {
            x[i] = mean + sd * r.nextGaussian();
        }
        return x;
    }

    @Test
    void pointsAre3Win1Draw0Defeat() {
        assertEquals(3, TacticSweepStats.points(2, 1));
        assertEquals(1, TacticSweepStats.points(0, 0));
        assertEquals(0, TacticSweepStats.points(0, 3));
    }

    @Test
    void meanCiCoversTheTrueMeanAndShrinksWithN() {
        Interval small = TacticSweepStats.meanCi(sample(1, 100, 0.4, 1.3));
        Interval big = TacticSweepStats.meanCi(sample(1, 10000, 0.4, 1.3));
        assertTrue(small.lo() < 0.4 && 0.4 < small.hi(), small.toString());
        assertTrue(big.halfWidth() < small.halfWidth() / 5);
        assertEquals(1.96 * 1.3 / 100, big.halfWidth(), 0.005);
    }

    @Test
    void aZeroEffectIncludesZeroAndALargeOneDoesNot() {
        assertFalse(TacticSweepStats.meanCi(sample(2, 400, 0.0, 1.3)).excludesZero());
        assertTrue(TacticSweepStats.meanCi(sample(3, 400, 0.5, 1.3)).excludesZero());
    }

    @Test
    void wilsonIsInsideZeroOneAndKnownValues() {
        Interval w = TacticSweepStats.wilson(50, 100);
        assertEquals(0.5, w.mean(), 1e-9);
        assertEquals(0.404, w.lo(), 0.002);
        assertEquals(0.596, w.hi(), 0.002);
        Interval none = TacticSweepStats.wilson(0, 20);
        assertEquals(0.0, none.lo(), 1e-12);
        assertTrue(none.hi() > 0 && none.hi() < 0.2);
        assertEquals(1.0, TacticSweepStats.wilson(0, 0).hi(), 0);
    }

    @Test
    void dominantNeedsTheLuckBandAndAnIntervalAboveZero() {
        double band = 0.25;
        Interval[] none = {};
        assertEquals(Flag.DOMINANT, TacticSweepStats.flag(new Interval(0.4, 0.3, 0.5), none, true, false, band, 0.2));
        assertEquals(Flag.DOMINANT_COUNTERED,
                TacticSweepStats.flag(new Interval(0.4, 0.3, 0.5), none, true, true, band, 0.2));
        // 0.4 but the interval takes in 0 (too few matches): not dominant
        assertFalse(Flag.DOMINANT == TacticSweepStats.flag(new Interval(0.4, -0.2, 1.0), none, true, false, band, 0.2));
        // significant but inside the luck band: not dominant, and the effect shows
        assertNull(TacticSweepStats.flag(new Interval(0.1, 0.05, 0.15), none, true, false, band, 0.2));
        assertEquals(Flag.TRAP, TacticSweepStats.flag(new Interval(-0.4, -0.5, -0.3), none, true, false, band, 0.2));
    }

    @Test
    void uselessOnlyWhenPoweredAndNothingMoved() {
        double band = 0.25;
        Interval flat = new Interval(0.01, -0.1, 0.12);
        Interval wide = new Interval(0.01, -0.6, 0.62);
        Interval[] nothing = { new Interval(0, -0.1, 0.1), new Interval(0, -0.1, 0.1), new Interval(0, -1, 1) };
        Interval[] blurry = { new Interval(0, -0.5, 0.5), new Interval(0, -0.1, 0.1) };
        assertEquals(Flag.USELESS, TacticSweepStats.flag(flat, nothing, true, false, band, 0.2));
        assertEquals(Flag.UNDERPOWERED, TacticSweepStats.flag(wide, nothing, true, false, band, 0.2));
        // points are clear but the goals shifts are too blurry to rule an effect out
        assertEquals(Flag.UNDERPOWERED, TacticSweepStats.flag(flat, blurry, true, false, band, 0.2));
        // a goals-against shift that excludes 0 shows the stated effect
        Interval[] ga = { null, new Interval(-0.2, -0.3, -0.1) };
        assertNull(TacticSweepStats.flag(flat, ga, true, false, band, 0.2));
        // a step with no stated effect is never useless
        assertNull(TacticSweepStats.flag(flat, nothing, false, false, band, 0.2));
    }
}
