package com.rndmodgames.futtoboru.match.ecs.ai;

/**
 * Pure geometry for the player AI (split out of {@link DecisionSystem}, B-06): distances, clamps and the
 * time-to-ball quadratic. Static and allocation-free; the operations and their order are those the decision code has
 * always used, so every result is bit-identical.
 */
final class AiGeometry {

    /** "Never" / "nobody": larger than any time or distance on a pitch. */
    static final double INF = 1e9;

    private AiGeometry() {
    }

    /** Distance a ball at speed {@code v} decelerating at {@code a} covers in {@code t} (stopped at {@code tStop}). */
    static double travel(double v, double a, double tStop, double t) {
        return t < tStop ? v * t - 0.5 * a * t * t : v * v / (2 * a);
    }

    /** Smallest t >= 0 with |r + v t| = u t + reach, INF when never. */
    static double solve(double rx, double ry, double vx, double vy, double u, double reach) {
        double c = rx * rx + ry * ry - reach * reach;
        if (c <= 0) {
            return 0;
        }
        return solveTail(rx, ry, vx, vy, vx * vx + vy * vy, u, reach, c);
    }

    /** {@link #solve} with {@code vv = vx * vx + vy * vy} given (hoisted when vx, vy are the same for many calls). */
    static double solve(double rx, double ry, double vx, double vy, double vv, double u, double reach) {
        double c = rx * rx + ry * ry - reach * reach;
        if (c <= 0) {
            return 0;
        }
        return solveTail(rx, ry, vx, vy, vv, u, reach, c);
    }

    private static double solveTail(double rx, double ry, double vx, double vy, double vv, double u, double reach,
            double c) {
        double a = vv - u * u;
        double b = 2 * (rx * vx + ry * vy - u * reach);
        if (Math.abs(a) < 1e-9) {
            return b < 0 ? -c / b : INF;
        }
        double disc = b * b - 4 * a * c;
        if (disc < 0) {
            return INF;
        }
        double sq = Math.sqrt(disc);
        double t1 = (-b - sq) / (2 * a);
        double t2 = (-b + sq) / (2 * a);
        double lo = Math.min(t1, t2);
        double hi = Math.max(t1, t2);
        if (lo >= 0) {
            return lo;
        }
        return hi >= 0 ? hi : INF;
    }

    /**
     * The root of a minimum squared distance, as the old per-candidate scans returned it: INF when nothing was found,
     * and a root that is not below INF counts as not found (the old {@code d < INF} test).
     */
    static double rootOrInf(double best2) {
        if (best2 == Double.POSITIVE_INFINITY) {
            return INF;
        }
        double d = Math.sqrt(best2);
        return d < INF ? d : INF;
    }

    /**
     * PERF-1: true when a pass-race margin {@code m = (start + max(0, sqrt(q2) - reachM) / speed) - ball} is surely
     * not below {@code best}, so a scan keeping the smallest margin may skip it without its root and get the same bits.
     * {@code lb} is {@code start - ball} as computed (m is never below it: rounding is monotone and the reach term is
     * not negative). Otherwise the man's reach term would have to make up {@code best - lb}: skipped only when his
     * squared distance is beyond that by a micrometre plus a relative 1e-9, far above any rounding of m (pitch-sized
     * values, errors near 1e-14), so a margin that could win is always computed in full.
     */
    static boolean raceCannotBeat(double q2, double lb, double best, double reachM, double speed) {
        if (lb >= best) {
            return true;
        }
        double thr = (reachM + speed * (best - lb)) * (1 + 1e-9) + 1e-6;
        return q2 > thr * thr;
    }

    static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    /** Distance from (px, py) to the segment from (x0, y0) to (x1, y1). */
    static double segmentDist(double px, double py, double x0, double y0, double x1, double y1) {
        double sx = x1 - x0;
        double sy = y1 - y0;
        double len2 = sx * sx + sy * sy;
        double t = len2 > 1e-12 ? ((px - x0) * sx + (py - y0) * sy) / len2 : 0;
        t = t < 0 ? 0 : (t > 1 ? 1 : t);
        double qx = x0 + sx * t - px;
        double qy = y0 + sy * t - py;
        return Math.sqrt(qx * qx + qy * qy);
    }

    static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    static double clamp01(double v) {
        return clamp(v, 0, 1);
    }

    static double dist(double x0, double y0, double x1, double y1) {
        double dx = x1 - x0;
        double dy = y1 - y0;
        return Math.sqrt(dx * dx + dy * dy);
    }
}
