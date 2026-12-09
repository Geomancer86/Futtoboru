package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;

/**
 * B-09 support spots (FUT-03 "team and era", option A, Buckland's support-spot calculator) and the B-10 goalmouth, the
 * team-level part. Once a tick for each side: who is on the ball and since when (the runs' trigger); then, while the
 * side has confirmed possession with the ball in play, every {@link AiParams#spotEveryS} it rebuilds its spots on its
 * {@link TeamPhaseComponent}:
 *
 * <ul>
 * <li><b>Support spots.</b> A coarse grid ahead of the ball, kept onside of the line the side sees, each spot scored
 * by the safety of a ground pass to it (a race: each opponent against the ball rolling at {@link AiParams#spotPassMps}
 * to the point of its path nearest him) times a distance from the carrier that suits a pass, plus openness, progress,
 * a shot from there and, for a combination side, the wing triangle (the era's passing game, E). The best few, apart,
 * go to the side's nearest forwards (three for a combination side; a dribbling side keeps its backers-up and sends one
 * man).</li>
 * <li><b>The goalmouth (B-10).</b> With the ball wide in the last third the spots are the near and far post and one
 * forward is sent to rush the keeper ({@link TeamPhaseComponent#rusher}).</li>
 * </ul>
 *
 * Team judgement is a collective sense: it reads the shared lagged snapshot (the one perception reads this tick), not
 * any man's noise. No draws; fixed orders (grid order, men by AI order); no allocation after the first call.
 */
final class SupportSpots {

    private final AiContext c;
    private final AiReading r;
    private final AiParams p;
    private final long everyTicks, rushTicks;
    private final int cells;
    // scratch (no allocation per tick)
    private final double[] cx, cy, cv;
    private double[] ox = new double[0], oy = new double[0];
    private int on;
    private boolean[] used = new boolean[0];
    private final int[] prevMan = new int[TeamPhaseComponent.SPOTS];
    private final double[] prevX = new double[TeamPhaseComponent.SPOTS], prevY = new double[TeamPhaseComponent.SPOTS];

    SupportSpots(AiContext c, AiReading r) {
        this.c = c;
        this.r = r;
        this.p = c.p;
        this.everyTicks = Math.max(1, c.secondsToTicks(p.spotEveryS));
        this.rushTicks = c.secondsToTicks(p.rushS);
        this.cells = p.spotCols * p.spotRows;
        this.cx = new double[cells];
        this.cy = new double[cells];
        this.cv = new double[cells];
    }

    /** Once a tick, after the phases: carriers, then each side's spots when due. */
    void update(long tick) {
        if (ox.length < c.cached) {
            ox = new double[c.cached];
            oy = new double[c.cached];
            used = new boolean[c.cached];
        }
        boolean inPlay = c.play.inPlay() && !c.poss.held;
        for (int t = 0; t < 2; t++) {
            TeamPhaseComponent ph = c.phases[t];
            carrier(ph, t, tick);
            if (!p.supportSpots || !inPlay || ph.owner() != 1) {
                ph.spotCount = 0;
                continue;
            }
            if (ph.spotCount > 0 && tick - ph.spotTick < everyTicks) {
                continue;
            }
            build(ph, t, tick);
        }
    }

    /** The side's man on the ball: the last toucher of this side, and since when he has been (B-09 runs). */
    private void carrier(TeamPhaseComponent ph, int t, long tick) {
        int idx = c.poss.lastTouchTeam == t ? c.poss.lastTouchIndex : -1;
        int now = ph.carrier;
        if (idx < 0) {
            if (now >= 0) {
                ph.carrier = -1;
                ph.carrierSince = tick;
            }
            return;
        }
        if (now >= 0 && c.index[now] == idx) {
            return;
        }
        ph.carrier = c.byIndex(idx);
        ph.carrierSince = tick;
    }

