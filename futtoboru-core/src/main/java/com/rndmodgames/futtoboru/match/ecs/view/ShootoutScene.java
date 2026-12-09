package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;
import java.util.List;

import com.badlogic.ashley.core.ComponentMapper;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ER66-09b: the penalty shoot-out after a level tie, shown on the pitch: the shoot-out phase of a watched ECS match.
 * The kicks are given, never drawn here: each is the {@code engine.cup.PenaltyShootout} kick the tie's resolver played
 * on its own stream ({@code shootout:<match id>}) and recorded on the match, so the pitch shows the one result the
 * record keeps. Both sides gather in the centre circle; for each kick the taker walks to the spot at the west goal and
 * the other side's keeper to his line, the taker runs up and the ball goes in, is saved (the keeper dives to it) or
 * misses (wide or over); the scorer's arms go up. A running score counts each kick once its ball has arrived; the scene
 * ends a moment after the deciding kick.
 * <p>
 * View only, the mirror of {@link PostMatchScene}: the simulation does not tick while it plays and only the drawn
 * {@link ViewTransform}s (the men, the officials and the ball) are overridden, so the result, the state hash and the
 * replay buffer are untouched and no seeded match moves.
 */
public final class ShootoutScene {

    /** What became of a kick (the record's {@code SCORED}, {@code SAVED}, {@code MISSED}). */
    public enum Outcome { SCORED, SAVED, MISSED }

    /**
     * One kick to show: the kicking side, the taker's shape slot, the defending keeper's slot and the outcome.
     *
     * @param takerSlot  slot of the taker on his side (the man on the pitch at the final whistle in it)
     * @param keeperSlot slot of the man in goal on the other side
     */
    public record Kick(Team side, int takerSlot, int keeperSlot, Outcome outcome) {
    }

    /** Phases of one kick. */
    public enum Phase { GATHER, WALK, RUN_UP, FLIGHT, HOLD, DONE }

    public static final double GATHER_SECONDS = 1.5;
    public static final double WALK_SECONDS = 1.3;
    public static final double RUN_UP_SECONDS = 0.6;
    public static final double FLIGHT_SECONDS = 0.45;
    public static final double HOLD_SECONDS = 1.4;
    public static final double KICK_SECONDS = WALK_SECONDS + RUN_UP_SECONDS + FLIGHT_SECONDS + HOLD_SECONDS;
    /** After the deciding kick's hold, before the full-time scene. */
    public static final double END_SECONDS = 1.5;

    /** The penalty mark, metres out from the goal line (twelve yards). */
    public static final double SPOT_M = 10.97;
    /** Where the taker stands before his run-up, metres behind the spot. */
    static final double RUN_UP_M = 3.5;
    /** The other keeper waits at the edge of the area, metres out from the line and across. */
    static final double WAITING_KEEPER_X_M = 16.5;
    static final double WAITING_KEEPER_Y_M = 9.0;
    /** The two lines in the centre circle: half the gap between them and the spacing along each. */
    static final double LINE_GAP_M = 2.0;
    static final double LINE_SPACING_M = 1.2;
    /** How far a scored kick goes into the net, and a miss goes wide of the post. */
    static final double NET_DEPTH_M = 0.9;
    static final double WIDE_M = 1.4;

    private final PitchGeometry pitch;
    private final List<Kick> kicks;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private final Placement scratch = new Placement();
    private final double[] waiting = new double[2];
    private final double[] ballScratch = new double[3];
    private double time;
    private boolean skipped;
    private double[] vx = new double[32];
    private double[] vy = new double[32];
    private double[] heading = new double[32];
    private boolean[] cheer = new boolean[32];
    private boolean[] diving = new boolean[32];
    private boolean[] set = new boolean[32];

    public ShootoutScene(PitchGeometry pitch, List<Kick> kicks) {
        if (pitch == null || kicks == null) {
            throw new IllegalArgumentException("pitch and kicks are required");
        }
        this.pitch = pitch;
        this.kicks = List.copyOf(kicks);
    }

    public List<Kick> kicks() {
        return kicks;
    }

    // ---- time ---------------------------------------------------------------------------------------------------------

    public double totalSeconds() {
        return GATHER_SECONDS + kicks.size() * KICK_SECONDS + END_SECONDS;
    }

    /** Scene time at which kick {@code i}'s walk to the spot starts. */
    public static double kickStart(int i) {
        return GATHER_SECONDS + i * KICK_SECONDS;
    }

    /** Scene time at which kick {@code i}'s ball has arrived (in the net, in the keeper's hands, or past the post). */
    public static double kickLands(int i) {
        return kickStart(i) + WALK_SECONDS + RUN_UP_SECONDS + FLIGHT_SECONDS;
    }

