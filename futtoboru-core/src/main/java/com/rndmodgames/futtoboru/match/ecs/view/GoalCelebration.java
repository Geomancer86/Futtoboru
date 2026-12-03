package com.rndmodgames.futtoboru.match.ecs.view;

import com.badlogic.ashley.core.ComponentMapper;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;

/**
 * ANIM-05: the 1888 way of celebrating a goal, restrained, view only. The scorer stands with an arm up for a moment;
 * his {@link #MATES} nearest outfield team-mates come over, stop an arm's length from him and shake his hand and pat
 * his back (the celebrate frames for the short contact), then let go and take up where the simulation has them. The
 * walk back is a blend: every drawn man is {@code sim + (target - sim) * w} with {@code w} rising 0 to 1 and falling
 * back to 0 inside {@link GoalMoment#CELEBRATE_S}, so the end of the moment is the simulation's own position (no
 * teleport) and the simulation, the state hash and the replay buffer are never touched. The conceding side is left
 * to {@link GoalMoment#dejected}; an own goal gets no celebration. Allocation-free per frame.
 */
public final class GoalCelebration {

    public static final int MATES = 2;
    /** Men of the scoring side who walk back to their half (view only), at most. */
    public static final int WALKERS = 16;
    /** How far the rest drift toward their own half while the others celebrate, metres (a walk, 1.6 m/s at most). */
    public static final double WALK_BACK_M = 1.0;
    /** Distance the team-mates stop from the scorer, metres. */
    public static final double STANDOFF_M = 0.9;
    /** Seconds (view time) to reach him, to hold the handshake from there, and to release again. */
    public static final double APPROACH_S = 0.7;
    public static final double CONTACT_END_S = 1.2;
    public static final double RELEASE_S = 0.6;
    /** Each team-mate sets off this much after the one before. */
    public static final double STAGGER_S = 0.08;

    private final GoalMoment moment;
    private final ComponentMapper<IdentityComponent> ids = ComponentMapper.getFor(IdentityComponent.class);
    private final ComponentMapper<BodyComponent> bodies = ComponentMapper.getFor(BodyComponent.class);

    private double pickedFor = Double.NaN;
    private int count;
    private final int[] slot = new int[MATES];
    private final double[] angle = new double[MATES];
    private final double[] dist = new double[MATES];
    private final int[] index = { -1, -1 };
    private final double[] px = new double[MATES];
    private final double[] py = new double[MATES];
    private final double[] pvx = new double[MATES];
    private final double[] pvy = new double[MATES];
    private final double[] heading = new double[MATES];
    private final boolean[] contact = new boolean[MATES];
    private final boolean[] drawn = new boolean[MATES];
    private final int[] backIndex = new int[WALKERS];
    private final double[] backVx = new double[WALKERS];
    private final double[] backVy = new double[WALKERS];
    private int backCount;

    public GoalCelebration(GoalMoment moment) {
        if (moment == null) {
            throw new IllegalArgumentException("moment is required");
        }
        this.moment = moment;
    }

    // ---- the timeline (pure) ------------------------------------------------------------------------------------------

    private static double shifted(double age, int rank) {
        return age - rank * STAGGER_S;
    }

    /** How far team-mate number {@code rank} (0 nearest) has gone from his own spot to the scorer, 0..1, at {@code age} s after the goal. */
    public static double weight(double age, int rank) {
        double a = shifted(age, rank);
        if (a <= 0) {
            return 0;
        }
        if (a < APPROACH_S) {
            return smooth(a / APPROACH_S);
        }
        if (a < CONTACT_END_S) {
            return 1;
        }
        return a >= CONTACT_END_S + RELEASE_S ? 0 : 1 - smooth((a - CONTACT_END_S) / RELEASE_S);
    }

    /** The rate of change of {@link #weight} per second. */
    public static double weightRate(double age, int rank) {
        double a = shifted(age, rank);
        if (a > 0 && a < APPROACH_S) {
            double u = a / APPROACH_S;
            return 6 * u * (1 - u) / APPROACH_S;
        }
        if (a >= CONTACT_END_S && a < CONTACT_END_S + RELEASE_S) {
            double u = (a - CONTACT_END_S) / RELEASE_S;
            return -6 * u * (1 - u) / RELEASE_S;
        }
        return 0;
    }

    /** How far a man walking back has gone, 0..1..0 over the whole celebration (smooth, back on the simulation at the end). */
    public static double walkBack(double age) {
        if (age <= 0 || age >= endSeconds()) {
            return 0;
        }
        double s = Math.sin(Math.PI * age / endSeconds());
        return s * s;
    }

    /** The rate of change of {@link #walkBack} per second. */
    public static double walkBackRate(double age) {
        if (age <= 0 || age >= endSeconds()) {
            return 0;
        }
        return Math.PI / endSeconds() * Math.sin(2 * Math.PI * age / endSeconds());
    }

    private static double smooth(double u) {
        return u * u * (3 - 2 * u);
    }

