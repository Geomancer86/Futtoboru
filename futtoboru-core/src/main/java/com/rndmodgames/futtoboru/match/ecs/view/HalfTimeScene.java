package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * ANIM-05: the half-time scene, view only. At the break the sides walk to the touchline and gather in two knots, the
 * trainers come on to them, then everybody takes the other half for the second-half kick-off (change of ends). The
 * simulation turns the whole match about at half time (every body is mirrored and stands at its second-half
 * kick-off spot), so the drawn men start where the mirror puts them ({@code -sim}, where they stood a tick ago) and
 * finish exactly on the simulation's positions: the end of every walk is the live simulated position, so there is no
 * teleport at the restart. Nothing ticks while it plays ({@link MatchViewer#setHalfTime}); only the drawn
 * {@link ViewTransform}s are overridden, so the result, the state hash and the replay buffer are untouched.
 */
public final class HalfTimeScene {

    public enum Phase { GATHER, TALK, CHANGE_ENDS, DONE }

    public static final double GATHER_SECONDS = 2.2;
    public static final double TALK_SECONDS = 2.5;
    public static final double CHANGE_SECONDS = 2.5;
    /** Stagger between men setting off, by shape slot; each walk is shortened so that all arrive on the phase's end. */
    static final double STAGGER_SECONDS = 0.05;
    static final double MAX_DELAY = 14 * STAGGER_SECONDS;
    /** Metres from the centre line to each side's knot, and the spacing of the men in a knot. */
    public static final double KNOT_X_M = 7.0;
    public static final double KNOT_SPACING_M = 0.9;
    /** How far outside the touchline the knots form. */
    static final double KNOT_BEYOND_M = 1.2;
    /** Where the trainer stands, metres inside the knot's touchline edge. */
    static final double TRAINER_INSET_M = 1.0;

    private final PitchGeometry pitch;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private final PostMatchScene.Placement scratch = new PostMatchScene.Placement();
    private double touchY;
    private double time;
    private boolean skipped;
    /** -1 = the home side stood west of the centre line in the first half, +1 east; NaN until found. */
    private double homeSide = Double.NaN;
    private double[] vx = new double[32];
    private double[] vy = new double[32];
    private double[] heading = new double[32];
    private boolean[] set = new boolean[32];

    public HalfTimeScene(PitchGeometry pitch) {
        if (pitch == null) {
            throw new IllegalArgumentException("pitch is required");
        }
        this.pitch = pitch;
        this.touchY = pitch.halfWidth() + KNOT_BEYOND_M;
    }

    /** The knots form beside the ground's pavilion when it stands on a touchline; the far touchline otherwise. */
    public void setStands(GroundStands.Layout stands) {
        double y = 1;
        if (stands != null) {
            for (GroundStands.Section s : stands.sections()) {
                if (s.kind == GroundStands.Kind.PAVILION && !s.open() && !s.side.end()) {
                    y = s.side == GroundStands.Side.NEAR ? -1 : 1;
                    break;
                }
            }
        }
        touchY = y * (pitch.halfWidth() + KNOT_BEYOND_M);
    }

    /** Which side of the centre the home men stood on in the first half: -1 west, +1 east. */
    public void setHomeSide(double side) {
        homeSide = side < 0 ? -1 : 1;
    }

    // ---- time ---------------------------------------------------------------------------------------------------------

    public static double talkStart() {
        return GATHER_SECONDS;
    }

    public static double changeStart() {
        return GATHER_SECONDS + TALK_SECONDS;
    }

    public static double totalSeconds() {
        return changeStart() + CHANGE_SECONDS;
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

    public boolean skipped() {
        return skipped;
    }

    public double time() {
        return skipped ? totalSeconds() : time;
    }

    public Phase phase() {
        if (!active()) {
            return Phase.DONE;
        }
        return time < talkStart() ? Phase.GATHER : time < changeStart() ? Phase.TALK : Phase.CHANGE_ENDS;
    }

    // ---- positions ----------------------------------------------------------------------------------------------------

    private double knotSide(SpawnRole who) {
        double h = Double.isNaN(homeSide) ? -1 : homeSide;
        return who == SpawnRole.HOME_PLAYER ? h : -h;
    }

    /** Where a man of the knot stands (x, y), by shape slot. */
    public double knotX(SpawnRole who, int slot) {
        return knotSide(who) * KNOT_X_M + ((slot % 4) - 1.5) * KNOT_SPACING_M;
    }

    public double knotY(int slot) {
        return touchY + Math.signum(touchY) * (slot / 4) * KNOT_SPACING_M;
    }

    /**
     * Where a man is drawn at scene time {@code t}. He starts at the mirror of {@code endX, endY} (the simulation's
     * second-half spot) and ends on it.
     *
     * @param who  a player or {@link SpawnRole#OFFICIAL}
     * @param slot shape slot (officials 0 = referee, 1 and 2 the umpires)
     * @param endX,endY where the simulation has him for the second-half kick-off
     */
    public void place(SpawnRole who, int slot, double endX, double endY, double t, PostMatchScene.Placement out) {
        out.vx = 0;
        out.vy = 0;
        out.heading = Double.NaN;
        out.cheering = false;
        if (who == SpawnRole.OFFICIAL) {
            // the simulation only turns the officials end for end (x), so they stroll across to it
            move(out, -endX, endY, endX, endY, t / totalSeconds(), totalSeconds(), Double.NaN);
            return;
        }
        double startX = -endX;
        double startY = -endY;
        double kx = knotX(who, slot);
        double ky = knotY(slot);
        double delay = slot * STAGGER_SECONDS + (who == SpawnRole.AWAY_PLAYER ? 4 * STAGGER_SECONDS : 0);
        double towardPitch = touchY > 0 ? -Math.PI / 2 : Math.PI / 2;
        if (t < talkStart()) {
            move(out, startX, startY, kx, ky, (t - delay) / (GATHER_SECONDS - MAX_DELAY), GATHER_SECONDS - MAX_DELAY,
                    towardPitch);
        } else if (t < changeStart()) {
            move(out, kx, ky, kx, ky, 1, 1, towardPitch);
        } else {
            move(out, kx, ky, endX, endY, (t - changeStart() - delay) / (CHANGE_SECONDS - MAX_DELAY),
                    CHANGE_SECONDS - MAX_DELAY, Double.NaN);
        }
    }

    private static void move(PostMatchScene.Placement out, double x0, double y0, double x1, double y1, double f,
            double seconds, double restHeading) {
        double c = Math.max(0, Math.min(1, f));
        out.x = x0 + (x1 - x0) * c;
        out.y = y0 + (y1 - y0) * c;
        if (f > 0 && f < 1 && (x1 != x0 || y1 != y0)) {
            out.vx = (x1 - x0) / seconds;
            out.vy = (y1 - y0) / seconds;
            out.heading = Math.atan2(out.vy, out.vx);
        } else if (!Double.isNaN(restHeading)) {
            out.heading = restHeading;
        }
    }

    /** A trainer (team 0 home, 1 away) from his spot: comes on to his side's knot, waits, then goes back. */
    public void placeTrainer(int team, double restX, double restY, double t, PostMatchScene.Placement out) {
        out.vx = 0;
        out.vy = 0;
        out.heading = Double.NaN;
        out.cheering = false;
        double h = Double.isNaN(homeSide) ? -1 : homeSide;
        double tx = (team == 0 ? h : -h) * KNOT_X_M;
        double ty = touchY - Math.signum(touchY) * TRAINER_INSET_M;
        if (t < talkStart()) {
            move(out, restX, restY, tx, ty, t / GATHER_SECONDS, GATHER_SECONDS, Double.NaN);
        } else if (t < changeStart()) {
            move(out, tx, ty, tx, ty, 1, 1, Double.NaN);
        } else {
            move(out, tx, ty, restX, restY, (t - changeStart()) / CHANGE_SECONDS, CHANGE_SECONDS, Double.NaN);
        }
    }

    /** The trainer's drawn state at the current scene time into {@code out}; false when the scene does not move him. */
    boolean trainer(int team, double restX, double restY, PostMatchScene.Placement out) {
        if (!active()) {
            return false;
        }
        placeTrainer(team, restX, restY, time(), out);
        return true;
    }

    // ---- the draw hooks -----------------------------------------------------------------------------------------------

    void apply(InterpolationPass pass) {
        if (Double.isNaN(homeSide)) {
            findSides(pass);
        }
        PostMatchScene.Placement p = scratch;
        int home = 0;
        int away = 0;
        int officials = 0;
        double now = time();
        for (int i = 0; i < pass.size(); i++) {
            ViewTransform t = pass.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id == null) {
                continue;
            }
            SpawnRole role = id.role;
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

    /** The home men stood, in the first half, on the side the simulation has just left: opposite their mean x now. */
    private void findSides(InterpolationPass pass) {
        double sum = 0;
        for (int i = 0; i < pass.size(); i++) {
            ViewTransform t = pass.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && id.role == SpawnRole.HOME_PLAYER) {
                sum += t.currX();
            }
        }
        homeSide = sum <= 0 ? 1 : -1;
    }

    private void remember(int index, PostMatchScene.Placement p) {
        if (index >= set.length) {
            int n = Math.max(index + 1, set.length * 2);
            vx = Arrays.copyOf(vx, n);
            vy = Arrays.copyOf(vy, n);
            heading = Arrays.copyOf(heading, n);
            set = Arrays.copyOf(set, n);
        }
        vx[index] = p.vx;
        vy[index] = p.vy;
        heading[index] = p.heading;
        set[index] = true;
    }

    /** Fills the drawn velocity and facing of entity {@code index} into {@code pose}; false when not drawn here. */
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
        pose.celebrate = false;
        if (!Double.isNaN(heading[index])) {
            pose.facing = heading[index];
            pose.hasFacing = true;
            pose.facingLocked = true;
        }
        return true;
    }
}