    public void advance(double seconds) {
        if (!skipped && seconds > 0) {
            time += seconds;
        }
    }

    /** Ends the scene at once (Esc, SPACE, a click, Skip). */
    public void skip() {
        skipped = true;
    }

    public boolean active() {
        return !skipped && time < totalSeconds();
    }

    public double time() {
        return skipped ? totalSeconds() : time;
    }

    /** The kick being taken at scene time {@code t} (-1 while gathering, the last kick after it). */
    public int kickAt(double t) {
        if (t < GATHER_SECONDS || kicks.isEmpty()) {
            return -1;
        }
        return Math.min(kicks.size() - 1, (int) ((t - GATHER_SECONDS) / KICK_SECONDS));
    }

    public Phase phaseAt(double t) {
        if (t >= totalSeconds()) {
            return Phase.DONE;
        }
        int k = kickAt(t);
        if (k < 0) {
            return Phase.GATHER;
        }
        double in = t - kickStart(k);
        if (in < WALK_SECONDS) {
            return Phase.WALK;
        }
        if (in < WALK_SECONDS + RUN_UP_SECONDS) {
            return Phase.RUN_UP;
        }
        if (in < WALK_SECONDS + RUN_UP_SECONDS + FLIGHT_SECONDS) {
            return Phase.FLIGHT;
        }
        return in < KICK_SECONDS ? Phase.HOLD : Phase.DONE;
    }

    /** Kicks whose ball has arrived by scene time {@code t}: the ones the running score counts. */
    public int kicksShown(double t) {
        int n = 0;
        for (int i = 0; i < kicks.size(); i++) {
            if (t >= kickLands(i)) {
                n++;
            }
        }
        return n;
    }

    /** The running score at scene time {@code t}: {home, away} kicks scored among those shown. */
    public int[] score(double t) {
        int[] out = new int[2];
        int n = kicksShown(t);
        for (int i = 0; i < n; i++) {
            Kick k = kicks.get(i);
            if (k.outcome() == Outcome.SCORED) {
                out[k.side().ordinal()]++;
            }
        }
        return out;
    }

    /** The last kick shown by scene time {@code t}, -1 for none yet. */
    public int lastShown(double t) {
        return kicksShown(t) - 1;
    }

    // ---- geometry -----------------------------------------------------------------------------------------------------

    /** The goal line the kicks are taken at (the west goal). */
    public double goalX() {
        return pitch.goalLineX(PitchEnd.WEST);
    }

    public double spotX() {
        return goalX() + SPOT_M;
    }

    /** Which side of the goal kick {@code i} aims at: +1 or -1, alternating (view choice only). */
    static double aim(int i) {
        return (i / 2 + i) % 2 == 0 ? 1 : -1;
    }

    /** Where kick {@code i}'s ball ends: {x, y, z}. */
    public double[] ballEnd(int i) {
        double side = aim(i);
        double half = pitch.goalMouthHalfWidth();
        Kick k = kicks.get(i);
        return switch (k.outcome()) {
            case SCORED -> new double[] { goalX() - NET_DEPTH_M, side * half * 0.65, 0.5 };
            case SAVED -> new double[] { goalX() + 0.9, side * half * 0.55, 0.3 };
            case MISSED -> i % 3 == 2 ? new double[] { goalX() - NET_DEPTH_M * 2, side * half * 0.3,
                    pitch.crossbarUndersideZ() + 1.2 } // over the bar
                    : new double[] { goalX() - NET_DEPTH_M * 2, side * (half + WIDE_M), 0.6 };
        };
    }

    /** True when a ball at {@code (x, y, z)} is in the goal: over the line, between the posts, under the bar. */
    public boolean inGoal(double x, double y, double z) {
        return x < goalX() && Math.abs(y) < pitch.goalMouthHalfWidth() && z < pitch.crossbarUndersideZ();
    }

    /** The ball's drawn place at scene time {@code t} into {@code out} ({x, y, z}); false while gathering. */
    public boolean ballAt(double t, double[] out) {
        int k = kickAt(t);
        if (k < 0) {
            return false;
        }
        double in = t - kickStart(k);
        double strike = WALK_SECONDS + RUN_UP_SECONDS;
        out[0] = spotX();
        out[1] = 0;
        out[2] = 0;
        if (in < strike) {
            return true;
        }
        double[] end = ballEnd(k);
        double f = Math.min(1, (in - strike) / FLIGHT_SECONDS);
        out[0] = spotX() + (end[0] - spotX()) * f;
        out[1] = end[1] * f;
        out[2] = end[2] * f + (kicks.get(k).outcome() == Outcome.MISSED ? 0.8 * Math.sin(Math.PI * f) : 0);
        if (f >= 1 && kicks.get(k).outcome() == Outcome.SAVED) { // the parry rolls back out
            double r = Math.min(1, (in - strike - FLIGHT_SECONDS) / (HOLD_SECONDS * 0.5));
            out[0] = end[0] + 2.5 * r;
            out[1] = end[1] * (1 + 0.6 * r);
            out[2] = end[2] * (1 - r);
        }
        return true;
    }

