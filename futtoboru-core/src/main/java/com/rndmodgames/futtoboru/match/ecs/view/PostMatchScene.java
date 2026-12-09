package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;

/**
 * ANIM-04: the full-time scene, view only, the mirror of {@link PreMatchScene}. When the referee ends the match the two
 * sides gather in two lines facing each other, give three cheers for their opponents (arms raised three times, the
 * celebrate frames), the captains shake hands at the centre, then everybody walks off to the pavilion door, the
 * officials and the trainers following. The simulation does not tick while it plays and only the drawn
 * {@link ViewTransform}s are overridden, so the result, the state hash and the replay buffer are untouched.
 */
public final class PostMatchScene {

    public enum Phase { GATHER, CHEERS, HANDSHAKE, WALK_OFF, DONE }

    public static final double GATHER_SECONDS = 1.5;
    /** One cheer: arms up for the first part, down for the rest. */
    public static final double CHEER_SECONDS = 0.8;
    public static final double CHEER_UP_SECONDS = 0.5;
    public static final int CHEERS = 3;
    public static final double HANDSHAKE_SECONDS = 1.2;
    public static final double WALK_SECONDS = 3.5;
    /** Stagger between men leaving, by shape slot; officials and trainers set off this long after the players. */
    static final double STAGGER_SECONDS = 0.05;
    static final double FOLLOW_SECONDS = 0.8;
    /** Half the gap between the two lines, metres, and the spacing of the men along each line. */
    public static final double LINE_GAP_M = 2.2;
    public static final double LINE_SPACING_M = 1.5;
    public static final double HANDSHAKE_GAP_M = 0.6;
    /** The shape slot that captains his side. */
    public static final int CAPTAIN_SLOT = PreMatchScene.CAPTAIN_SLOT;
    static final double EXIT_SPREAD_M = 0.7;
    /** VIEW-DARKSTOP: seconds the referee holds his arms up, waving the men off, before they set off. placeholder (D30) */
    public static final double WAVE_SECONDS = 1.6;

    private final PitchGeometry pitch;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    private final Placement scratch = new Placement();
    private double[] door;
    private GroundStands.Side doorSide;
    /** The exit spot (cached: no allocation per frame). */
    private double exitX;
    private double exitY;
    private double time;
    private boolean skipped;
    /** VIEW-DARKSTOP: stopped for bad light: no lines, cheers or handshake; the referee waves, then all walk off. */
    private boolean stopped;
    /** -1 = the home side stands west of the centre line, +1 east; NaN until set or found from the men's positions. */
    private double homeSide = Double.NaN;
    private double[] vx = new double[32];
    private double[] vy = new double[32];
    private double[] heading = new double[32];
    private boolean[] cheer = new boolean[32];
    private boolean[] set = new boolean[32];

    public PostMatchScene(PitchGeometry pitch) {
        if (pitch == null) {
            throw new IllegalArgumentException("pitch is required");
        }
        this.pitch = pitch;
        cacheExit();
    }

    private void cacheExit() {
        exitX = door != null ? door[0] : PreMatchScene.PAVILION_X * pitch.halfLength();
        exitY = door != null ? door[1] : pitch.halfWidth() + PreMatchScene.ENTRY_BEYOND_M;
    }

    /** The men walk off through the ground's own pavilion door when it has one (as the walk-out came in). */
    public void setStands(GroundStands.Layout stands) {
        door = null;
        doorSide = null;
        if (stands != null) {
            for (GroundStands.Section s : stands.sections()) {
                if (s.kind == GroundStands.Kind.PAVILION && !s.open()) {
                    doorSide = s.side;
                    door = PreMatchScene.pavilionDoor(s, pitch);
                    break;
                }
            }
        }
        cacheExit();
    }

    /** VIEW-DARKSTOP: the match was stopped for bad light (set before the scene starts). */
    public void setStopped(boolean stopped) {
        this.stopped = stopped;
    }

    public boolean stopped() {
        return stopped;
    }

    /** Seconds this scene lasts: the full-time scene, or the shorter wave and walk-off of a stop for bad light. */
    public double duration() {
        return stopped ? WAVE_SECONDS + WALK_SECONDS + FOLLOW_SECONDS + 14 * STAGGER_SECONDS : totalSeconds();
    }

