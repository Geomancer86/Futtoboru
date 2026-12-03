package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.SplittableRandom;

import org.junit.jupiter.api.Test;

/**
 * E-19b-6: the squared view test of {@link PerceptionSystem#behind} gives the old quotient's answer
 * ({@link PerceptionSystem#behindExact}) on random field geometry and right at the edges (the cone limit and the
 * 1e-6 m near cut), for the default limit and others of both signs; and the shortened noise draw
 * ({@link PerceptionSystem#unit}) is the old one's double, bit for bit.
 */
class PerceptionBehindTest {

    private static final double[] LIMITS = {-0.2, -1, -0.999, -0.5, -1e-9, 0, 1e-9, 0.2, 0.5, 0.999, 1, -0.7071};

    private static void check(double dx, double dy, double fx, double fy, double lim) {
        // as the system computes them: the square length, its root, the dot on the facing
        checkRaw(dx * fx + dy * fy, dx * dx + dy * dy, lim);
    }

    /** Both new forms ({@code behind} and the branch-free {@code side}) give the old quotient's answer. */
    private static void checkRaw(double dot, double d2, double lim) {
        double d = Math.sqrt(d2);
        boolean old = PerceptionSystem.behindExact(dot, d, lim);
        assertEquals(old, PerceptionSystem.behind(dot, d2, d, lim, lim * lim),
                () -> "behind: dot " + dot + " d2 " + d2 + " lim " + lim);
        assertEquals(old ? 1 : 0, PerceptionSystem.side(dot, d2, d, lim, lim * lim),
                () -> "side: dot " + dot + " d2 " + d2 + " lim " + lim);
    }

    @Test
    void randomFieldGeometryMatchesTheQuotient() {
        SplittableRandom r = new SplittableRandom(6);
        for (int n = 0; n < 1_000_000; n++) {
            double a = r.nextDouble(-Math.PI, Math.PI);
            double scale = r.nextInt(4) == 0 ? 1e-5 : 120;
            check(r.nextDouble(-scale, scale), r.nextDouble(-scale, scale), Math.cos(a), Math.sin(a),
                    LIMITS[r.nextInt(LIMITS.length)]);
        }
    }

    @Test
    void targetsOnTheConeEdgeMatchTheQuotient() {
        SplittableRandom r = new SplittableRandom(19);
        for (int n = 0; n < 200_000; n++) {
            double lim = LIMITS[r.nextInt(LIMITS.length)];
            double d2 = Math.pow(10, r.nextDouble(-11.9, 4.5));
            double d = Math.sqrt(d2);
            double dot = lim * d; // the quotient sits on the limit; walk a few ulps either way
            for (int k = 0; k < 6; k++) {
                dot = Math.nextDown(dot);
            }
            for (int k = 0; k < 13; k++) {
                checkRaw(dot, d2, lim);
                checkRaw(dot, Math.nextUp(d2), lim);
                checkRaw(dot, Math.nextDown(d2), lim);
                dot = Math.nextUp(dot);
            }
            // a real direction on the edge: the facing turned acos(lim) away from the target
            double t = r.nextDouble(-Math.PI, Math.PI);
            double edge = Math.acos(Math.max(-1, Math.min(1, lim)));
            double eps = (r.nextDouble() - 0.5) * 1e-12;
            check(d * Math.cos(t), d * Math.sin(t), Math.cos(t + edge + eps), Math.sin(t + edge + eps), lim);
        }
    }

    @Test
    void theNoiseDrawIsTheOldDoubleBitForBit() {
        long[] edges = {0, 1, 2, (1L << 52) - 1, 1L << 52, (1L << 52) + 1, (1L << 53) - 2, (1L << 53) - 1};
        for (long k : edges) {
            assertEquals(Double.doubleToRawLongBits(PerceptionSystem.unitBefore(k)),
                    Double.doubleToRawLongBits(PerceptionSystem.unit(k)), () -> "k " + k);
        }
        SplittableRandom r = new SplittableRandom(53);
        for (int n = 0; n < 2_000_000; n++) {
            long k = r.nextLong() >>> 11;
            assertEquals(Double.doubleToRawLongBits(PerceptionSystem.unitBefore(k)),
                    Double.doubleToRawLongBits(PerceptionSystem.unit(k)), () -> "k " + k);
        }
    }

    @Test
    void theNearCutMatchesTheQuotient() {
        SplittableRandom r = new SplittableRandom(35);
        double[] around = {1e-12, 0.99e-12, 1.01e-12};
        for (double base : around) {
            double d2 = base;
            for (int k = 0; k < 2000; k++) {
                d2 = Math.nextDown(d2);
            }
            for (int k = 0; k < 4000; k++) {
                double lim = LIMITS[r.nextInt(LIMITS.length)];
                double d = Math.sqrt(d2);
                checkRaw(-d, d2, lim);
                checkRaw(d, d2, lim);
                checkRaw(lim * d, d2, lim);
                checkRaw(0.0, d2, lim);
                checkRaw(-0.0, d2, lim);
                d2 = Math.nextUp(d2);
            }
        }
        for (double lim : LIMITS) {
            checkRaw(0.0, 0.0, lim);
            checkRaw(-0.0, 0.0, lim);
            checkRaw(Double.MIN_VALUE, 1, lim);
            checkRaw(-Double.MIN_VALUE, 1, lim);
            checkRaw(-1e-170, 1e4, lim);
            checkRaw(1e-170, 1e4, lim);
        }
    }
}