    /** Whether team-mate {@code rank} is in contact (the handshake and the pat on the back) at {@code age}. */
    public static boolean inContact(double age, int rank) {
        double a = shifted(age, rank);
        return a >= APPROACH_S && a < CONTACT_END_S;
    }

    /** When everything is over: the end of the last release. */
    public static double endSeconds() {
        return CONTACT_END_S + RELEASE_S + (MATES - 1) * STAGGER_S;
    }

    /** Whether the scorer has his arm up at {@code age}: until the last hand is shaken. */
    public static boolean scorerCelebrates(double age) {
        return age >= 0 && age < CONTACT_END_S + (MATES - 1) * STAGGER_S;
    }

    /** Where team-mate at {@code angle} stands to shake the scorer's hand: (scorer + standoff * (cos, sin)). */
    public static double standX(double scorerX, double angle) {
        return scorerX + STANDOFF_M * Math.cos(angle);
    }

    public static double standY(double scorerY, double angle) {
        return scorerY + STANDOFF_M * Math.sin(angle);
    }

    /**
     * Fills the nearest {@link #MATES} of the candidates into {@code outSlots} (nearest first) by squared distance; the
     * returned count is how many were found. {@code dist2} are the squared distances, {@code slots} their shape slots.
     */
    static int nearest(int[] slots, double[] dist2, int n, int[] outSlots, double[] outDist) {
        int found = 0;
        for (int i = 0; i < n; i++) {
            int at = found;
            while (at > 0 && outDist[at - 1] > dist2[i]) {
                at--;
            }
            if (at >= MATES) {
                continue;
            }
            int last = Math.min(found, MATES - 1);
            for (int k = last; k > at; k--) {
                outSlots[k] = outSlots[k - 1];
                outDist[k] = outDist[k - 1];
            }
            outSlots[at] = slots[i];
            outDist[at] = dist2[i];
            found = Math.min(MATES, found + 1);
        }
        return found;
    }

    // ---- pose flag ----------------------------------------------------------------------------------------------------

    /** The scorer plays the celebrate frames (an arm up) until the last hand is shaken. */
    public boolean celebrating(com.rndmodgames.futtoboru.match.ecs.pitch.Team team, int slot, double now) {
        return moment.side() != null && !moment.ownGoal() && team == moment.side()
                && MatchEvent.ref(team.ordinal(), slot) == moment.scorerRef()
                && scorerCelebrates(now - moment.startSeconds());
    }

    // ---- the draw hooks -----------------------------------------------------------------------------------------------

    /** Overrides the drawn positions of the scorer's nearest team-mates (called by the interpolation pass, after the blend). */
    void apply(InterpolationPass pass, double now, double tickSeconds) {
        for (int r = 0; r < MATES; r++) {
            drawn[r] = false;
        }
        backCount = 0;
        if (!activeAt(now)) {
            return;
        }
        double age = now - moment.startSeconds();
        int side = moment.side().ordinal();
        int scorerSlot = MatchEvent.refSlot(moment.scorerRef());
        keeperSlot = ViewKeepers.keeperSlot(pass.getEngine(), moment.side()); // VIEW-NOKEEPER: -1 none
        ViewTransform scorer = null;
        for (int i = 0; i < pass.size() && scorer == null; i++) {
            ViewTransform t = pass.get(i);
            BodyComponent b = bodies.get(t.entity);
            if (b != null && b.team.ordinal() == side && b.slot == scorerSlot) {
                scorer = t;
            }
        }
        if (scorer == null) {
            return;
        }
        double sx = scorer.x;
        double sy = scorer.y;
        double svx = (scorer.currX() - scorer.prevX()) / tickSeconds;
        double svy = (scorer.currY() - scorer.prevY()) / tickSeconds;
        if (pickedFor != moment.startSeconds()) {
            pick(pass, side, scorerSlot, scorer);
        }
        walkBack(pass, side, scorerSlot, age, tickSeconds);
        for (int i = 0; i < pass.size(); i++) {
            ViewTransform t = pass.get(i);
            BodyComponent b = bodies.get(t.entity);
            if (b == null || b.team.ordinal() != side) {
                continue;
            }
            for (int r = 0; r < count; r++) {
                if (slot[r] != b.slot || b.isDown()) {
                    continue;
                }
                IdentityComponent id = ids.get(t.entity);
                if (id == null) {
                    continue;
                }
                double w = weight(age, r);
                double rate = weightRate(age, r);
                double tx = standX(sx, angle[r]);
                double ty = standY(sy, angle[r]);
                double simX = t.x;
                double simY = t.y;
                double simVx = (t.currX() - t.prevX()) / tickSeconds;
                double simVy = (t.currY() - t.prevY()) / tickSeconds;
                t.x = (float) (simX + (tx - simX) * w);
                t.y = (float) (simY + (ty - simY) * w);
                index[r] = id.index;
                pvx[r] = (1 - w) * simVx + w * svx + (tx - simX) * rate;
                pvy[r] = (1 - w) * simVy + w * svy + (ty - simY) * rate;
                contact[r] = inContact(age, r);
                double speed = Math.hypot(pvx[r], pvy[r]);
                heading[r] = w >= 1 ? Math.atan2(sy - t.y, sx - t.x) : speed > 0.3 ? Math.atan2(pvy[r], pvx[r])
                        : Double.NaN;
                drawn[r] = true;
            }
        }
    }