    /** Which side of the centre the home line forms on: -1 west, +1 east. */
    public void setHomeSide(double side) {
        homeSide = side < 0 ? -1 : 1;
    }

    /** Where the men leave the pitch (x, y). */
    public double[] exit() {
        return new double[] { exitX, exitY };
    }

    // ---- time ---------------------------------------------------------------------------------------------------------

    public static double cheersStart() {
        return GATHER_SECONDS;
    }

    public static double handshakeStart() {
        return GATHER_SECONDS + CHEERS * CHEER_SECONDS;
    }

    public static double walkStart() {
        return handshakeStart() + HANDSHAKE_SECONDS;
    }

    public static double totalSeconds() {
        return walkStart() + WALK_SECONDS + FOLLOW_SECONDS + 14 * STAGGER_SECONDS;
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
        return !skipped && time < duration();
    }

    public boolean skipped() {
        return skipped;
    }

    public double time() {
        return skipped ? duration() : time;
    }

    public Phase phase() {
        return active() ? (stopped ? Phase.WALK_OFF : phaseAt(time)) : Phase.DONE;
    }

    static Phase phaseAt(double t) {
        if (t < cheersStart()) {
            return Phase.GATHER;
        }
        if (t < handshakeStart()) {
            return Phase.CHEERS;
        }
        return t < walkStart() ? Phase.HANDSHAKE : Phase.WALK_OFF;
    }

    /** Which cheer (0..2) is going at scene time {@code t}, or -1 outside the cheers. */
    public static int cheerNumber(double t) {
        if (t < cheersStart() || t >= handshakeStart()) {
            return -1;
        }
        return Math.min(CHEERS - 1, (int) ((t - cheersStart()) / CHEER_SECONDS));
    }

    /** Whether arms are raised at scene time {@code t}: the first {@value #CHEER_UP_SECONDS} s of each cheer. */
    public static boolean armsUp(double t) {
        int n = cheerNumber(t);
        return n >= 0 && (t - cheersStart() - n * CHEER_SECONDS) < CHEER_UP_SECONDS;
    }

    // ---- positions ----------------------------------------------------------------------------------------------------

    public static final class Placement {
        public double x, y, vx, vy;
        /** Heading in rad, or NaN to keep the body's own facing. */
        public double heading = Double.NaN;
        public boolean cheering;
    }

    private double side(SpawnRole who) {
        double h = Double.isNaN(homeSide) ? -1 : homeSide;
        return who == SpawnRole.HOME_PLAYER ? h : -h;
    }

    /**
     * Where a man is drawn at scene time {@code t}.
     *
     * @param who  a player or {@link SpawnRole#OFFICIAL}
     * @param slot shape slot (officials 0 = referee, 1 and 2 the umpires)
     * @param startX,startY where he stands when the whistle goes
     */
    public void place(SpawnRole who, int slot, double startX, double startY, double t, Placement out) {
        out.vx = 0;
        out.vy = 0;
        out.heading = Double.NaN;
        out.cheering = false;
        boolean official = who == SpawnRole.OFFICIAL;
        if (stopped) {
            placeStopped(official, who, slot, startX, startY, t, out);
            return;
        }
        double lineX = startX;
        double lineY = startY;
        double facing = Double.NaN;
        double cx = startX;
        double cy = startY;
        if (!official) {
            double s = side(who);
            lineX = s * LINE_GAP_M;
            lineY = (slot - 5) * LINE_SPACING_M;
            facing = s < 0 ? 0 : Math.PI;
            cx = lineX;
            cy = lineY;
            if (slot == CAPTAIN_SLOT) {
                cx = s * HANDSHAKE_GAP_M;
                cy = 0;
            }
        }
        double delay = official ? FOLLOW_SECONDS + slot * STAGGER_SECONDS
                : slot * STAGGER_SECONDS + (who == SpawnRole.AWAY_PLAYER ? 4 * STAGGER_SECONDS : 0);
        double w0 = walkStart() + delay;
        if (t < cheersStart()) {
            move(out, startX, startY, lineX, lineY, t / GATHER_SECONDS, GATHER_SECONDS, facing);
        } else if (t < handshakeStart()) {
            move(out, lineX, lineY, lineX, lineY, 1, 1, facing);
            out.cheering = !official && armsUp(t);
        } else if (t < walkStart()) {
            move(out, lineX, lineY, cx, cy, (t - handshakeStart()) / (HANDSHAKE_SECONDS * 0.5),
                    HANDSHAKE_SECONDS * 0.5, facing);
        } else if (t < w0) {
            move(out, cx, cy, cx, cy, 1, 1, facing);
        } else {
            double ex = exitX;
            double ey = exitY;
            if (!official) {
                double spread = (slot - 5) * EXIT_SPREAD_M + (who == SpawnRole.AWAY_PLAYER ? 0.3 : 0);
                if (doorSide != null && doorSide.end()) {
                    ey += spread;
                } else {
                    ex += spread;
                }
            }
            move(out, cx, cy, ex, ey, (t - w0) / WALK_SECONDS, WALK_SECONDS, Double.NaN);
        }
    }

