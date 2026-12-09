package com.rndmodgames.futtoboru.match.ecs.body;

import com.badlogic.ashley.core.Engine;
import com.badlogic.ashley.core.EntitySystem;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchRoster;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SimSystem;
import com.rndmodgames.futtoboru.match.ecs.SystemPriority;

/**
 * Body-body contacts (E-13, §3.3), once per tick after locomotion and the ball.
 *
 * <ul>
 * <li><b>Detection:</b> every pair in creation order (A before B), swept over the tick (from {@code prev} to the
 * current position), so two sprinters closing at 18 m/s cannot pass through each other. A sort-and-sweep broad phase
 * (E-19b-4) skips only pairs it proves apart; the pairs left are resolved in the same order, bit for bit.</li>
 * <li><b>Impulse:</b> along the normal at the time of impact, restitution {@link BodyParams#bodyRestitution}, mass
 * includes kit, so momentum passes from the heavier and faster man. A {@link MoveCommand#charge} adds a shoulder drive
 * scaled by strength. Overlap is then removed, split by inverse mass.</li>
 * <li><b>Falls:</b> each side's speed change vs his balance: stumble or knock-down for a number of ticks. Deterministic
 * (no dice on the outcome, §4.1).</li>
 * <li><b>Injuries:</b> impulse above the threshold rolls on the {@code body:contact:injury} fork (draws only when the
 * chance is above zero, in pair order), shin pads lower it: KNOCK / PASSENGER / OFF.</li>
 * <li><b>Laws:</b> nothing is judged here. Each impact is written to a reused {@link ContactRecord} with
 * charge-from-behind and keeper flags; charging the keeper is fair in 1888-89 ({@code RulesProfile.keeperChargeProtected}
 * false). The laws (E-16) and event detection (E-17) read {@link #contactCount()} / {@link #contact(int)} in the same
 * tick.</li>
 * </ul>
 * <b>B-16 trips:</b> a man in a tackle's lunge (B-04, {@link BodyComponent#lungeTicks}) who meets an opponent takes
 * his legs (down at {@link BodyParams#tripDownSpeedMps} closing, else a stumble), his lunge ends, and the record marks
 * the trip for the laws. No dice.
 * <b>A man on the ground</b> (knocked down, or injured off and not yet helped off; E-21-PUSH) is not a body to shove:
 * he does not move, a man who meets him is stopped along the normal (no bounce, no fall, no injury, no record) and the
 * whole overlap is taken out of the man on his feet. Two men on the ground leave each other be. Bodies helped off the
 * field take no part. No allocation per tick once the body set is fixed.
 *
 * <p><b>A-11 (FUT-03, producer option B).</b> After the impulse pass, {@link BodyParams#contactIterations} position-only
 * passes take out the overlap that pushes in a pile left behind (no impulses, falls or records), pairs in the order of
 * a sweep along x (insertion-sorted, so deterministic). Then, when {@link #countOverlaps} is on (PERF-1: the harness
 * and tests turn it on), one read-only pass measures what is left: the counters
 * {@link #maxResidualOverlapM()}, {@link #residualOverlapTicks()}, {@link #broadPhaseFallbacks()},
 * {@link #droppedContacts()} and {@link #largestPile()} are match statistics for the calibration harness, not state
 * (not hashed: nothing in the simulation reads them).
 */
public final class ContactSystem extends EntitySystem implements SimSystem {

    /** Impacts kept per tick; more are counted in {@link #droppedContacts()} but not recorded. */
    public static final int MAX_CONTACTS_PER_TICK = 64;


    private final MatchWorld world;
    private final BodyParams p;
    private final RandomSource injuryRandom;
    private final double cosBehind;
    private final int stumbleTicks;
    private final int knockDownTicks;
    private final double knockDownTicksPerDeltaV;
    private final int knockTicks;
    private final ContactRecord[] records = new ContactRecord[MAX_CONTACTS_PER_TICK];
    private int recordCount;
    private long dropped;
    private long totalContacts;

