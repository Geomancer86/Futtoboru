package com.rndmodgames.futtoboru.match.ecs.view;

/**
 * The camera director's maths (pure, headless): where the camera aims and how far it is zoomed in. It <i>leads the
 * play</i>: the aim is {@link #LEAD_M} metres ahead of the ball in the direction it travels (the direction itself is
 * smoothed, so a pass back does not whip the view); it eases a slight zoom in as the ball nears either goal; and it
 * reports a <i>restart</i> (the ball jumped, as at a kick-off or a goal kick) so the camera snaps back and the lead and
 * zoom reset. View state only: it never touches the simulation.
 */
public final class CameraDirector {

    /** Metres the aim leads the ball at full pace. */
    public static final double LEAD_M = 7.0;
    /** Ball speed (m/s along the pitch) that gives the full lead. */
    public static final double FULL_LEAD_SPEED_MPS = 9.0;
    /** How fast the lead direction follows the ball's, per second. */
    public static final double LEAD_RATE = 1.3;
    /** Distance from a goal line where the zoom starts, metres. */
    public static final double GOAL_ZONE_M = 30.0;
    /** The zoom at the goal line. */
    public static final double GOAL_ZOOM = 1.07;
    /** How fast the zoom eases, per second. */
    public static final double ZOOM_RATE = 1.6;
    /** A ball further than this from where it was last frame has been put somewhere (a restart). */
    public static final double RESTART_JUMP_M = 18.0;

    private double direction;
    private double zoom = 1;
    private double lastBallX = Double.NaN;
    private boolean restarted;

    /** The lead direction (-1..1) for a ball speed along the pitch. */
    public static double leadDirection(double ballVx) {
        double d = ballVx / FULL_LEAD_SPEED_MPS;
        return d < -1 ? -1 : (d > 1 ? 1 : d);
    }

    /** The zoom a ball at {@code ballX} asks for: 1 in midfield, {@link #GOAL_ZOOM} at a goal line (smooth). */
    public static double zoomFor(double ballX, double halfLength) {
        double into = (Math.abs(ballX) - (halfLength - GOAL_ZONE_M)) / GOAL_ZONE_M;
        double k = into < 0 ? 0 : (into > 1 ? 1 : into);
        k = k * k * (3 - 2 * k);
        return 1 + (GOAL_ZOOM - 1) * k;
    }

    /**
     * One frame.
     *
     * @param ballX      the interpolated ball, metres
     * @param ballVx     its speed along the pitch, m/s
     * @param dt         view seconds since the last frame (0 while paused)
     * @param halfLength half the pitch length, metres
     * @return the x the camera should follow
     */
    public double update(double ballX, double ballVx, double dt, double halfLength) {
        restarted = Double.isNaN(lastBallX) || Math.abs(ballX - lastBallX) > RESTART_JUMP_M;
        lastBallX = ballX;
        if (restarted) {
            direction = 0;
            zoom = 1;
            return ballX;
        }
        if (dt > 0) {
            direction += (leadDirection(ballVx) - direction) * (1 - Math.exp(-LEAD_RATE * dt));
            zoom += (zoomFor(ballX, halfLength) - zoom) * (1 - Math.exp(-ZOOM_RATE * dt));
        }
        return ballX + LEAD_M * direction;
    }

    /** The last {@link #update} saw a restart: the camera should snap to the ball. */
    public boolean restarted() {
        return restarted;
    }

    public double direction() {
        return direction;
    }

    public double zoom() {
        return zoom;
    }
}
