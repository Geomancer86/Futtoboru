package com.rndmodgames.futtoboru.match.ecs.ai;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * What one player believes (E-15, §4.1): where the ball and every other player were a reaction time ago, with noise
 * that grows with distance and behind his back. Refreshed by {@link PerceptionSystem} at the think rate; the
 * {@link DecisionSystem} decides on beliefs, never on truth (passes go to where a man was). Player entries are indexed
 * by the AI's player order (creation order of the player entities); his own entry is the truth.
 *
 * <p>A-06 (FUT-03, option C): the noise is counter-based, {@code f(observer seed, snapshot tick, target, value)}, so
 * a belief about another man is computed when it is first read after a refresh and cached until the next one; beliefs
 * nobody reads (most velocities: only the carrier reads them) cost nothing. A refresh stores the inputs (the lagged
 * truth, the observer's position and facing, the noise key); the order in which beliefs are read never changes their
 * value. Positions ({@link #x}, {@link #y}) and velocities ({@link #vx}, {@link #vy}) are separate requests. The ball
 * belief is filled at the refresh (everyone reads it).
 */
public final class PerceptionComponent implements Component, HashedComponent {

    /** Counter slots per target: x, y, vx, vy; the ball uses the slots of target {@code n}. */
    private static final int SLOTS = 4;

    public double ballX, ballY, ballZ, ballVx, ballVy, ballVz;
    /** Tick of the snapshot the beliefs come from, -1 = never refreshed. */
    public long seenTick = -1;

    private final int n;
    /** Lagged truth per player at the last refresh: x, y, vx, vy (his own entry: his present state). */
    private final double[] truth;
    private final double[] bx, by, bvx, bvy;
    /** Refresh generation of each target's cached position / velocity belief. */
    private final int[] posGen, velGen;
    private int gen;
    private int self = -1;
    private double meX, meY, meFx, meFy;
    private long key;
    private AiParams p;
    /** The view-cone limit and its square, and the noise factor in front / behind (index of PerceptionSystem.side). */
    private double lim, lim2;
    private final double[] kSide = {1, 1};
    /** B-14: the noise factor of this refresh ({@link AiParams#perceptionScale}). */
    private double scale = 1;
    /** Scratch: the distance of the last {@link #look}. */
    private double lookD;

    public PerceptionComponent(int players) {
        n = players;
        truth = new double[SLOTS * players];
        bx = new double[players];
        by = new double[players];
        bvx = new double[players];
        bvy = new double[players];
        posGen = new int[players];
        velGen = new int[players];
    }

    /** Players this component holds beliefs about. */
    public int size() {
        return n;
    }

    /** Believed x of player j (computed on first read after a refresh). */
    public double x(int j) {
        if (posGen[j] != gen) {
            position(j);
        }
        return bx[j];
    }

    /** Believed y of player j. */
    public double y(int j) {
        if (posGen[j] != gen) {
            position(j);
        }
        return by[j];
    }

    /** Believed x velocity of player j. */
    public double vx(int j) {
        if (velGen[j] != gen) {
            velocity(j);
        }
        return bvx[j];
    }

    /** Believed y velocity of player j. */
    public double vy(int j) {
        if (velGen[j] != gen) {
            velocity(j);
        }
        return bvy[j];
    }

    /**
     * A refresh by {@link PerceptionSystem}: takes the lagged player snapshot ({@code 4 * n}: x, y, vx, vy), the
     * observer {@code i} and his present body, the noise key and his noise factor (B-14); fills the ball belief now,
     * the rest when read.
     */
    void refresh(AiParams params, int i, double[] snap, double meX, double meY, double meVx, double meVy,
            double meFx, double meFy, long seed, long seen, double[] sb) {
        refresh(params, i, snap, meX, meY, meVx, meVy, meFx, meFy, seed, seen, sb, 1);
    }

    void refresh(AiParams params, int i, double[] snap, double meX, double meY, double meVx, double meVy,
            double meFx, double meFy, long seed, long seen, double[] sb, double scale) {
        p = params;
        self = i;
        seenTick = seen;
        this.meX = meX;
        this.meY = meY;
        this.meFx = meFx;
        this.meFy = meFy;
        key = SplittableRandomSource.mix64(seed + seen * SplittableRandomSource.GOLDEN_GAMMA);
        System.arraycopy(snap, 0, truth, 0, SLOTS * n);
        truth[SLOTS * i] = meX;
        truth[SLOTS * i + 1] = meY;
        truth[SLOTS * i + 2] = meVx;
        truth[SLOTS * i + 3] = meVy;
        gen++;

        this.scale = scale;
        kSide[0] = scale; // B-14: his perception and concentration (tiring) scale every belief's noise
        kSide[1] = p.behindFactor * scale;
        lim = p.viewCosLimit;
        lim2 = lim * lim;
        double k = look(sb[0], sb[1]);
        double d = lookD;
        double sp = (p.ballSigmaBaseM + p.ballSigmaPerM * d) * k;
        double sv = (p.velSigmaBase + p.velSigmaPerM * d) * k;
        int b = SLOTS * n;
        ballX = sb[0] + u(b) * sp;
        ballY = sb[1] + u(b + 1) * sp;
        double z = sb[2] + u(b + 2) * sp * 0.5;
        ballZ = z < 0 ? 0 : z;
        ballVx = sb[3] + u(b + 3) * sv;
        ballVy = sb[4] + u(b + 4) * sv;
        ballVz = sb[5];
    }

    private void position(int j) {
        posGen[j] = gen;
        double ox = truth[SLOTS * j];
        double oy = truth[SLOTS * j + 1];
        if (j == self) {
            bx[j] = ox;
            by[j] = oy;
            return;
        }
        double kj = look(ox, oy);
        double s = (p.playerSigmaBaseM + p.playerSigmaPerM * lookD) * kj;
        bx[j] = ox + u(SLOTS * j) * s;
        by[j] = oy + u(SLOTS * j + 1) * s;
    }

    private void velocity(int j) {
        velGen[j] = gen;
        double ox = truth[SLOTS * j];
        double oy = truth[SLOTS * j + 1];
        if (j == self) {
            bvx[j] = truth[SLOTS * j + 2];
            bvy[j] = truth[SLOTS * j + 3];
            return;
        }
        double kj = look(ox, oy);
        double v = (p.velSigmaBase + p.velSigmaPerM * lookD) * kj;
        bvx[j] = truth[SLOTS * j + 2] + u(SLOTS * j + 2) * v;
        bvy[j] = truth[SLOTS * j + 3] + u(SLOTS * j + 3) * v;
    }

    /**
     * Uniform noise with unit standard deviation at counter c of this refresh: SplitMix64 at a fixed position, scaled
     * by E-19b-6's exact {@link PerceptionSystem#unit}.
     */
    private double u(int c) {
        return PerceptionSystem.unit(
                SplittableRandomSource.mix64(key + (c + 1L) * SplittableRandomSource.GOLDEN_GAMMA) >>> 11);
    }

    /**
     * The noise factor for a target at (x, y) as the observer stood at the refresh (1 in front, behindFactor behind,
     * by E-19b-6's branch-free {@link PerceptionSystem#side}); its distance goes to {@link #lookD}.
     */
    private double look(double x, double y) {
        double dx = x - meX;
        double dy = y - meY;
        double dd = dx * dx + dy * dy;
        double d = Math.sqrt(dd);
        lookD = d;
        return kSide[PerceptionSystem.side(dx * meFx + dy * meFy, dd, d, lim, lim2)];
    }

    /** The beliefs are a pure function of what a refresh stored: hash those inputs (no belief is forced). */
    @Override
    public void hashInto(StateHash h) {
        h.mix("per.seen", seenTick);
        h.mix("per.key", key);
        h.mix("per.bx", ballX);
        h.mix("per.by", ballY);
        h.mix("per.bz", ballZ);
        h.mix("per.bvx", ballVx);
        h.mix("per.bvy", ballVy);
        h.mix("per.bvz", ballVz);
        h.mix("per.mx", meX);
        h.mix("per.my", meY);
        h.mix("per.mfx", meFx);
        h.mix("per.mfy", meFy);
        h.mix("per.scale", scale);
        for (int j = 0; j < truth.length; j++) {
            h.mix("per.t", truth[j]);
        }
    }
}