    /** A-09: the movers' shared roster slice (Locomotion and Laws read the same one). */
    private MatchRoster.Slice entities;
    private int cached = -1;
    private BodyComponent[] body = new BodyComponent[0];
    private AthleteComponent[] athlete = new AthleteComponent[0];
    private KitComponent[] kit = new KitComponent[0];
    private InjuryComponent[] injury = new InjuryComponent[0];
    private MoveCommand[] command = new MoveCommand[0];
    private int[] index = new int[0];

    // broad phase (E-19b-4): reused buffers, no allocation per tick
    /** Extra reach of the broad phase over the largest contact distance, m. */
    private static final double MARGIN = 0.5;
    /** Total push (m) this tick above which the masks are dropped for the brute loop; 2x it stays well inside MARGIN. */
    private static final double DRIFT_LIMIT = 0.24;
    private static final double FINITE = 1e9;
    private double[] minX = new double[0];
    private double[] maxX = new double[0];
    private double[] minY = new double[0];
    private double[] maxY = new double[0];
    private int[] order = new int[0];
    private long[] rowMask = new long[0];
    /** Sum of overlap pushes this tick (each moves a body at most its pen on any axis). */
    private double drift;
    private boolean bruteForce;

    // A-11: relaxation passes and the counters (statistics, not hashed)
    private final int iterations;
    private final double pileGap;
    private int[] sweep = new int[0];
    private int[] pileParent = new int[0];
    private int[] pileSize = new int[0];
    private long fallbacks;
    private double maxResidual;
    private double residualSum;
    private long residualTicks;
    private int largestPile;
    /** PERF-1: whether {@link #measure} runs ({@link #countOverlaps}). */
    private boolean countOverlaps;

    public ContactSystem(MatchWorld world) {
        super(SystemPriority.CONTACT);
        this.world = world;
        this.p = world.params().body;
        this.injuryRandom = world.random().fork("body:contact:injury");
        this.cosBehind = StrictMath.cos(p.fromBehindHalfAngle);
        // E-19d: the falls and knocks keep their time at any tick rate
        PhysicsParams pp = world.params();
        this.stumbleTicks = pp.ticks(p.stumbleTicks);
        this.knockDownTicks = pp.ticks(p.knockDownTicks);
        this.knockDownTicksPerDeltaV = pp.ticks(p.knockDownTicksPerDeltaV);
        this.knockTicks = pp.ticks(p.knockTicks);
        this.iterations = p.contactIterations;
        this.pileGap = p.pileGapM;
        for (int i = 0; i < records.length; i++) {
            records[i] = new ContactRecord();
        }
    }

    @Override
    public void addedToEngine(Engine engine) {
        entities = world.roster().slice(LocomotionSystem.family());
    }

    @Override
    public void update(float ignoredFrameDelta) {
        if (entities.refresh() != cached) {
            cache();
        }
        recordCount = 0;
        drift = 0;
        int n = cached;
        pairs(n);
        clearLying(n);
        sortSweep(n);
        for (int k = 0; k < iterations; k++) {
            relax(n);
        }
        if (countOverlaps) {
            measure(n);
        }
    }

    /**
     * PERF-1: turns on the A-11 read-only measuring pass (the overlap and pile counters) for the calibration harness
     * and tests; off by default, as nothing in the simulation reads it. No simulated bit depends on it.
     */
    public void countOverlaps(boolean on) {
        countOverlaps = on;
    }

    /** A-11: {@code sweep} sorted by current x (insertion sort: last tick's order is nearly right; ties keep it). */
    private void sortSweep(int n) {
        for (int k = 1; k < n; k++) {
            int v = sweep[k];
            double key = body[v].x;
            int l = k - 1;
            while (l >= 0 && body[sweep[l]].x > key) {
                sweep[l + 1] = sweep[l];
                l--;
            }
            sweep[l + 1] = v;
        }
    }

