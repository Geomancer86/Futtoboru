package com.rndmodgames.futtoboru.match.ecs.view;

import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * ANIM-06: the taker of a goal kick or a throw-in is drawn stepping back from the ball and running up to it. Pure view
 * state, headless: the simulation keeps him at the ball; the view shifts his drawn position along a back vector by an
 * offset that is a function of the seconds left until the restart is ready ({@code ttr}, from the play state's
 * {@code readyTick}), and is zero from {@code ttr <= runEnd} on: by the kick the drawn man is at his simulated spot.
 *
 * <p>Timeline (ttr falling): stands at the ball until {@code tStart}; steps back to {@code dist} metres facing the ball
 * ({@code backDur}), pauses, runs up ({@code runDur}) ending at {@code runEnd}. A goal kick ends at 0 (the kick follows),
 * a throw-in at 0.3 s (the overhead pose is held, then the throw). A man who was not at the ball when the window
 * opened (a late taker) gets no run-up: nothing would pop. No allocation.
 */
public final class SetPieceRunUp {

    /** Goal kick: step back 2.6 m (3-4 paces) over 1.3 s, pause, run up over 0.9 s to the kick. */
    static final double GK_START = 2.6, GK_BACK = 1.3, GK_RUN = 0.9, GK_END = 0.0, GK_DIST = 2.6;
    /** Throw-in: a short run: 2.0 m back over 0.8 s, pause, run in 0.7 s, then the ready pose 0.3 s. */
    static final double TI_START = 2.2, TI_BACK = 0.8, TI_RUN = 0.7, TI_END = 0.3, TI_DIST = 2.0;
    /** A taker this near the spot (m) when the window opens is run-up eligible. */
    static final double NEAR_M = 1.5;

    private int key = -1;
    private long armedFor = Long.MIN_VALUE;
    private boolean eligible;
    private boolean active;
    private boolean throwIn;
    private double bx, by, ox, oy, vx, vy, facing;
    private double lastTtr;

    /** Forgets the restart (play is on). */
    public void clear() {
        key = -1;
        active = false;
        ox = oy = vx = vy = 0;
        armedFor = Long.MIN_VALUE;
    }

    /**
     * Feeds one frame while a restart awaits.
     *
     * @param type      the awaited restart (only GOAL_KICK and THROW_IN get a run-up)
     * @param readyTick the play state's {@code readyTick} (names the restart)
     * @param ttr       seconds until the restart is ready (negative once it is)
     * @param takerKey  the man who will take it (view key), -1 none
     * @param takerDist his simulated distance from the spot, m
     */
    public void update(RestartType type, double spotX, double spotY, long readyTick, double ttr, int takerKey,
            double takerDist) {
        boolean gk = type == RestartType.GOAL_KICK;
        boolean ti = type == RestartType.THROW_IN;
        if (!(gk || ti) || takerKey < 0) {
            clear();
            return;
        }
        double start = gk ? GK_START : TI_START;
        if (readyTick != armedFor) {
            armedFor = readyTick;
            key = -1;
            eligible = false;
        }
        if (key < 0 && ttr <= start) {
            key = takerKey; // the window opened: this man, if he stands at the ball, runs up
            eligible = takerDist <= NEAR_M && ttr > 0;
        }
        throwIn = ti;
        lastTtr = ttr;
        double end = gk ? GK_END : TI_END;
        active = eligible && takerKey == key && ttr > end && ttr < start;
        if (!active) {
            ox = oy = vx = vy = 0;
            return;
        }
        backVector(gk, spotX, spotY);
        double dist = gk ? GK_DIST : TI_DIST;
        double backDur = gk ? GK_BACK : TI_BACK;
        double runDur = gk ? GK_RUN : TI_RUN;
        double along;
        double speed; // along the back vector, m/s (positive = away from the ball)
        if (ttr - end < runDur) {
            along = dist * (ttr - end) / runDur;
            speed = -dist / runDur;
        } else if (ttr > start - backDur) {
            along = dist * (start - ttr) / backDur;
            speed = dist / backDur;
        } else {
            along = dist;
            speed = 0;
        }
        ox = bx * along;
        oy = by * along;
        vx = bx * speed;
        vy = by * speed;
        facing = Math.atan2(-by, -bx); // he looks at the ball all the way
    }

    private void backVector(boolean gk, double spotX, double spotY) {
        if (gk) {
            double side = spotY > 0.5 ? -1 : 1; // from the flank side toward the middle of the goal
            double ux = spotX > 0 ? -1 : 1; // upfield
            double x = -ux * 0.35;
            double y = side * 0.94;
            double n = Math.sqrt(x * x + y * y);
            bx = x / n;
            by = y / n;
        } else {
            bx = 0;
            by = spotY > 0 ? -1 : 1; // into the pitch
        }
    }

    /** Whether man {@code man} is being drawn on a run-up now. */
    public boolean drives(int man) {
        return active && man == key;
    }

    /** Whether the throw-in taker's overhead pose is held back: he is away from the line, or about to be. */
    public boolean holdsReady(int man) {
        return throwIn && drives(man);
    }

    /** Drawn offset from the simulated position, m (zero when not driving). */
    public double offsetX() {
        return ox;
    }

    public double offsetY() {
        return oy;
    }

    /** Drawn velocity, m/s. */
    public double velocityX() {
        return vx;
    }

    public double velocityY() {
        return vy;
    }

    /** Drawn facing, rad. */
    public double facing() {
        return facing;
    }

    /** The man the run-up belongs to this restart, -1 none. */
    public int man() {
        return active ? key : -1;
    }

    /** Last time-to-ready fed (s). */
    double lastTtr() {
        return lastTtr;
    }
}