    // ---- positions ----------------------------------------------------------------------------------------------------

    public static final class Placement {
        public double x, y, vx, vy;
        /** Heading in rad, or NaN to keep the body's own facing. */
        public double heading = Double.NaN;
        public boolean cheering;
        public boolean diving;
    }

    /** Where a man waits in the centre circle: two lines, home west of the halfway line. */
    private void waitingSpot(Team team, int slot, double[] out) {
        double s = team == Team.HOME ? -1 : 1;
        out[0] = pitch.halfwayX() + s * LINE_GAP_M;
        out[1] = (slot - 5) * LINE_SPACING_M;
    }

    /**
     * Where a man is drawn at scene time {@code t}.
     *
     * @param who  a player or {@link SpawnRole#OFFICIAL}
     * @param slot shape slot (officials 0 = referee, 1 and 2 the umpires or linesmen)
     * @param startX,startY where he stood at the final whistle
     */
    public void place(SpawnRole who, int slot, double startX, double startY, double t, Placement out) {
        out.vx = 0;
        out.vy = 0;
        out.heading = Double.NaN;
        out.cheering = false;
        out.diving = false;
        double[] w = waiting;
        if (who == SpawnRole.OFFICIAL) {
            double[] at = switch (slot) {
                case 0 -> new double[] { spotX() + 3.0, 5.0 }; // the referee beside the spot
                case 1 -> new double[] { goalX(), pitch.goalMouthHalfWidth() + 4.0 }; // on the line
                default -> new double[] { pitch.halfwayX(), -6.0 }; // with the men
            };
            move(out, startX, startY, at[0], at[1], t / GATHER_SECONDS, GATHER_SECONDS, Math.PI);
            return;
        }
        Team team = who == SpawnRole.HOME_PLAYER ? Team.HOME : Team.AWAY;
        waitingSpot(team, slot, w);
        double facingGoal = Math.PI; // the west goal
        if (t < GATHER_SECONDS) {
            move(out, startX, startY, w[0], w[1], t / GATHER_SECONDS, GATHER_SECONDS, facingGoal);
            return;
        }
        int k = kickAt(t);
        Kick kick = kicks.get(k);
        double in = t - kickStart(k);
        boolean taker = kick.side() == team && kick.takerSlot() == slot;
        boolean keeper = kick.side() != team && kick.keeperSlot() == slot;
        if (taker) {
            placeTaker(k, kick, in, w, out);
        } else if (keeper) {
            placeKeeper(k, kick, in, out);
        } else if (kick.side() == team && slot == keeperSlotOf(team)) {
            out.x = goalX() + WAITING_KEEPER_X_M; // his own keeper waits at the edge of the area
            out.y = -WAITING_KEEPER_Y_M;
            out.heading = facingGoal;
        } else {
            out.x = w[0];
            out.y = w[1];
            out.heading = facingGoal;
            // the scorer's side cheers his goal in the hold
            out.cheering = kick.side() == team && kick.outcome() == Outcome.SCORED && in >= KICK_SECONDS
                    - HOLD_SECONDS;
        }
    }

    /** The slot of the man in goal for {@code team} in the kicks (his slot as the other side's keeper), -1 none. */
    private int keeperSlotOf(Team team) {
        for (Kick k : kicks) {
            if (k.side() != team) {
                return k.keeperSlot();
            }
        }
        return -1;
    }

    private void placeTaker(int i, Kick kick, double in, double[] w, Placement out) {
        double backX = spotX() + RUN_UP_M;
        double backY = 0.8 * -aim(i);
        if (in < WALK_SECONDS) {
            move(out, w[0], w[1], backX, backY, in / WALK_SECONDS, WALK_SECONDS, Math.PI);
        } else if (in < WALK_SECONDS + RUN_UP_SECONDS) {
            move(out, backX, backY, spotX() + 0.4, 0, (in - WALK_SECONDS) / RUN_UP_SECONDS, RUN_UP_SECONDS, Math.PI);
        } else if (in < KICK_SECONDS) {
            out.x = spotX() + 0.4;
            out.y = 0;
            out.heading = Math.PI;
            out.cheering = kick.outcome() == Outcome.SCORED && in >= KICK_SECONDS - HOLD_SECONDS;
        } else {
            move(out, spotX(), 0, w[0], w[1], 1, 1, Math.PI);
        }
    }