    /**
     * A-11 option B: one position-only pass over the pairs still overlapping, in sweep order: the overlap is taken out
     * along the line of centres, split by inverse mass; a man on the ground stays put and the man on his feet takes it
     * all; two men down leave each other be. Velocities, falls and records are the impulse pass's alone.
     */
    private void relax(int n) {
        double reach = 0;
        for (int k = 0; k < n; k++) {
            reach = Math.max(reach, body[k].radius);
        }
        reach *= 2;
        for (int k = 0; k < n; k++) {
            int i = sweep[k];
            if (injury[i].carriedOff) {
                continue;
            }
            BodyComponent a = body[i];
            for (int l = k + 1; l < n; l++) {
                int j = sweep[l];
                BodyComponent b = body[j];
                if (b.x - a.x > reach) {
                    break; // pushes this pass may have unsorted a pair by a few cm: the next tick's sort mends it
                }
                if (injury[j].carriedOff) {
                    continue;
                }
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double r = a.radius + b.radius;
                double dd = dx * dx + dy * dy;
                if (dd >= r * r) {
                    continue;
                }
                double len = Math.sqrt(dd);
                double nx;
                double ny;
                if (len < 1e-9) {
                    nx = i < j ? 1 : -1; // same spot: the earlier-created man west (deterministic)
                    ny = 0;
                } else {
                    nx = dx / len;
                    ny = dy / len;
                }
                double pen = r - len;
                boolean aLies = lies(i);
                boolean bLies = lies(j);
                double shareA;
                if (aLies && bLies) {
                    continue;
                } else if (aLies) {
                    shareA = 0;
                } else if (bLies) {
                    shareA = 1;
                } else {
                    double invA = 1 / a.massKg;
                    double invB = 1 / b.massKg;
                    shareA = invA / (invA + invB);
                }
                a.x -= nx * pen * shareA;
                a.y -= ny * pen * shareA;
                b.x += nx * pen * (1 - shareA);
                b.y += ny * pen * (1 - shareA);
            }
        }
    }

    /**
     * A-11 counters, read-only: the largest overlap left this tick (and its running maximum and sum), whether any is
     * left above a centimetre, and the largest pile (men within {@link BodyParams#pileGapM} of touching, chained).
     */
    private void measure(int n) {
        double reach = 0;
        for (int k = 0; k < n; k++) {
            reach = Math.max(reach, body[k].radius);
            pileParent[k] = k;
            pileSize[k] = 1;
        }
        reach = 2 * reach + pileGap;
        double worst = 0;
        int pile = 1;
        for (int k = 0; k < n; k++) {
            int i = sweep[k];
            if (injury[i].carriedOff) {
                continue;
            }
            BodyComponent a = body[i];
            for (int l = k + 1; l < n; l++) {
                int j = sweep[l];
                BodyComponent b = body[j];
                if (b.x - a.x > reach) {
                    break;
                }
                if (injury[j].carriedOff) {
                    continue;
                }
                double dx = b.x - a.x;
                double dy = b.y - a.y;
                double r = a.radius + b.radius;
                double near = r + pileGap;
                double dd = dx * dx + dy * dy;
                if (dd >= near * near) {
                    continue;
                }
                double pen = r - Math.sqrt(dd);
                if (pen > worst && !(lies(i) && lies(j))) {
                    worst = pen;
                }
                int ri = root(i);
                int rj = root(j);
                if (ri != rj) {
                    pileParent[rj] = ri;
                    pileSize[ri] += pileSize[rj];
                    if (pileSize[ri] > pile) {
                        pile = pileSize[ri];
                    }
                }
            }
        }
        residualSum += worst;
        if (worst > maxResidual) {
            maxResidual = worst;
        }
        if (worst > 0.01) {
            residualTicks++;
        }
        if (pile > largestPile) {
            largestPile = pile;
        }
    }

    private int root(int i) {
        while (pileParent[i] != i) {
            pileParent[i] = pileParent[pileParent[i]];
            i = pileParent[i];
        }
        return i;
    }