    /** VIEW-DARKSTOP: the referee waves (arms up), then the sides and the officials walk off from where they stand. */
    private void placeStopped(boolean official, SpawnRole who, int slot, double startX, double startY, double t,
            Placement out) {
        double delay = WAVE_SECONDS + (official ? FOLLOW_SECONDS + slot * STAGGER_SECONDS
                : slot * STAGGER_SECONDS + (who == SpawnRole.AWAY_PLAYER ? 4 * STAGGER_SECONDS : 0));
        if (official && slot == 0 && t < WAVE_SECONDS) {
            out.cheering = true; // the arms-up frames: the referee waves them off
        }
        double ex = exitX;
        double ey = exitY;
        if (!official) {
            double spread = (slot - 5) * EXIT_SPREAD_M + (who == SpawnRole.AWAY_PLAYER ? 0.3 : 0);
            if (doorSide != null && doorSide.end()) {
                ey += spread;
            } else {
                ex += spread;
            }
        }
        if (official && slot == 0) {
            delay = WAVE_SECONDS; // the referee leads the officials off
        }
        move(out, startX, startY, ex, ey, (t - delay) / WALK_SECONDS, WALK_SECONDS, Double.NaN);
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

    /** A trainer (team 0 home, 1 away) from his spot at the touchline: waits, then follows the players off. */
    public void placeTrainer(int team, double restX, double restY, double t, Placement out) {
        out.vx = 0;
        out.vy = 0;
        out.heading = Double.NaN;
        out.cheering = false;
        double w0 = (stopped ? WAVE_SECONDS : walkStart()) + FOLLOW_SECONDS;
        move(out, restX, restY, exitX + (team == 0 ? -1.2 : 1.2), exitY, (t - w0) / WALK_SECONDS, WALK_SECONDS,
                Double.NaN);
    }

    /** The trainer's drawn state at the current scene time into {@code out}; false when the scene does not move him. */
    boolean trainer(int team, double restX, double restY, Placement out) {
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
        Placement p = scratch;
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

    /** The home side stands on the half it ended in: the sign of the mean x of its men. */
    private void findSides(InterpolationPass pass) {
        double sum = 0;
        for (int i = 0; i < pass.size(); i++) {
            ViewTransform t = pass.get(i);
            IdentityComponent id = ids.get(t.entity);
            if (id != null && id.role == SpawnRole.HOME_PLAYER) {
                sum += t.currX();
            }
        }
        homeSide = sum <= 0 ? -1 : 1;
    }

    private void remember(int index, Placement p) {
        if (index >= set.length) {
            int n = Math.max(index + 1, set.length * 2);
            vx = Arrays.copyOf(vx, n);
            vy = Arrays.copyOf(vy, n);
            heading = Arrays.copyOf(heading, n);
            cheer = Arrays.copyOf(cheer, n);
            set = Arrays.copyOf(set, n);
        }
        vx[index] = p.vx;
        vy[index] = p.vy;
        heading[index] = p.heading;
        cheer[index] = p.cheering;
        set[index] = true;
    }

    /** Fills the drawn velocity, facing and cheer of entity {@code index} into {@code pose}; false when not drawn here. */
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
        if (!Double.isNaN(heading[index])) {
            pose.facing = heading[index];
            pose.hasFacing = true;
            pose.facingLocked = true;
        }
        return true;
    }
}