    private void placeKeeper(int i, Kick kick, double in, Placement out) {
        double lineX = goalX() + 0.3;
        double strike = WALK_SECONDS + RUN_UP_SECONDS;
        if (in < WALK_SECONDS) {
            move(out, goalX() + WAITING_KEEPER_X_M, WAITING_KEEPER_Y_M, lineX, 0, in / (WALK_SECONDS * 0.8),
                    WALK_SECONDS * 0.8, 0);
            return;
        }
        if (in < strike) {
            out.x = lineX;
            out.y = 0;
            out.heading = 0;
            return;
        }
        // he dives: to the ball when he saves it, the wrong way when it goes in, a guess when it goes wide
        double side = kick.outcome() == Outcome.SCORED ? -aim(i) : aim(i);
        double reach = kick.outcome() == Outcome.SAVED ? Math.abs(ballEnd(i)[1]) : pitch.goalMouthHalfWidth() * 0.5;
        double f = Math.min(1, (in - strike) / FLIGHT_SECONDS);
        out.x = lineX + (kick.outcome() == Outcome.SAVED ? 0.6 * f : 0);
        out.y = side * reach * f;
        out.heading = 0;
        out.diving = true;
    }

    private static void move(Placement out, double x0, double y0, double x1, double y1, double f, double seconds,
            double restHeading) {
        f = Math.max(0, Math.min(1, f));
        out.x = x0 + (x1 - x0) * f;
        out.y = y0 + (y1 - y0) * f;
        if (f > 0 && f < 1 && (x1 != x0 || y1 != y0)) {
            out.vx = (x1 - x0) / seconds;
            out.vy = (y1 - y0) / seconds;
            out.heading = Math.atan2(out.vy, out.vx);
        } else if (!Double.isNaN(restHeading)) {
            out.heading = restHeading;
        }
    }

    // ---- the draw hooks -----------------------------------------------------------------------------------------------

    void apply(InterpolationPass pass) {
        Placement p = scratch;
        int home = 0;
        int away = 0;
        int officials = 0;
        double now = time();
        double[] ball = ballScratch;
        boolean ballShown = ballAt(now, ball);
        for (int i = 0; i < pass.size(); i++) {
            ViewTransform t = pass.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id == null) {
                continue;
            }
            SpawnRole role = id.role;
            if (role == SpawnRole.BALL) {
                if (ballShown) {
                    t.x = (float) ball[0];
                    t.y = (float) ball[1];
                    t.z = (float) ball[2];
                }
                continue;
            }
            if (role != SpawnRole.HOME_PLAYER && role != SpawnRole.AWAY_PLAYER && role != SpawnRole.OFFICIAL) {
                continue;
            }
            BodyComponent body = bodies.get(t.entity);
            int slot = body != null ? body.slot : switch (role) {
                case HOME_PLAYER -> home;
                case AWAY_PLAYER -> away;
                default -> officials;
            };
            home += role == SpawnRole.HOME_PLAYER ? 1 : 0;
            away += role == SpawnRole.AWAY_PLAYER ? 1 : 0;
            officials += role == SpawnRole.OFFICIAL ? 1 : 0;
            place(role, slot, t.currX(), t.currY(), now, p);
            t.x = (float) p.x;
            t.y = (float) p.y;
            t.z = 0;
            remember(id.index, p);
        }
    }

    private void remember(int index, Placement p) {
        if (index >= set.length) {
            int n = Math.max(index + 1, set.length * 2);
            vx = Arrays.copyOf(vx, n);
            vy = Arrays.copyOf(vy, n);
            heading = Arrays.copyOf(heading, n);
            cheer = Arrays.copyOf(cheer, n);
            diving = Arrays.copyOf(diving, n);
            set = Arrays.copyOf(set, n);
        }
        vx[index] = p.vx;
        vy[index] = p.vy;
        heading[index] = p.heading;
        cheer[index] = p.cheering;
        diving[index] = p.diving;
        set[index] = true;
    }

    /** Fills the drawn velocity, facing, cheer and dive of entity {@code index} into {@code pose}; false when not here. */
    boolean override(int index, ActorSprites.Pose pose) {
        if (!active() || index < 0 || index >= set.length || !set[index]) {
            return false;
        }
        pose.vx = vx[index];
        pose.vy = vy[index];
        pose.down = false;
        pose.injury = 0;
        pose.charge = false;
        pose.stumble = false;
        pose.windup = false;
        pose.dejected = false;
        pose.holding = false;
        pose.celebrate = cheer[index];
        pose.diving = diving[index];
        pose.dived = false;
        if (!Double.isNaN(heading[index])) {
            pose.facing = heading[index];
            pose.hasFacing = true;
            pose.facingLocked = true;
        }
        return true;
    }
}
