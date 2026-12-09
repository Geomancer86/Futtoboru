package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.HashSet;
import java.util.Set;

/**
 * ANIM-02: the two trainers of the watch view, pure view state, headless. Each stands at his spot behind the far
 * touchline (home by the bucket, away opposite). When a man of his side lies off the field ({@code InjuryComponent.OFF}:
 * the simulation helps him beyond the touchline after 20 s) the trainer walks on to him, kneels and attends, and when the
 * man has been helped off (his body now lies beyond the line) walks to him, stays a moment, and walks back. Nothing here
 * reaches the simulation: it only reads where the man is. {@link ReplayBuffer} records the result per tick.
 *
 * <p>ANIM-03: the simulation lays the carried-off man beyond the line in one tick. Here he is drawn where he lay and
 * helped to the simulation's spot at {@link #HELPED_MPS} (the trainer beside him); only then do the drawn and the
 * simulated position meet again. The trainers' benches (placeholder spots) are on opposite touchlines: home far, away near.
 */
public final class TrainerLife {

    /** Animations ({@link #anim}). */
    public static final int IDLE = 0, WALK = 1, ATTEND = 2;
    /** A trainer's walking pace on to the pitch, m/s, and when he walks a man off. */
    public static final double GO_MPS = 3.2;
    public static final double ESCORT_S = 1.5;
    public static final double BACK_MPS = 2.0;
    /** Seconds he stays with the man once he is off the field. */
    public static final double STAY_S = 3.0;
    /** How near he must be to start attending, m; and the gap he stands at beside the man, m. */
    public static final double ARRIVE_M = 0.15;
    public static final double BESIDE_M = 0.8;
    /** Rest spots: x of the home and away trainer, and the gap behind the touchline (as the touchline people). */
    public static final double HOME_X = -7;
    public static final double AWAY_X = 7;
    public static final double BEHIND_M = TouchlinePass.PEOPLE_M;
    /** ANIM-03: the pace of a man helped off (a limp, below the walking pace), m/s. */
    public static final double HELPED_MPS = 1.2;

    private static final int REST = 0, GO = 1, ATTENDING = 2, ESCORT = 3, STAYING = 4, BACK = 5;

    private final double[] x = { HOME_X, AWAY_X };
    private final double[] y = new double[2];
    private final int[] state = new int[2];
    private final int[] dir = new int[2];
    private final int[] man = { -1, -1 };
    private final double[] clock = new double[2];
    private final double[] speed = new double[2];
    private final Set<Integer> seen = new HashSet<>();
    /** ANIM-03: the man being helped off, per team: key (-1 none), drawn position, velocity, target and last lying spot. */
    private final int[] helpKey = { -1, -1 };
    private final double[] helpX = new double[2];
    private final double[] helpY = new double[2];
    private final double[] helpVx = new double[2];
    private final double[] helpVy = new double[2];
    private final double[] helpToX = new double[2];
    private final double[] helpToY = new double[2];
    private final double[] lastX = new double[2];
    private final double[] lastY = new double[2];
    private final boolean[] lastKnown = new boolean[2];
    private double halfLength = 55;
    private double halfWidth = 35;
    private boolean placed;

    /** The ground's half length and width; the trainers are put at their spots the first time. */
    public void setPitch(double halfLength, double halfWidth) {
        this.halfLength = halfLength;
        this.halfWidth = halfWidth;
        if (!placed) {
            placed = true;
            y[0] = spotY(0);
            y[1] = spotY(1);
        }
    }

    /** Y of the bench of {@code team}: home behind the far touchline, away behind the near one. */
    public double spotY(int team) {
        return (team == 0 ? 1 : -1) * (halfWidth + BEHIND_M);
    }

    /** The man the trainer of {@code team} is helping off (drawn at {@link #helpX}, {@link #helpY}); -1 none. */
    public int helpKey(int team) {
        return helpKey[team];
    }

    public double helpX(int team) {
        return helpX[team];
    }

    public double helpY(int team) {
        return helpY[team];
    }

    public double helpVx(int team) {
        return helpVx[team];
    }

    public double helpVy(int team) {
        return helpVy[team];
    }

    /** The man the trainer of {@code team} is with, -1 at rest. */
    public int current(int team) {
        return state[team] == REST ? -1 : man[team];
    }

    /** Whether the man {@code key} has been seen to (a trainer went to him and left). */
    public boolean seen(int key) {
        return seen.contains(key);
    }

