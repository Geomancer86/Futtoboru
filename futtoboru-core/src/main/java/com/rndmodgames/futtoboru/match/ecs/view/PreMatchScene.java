package com.rndmodgames.futtoboru.match.ecs.view;

import java.util.Arrays;

import com.badlogic.ashley.core.ComponentMapper;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * F-21: the short pre-match scene before kick-off, view only. The simulation does not tick while it plays
 * ({@link MatchViewer#setIntro}); it only overrides the drawn {@link ViewTransform}s of the players and officials, so
 * the match (and its state hash) starts exactly as without it.
 *
 * <p>Timeline: {@link Phase#CARD} (the newspaper card, everybody at the pavilion side), {@link Phase#WALK_OUT} (both
 * elevens and the officials run from the pavilion side to their kick-off spots, linear in {@value #WALK_SECONDS} s),
 * {@link Phase#GATHER} (the captains meet the referee at the centre), {@link Phase#TOSS} (the toss: by the laws of
 * 1888 the winner chooses ends and the loser kicks off, so the winner is the side that does not kick off in the
 * engine's own set-up), {@link Phase#RETURN} (back to the spots), then {@link Phase#DONE}. The kick-off spots are
 * read from each body's position at tick 0, never decided here.
 */
public final class PreMatchScene {

    public enum Phase { CARD, WALK_OUT, GATHER, TOSS, RETURN, DONE }

    /** The newspaper card alone, seconds. */
    public static final double CARD_SECONDS = 2.0;
    /** The walk-out onto the pitch, seconds. */
    public static final double WALK_SECONDS = 4.0;
    public static final double GATHER_SECONDS = 1.2;
    public static final double TOSS_SECONDS = 1.6;
    public static final double RETURN_SECONDS = 1.2;
    /** Stagger between players leaving the pavilion side, by shape slot, seconds. */
    static final double STAGGER_SECONDS = 0.05;
    /** The shape slot that captains his side (a centre half in the shipped shapes). */
    public static final int CAPTAIN_SLOT = 4;
    /** Where the walk starts: metres beyond the far touchline, and the share of the way along x already covered. */
    static final double ENTRY_BEYOND_M = 1.5;
    static final double ENTRY_ALONG = 0.7;
    /** The pavilion stands at this share of the half length (TouchlinePass); the officials come out there. */
    static final double PAVILION_X = -0.42;
    static final double CAPTAIN_GAP_M = 1.8;
    static final double REFEREE_Y_M = 1.6;

    private final PitchGeometry pitch;
    private final Team kickingOff;
    /** TAC-03: the toss winner (the side not kicking off, unless the winner took the kick-off). */
    private final Team tossWinner;
    private final MatchEnds ends;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);
    /** POLISH-01: the ground's pavilion door (x, y) and the side it faces; null = the stock pavilion spot. */
    private double[] door;
    private GroundStands.Side doorSide;
    private double time;
    private boolean skipped;
    /** Drawn velocity and heading per entity creation index (read by {@link ActorPass} through {@link #override}). */
    private double[] vx = new double[32];
    private double[] vy = new double[32];
    private double[] heading = new double[32];
    private boolean[] set = new boolean[32];

    /**
     * @param kickingOff the side the engine has kicking off the first half
     * @param ends       the ends of the first half as the engine set them
     */
    public PreMatchScene(PitchGeometry pitch, MatchEnds ends, Team kickingOff) {
        this(pitch, ends, kickingOff, kickingOff == null ? null : kickingOff.other());
    }

    /** TAC-03: with the toss winner as the engine has it (a winner may take the kick-off himself). */
    public PreMatchScene(PitchGeometry pitch, MatchEnds ends, Team kickingOff, Team tossWinner) {
        if (pitch == null || ends == null || kickingOff == null) {
            throw new IllegalArgumentException("pitch, ends and kickingOff are required");
        }
        this.pitch = pitch;
        this.ends = ends;
        this.kickingOff = kickingOff;
        this.tossWinner = tossWinner != null ? tossWinner : kickingOff.other();
    }

    /**
     * POLISH-01: the walk-out starts at the ground's own pavilion door when its stands ({@link GroundStands}) have a
     * pavilion, else at the stock pavilion spot. View only.
     */
    public void setStands(GroundStands.Layout stands) {
        door = null;
        doorSide = null;
        if (stands == null) {
            return;
        }
        for (GroundStands.Section s : stands.sections()) {
            if (s.kind == GroundStands.Kind.PAVILION && !s.open()) {
                doorSide = s.side;
                door = pavilionDoor(s, pitch);
                return;
            }
        }
    }

    /** The door of a pavilion section: its centre along its side, {@value #ENTRY_BEYOND_M} m beyond that line. */
    static double[] pavilionDoor(GroundStands.Section s, PitchGeometry pitch) {
        double along = s.at * GroundStands.halfSpan(s.side, pitch);
        return switch (s.side) {
            case FAR -> new double[] { along, pitch.halfWidth() + ENTRY_BEYOND_M };
            case NEAR -> new double[] { along, -pitch.halfWidth() - ENTRY_BEYOND_M };
            case LEFT -> new double[] { -pitch.halfLength() - ENTRY_BEYOND_M, along };
            case RIGHT -> new double[] { pitch.halfLength() + ENTRY_BEYOND_M, along };
        };
    }

    /** VIEW-ADVERTS-2: where the walk-out comes through for a ground's stands (x, y): its pavilion door, else the stock spot. */
    static double[] entryFor(GroundStands.Layout stands, PitchGeometry pitch) {
        if (stands != null) {
            for (GroundStands.Section s : stands.sections()) {
                if (s.kind == GroundStands.Kind.PAVILION && !s.open()) {
                    return pavilionDoor(s, pitch);
                }
            }
        }
        return new double[] { PAVILION_X * pitch.halfLength(), pitch.halfWidth() + ENTRY_BEYOND_M };
    }

    /** Where the officials come out (x, y): the pavilion door. */
    public double[] entry() {
        return door != null ? door.clone()
                : new double[] { PAVILION_X * pitch.halfLength(), pitch.halfWidth() + ENTRY_BEYOND_M };
    }

    // ---- the toss, from the engine's decision -----------------------------------------------------------------------

    /** The side that won the toss: 1888 laws, the loser kicks off. */
    public Team tossWinner() {
        return tossWinner;
    }

    /** The side that kicks off. */
    public Team kickingOff() {
        return kickingOff;
    }

    /** The end the toss winner chose to defend (the engine's first-half ends). */
    public PitchEnd winnerDefends() {
        return ends.endDefendedBy(tossWinner());
    }

    // ---- time ---------------------------------------------------------------------------------------------------------

    public static double totalSeconds() {
        return CARD_SECONDS + WALK_SECONDS + GATHER_SECONDS + TOSS_SECONDS + RETURN_SECONDS;
    }

    /** Advances the scene by real time (the view clock; never the simulation's). */
    public void advance(double seconds) {
        if (!skipped && seconds > 0) {
            time += seconds;
        }
    }

    /** Ends the scene at once (SPACE, a click). */
    public void skip() {
        skipped = true;
    }

    public boolean active() {
        return !skipped && time < totalSeconds();
    }

    public double time() {
        return skipped ? totalSeconds() : time;
    }

    public Phase phase() {
        if (!active()) {
            return Phase.DONE;
        }
        double t = time;
        if (t < CARD_SECONDS) {
            return Phase.CARD;
        }
        t -= CARD_SECONDS;
        if (t < WALK_SECONDS) {
            return Phase.WALK_OUT;
        }
        t -= WALK_SECONDS;
        if (t < GATHER_SECONDS) {
            return Phase.GATHER;
        }
        t -= GATHER_SECONDS;
        return t < TOSS_SECONDS ? Phase.TOSS : Phase.RETURN;
    }

    /** The newspaper card's opacity: full until the walk-out ends, then fading away over the gathering. */
    public double cardAlpha() {
        if (!active()) {
            return 0;
        }
        double fadeFrom = CARD_SECONDS + WALK_SECONDS;
        return time <= fadeFrom ? 1 : Math.max(0, 1 - (time - fadeFrom) / GATHER_SECONDS);
    }

    /** True while the toss line is shown: from the captains' meeting to the end. */
    public boolean tossShown() {
        return active() && time >= CARD_SECONDS + WALK_SECONDS + GATHER_SECONDS * 0.5;
    }

    // ---- positions ----------------------------------------------------------------------------------------------------

    /** One drawn placement. */
    public static final class Placement {
        public double x, y, vx, vy;
        /** Heading in rad, or NaN to keep the body's own facing. */
        public double heading = Double.NaN;
    }

    /**
     * Where a player or official is drawn now.
     *
     * @param who  {@link SpawnRole#HOME_PLAYER}, {@link SpawnRole#AWAY_PLAYER} or {@link SpawnRole#OFFICIAL}
     * @param slot shape slot of the player; for an official 0 = referee, 1 and 2 the umpires
     * @param spotX,spotY the kick-off spot (the simulation's position at tick 0)
     * @param out  receives the placement
     */
    public void place(SpawnRole who, int slot, double spotX, double spotY, Placement out) {
        place(who, slot, spotX, spotY, time(), out);
    }

    /** {@link #place(SpawnRole, int, double, double, Placement)} at scene time {@code t}. */
    public void place(SpawnRole who, int slot, double spotX, double spotY, double t, Placement out) {
        out.vx = 0;
        out.vy = 0;
        out.heading = Double.NaN;
        double[] e = entry();
        double ex = e[0];
        double ey = e[1];
        boolean official = who == SpawnRole.OFFICIAL;
        // the players fan out along the door's line (x on a touchline, y behind a goal)
        boolean end = doorSide != null && doorSide.end();
        double entryX = official || end ? ex : ex + (spotX - ex) * ENTRY_ALONG;
        double entryY = official || !end ? ey : ey + (spotY - ey) * ENTRY_ALONG;
        double walkStart = CARD_SECONDS;
        double delay = (who == SpawnRole.AWAY_PLAYER ? 4 : 0) * STAGGER_SECONDS + (official ? 0 : slot * STAGGER_SECONDS);
        double walkTime = WALK_SECONDS - maxDelay();
        double arrive = walkStart + WALK_SECONDS;
        double gatherEnd = arrive + GATHER_SECONDS;
        double tossEnd = gatherEnd + TOSS_SECONDS;

        // the centre meeting: the captains and the referee
        double[] meet = meetingSpot(who, slot);
        if (t < walkStart + delay) {
            out.x = entryX;
            out.y = entryY;
        } else if (t < walkStart + delay + walkTime) {
            double f = (t - walkStart - delay) / walkTime;
            out.x = entryX + (spotX - entryX) * f;
            out.y = entryY + (spotY - entryY) * f;
            out.vx = (spotX - entryX) / walkTime;
            out.vy = (spotY - entryY) / walkTime;
            out.heading = Math.atan2(out.vy, out.vx);
        } else if (meet == null || t < arrive) {
            out.x = spotX;
            out.y = spotY;
        } else if (t < gatherEnd) {
            move(out, spotX, spotY, meet[0], meet[1], (t - arrive) / GATHER_SECONDS, GATHER_SECONDS);
        } else if (t < tossEnd) {
            out.x = meet[0];
            out.y = meet[1];
            out.heading = meet[2];
        } else {
            move(out, meet[0], meet[1], spotX, spotY, Math.min(1, (t - tossEnd) / RETURN_SECONDS), RETURN_SECONDS);
        }
    }

    private static void move(Placement out, double x0, double y0, double x1, double y1, double f, double seconds) {
        f = Math.max(0, Math.min(1, f));
        out.x = x0 + (x1 - x0) * f;
        out.y = y0 + (y1 - y0) * f;
        if (f < 1) {
            out.vx = (x1 - x0) / seconds;
            out.vy = (y1 - y0) / seconds;
            if (out.vx != 0 || out.vy != 0) {
                out.heading = Math.atan2(out.vy, out.vx);
            }
        }
    }

    private static double maxDelay() {
        return (4 + 10) * STAGGER_SECONDS;
    }

    /** x, y, heading of the centre meeting for a captain or the referee; null for everybody else. */
    private double[] meetingSpot(SpawnRole who, int slot) {
        if (who == SpawnRole.OFFICIAL) {
            return slot == 0 ? new double[] { 0, REFEREE_Y_M, -Math.PI / 2 } : null;
        }
        if (slot != CAPTAIN_SLOT) {
            return null;
        }
        boolean home = who == SpawnRole.HOME_PLAYER;
        // each captain on the side of the pitch he defends, facing the referee
        double west = (home ? ends.endDefendedBy(Team.HOME) : ends.endDefendedBy(Team.AWAY)) == PitchEnd.WEST ? -1 : 1;
        return new double[] { west * CAPTAIN_GAP_M, 0, Math.atan2(REFEREE_Y_M, -west * CAPTAIN_GAP_M) };
    }

    // ---- the draw hooks -----------------------------------------------------------------------------------------------

    /**
     * Overrides the drawn positions of every player and official in {@code pass} (called by it after the blend, only
     * while the scene is active). The kick-off spot is the entity's captured simulation position.
     */
    void apply(InterpolationPass pass) {
        Placement p = new Placement();
        int home = 0;
        int away = 0;
        int officials = 0;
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
            place(role, slot, t.currX(), t.currY(), p);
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
            set = Arrays.copyOf(set, n);
        }
        vx[index] = p.vx;
        vy[index] = p.vy;
        heading[index] = p.heading;
        set[index] = true;
    }

    /**
     * Fills the drawn velocity (and the facing, when the scene gives one) of the entity with creation index
     * {@code index} into {@code pose}; false when the scene does not draw it. Read by {@link ActorPass} while active.
     */
    boolean override(int index, ActorSprites.Pose pose) {
        if (!active() || index < 0 || index >= set.length || !set[index]) {
            return false;
        }
        pose.vx = vx[index];
        pose.vy = vy[index];
        if (!Double.isNaN(heading[index])) {
            pose.facing = heading[index];
            pose.hasFacing = true;
            pose.facingLocked = true;
        }
        return true;
    }
}