    /**
     * B-06H S1-05 fix: a runner blocked off a man on the ground can be pushed back onto him by a later pair in the
     * same tick. A last pass moves any standing man still overlapping a lying one out along their line (no velocity
     * change beyond the block). Nothing to do, and no bit moved, on the usual tick with nobody down.
     */
    private void clearLying(int n) {
        for (int d = 0; d < n; d++) {
            if (injury[d].carriedOff || !lies(d)) {
                continue;
            }
            BodyComponent down = body[d];
            for (int u = 0; u < n; u++) {
                if (u == d || injury[u].carriedOff || lies(u)) {
                    continue;
                }
                BodyComponent up = body[u];
                double dx = up.x - down.x;
                double dy = up.y - down.y;
                double r = up.radius + down.radius;
                double dd = dx * dx + dy * dy;
                if (dd >= r * r) {
                    continue;
                }
                double len = Math.sqrt(dd);
                if (len < 1e-9) {
                    dx = 1; // same spot: out along +x (deterministic)
                    dy = 0;
                    len = 1;
                }
                double pen = r - len;
                up.x += dx / len * pen;
                up.y += dy / len * pen;
                drift += pen;
            }
        }
    }

    private void pairs(int n) {
        if (bruteForce || n > Long.SIZE || !broadPhase(n)) {
            if (!bruteForce) {
                fallbacks++;
            }
            bruteFrom(0, n);
            return;
        }
        // E-19b-4: same rows, same (i, j) order as the brute loop; only pairs the broad phase proves apart are skipped
        for (int i = 0; i < n; i++) {
            if (injury[i].carriedOff) {
                continue;
            }
            long m = rowMask[i];
            int j = i;
            while (true) {
                if (drift > DRIFT_LIMIT) {
                    // pushes moved bodies past the margin: the masks no longer prove anything, finish by brute force
                    fallbacks++;
                    bruteRow(i, j + 1, n);
                    bruteFrom(i + 1, n);
                    return;
                }
                if (m == 0) {
                    break;
                }
                j = Long.numberOfTrailingZeros(m);
                m &= m - 1;
                if (!injury[j].carriedOff) {
                    pair(i, j);
                }
            }
        }
    }

    /** The original all-pairs loop from row {@code from}. */
    private void bruteFrom(int from, int n) {
        for (int i = from; i < n; i++) {
            if (!injury[i].carriedOff) {
                bruteRow(i, i + 1, n);
            }
        }
    }

    private void bruteRow(int i, int fromJ, int n) {
        for (int j = fromJ; j < n; j++) {
            if (!injury[j].carriedOff) {
                pair(i, j);
            }
        }
    }

    /**
     * Sort-and-sweep on x over each body's swept box (prev to now), then a y test: sets bit j of {@code rowMask[i]}
     * (i &lt; j) for every pair that may touch. A pair left out has a gap above {@code 2 r_max * 1.0001 + MARGIN} on an
     * axis, so the narrow phase would reject it as long as pushes in this tick moved no body more than
     * {@link #DRIFT_LIMIT}. False when a position is not finite (the brute loop then runs).
     */
    private boolean broadPhase(int n) {
        double maxR = 0;
        for (int i = 0; i < n; i++) {
            BodyComponent b = body[i];
            double x0 = b.prevX;
            double x1 = b.x;
            double y0 = b.prevY;
            double y1 = b.y;
            if (!(Math.abs(x0) < FINITE && Math.abs(x1) < FINITE && Math.abs(y0) < FINITE && Math.abs(y1) < FINITE)) {
                return false;
            }
            minX[i] = Math.min(x0, x1);
            maxX[i] = Math.max(x0, x1);
            minY[i] = Math.min(y0, y1);
            maxY[i] = Math.max(y0, y1);
            maxR = Math.max(maxR, b.radius);
            rowMask[i] = 0;
        }
        double reach = 2 * maxR * 1.0001 + MARGIN;
        // insertion sort by minX: the order of the last tick is nearly right
        for (int k = 1; k < n; k++) {
            int v = order[k];
            double key = minX[v];
            int l = k - 1;
            while (l >= 0 && minX[order[l]] > key) {
                order[l + 1] = order[l];
                l--;
            }
            order[l + 1] = v;
        }
        for (int k = 0; k < n; k++) {
            int a = order[k];
            double right = maxX[a];
            for (int l = k + 1; l < n; l++) {
                int b = order[l];
                if (minX[b] - right > reach) {
                    break;
                }
                if (minY[b] - maxY[a] > reach || minY[a] - maxY[b] > reach) {
                    continue;
                }
                if (a < b) {
                    rowMask[a] |= 1L << b;
                } else {
                    rowMask[b] |= 1L << a;
                }
            }
        }
        return true;
    }