    /** The rest of the scoring side's outfield men, up the pitch past the halfway line, drift back toward their own half. */
    private void walkBack(InterpolationPass pass, int side, int scorerSlot, double age, double tickSeconds) {
        double ownSign = 0;
        for (int i = 0; i < pass.size() && ownSign == 0; i++) {
            BodyComponent b = bodies.get(pass.get(i).entity);
            if (b != null && b.team.ordinal() == side && b.slot == keeperSlot) {
                ownSign = Math.signum(pass.get(i).currX());
            }
        }
        if (keeperSlot == ViewKeepers.NONE) {
            ownSign = ViewKeepers.ownHalfSign(pass.getEngine(), moment.side()); // no keeper: the half they defend
        }
        if (ownSign == 0) {
            return;
        }
        double w = walkBack(age);
        double rate = walkBackRate(age);
        for (int i = 0; i < pass.size() && backCount < WALKERS; i++) {
            ViewTransform t = pass.get(i);
            BodyComponent b = bodies.get(t.entity);
            if (b == null || b.team.ordinal() != side || b.slot == keeperSlot || b.slot == scorerSlot || b.isDown()
                    || picked(b.slot) || t.currX() * ownSign >= 0) {
                continue;
            }
            IdentityComponent id = ids.get(t.entity);
            if (id == null) {
                continue;
            }
            t.x = (float) (t.x + ownSign * WALK_BACK_M * w);
            backIndex[backCount] = id.index;
            backVx[backCount] = (t.currX() - t.prevX()) / tickSeconds + ownSign * WALK_BACK_M * rate;
            backVy[backCount] = (t.currY() - t.prevY()) / tickSeconds;
            backCount++;
        }
    }

    private boolean picked(int teamSlot) {
        for (int r = 0; r < count; r++) {
            if (slot[r] == teamSlot) {
                return true;
            }
        }
        return false;
    }

    /** Whether the man with this view key is shaking the scorer's hand now (the replay buffer records it). */
    boolean handshaking(int entity) {
        for (int r = 0; r < count; r++) {
            if (drawn[r] && index[r] == entity) {
                return contact[r];
            }
        }
        return false;
    }

    private boolean activeAt(double now) {
        if (moment.side() == null || moment.ownGoal() || moment.scorerRef() < 0) {
            return false;
        }
        double age = now - moment.startSeconds();
        return age >= 0 && age < endSeconds();
    }

    /** VIEW-NOKEEPER: original slot of the scoring side's keeper at this frame, -1 when it plays without one. */
    private int keeperSlot;
    private final int[] candSlot = new int[16];
    private final double[] candDist = new double[16];

    private void pick(InterpolationPass pass, int side, int scorerSlot, ViewTransform scorer) {
        int n = 0;
        for (int i = 0; i < pass.size() && n < candSlot.length; i++) {
            ViewTransform t = pass.get(i);
            BodyComponent b = bodies.get(t.entity);
            if (b == null || b.team.ordinal() != side || b.slot == keeperSlot || b.slot == scorerSlot || b.isDown()) {
                continue;
            }
            double dx = t.currX() - scorer.currX();
            double dy = t.currY() - scorer.currY();
            candSlot[n] = b.slot;
            candDist[n] = dx * dx + dy * dy;
            n++;
        }
        count = nearest(candSlot, candDist, n, slot, dist);
        for (int r = 0; r < count; r++) {
            for (int i = 0; i < pass.size(); i++) {
                ViewTransform t = pass.get(i);
                BodyComponent b = bodies.get(t.entity);
                if (b != null && b.team.ordinal() == side && b.slot == slot[r]) {
                    angle[r] = Math.atan2(t.currY() - scorer.currY(), t.currX() - scorer.currX());
                    break;
                }
            }
        }
        pickedFor = moment.startSeconds();
    }

    /** Fills the drawn velocity, facing and handshake of entity {@code entity} into {@code pose}; false when not drawn here. */
    boolean override(int entity, ActorSprites.Pose pose) {
        for (int r = 0; r < count; r++) {
            if (drawn[r] && index[r] == entity) {
                pose.vx = pvx[r];
                pose.vy = pvy[r];
                pose.handshake = contact[r];
                if (!Double.isNaN(heading[r])) {
                    pose.facing = heading[r];
                    pose.hasFacing = true;
                    pose.facingLocked = true;
                }
                return true;
            }
        }
        for (int k = 0; k < backCount; k++) {
            if (backIndex[k] == entity) {
                pose.vx = backVx[k];
                pose.vy = backVy[k];
                return true;
            }
        }
        return false;
    }

    /** Slots of the picked team-mates, nearest first (tests). */
    int matesPicked() {
        return count;
    }

    int mateSlot(int rank) {
        return slot[rank];
    }
}