    private void build(TeamPhaseComponent ph, int t, long tick) {
        double[] snap = r.snapPlayers();
        double[] sb = r.snapBall();
        boolean useSnap = snap != null && sb != null && snap.length >= 4 * c.cached;
        double bx = useSnap ? sb[0] : c.ball.x;
        double by = useSnap ? sb[1] : c.ball.y;
        TeamTacticsComponent tc = c.tactics[t];
        int s = tc.attackSign;
        double hl = c.hl;
        double hw = c.hw;
        double bxT = s * bx;
        // opponents on the field, and the offside line the side sees (team frame)
        on = 0;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == t || !c.onField(j)) {
                continue;
            }
            ox[on] = useSnap ? snap[4 * j] : c.body[j].x;
            oy[on] = useSnap ? snap[4 * j + 1] : c.body[j].y;
            on++;
        }
        double line = Math.max(offsideLine(s), bxT);
        for (int k = 0; k < TeamPhaseComponent.SPOTS; k++) {
            prevMan[k] = k < ph.spotCount ? ph.spotMan[k] : -1;
            prevX[k] = ph.spotX[k];
            prevY[k] = ph.spotY[k];
        }
        ph.spotTick = tick;
        ph.spotCount = 0;
        java.util.Arrays.fill(used, false);
        int nearestMate = nearestMan(t, bx, by, snap, useSnap, null);
        if (nearestMate >= 0) {
            used[nearestMate] = true; // the man on (or going for) the ball
        }
        boolean combination = tc.style == TeamStyle.COMBINATION;
        if (!combination) {
            // a dribbling side keeps its backers-up: the next men to the ball (not backs) stay with the dribbler
            for (int b = 0; b < p.backersUp; b++) {
                int m = nearestMan(t, bx, by, snap, useSnap, Position.Line.BACK);
                if (m < 0) {
                    break;
                }
                used[m] = true;
            }
        }
        // TAC-03 "Rush the keeper: always": the goalmouth (and its rusher) whenever the ball is in the cross zone,
        // not only out wide; "no": the posts are taken but nobody is sent at the keeper
        TacticKnobs tk = tc.knobs();
        double rushOrder = tk.neutral() ? 0 : tk.value(TacticKnobs.Knob.CHARGE_KEEPER_RANGE);
        if (p.goalmouth && bxT > hl - p.crossZoneM && (Math.abs(by) > p.crossWideM || rushOrder > 0)) {
            goalmouth(ph, t, s, bx, by, snap, useSnap, tick, rushOrder > -RUSH_OFF_M);
            return;
        }
        // the grid, in fixed order (columns upfield, rows across)
        double x0 = bxT - p.spotBehindM;
        double xMax = Math.min(line - 0.5, hl - 3);
        double yStep = 2 * (hw - 4) / (p.spotRows - 1);
        double gx = s * hl;
        int n = 0;
        for (int col = 0; col < p.spotCols; col++) {
            double xT = x0 + col * p.spotColStepM;
            if (xT > xMax) {
                break;
            }
            for (int row = 0; row < p.spotRows; row++) {
                double x = s * xT;
                double y = -(hw - 4) + row * yStep;
                double d = AiGeometry.dist(bx, by, x, y);
                double v = -1;
                if (d >= 5) {
                    double safety = race(bx, by, x, y, d);
                    double fit = d < 6 ? 0 : d <= 22 ? 1 : Math.max(0, 1 - (d - 22) / 20);
                    double open = AiGeometry.clamp01(nearestOpp(x, y) / 8);
                    double progress = AiGeometry.clamp((xT - bxT) / 30, -0.3, 1);
                    double dg = AiGeometry.dist(x, y, gx, 0);
                    double shot = dg < p.shotRangeM
                            ? (1 - dg / p.shotRangeM) * AiGeometry.clamp01(Math.abs(gx - x) / (dg + 1e-9) * 1.2) : 0;
                    double ady = Math.abs(y - by);
                    double ahead = xT - bxT;
                    double tri = combination && ahead >= 4 && ahead <= 14 && ady >= 6 && ady <= 14 ? p.triangleBonus : 0;
                    v = p.spotSafeW * safety * fit + p.spotOpenW * open + p.spotProgressW * progress
                            + p.spotShotW * shot + tri;
                }
                cx[n] = x;
                cy[n] = y;
                cv[n] = v;
                n++;
            }
        }
        int want = combination ? p.spotsCombination : p.spotsDribbling;
        for (int k = 0; k < want; k++) {
            int best = -1;
            for (int q = 0; q < n; q++) {
                if (cv[q] < 0 || best >= 0 && cv[q] <= cv[best]) {
                    continue;
                }
                boolean apart = true;
                for (int m = 0; m < ph.spotCount; m++) {
                    if (AiGeometry.dist(cx[q], cy[q], ph.spotX[m], ph.spotY[m]) < p.spotSepM) {
                        apart = false;
                        break;
                    }
                }
                if (apart) {
                    best = q;
                }
            }
            if (best < 0) {
                break;
            }
            int man = assign(t, cx[best], cy[best], snap, useSnap, true);
            if (man < 0) {
                break;
            }
            put(ph, cx[best], cy[best], TeamPhaseComponent.SPOT_SUPPORT, man);
            cv[best] = -1;
        }
    }

    /** B-10: near post, far post and the man who rushes the keeper. */
    /** TAC-03 (placeholder D30): a keeper-charge range ordered this far down means nobody rushes the keeper. */
    static final double RUSH_OFF_M = 2;

    private void goalmouth(TeamPhaseComponent ph, int t, int s, double bx, double by, double[] snap, boolean useSnap,
            long tick, boolean rushHim) {
        double side = by >= 0 ? 1 : -1;
        double px = s * (c.hl - p.postDepthM);
        int near = assign(t, px, side * p.nearPostM, snap, useSnap, true);
        if (near >= 0) {
            put(ph, px, side * p.nearPostM, TeamPhaseComponent.SPOT_NEAR_POST, near);
        }
        double fx = s * (c.hl - p.postDepthM - 1);
        int far = assign(t, fx, -side * p.farPostM, snap, useSnap, true);
        if (far >= 0) {
            put(ph, fx, -side * p.farPostM, TeamPhaseComponent.SPOT_FAR_POST, far);
        }
        int k = c.tactics[1 - t].keeperPlayer();
        int keeper = k < 0 ? -1 : c.member[1 - t][k];
        if (keeper < 0 || !c.onField(keeper) || !rushHim) {
            return;
        }
        double kx = useSnap ? snap[4 * keeper] : c.body[keeper].x;
        double ky = useSnap ? snap[4 * keeper + 1] : c.body[keeper].y;
        int rush = ph.rusher >= 0 && tick < ph.rushUntil && !used[ph.rusher] && eligible(ph.rusher, t, true)
                ? ph.rusher : assign(t, kx, ky, snap, useSnap, true);
        if (rush >= 0) {
            used[rush] = true;
            put(ph, kx - s * 1.0, ky, TeamPhaseComponent.SPOT_RUSH, rush);
            ph.rusher = rush;
            ph.rushUntil = tick + rushTicks;
        }
    }

    private void put(TeamPhaseComponent ph, double x, double y, int kind, int man) {
        int k = ph.spotCount++;
        ph.spotX[k] = x;
        ph.spotY[k] = y;
        ph.spotKind[k] = kind;
        ph.spotMan[k] = man;
    }

    /**
     * The man for a spot: the one who held a spot within {@link AiParams#spotKeepM} of it (he keeps it), else the
     * nearest free forward (halves when no forward is free), by the snapshot. Marks him used; -1 none.
     */
    private int assign(int t, double x, double y, double[] snap, boolean useSnap, boolean forwards) {
        for (int k = 0; k < TeamPhaseComponent.SPOTS; k++) {
            int m = prevMan[k];
            if (m >= 0 && m < c.cached && !used[m] && eligible(m, t, forwards)
                    && AiGeometry.dist(prevX[k], prevY[k], x, y) <= p.spotKeepM) {
                used[m] = true;
                return m;
            }
        }
        int best = -1;
        double bd = Double.POSITIVE_INFINITY;
        for (int pass = 0; pass < 2 && best < 0; pass++) {
            for (int j = 0; j < c.cached; j++) {
                if (used[j] || !eligible(j, t, pass == 0 && forwards)) {
                    continue;
                }
                double mx = useSnap ? snap[4 * j] : c.body[j].x;
                double my = useSnap ? snap[4 * j + 1] : c.body[j].y;
                double dx = mx - x;
                double dy = my - y;
                double d2 = dx * dx + dy * dy;
                if (d2 < bd) {
                    bd = d2;
                    best = j;
                }
            }
        }
        if (best >= 0) {
            used[best] = true;
        }
        return best;
    }

    /** May man j of side t take a spot: on the field, not a passenger, an outfielder; forwards only when asked. */
    private boolean eligible(int j, int t, boolean forwardsOnly) {
        if (c.side[j] != t || !c.onField(j) || c.athlete[j].isKeeper()
                || c.injury[j] != null && c.injury[j].state == InjuryComponent.PASSENGER) {
            return false;
        }
        TeamTacticsComponent tc = c.tactics[t];
        int slot = tc.slotOf[c.body[j].slot];
        if (slot == TeamTacticsComponent.NO_SLOT || tc.keeperSlot(slot)) {
            return false;
        }
        Position.Line line = c.lineOf(t, slot); // ERA-25: a third back is not a support man
        return forwardsOnly ? line == Position.Line.FORWARD : line != Position.Line.BACK;
    }

    /** The unused man of side t nearest (x, y) by the snapshot, not of line {@code skip} (null: any outfielder). */
    private int nearestMan(int t, double x, double y, double[] snap, boolean useSnap, Position.Line skip) {
        int best = -1;
        double bd = Double.POSITIVE_INFINITY;
        TeamTacticsComponent tc = c.tactics[t];
        for (int j = 0; j < c.cached; j++) {
            if (used[j] || c.side[j] != t || !c.onField(j) || c.athlete[j].isKeeper()) {
                continue;
            }
            int slot = tc.slotOf[c.body[j].slot];
            if (skip != null && (slot == TeamTacticsComponent.NO_SLOT
                    || tc.slot(slot).position().getLine() == skip)) {
                continue;
            }
            double mx = useSnap ? snap[4 * j] : c.body[j].x;
            double my = useSnap ? snap[4 * j + 1] : c.body[j].y;
            double dx = mx - x;
            double dy = my - y;
            double d2 = dx * dx + dy * dy;
            if (d2 < bd) {
                bd = d2;
                best = j;
            }
        }
        return best;
    }

    /** Team-frame x of the offside line: the n-th opponent nearest his own goal line (n from the season's law, 1-3). */
    private double offsideLine(int s) {
        int n = c.world.params().rules.offsideOpponents();
        double a = Double.NEGATIVE_INFINITY;
        double b = Double.NEGATIVE_INFINITY;
        double d = Double.NEGATIVE_INFINITY;
        for (int q = 0; q < on; q++) {
            double v = s * ox[q];
            if (v > a) {
                d = b;
                b = a;
                a = v;
            } else if (v > b) {
                d = b;
                b = v;
            } else if (v > d) {
                d = v;
            }
        }
        double line = n == 1 ? a : n == 2 ? b : d;
        return line == Double.NEGATIVE_INFINITY ? -c.hl : line;
    }

    /** The safety 0..1 of a ground pass from (x0, y0) to (x1, y1), {@code d} m: the worst opponent's race margin. */
    private double race(double x0, double y0, double x1, double y1, double d) {
        double ux = (x1 - x0) / d;
        double uy = (y1 - y0) / d;
        double margin = Double.POSITIVE_INFINITY;
        for (int q = 0; q < on; q++) {
            double rx = ox[q] - x0;
            double ry = oy[q] - y0;
            double along = AiGeometry.clamp(rx * ux + ry * uy, 0, d);
            double qx = x0 + ux * along - ox[q];
            double qy = y0 + uy * along - oy[q];
            double reach = Math.max(0, Math.sqrt(qx * qx + qy * qy) - p.passRaceReachM);
            double m = p.startDelayS + reach / p.passRaceOppSpeedMps - along / p.spotPassMps;
            if (m < margin) {
                margin = m;
            }
        }
        return margin == Double.POSITIVE_INFINITY ? 1 : AiGeometry.clamp01(0.5 + margin / p.passRaceSpanS);
    }

    private double nearestOpp(double x, double y) {
        double best = Double.POSITIVE_INFINITY;
        for (int q = 0; q < on; q++) {
            double dx = x - ox[q];
            double dy = y - oy[q];
            double d2 = dx * dx + dy * dy;
            if (d2 < best) {
                best = d2;
            }
        }
        return AiGeometry.rootOrInf(best);
    }
}
