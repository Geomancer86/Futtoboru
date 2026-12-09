package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * FUT-03 D-15: the goal net (League clubs from 1891-92, from the era table) and the bulge when the ball crosses the line.
 * Pure geometry, view only: the net is a slack mesh behind the frame (lower at the back), and the bulge is a closed-form
 * damped bump of the mesh around the point the ball crossed, a function of the seconds since the goal alone, so a replay
 * or a fast-forward draws the same net at the same moment. Nothing here touches the simulation or the StateHash.
 */
public final class GoalNet {

    /** How deep the net runs behind the goal line, metres. placeholder (D30) */
    public static final double DEPTH_M = 1.8;
    /** The back of the net stands this share lower than the bar. placeholder (D30) */
    public static final double SAG = 0.4;
    /** Peak push of the back of the net, metres. placeholder (D30) */
    public static final double BULGE_M = 1.1;
    /** How long the net moves after a goal, seconds. */
    public static final double BULGE_S = 0.5;
    /** Reach of the bump around the crossing point, metres. */
    public static final double REACH_M = 1.3;
    /** Where the ball is taken to cross the plane of the goal, metres up (the event log keeps no height). */
    public static final double CROSS_Z_M = 0.8;
    private static final double RISE_S = 0.07;
    private static final double DECAY = 6.0;
    private static final double HZ = 2.5;

    private GoalNet() {
    }

    /**
     * The push (0..{@link #BULGE_M}, signed: it rebounds) of the net at the crossing point, {@code age} seconds after a
     * goal; 0 before it and after {@link #BULGE_S}.
     */
    public static double push(double age) {
        if (Double.isNaN(age) || age < 0 || age >= BULGE_S) {
            return 0;
        }
        double rise = Math.min(1, age / RISE_S);
        double fade = 1 - age / BULGE_S;
        return BULGE_M * rise * Math.exp(-age * DECAY) * Math.cos(2 * Math.PI * HZ * age) * fade;
    }

    /**
     * How far (metres, away from the pitch) the point of the mesh {@code frac} of the way back (0 = goal line, 1 = back
     * of the net) at ({@code y}, {@code z}) is pushed, {@code age} seconds after a ball crossed at ({@code y0},
     * {@link #CROSS_Z_M}).
     */
    public static double bulge(double age, double frac, double y, double z, double y0) {
        double p = push(age);
        if (p == 0) {
            return 0;
        }
        double dy = y - y0;
        double dz = z - CROSS_Z_M;
        return p * frac * Math.exp(-(dy * dy + dz * dz) / (2 * REACH_M * REACH_M));
    }

    /** Metres out from the goal line of a mesh point {@code frac} of the way back, with the bulge. */
    public static double depthAt(double frac, double age, double y, double z, double y0) {
        return DEPTH_M * frac + bulge(age, frac, y, z, y0);
    }

    /** Height of a mesh point {@code frac} back, {@code zFrac} (0..1) of the way up the net, for a bar at {@code bar}. */
    public static double heightAt(double frac, double zFrac, double bar) {
        return bar * (1 - SAG * frac) * zFrac;
    }
}