    /** Test hook: run the original all-pairs loop (the broad phase must give bit-identical results). */
    void bruteForce(boolean on) {
        bruteForce = on;
    }

    private void cache() {
        int n = entities.refresh();
        body = entities.body;
        athlete = entities.athlete;
        kit = entities.kit;
        injury = entities.injury;
        command = entities.move;
        index = entities.index;
        minX = new double[n];
        maxX = new double[n];
        minY = new double[n];
        maxY = new double[n];
        order = new int[n];
        rowMask = new long[n];
        sweep = new int[n];
        pileParent = new int[n];
        pileSize = new int[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
            sweep[i] = i;
        }
        cached = n;
    }

    private void pair(int i, int j) {
        BodyComponent a = body[i];
        BodyComponent b = body[j];
        double r = a.radius + b.radius;
        double dx0 = b.prevX - a.prevX;
        double dx1 = b.x - a.x;
        // broad phase: the relative path is a straight segment; both ends clear of r on the same side of an axis
        // (with a margin for rounding) means it never comes within r
        double far = r * 1.0001;
        if (dx0 > far && dx1 > far || dx0 < -far && dx1 < -far) {
            return;
        }
        double dy0 = b.prevY - a.prevY;
        double dy1 = b.y - a.y;
        if (dy0 > far && dy1 > far || dy0 < -far && dy1 < -far) {
            return;
        }
        double ex = dx1 - dx0;
        double ey = dy1 - dy0;
        double rr = r * r;
        double ee = ex * ex + ey * ey;
        double d0e = dx0 * ex + dy0 * ey;
        double d00 = dx0 * dx0 + dy0 * dy0;
        if (dx1 * dx1 + dy1 * dy1 >= rr) {
            // apart at the end: did they meet during the tick?
            if (ee <= 0) {
                return;
            }
            double t = -d0e / ee;
            t = t < 0 ? 0 : (t > 1 ? 1 : t);
            double mx = dx0 + ex * t;
            double my = dy0 + ey * t;
            if (mx * mx + my * my >= rr) {
                return;
            }
        }
        // contact normal at the time of impact
        double nx;
        double ny;
        if (d00 >= rr && ee > 0) {
            double disc = d0e * d0e - ee * (d00 - rr);
            double t = (-d0e - Math.sqrt(Math.max(0, disc))) / ee;
            nx = dx0 + ex * t;
            ny = dy0 + ey * t;
        } else {
            nx = dx1;
            ny = dy1;
            if (nx * nx + ny * ny < 1e-18) {
                nx = dx0;
                ny = dy0;
            }
        }
        double len = Math.sqrt(nx * nx + ny * ny);
        if (len < 1e-9) {
            nx = 1; // same spot: push along +x, A west of B (deterministic)
            ny = 0;
        } else {
            nx /= len;
            ny /= len;
        }

        boolean aLies = lies(i);
        boolean bLies = lies(j);
        if (aLies || bLies) {
            if (!(aLies && bLies)) {
                block(i, j, aLies, nx, ny, r - (dx1 * nx + dy1 * ny));
            }
            return;
        }
        double invA = 1 / a.massKg;
        double invB = 1 / b.massKg;
        double vn = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
        if (vn < 0) {
            double impulse = -(1 + p.bodyRestitution) * vn / (invA + invB);
            boolean aCharges = command[i].charge && !a.isDown() && a.vx * nx + a.vy * ny > 0.5;
            boolean bCharges = command[j].charge && !b.isDown() && -(b.vx * nx + b.vy * ny) > 0.5;
            if (aCharges) {
                impulse += p.chargeDriveNs * (0.5 + athlete[i].strength01);
            }
            if (bCharges) {
                impulse += p.chargeDriveNs * (0.5 + athlete[j].strength01);
            }
            // B-16: a lunging tackler (B-04) who meets an opponent instead of the ball takes his legs
            boolean opponents = a.team != b.team;
            double aClose = a.vx * nx + a.vy * ny;
            double bClose = -(b.vx * nx + b.vy * ny);
            boolean aTrips = opponents && a.lungeTicks > 0;
            boolean bTrips = opponents && b.lungeTicks > 0;
            a.vx -= impulse * invA * nx;
            a.vy -= impulse * invA * ny;
            b.vx += impulse * invB * nx;
            b.vy += impulse * invB * ny;
            impact(i, j, nx, ny, -vn, impulse, aCharges, bCharges);
            if (aTrips || bTrips) {
                trip(i, j, aTrips, bTrips, aClose, bClose);
            }
        }
        // remove the overlap at the end of the tick, along the normal, split by inverse mass
        double pen = r - (dx1 * nx + dy1 * ny);
        if (pen > 0) {
            drift += pen;
            double shareA = invA / (invA + invB);
            a.x -= nx * pen * shareA;
            a.y -= ny * pen * shareA;
            b.x += nx * pen * (1 - shareA);
            b.y += ny * pen * (1 - shareA);
        }
    }