    /**
     * One step of the trainer of {@code team}.
     *
     * @param dt      seconds (0 while paused)
     * @param key     the man of his side lying off who still needs him, -1 none
     * @param mx      where that man lies
     * @param my      where that man lies
     * @param carried the man has been helped off (he lies beyond the touchline)
     */
    public void update(double dt, int team, int key, double mx, double my, boolean carried) {
        double spotX = team == 0 ? HOME_X : AWAY_X;
        double spotY = spotY(team);
        speed[team] = 0;
        switch (state[team]) {
            case REST -> {
                if (key >= 0) {
                    man[team] = key;
                    state[team] = GO;
                }
            }
            case GO, ATTENDING -> {
                if (carried) {
                    state[team] = ESCORT;
                    clock[team] = 0;
                    helpKey[team] = man[team];
                    helpX[team] = lastKnown[team] ? lastX[team] : mx;
                    helpY[team] = lastKnown[team] ? lastY[team] : my;
                    helpToX[team] = mx;
                    helpToY[team] = my;
                    break;
                }
                lastX[team] = mx;
                lastY[team] = my;
                lastKnown[team] = true;
                double tx = mx;
                double ty = my + (spotY > 0 ? BESIDE_M : -BESIDE_M); // from his bench's side
                if (state[team] == GO && walk(team, tx, ty, GO_MPS * dt, dt)) {
                    state[team] = ATTENDING;
                }
                if (state[team] == ATTENDING) {
                    face(team, mx - x[team], my - y[team]);
                }
            }
            case ESCORT -> {
                clock[team] += dt;
                helpOff(team, dt);
                double tx = helpX[team] + BESIDE_M * 0.75;
                double ty = helpY[team] + (helpToY[team] >= 0 ? -BESIDE_M : BESIDE_M); // field side of the man
                boolean moving = helpKey[team] >= 0;
                if (walk(team, tx, ty, GO_MPS * dt, dt) && !moving) {
                    state[team] = STAYING;
                    clock[team] = 0;
                    face(team, helpToX[team] - tx, helpToY[team] - ty);
                } else if (moving && speed[team] == 0 && dt > 0) {
                    speed[team] = HELPED_MPS; // beside him, at his pace
                }
            }
            case STAYING -> {
                clock[team] += dt;
                if (clock[team] >= STAY_S) {
                    seen.add(man[team]);
                    lastKnown[team] = false;
                    state[team] = BACK;
                }
            }
            default -> {
                if (walk(team, spotX, spotY, BACK_MPS * dt, dt)) {
                    state[team] = REST;
                    man[team] = -1;
                    dir[team] = facePitch(team);
                }
            }
        }
        if (state[team] == REST && dir[team] == 0 && key < 0) {
            dir[team] = facePitch(team);
        }
    }

    private int facePitch(int team) {
        return IndexActorSprites.direction(team == 0 ? -Math.PI / 2 : Math.PI / 2);
    }

    /** Moves the drawn man toward the simulation's spot at {@link #HELPED_MPS}; he is free of the trainer there. */
    private void helpOff(int team, double dt) {
        helpVx[team] = 0;
        helpVy[team] = 0;
        if (helpKey[team] < 0) {
            return;
        }
        double dx = helpToX[team] - helpX[team];
        double dy = helpToY[team] - helpY[team];
        double d = Math.hypot(dx, dy);
        double step = HELPED_MPS * dt;
        if (d <= step || d < 1e-9) {
            helpX[team] = helpToX[team];
            helpY[team] = helpToY[team];
            helpKey[team] = -1;
            return;
        }
        helpX[team] += dx / d * step;
        helpY[team] += dy / d * step;
        helpVx[team] = dx / d * HELPED_MPS;
        helpVy[team] = dy / d * HELPED_MPS;
    }

    /** Moves up to {@code step} m toward the point; true on arrival. */
    private boolean walk(int team, double tx, double ty, double step, double dt) {
        double dx = tx - x[team];
        double dy = ty - y[team];
        double d = Math.hypot(dx, dy);
        if (d <= ARRIVE_M || d <= step) {
            x[team] = tx;
            y[team] = ty;
            return true;
        }
        x[team] += dx / d * step;
        y[team] += dy / d * step;
        speed[team] = dt > 0 ? step / dt : 0;
        face(team, dx, dy);
        return false;
    }

    private void face(int team, double dx, double dy) {
        if (dx * dx + dy * dy > 1e-6) {
            dir[team] = IndexActorSprites.direction(Math.atan2(dy, dx), dir[team]);
        }
    }

    public double x(int team) {
        return x[team];
    }

    public double y(int team) {
        return y[team];
    }

    /** 0..7 as the sheets (0 = S), see {@link IndexActorSprites#direction(double)}. */
    public int dir(int team) {
        return dir[team];
    }

    /** {@link #IDLE}, {@link #WALK} (moving this frame) or {@link #ATTEND} (kneeling by the man). */
    public int anim(int team) {
        if (state[team] == ATTENDING || state[team] == STAYING) {
            return ATTEND;
        }
        return speed[team] > 0.3 ? WALK : IDLE;
    }

    /** Whether the trainer is away from his spot (tests). */
    public boolean onPitchTrip(int team) {
        return state[team] != REST;
    }

    public double halfLength() {
        return halfLength;
    }
}