    /** On the ground: knocked down, up from a dive (B-01), or injured off and still lying where he fell (E-21-PUSH). */
    private boolean lies(int i) {
        return body[i].onGround() || injury[i].liesOnField();
    }

    /**
     * A man on his feet meets one on the ground (normal n from A to B, overlap {@code pen}): the man down stays put and
     * stops sliding; the other loses his speed into him (no bounce) and is moved clear of him.
     */
    private void block(int i, int j, boolean aLies, double nx, double ny, double pen) {
        BodyComponent down = aLies ? body[i] : body[j];
        BodyComponent up = aLies ? body[j] : body[i];
        // n pointing from the man down to the man up
        double ux = aLies ? nx : -nx;
        double uy = aLies ? ny : -ny;
        down.vx = 0;
        down.vy = 0;
        double vn = up.vx * ux + up.vy * uy;
        if (vn < 0) {
            up.vx -= vn * ux;
            up.vy -= vn * uy;
        }
        if (pen > 0) {
            up.x += ux * pen;
            up.y += uy * pen;
            drift += pen;
        }
    }

    private void impact(int i, int j, double nx, double ny, double closing, double impulse, boolean aCharges,
            boolean bCharges) {
        BodyComponent a = body[i];
        BodyComponent b = body[j];
        totalContacts++;
        int aFall = fall(a, athlete[i], impulse / a.massKg);
        int bFall = fall(b, athlete[j], impulse / b.massKg);
        int aInjury = injure(i, impulse);
        int bInjury = injure(j, impulse);
        if (recordCount == records.length) {
            dropped++;
            return;
        }
        ContactRecord c = records[recordCount++];
        c.clear();
        c.tick = world.tickCount();
        c.a = index[i];
        c.b = index[j];
        c.impulseNs = impulse;
        c.nx = nx;
        c.ny = ny;
        c.x = a.x + nx * a.radius;
        c.y = a.y + ny * a.radius;
        c.closingSpeed = closing;
        c.aCharged = aCharges;
        c.bCharged = bCharges;
        // A is hit from behind when B (direction +n from A) is behind A's facing; B likewise with -n.
        c.aHitFromBehind = a.fx * nx + a.fy * ny < -cosBehind;
        c.bHitFromBehind = -(b.fx * nx + b.fy * ny) < -cosBehind;
        c.aKeeper = athlete[i].isKeeper();
        c.bKeeper = athlete[j].isKeeper();
        c.keeperProtected = world.params().rules.keeperChargeProtected();
        c.aFall = aFall;
        c.bFall = bFall;
        c.aInjury = aInjury;
        c.bInjury = bInjury;
    }

    /**
     * B-16: the lunger's victim goes down when the lunger closed at {@link BodyParams#tripDownSpeedMps} or more, else
     * stumbles; the lunge is over. Marked on this tick's record of the pair (the last one written) for the laws.
     */
    private void trip(int i, int j, boolean aTrips, boolean bTrips, double aClose, double bClose) {
        ContactRecord last = recordCount > 0 ? records[recordCount - 1] : null;
        ContactRecord c = last != null && last.a == index[i] && last.b == index[j] ? last : null;
        if (aTrips) {
            body[i].lungeTicks = 0;
            int fall = takeLegs(body[j], aClose);
            if (c != null) {
                c.bTripped = true;
                c.bFall = Math.max(c.bFall, fall);
            }
        }
        if (bTrips) {
            body[j].lungeTicks = 0;
            int fall = takeLegs(body[i], bClose);
            if (c != null) {
                c.aTripped = true;
                c.aFall = Math.max(c.aFall, fall);
            }
        }
    }

    private int takeLegs(BodyComponent victim, double closing) {
        if (victim.isDown()) {
            return ContactRecord.DOWN;
        }
        if (closing >= p.tripDownSpeedMps) {
            victim.downTicks = Math.max(victim.downTicks, knockDownTicks);
            victim.stumbleTicks = 0;
            return ContactRecord.DOWN;
        }
        victim.stumbleTicks = Math.max(victim.stumbleTicks, stumbleTicks);
        return ContactRecord.STUMBLE;
    }

    /** Stumble or knock-down from a speed change {@code dv}; thresholds scale with balance. */
    private int fall(BodyComponent body, AthleteComponent athlete, double dv) {
        if (body.isDown()) {
            return ContactRecord.NONE;
        }
        double scale = 1 + p.balanceSpread * (athlete.balance01 - 0.5);
        double knock = p.knockDownDeltaV * scale;
        if (dv >= knock) {
            body.downTicks = knockDownTicks + (int) (knockDownTicksPerDeltaV * (dv - knock));
            body.stumbleTicks = 0;
            return ContactRecord.DOWN;
        }
        if (dv >= p.stumbleDeltaV * scale) {
            body.stumbleTicks = Math.max(body.stumbleTicks, stumbleTicks);
            return ContactRecord.STUMBLE;
        }
        return ContactRecord.NONE;
    }

    private int injure(int i, double impulse) {
        double risk = InjuryModel.risk(impulse, athlete[i].fragility, kit[i].shinPads, p);
        if (risk <= 0 || injuryRandom.nextDouble() >= risk) {
            return 0;
        }
        int severity = InjuryModel.severity(injuryRandom.nextDouble(), impulse, p);
        injury[i].injure(severity, impulse, knockTicks);
        if (injury[i].isOff()) {
            body[i].vx = 0;
            body[i].vy = 0;
        }
        return severity;
    }

    // ---- results of this tick ---------------------------------------------------------------------------------------

    /** Impacts recorded in the current tick. */
    public int contactCount() {
        return recordCount;
    }

    /** The k-th impact of this tick (reused next tick). */
    public ContactRecord contact(int k) {
        if (k < 0 || k >= recordCount) {
            throw new IndexOutOfBoundsException(k);
        }
        return records[k];
    }

    /** Impacts beyond {@link #MAX_CONTACTS_PER_TICK} so far (not recorded). */
    public long droppedContacts() {
        return dropped;
    }

    /** A-11: ticks the broad phase gave way to the all-pairs loop (pushes past its margin, or a position not finite). */
    public long broadPhaseFallbacks() {
        return fallbacks;
    }

    /** A-11: the largest body overlap left after the solve in any tick so far, m (two men down not counted). */
    public double maxResidualOverlapM() {
        return maxResidual;
    }

    /** A-11: the sum over ticks of each tick's largest overlap left, m (divide by ticks for the mean). */
    public double residualOverlapSumM() {
        return residualSum;
    }

    /** A-11: ticks that ended with an overlap above 1 cm left. */
    public long residualOverlapTicks() {
        return residualTicks;
    }

    /** A-11: the most men in one pile (within {@link BodyParams#pileGapM} of touching, chained) in any tick so far. */
    public int largestPile() {
        return largestPile;
    }

    /** Impacts so far this match. */
    public long totalContacts() {
        return totalContacts;
    }
}
