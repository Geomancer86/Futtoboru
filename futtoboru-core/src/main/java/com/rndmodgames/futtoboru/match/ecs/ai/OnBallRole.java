package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Role;
import com.rndmodgames.futtoboru.match.ecs.ai.plan.FootballActions;
import com.rndmodgames.futtoboru.match.ecs.ai.plan.PlanBoard;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

/**
 * The man on the ball or going for it, and the pressers (B-06 split of {@link DecisionSystem}). On the ball: utility
 * scores, the highest wins, plus a small whim per option from the player's {@code ai:decision:<index>} fork, drawn in
 * a fixed order (shot, ground pass, lofted pass, cross, clear, dribble): shoot, pass along the ground or lofted, a
 * through ball, cross, clear, or dribble. B-06H S1-06: the option equal to his current choice gets his profile's
 * stick bonus, and a chosen dribble holds for the profile's dribble hold (the whims are still drawn). Off it but first to it: run to the interception point, head or cushion a
 * high ball, and shoulder-charge the opposing carrier.
 *
 * <p><b>B-02 shots that differ.</b> A shot is aimed by scoring five candidates (near and far post, low and high, and a
 * placed shot low to the far post at {@link AiParams#shotPlacedPower}) on his beliefs: the chance it is on target given
 * his error cone (kicking, pressure, distance, power: {@code ActionParams#shotNoiseAtSoft}), how far it passes the
 * keeper against what an average keeper covers standing and diving in the time it takes (B-01), and the clearest lane
 * past the outfield bodies. The best is the shot's aim, and its value scales the shot's utility. The draw that used to
 * set a random height now tips close calls toward high or low: the same draws in the same order.
 *
 * <p><b>FUT-03 "between men" (ENG-MEN1).</b> B-03: a ground pass is safe by a race, not by how near opponents stand:
 * each believed opponent races the ball to the point of its path nearest him ({@link AiReading#raceGathered}); its
 * weight (power: the arrival speed) grows with its length and goes firm when that wins a tight race, and it leads the
 * receiver by its own rolling time. B-05: the dribble touch is short with a man close (by dribbling), its direction
 * the best of nine over the half circle toward goal and one back by space and progress, or a shield (the ball rolled
 * away from the nearest man, the body between). B-04: a first defender or presser lunges into a tackle
 * ({@link #tackle}) instead of the shoulder charge when his tackling and the loose ball favour it and the carrier is
 * not in the way. No new draws.
 */
final class OnBallRole {

    private final AiContext c;
    private final AiReading r;
    private final AiParams p;
    private final ActionParams ap;

    // the best option so far in withBall (no allocation)
    private double bestU;
    private ActionIntent bestIntent;
    private int bestMate;
    private double bestX, bestY, bestZ, bestPower;
    // B-02: the chosen shot aim (no allocation)
    private double shotY, shotZ, shotPower;
    // B-03: the weight (power) of the last pass raced
    private double passPower = 0.5;
    // B-06H IQ-09: the pass options he sees this think (scratch, no allocation)
    private boolean[] seen = new boolean[0];
    private int[] cand = new int[0];
    private double[] candKey = new double[0];
    private double[] candDist = new double[0];
    /** S3-04: the best raw score (no whim, no bonus) of an option his plan step bonuses this think, -1 none. */
    private double stepU;

    /**
     * B-05: the touch directions, as turns from the way to goal: the half circle in steps of 22.5 degrees and straight
     * back (fixed constants, no trig at run time).
     */
    private static final int DRIBBLE_DIRS = 10;
    /**
     * Where the cross option is on: the ball within this of the goal line, m, and wider than {@code CROSS_WIDE_M}
     * from the middle (ENG-FIX1: shared with the plans' channel, {@link PlanRole}).
     */
    static final double CROSS_FROM_M = 28, CROSS_WIDE_M = 15;
    /** TAC-03 (placeholder D30): metres further out a cross starts from per unit of "cross early". */
    static final double CROSS_EARLY_M = 15;
    /**
     * TAC66-05 (placeholders D30): tempo ({@code tempo}, -1 patient .. 1 quick) per unit: the weight of progress in a
     * pass, the through ball, the long ball and the short-pass length (m, minus for patient). Quick only: the risk taken
     * on a pass's lane (lane^(1 - this x tempo)) and the dribble given up (he lets it go sooner). Patient only: the
     * weight on a safe, open pass against a risky one (1 + this x patience x (2 x lane x open - 1)).
     */
    static final double TEMPO_PROGRESS = 0.8, TEMPO_THROUGH = 0.6, TEMPO_LOFT = 0.3, TEMPO_SHORT_M = 3,
            TEMPO_LANE = 0.5, TEMPO_DRIBBLE = 0.3, TEMPO_SAFE = 1.0;
    /**
     * CAL-TAC66 (placeholder D30): the share of a forward pass's progress a patient side gives up per unit of patience
     * (was {@link #TEMPO_PROGRESS}, 0.8: forward passes weighed a fifth, so the ball went round and back in front of
     * its own goal: a patient side conceded ~1.6 goals a match more on the same fixtures). A ball back toward its own
     * goal is never made better by patience.
     */
    static final double TEMPO_PATIENT_PROGRESS = 0.3;
    /**
     * TAC66-05 (placeholders D30): in the counter-attack window ({@link AiContext#counterWindow}) the weight of
     * progress, the through ball, the long ball, the dribble forward and the shot go up by these shares.
     */
    static final double COUNTER_PROGRESS = 1.5, COUNTER_THROUGH = 1.2, COUNTER_LOFT = 0.5, COUNTER_DRIBBLE = 0.5,
            COUNTER_SHOT = 0.3;
    /**
     * TAC66-11 (placeholder D30): the new roles' weights, each per unit of the role's knob: a pass to the playmaker
     * (outletWeight), a lofted pass to the target man (targetWeight) and a cross with him in the goalmouth, his
     * shielding (holding it up), the shot of the wide man who cuts inside (wShot), and his carry inside: the share of
     * his dribble's aim turned toward goal and the dribble's weight (cutInside). FIX-ECS65-RED: OUTLET_GAIN 0.6 -> 1.0 and
     * SHOT_GAIN 0.5 -> 1.5 (over 12 seeds the playmaker drew +20 % of the passes, a knife-edge on the test's +15 %, and the
     * wide man who cuts inside shot no more than a plain winger).
     */
    static final double OUTLET_GAIN = 1.0, TARGET_LOFT_GAIN = 0.9, TARGET_CROSS_GAIN = 0.4, TARGET_HOLD_GAIN = 0.5,
            SHOT_GAIN = 1.5, CUT_TURN = 1.0, CUT_DRIBBLE_GAIN = 0.3;
    /** TAC66-11 (placeholder D30): the target man counts as in the goalmouth within this of its middle, m. */
    static final double TARGET_BOX_M = 14;
    /** TAC66-11 (placeholder D30): a wide man cuts inside from this far off the middle, m. */
    static final double CUT_WIDE_M = 10;
    /**
     * FIX-ECS65-RED (placeholder D30): the wide man who cuts inside has a go from further out, this many metres of shot
     * range per unit of his wShot, and his carry in toward goal counts this much per unit of cutInside in the
     * direction choice (the carry step's pull up the wing and the crowded middle had turned him back to the line:
     * over 12 seeds he carried inside little and shot no more than a plain winger).
     */
    static final double CUT_SHOT_RANGE_M = 4, CUT_IN_GAIN = 1.0;
    /** TAC-03 (placeholder D30): forwards hustling the backs charge from this much further per unit. */
    static final double HUSTLE_CHARGE_GAIN = 1.0;
    private static final double[] DIR_COS = {1, 0.9238795325112867, 0.9238795325112867, 0.7071067811865476,
            0.7071067811865476, 0.3826834323650898, 0.3826834323650898, 0, 0, -1};
    private static final double[] DIR_SIN = {0, 0.3826834323650898, -0.3826834323650898, 0.7071067811865476,
            -0.7071067811865476, 0.9238795325112867, -0.9238795325112867, 1, -1, 0};

    OnBallRole(AiContext c, AiReading r) {
        this.c = c;
        this.r = r;
        this.p = c.p;
        this.ap = c.ap;
    }

    void onBall(int i, boolean ourBall) {
        if (!ourBall && p.unitDefending && jockey(i)) {
            return; // B-08: the first defender holds goal-side of the carrier instead of diving in
        }
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        double d = AiGeometry.dist(b.x, b.y, pc.ballX, pc.ballY);
        double footReach = b.radius + ap.footReachM;
        boolean low = pc.ballZ <= ap.footMaxZ * 0.9;
        boolean headable = pc.ballZ >= ap.headMinZ - 0.15 && pc.ballZ <= ap.headMaxZ + 0.4;
        if (low && d <= footReach + p.decideExtraM) {
            withBall(i, d);
            return;
        }
        if (p.aerial && !low) {
            aerial(i, false); // B-11: meet the ball in the air where he can play it, head or chest, by his readiness
        } else if (headable && d <= b.radius + ap.headReachM + 1.2 && !c.act[i].armed()) {
            header(i);
        } else if (!low && !headable && d < 2.5 && pc.ballVz < 0 && !c.act[i].armed()) {
            // a dropping ball between foot and head: cushion it down when it comes into reach
            c.act[i].set(ActionIntent.DRIBBLE_TOUCH, b.x + c.tactics[c.side[i]].attackSign * 3, b.y, 0, 0.2,
                    c.armTicks);
        }
        c.go(i, c.ix, c.iy, c.sprint(i));
        if (!ourBall && !tackle(i)) {
            chargeCarrier(i);
        }
    }

    /**
     * ENG-FIX1 (B-11): a marker whose man ({@link AiParams#aerialContestM} or nearer, going for the ball: ON_BALL) is
     * after a high ball jumps with him when he can meet it with his head in time ({@link #aerial} head only). True
     * while he does (he runs to the meeting point, the header armed there).
     */
    boolean contestMarked(int i) {
        PerceptionComponent pc = c.perception[i];
        if (!p.aerial || p.aerialContestM <= 0 || pc.ballZ <= ap.footMaxZ * 0.9) {
            return false;
        }
        BodyComponent b = c.body[i];
        boolean near = false;
        for (int j = 0; j < c.cached && !near; j++) {
            near = c.side[j] != c.side[i] && c.onField(j) && c.brain[j].role == Role.ON_BALL.ordinal()
                    && AiGeometry.dist(b.x, b.y, pc.x(j), pc.y(j)) <= p.aerialContestM;
        }
        if (!near || !aerial(i, true)) {
            return false;
        }
        c.go(i, c.ix, c.iy, c.sprint(i));
        return true;
    }

    void press(int i) {
        if (p.aerial && c.perception[i].ballZ > ap.footMaxZ * 0.9 && aerial(i, true)) {
            // ENG-FIX1 (B-11): a high ball he can meet with his head in time: the cover man jumps with the man going
            // for it (the aerial duel needs two men arriving; only the first to the ball went before)
            c.go(i, c.ix, c.iy, c.sprint(i));
            return;
        }
        if (p.unitDefending && cover(i)) {
            return; // B-08: the second defender covers on the ball-goal line
        }
        c.go(i, c.ix, c.iy, c.sprint(i));
        if (!tackle(i)) {
            chargeCarrier(i);
        }
    }

    /**
     * B-08 the first defender: with an opposing carrier on the ball (as he believes it) he chooses to jockey or
     * commit. Commit (charge, tackle, go for the ball: the pre-B-08 play) when his score reaches
     * {@link AiParams#commitAt}: a base (1888 men went in), his tackling, a mate covering behind him. Otherwise he
     * jockeys: {@link AiParams#jockeyGoalSideM} goal-side of the carrier on the carrier-goal line, at the carrier's
     * pace, holding it at least {@link AiParams#jockeyHoldS}; a heavy touch (the ball nearer him than the carrier by
     * {@link AiParams#jockeyPounceM}) or the ball within {@link AiParams#dangerM} of his goal ends it at once. A loose
     * ball is always a race. Beliefs only, no draws. True while he jockeys.
     */
    private boolean jockey(int i) {
        BrainComponent brain = c.brain[i];
        PerceptionComponent pc = c.perception[i];
        if (pc.ballZ > ap.footMaxZ * 0.9) {
            brain.jockeyUntil = 0;
            return false;
        }
        int carrier = dribbler(i);
        if (carrier < 0) {
            brain.jockeyUntil = 0;
            return false;
        }
        int s = c.tactics[c.side[i]].attackSign;
        double gx = -s * c.hl;
        double cx = pc.x(carrier);
        double cy = pc.y(carrier);
        BodyComponent me = c.body[i];
        // a heavy touch: the ball nearer him than the carrier by the pounce margin
        boolean pounce = AiGeometry.dist(me.x, me.y, pc.ballX, pc.ballY) + p.jockeyPounceM
                < AiGeometry.dist(cx, cy, pc.ballX, pc.ballY);
        boolean danger = c.hl + s * pc.ballX < p.dangerM; // within dangerM of his own goal line: he must go in
        long tick = c.world.tickCount();
        // TAC66-06: in his side's press zone he goes in at once (closing down, not jockeying)
        if (pounce || danger || c.pressesInZone(i)) { // CAL-TAC66-B: a tired man jockeys
            brain.jockeyUntil = 0;
            return false;
        }
        if (tick >= brain.jockeyUntil) {
            double score = p.commitBase + p.commitTackling * c.skill[i].tackling
                    + (covered(i, gx) ? p.commitSupport : 0);
            if (score >= p.commitAt) {
                brain.jockeyUntil = 0;
                return false;
            }
            brain.jockeyUntil = tick + c.secondsToTicks(p.jockeyHoldS);
        }
        double ux = gx - cx;
        double uy = -cy;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        double tx = c.clampX(cx + ux / n * p.jockeyGoalSideM);
        double ty = c.clampY(cy + uy / n * p.jockeyGoalSideM);
        BodyComponent b = c.body[i];
        double far = AiGeometry.dist(b.x, b.y, tx, ty);
        double cv = Math.sqrt(pc.vx(carrier) * pc.vx(carrier) + pc.vy(carrier) * pc.vy(carrier));
        c.go(i, tx, ty, far > 3 ? c.sprint(i) : Math.min(c.sprint(i), cv + 0.5));
        c.act[i].cancel();
        return true;
    }

    /**
     * B-08: the opposing dribbler as {@code i} believes him: the other side played the ball last and he is their man
     * nearest the believed ball, within {@link AiParams#dribblerM} of it (a dribbler pushes it a few metres ahead);
     * -1 none (a loose ball, or ours).
     */
    private int dribbler(int i) {
        if (c.poss.lastTouchTeam < 0 || c.poss.lastTouchTeam == c.side[i]) {
            return -1;
        }
        PerceptionComponent pc = c.perception[i];
        int carrier = -1;
        double best = p.dribblerM * p.dribblerM;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == c.side[i] || !c.onField(j)) {
                continue;
            }
            double dx = pc.x(j) - pc.ballX;
            double dy = pc.y(j) - pc.ballY;
            double d2 = dx * dx + dy * dy;
            if (d2 < best) {
                best = d2;
                carrier = j;
            }
        }
        return carrier;
    }

    /** B-08: a team-mate of i (not the keeper) stands goal-side of the ball near its line to goal x = gx. */
    private boolean covered(int i, double gx) {
        PerceptionComponent pc = c.perception[i];
        double bx = pc.ballX;
        double by = pc.ballY;
        double reach2 = p.coverSupportM * p.coverSupportM;
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.athlete[j].isKeeper()) {
                continue;
            }
            double mx = pc.x(j);
            double my = pc.y(j);
            double dx = mx - bx;
            double dy = my - by;
            if (dx * dx + dy * dy > reach2 || (mx - bx) * (gx - bx) <= 0) {
                continue; // too far, or not goal-side of the ball
            }
            if (AiGeometry.segmentDist(mx, my, bx, by, gx, 0) < p.coverLaneM) {
                return true;
            }
        }
        return false;
    }

    /**
     * B-08 the cover man (second defender): with an opposing carrier on a low ball he takes the point
     * {@link AiParams#coverBehindM} goal-side of the ball on its line to his goal; he still lunges or charges if the
     * carrier comes within reach. A loose ball he chases (the pre-B-08 press). True if he covers.
     */
    private boolean cover(int i) {
        PerceptionComponent pc = c.perception[i];
        if (pc.ballZ > ap.footMaxZ * 0.9 || dribbler(i) < 0 ) {
            return false;
        }
        int s = c.tactics[c.side[i]].attackSign;
        double gx = -s * c.hl;
        double ux = gx - pc.ballX;
        double uy = -pc.ballY;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        double back = Math.min(p.coverBehindM(c.world.params().rules.seasonStartYear()), n * 0.5); // CAL-E
        double tx = c.clampX(pc.ballX + ux / n * back);
        double ty = c.clampY(pc.ballY + uy / n * back);
        BodyComponent b = c.body[i];
        double far = AiGeometry.dist(b.x, b.y, tx, ty);
        c.go(i, tx, ty, far > 4 ? c.sprint(i) : c.cruise(i));
        if (p.coverHoldsBehindMate > 0 && mateNearerCarrier(i)) {
            return true; // FIX-FOULS65: he covers; the first defender engages
        }
        if (!tackle(i)) {
            chargeCarrier(i);
        }
        return true;
    }

    /**
     * FIX-FOULS65: a team-mate (on the field) stands nearer the opposing dribbler than i, as i believes it: the first
     * defender is still on him, so the cover man holds his point instead of going in as a second man.
     */
    private boolean mateNearerCarrier(int i) {
        int carrier = dribbler(i);
        if (carrier < 0) {
            return false;
        }
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        double cx = pc.x(carrier);
        double cy = pc.y(carrier);
        double mine = AiGeometry.dist(b.x, b.y, cx, cy);
        for (int j = 0; j < c.cached; j++) {
            if (j != i && c.side[j] == c.side[i] && c.onField(j)
                    && AiGeometry.dist(pc.x(j), pc.y(j), cx, cy) < mine) {
                return true;
            }
        }
        return false;
    }

    /**
     * B-04: lunge for the ball at the opposing carrier's feet when it is within {@link AiParams#tackleRangeM}, he is
     * not behind the carrier, and his tackling against how far the carrier let the ball run beats his strength for a
     * shoulder charge, and the carrier's body is not in the way of the ball ({@link AiParams#tackleClearM}). The lunge
     * is committed (locomotion, {@code MoveCommand#lunge}); the tackle stays armed for it
     * and pokes the ball away from the carrier, upfield. Beliefs only, no draws. True if he lunged.
     */
    private boolean tackle(int i) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        if (b.stumbleTicks > 0 || b.lungeTicks > 0 || pc.ballZ > ap.footMaxZ * 0.9) {
            return false;
        }
        int carrier = carrierOf(i);
        if (carrier < 0) {
            return false;
        }
        double dBall = AiGeometry.dist(b.x, b.y, pc.ballX, pc.ballY);
        if (dBall > p.tackleRangeM || behind(i, carrier)) {
            return false;
        }
        double ax = pc.ballX - pc.x(carrier);
        double ay = pc.ballY - pc.y(carrier);
        double exposed = Math.sqrt(ax * ax + ay * ay);
        double tackleScore = c.skill[i].tackling * (p.tackleBase + Math.min(1, exposed))
                * (1 + p.courageTackleGain * (c.skill[i].courage - 0.5)); // B-14: courage goes in
        if (tackleScore <= c.athlete[i].strength01 * p.tackleChargeBias) {
            return false;
        }
        double lead = 0.15;
        double lx = pc.ballX + pc.ballVx * lead;
        double ly = pc.ballY + pc.ballVy * lead;
        if (AiGeometry.segmentDist(pc.x(carrier), pc.y(carrier), b.x, b.y, lx, ly) < p.tackleClearM) {
            return false; // the man is in the way of the ball: a lunge would take his legs, so charge instead
        }
        c.move[i].toward(b.x, b.y, lx, ly, c.sprint(i));
        c.move[i].charge = false;
        c.move[i].lunge = true;
        int s = c.tactics[c.side[i]].attackSign;
        double an = exposed > 1e-6 ? exposed : 1;
        double ux = exposed > 1e-6 ? ax / an : 0;
        double uy = exposed > 1e-6 ? ay / an : 0;
        double px = pc.ballX + 4 * (0.5 * ux + 0.5 * s);
        double py = pc.ballY + 4 * (0.5 * uy);
        c.act[i].set(ActionIntent.TACKLE, c.clampX(px), c.clampY(py), 0, 0.5,
                c.world.params().ticks(ap.tackleLungeTicks) + 1);
        return true;
    }

    /** The opponent nearest the believed ball, within 1.5 m of it, as {@code i} believes them; -1 none. */
    private int carrierOf(int i) {
        PerceptionComponent pc = c.perception[i];
        int carrier = -1;
        double best = 1.5;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == c.side[i] || !c.onField(j)) {
                continue;
            }
            double d = AiGeometry.dist(pc.x(j), pc.y(j), pc.ballX, pc.ballY);
            if (d < best) {
                best = d;
                carrier = j;
            }
        }
        return carrier;
    }

    /** {@code i} stands behind {@code carrier} as he believes him (his run, or toward the ball when he stands). */
    private boolean behind(int i, int carrier) {
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        double d = AiGeometry.dist(b.x, b.y, pc.x(carrier), pc.y(carrier));
        double fx = pc.vx(carrier);
        double fy = pc.vy(carrier);
        double fv = Math.sqrt(fx * fx + fy * fy);
        if (fv < 1) {
            fx = pc.ballX - pc.x(carrier);
            fy = pc.ballY - pc.y(carrier);
            fv = Math.sqrt(fx * fx + fy * fy);
        }
        return fv > 1e-6 && d > 1e-6
                && ((b.x - pc.x(carrier)) * fx + (b.y - pc.y(carrier)) * fy) / (fv * d) < p.chargeBehindCos;
    }

    /** Shoulder-charge the opponent on the ball when close (fair in 1888-89 from the front or side). */
    private void chargeCarrier(int i) {
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        int carrier = -1;
        double best = 1.5;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == c.side[i] || !c.onField(j)) {
                continue;
            }
            double d = AiGeometry.dist(pc.x(j), pc.y(j), pc.ballX, pc.ballY);
            if (d < best) {
                best = d;
                carrier = j;
            }
        }
        if (carrier < 0) {
            return;
        }
        double d = AiGeometry.dist(b.x, b.y, pc.x(carrier), pc.y(carrier));
        // his facing as believed: his run, or toward the ball when he stands
        double fx = pc.vx(carrier);
        double fy = pc.vy(carrier);
        double fv = Math.sqrt(fx * fx + fy * fy);
        if (fv < 1) {
            fx = pc.ballX - pc.x(carrier);
            fy = pc.ballY - pc.y(carrier);
            fv = Math.sqrt(fx * fx + fy * fy);
        }
        boolean behind = fv > 1e-6 && d > 1e-6
                && ((b.x - pc.x(carrier)) * fx + (b.y - pc.y(carrier)) * fy) / (fv * d) < p.chargeBehindCos;
        if (d < p.chargeRangeM * c.tactics[c.side[i]].talkEffect.chargeRange() * hustle(i) && !behind) { // charging from behind is a foul (1869)
            c.move[i].charge = true;
            c.move[i].toward(b.x, b.y, pc.x(carrier), pc.y(carrier), c.sprint(i));
        }
    }

    /**
     * B-11 the aerial ball: he looks along the believed arc ({@link AiParams#aerialLookS} in steps of
     * {@link AiParams#aerialStepS}, gravity only) for the first point he can reach in time where he can play it: with
     * the head (between the head band's foot and his jump top) if he is willing ({@link AiContext#willHead}), else on the chest
     * as it drops, else at his feet once it is low. He runs there ({@link AiContext#ix}, {@code iy}) and arms the
     * header or the chest control when the meeting is within an armed action's wait. Nothing reachable: the ground
     * intercept from the ranking stands. ENG-FIX1: {@code headOnly} looks only for a header (the cover man contesting);
     * true when a meeting point was found. Beliefs only, no draws, no allocation.
     */
    private boolean aerial(int i, boolean headOnly) {
        return aerial(i, headOnly, 0, 0, -1);
    }

    /**
     * TAC66-27b: {@link #aerial} head only, for a meeting point within {@code r} of ({@code zx, zy}) (a zonal man's zone,
     * the ground around a marker's man); true when he found one (he runs there, the header armed in time).
     */
    boolean aerialNear(int i, double zx, double zy, double r) {
        return p.aerial && aerial(i, true, zx, zy, r);
    }

    private boolean aerial(int i, boolean headOnly, double zx, double zy, double zr) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        double g = c.world.params().gravity;
        double speed = c.sprint(i);
        double top = jumpTop(c.skill[i]);
        boolean will = c.willHead(i, pc.ballX, pc.ballY);
        double reachH = b.radius + ap.headReachM;
        double reachC = b.radius + ap.chestReachM;
        double reachF = b.radius + ap.footReachM;
        int steps = (int) (p.aerialLookS / p.aerialStepS);
        for (int k = 0; k <= steps; k++) {
            double t = k * p.aerialStepS;
            double bz = pc.ballZ + pc.ballVz * t - 0.5 * g * t * t;
            if (bz < 0) {
                return false; // it lands first: the ground intercept stands
            }
            double px = pc.ballX + pc.ballVx * t;
            double py = pc.ballY + pc.ballVy * t;
            if (Math.abs(px) > c.hl || Math.abs(py) > c.hw) {
                return false; // over a line first
            }
            if (zr > 0 && AiGeometry.dist(px, py, zx, zy) > zr) {
                continue; // TAC66-27b: not in his zone
            }
            double vzt = pc.ballVz - g * t;
            int kind;
            double reach;
            if (will && bz >= ap.headMinZ && bz <= top) {
                kind = 0;
                reach = reachH;
            } else if (headOnly) {
                continue;
            } else if (vzt < 0 && bz > ap.footMaxZ && bz <= ap.chestMaxZ) {
                kind = 1;
                reach = reachC;
            } else if (vzt < 0 && bz <= ap.footMaxZ * 0.9) {
                kind = 2;
                reach = reachF;
            } else {
                continue;
            }
            double need = Math.max(0, AiGeometry.dist(b.x, b.y, px, py) - reach);
            if (need > speed * Math.max(0, t - p.startDelayS)) {
                continue;
            }
            c.ix = c.clampX(px);
            c.iy = c.clampY(py);
            if (t * c.world.params().tickHz <= c.armTicks && !c.act[i].armed()) {
                if (kind == 0) {
                    header(i);
                } else if (kind == 1) {
                    // B-11: brought down on the chest as it drops (Dini's dead band between foot and head)
                    c.act[i].set(ActionIntent.DRIBBLE_TOUCH, b.x + c.tactics[c.side[i]].attackSign * 3, b.y, 0, 0.2,
                            c.armTicks);
                }
            }
            return true;
        }
        return false;
    }

    /**
     * ENG-FIX1 the plan's ball into space: for the board's one-two return (he is the partner, {@code j} the giver) the
     * space the giver runs to ({@code planTx/planTy}, or {@link AiParams#planRunPastM} beyond the giver or the ball,
     * short of the offside line), a first-time ball into his path; for his own cut-back step ({@code j} his partner)
     * the spot the partner runs to. The giver was level with or behind the partner when the partner had the ball (the
     * give is short), and the cut-back mate still on his way, so the pass to their feet scored no progress and nearly
     * always lost to the dribble. Scored as a through ball (the race, progress and openness at that point), with the
     * plan bonus. No draws (the ground whim is reused).
     */
    private void planBall(int i, int j, double bx, double by, double dg, double gx, int s, SkillComponent sk,
            BrainTuning t, double style, double shortM, double whim, BrainComponent brain, double stick) {
        boolean cut = brain.planId != 0;
        if (cut ? brain.planSteps[brain.planStep] != FootballActions.CUT_BACK || j != brain.planPartner
                : c.brain[j].planId != FootballActions.PLAN_ONE_TWO) {
            return;
        }
        double pb = c.plans.bonus(i, ActionIntent.PASS, j, true, 0, 0);
        if (pb <= 0) {
            return;
        }
        double lx;
        double ly = c.brain[j].planTy;
        if (cut) {
            lx = c.brain[j].planTx;
        } else {
            double runT = Math.max(s * c.brain[j].planTx,
                    Math.max(s * c.perception[i].x(j), s * bx) + p.planRunPastM);
            lx = c.clampX(s * Math.min(runT, Math.max(s * bx, c.onside - 0.5)));
        }
        double dl = AiGeometry.dist(bx, by, lx, ly);
        if (dl < 6 || dl > 45 || !cut && s * (lx - bx) <= 0 || Math.abs(lx) > c.hl - 3 || Math.abs(ly) > c.hw - 1) {
            return;
        }
        double shotRange = p.shotRangeM + c.tactics[c.side[i]].talkEffect.shotRangeM();
        double gain = dg < shotRange + 8 ? dg - AiGeometry.dist(lx, ly, gx, 0) : s * (lx - bx);
        double lane = passRace(bx, by, lx, ly, dl);
        double u = p.wThrough * t.uPass * style * AiGeometry.clamp(0.5 + gain / 30, 0.1, 1.5)
                * AiGeometry.clamp01(r.nearestGathered(lx, ly) / 8) * lane * (0.6 + 0.4 * sk.technique)
                * (dl <= shortM ? 1 : shortM / dl);
        if (u > stepU) {
            stepU = u;
        }
        consider(u + whim + sticky(brain, stick, ActionIntent.PASS, j) + pb, ActionIntent.PASS, j, lx, ly, 0,
                passPower);
    }

    /**
     * TAC-03 "Forwards: hustle the backs": a forward charges the man on the ball from further (1 for the default
     * tactic and for every other line).
     */
    private double hustle(int i) {
        TacticKnobs tk = c.tacticOf(c.side[i]);
        if (tk.neutral()) {
            return 1;
        }
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        int s = tc.slotOf[c.body[i].slot];
        if (s == TeamTacticsComponent.NO_SLOT || tc.slot(s).position().getLine() != Position.Line.FORWARD) {
            return 1;
        }
        return 1 + HUSTLE_CHARGE_GAIN * Math.max(0, tk.of(TacticKnobs.Knob.SCREEN_RUNS, tc.slot(s).position()));
    }

    /** B-11: the top of a man's header reach, standing tall and jumping (as {@code ActionSystem} reaches), m. */
    private double jumpTop(SkillComponent sk) {
        return ap.headMaxZ + AiGeometry.lerp(ap.jumpMinM, ap.jumpMaxM, sk.heading + (sk.jumping - sk.heading)
                * ap.jumpingShare);
    }

    private void header(int i) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double hl = c.hl;
        double fwd = s * pc.ballX;
        if (fwd > hl - 20 && Math.abs(pc.ballY) < 15) {
            c.act[i].set(ActionIntent.HEADER, s * hl, r.keeperSideAim(i), 1.0, 1, c.armTicks);
        } else if (fwd < -hl + 30) {
            c.act[i].set(ActionIntent.HEADER, c.clampX(pc.ballX + s * 25), c.clampY(pc.ballY * 1.3), 0, 1,
                    c.armTicks);
        } else {
            int mate = nearestMateAhead(i);
            if (mate >= 0) {
                c.act[i].set(ActionIntent.HEADER, pc.x(mate), pc.y(mate), 0, 0.6, c.armTicks);
            } else {
                c.act[i].set(ActionIntent.HEADER, c.clampX(b.x + s * 15), b.y, 0, 0.6, c.armTicks);
            }
        }
        if (fromRun(i)) {
            c.act[i].runIn = true; // TAC66-27b: he attacks the corner from his planned run
        }
    }

    /**
     * TAC66-27b: he made a planned run at this corner ({@code BrainComponent#runRestart}) and the ball has not been
     * touched since his side's kick.
     */
    boolean fromRun(int i) {
        BrainComponent br = c.brain[i];
        if (br.runRestart < 0 || br.runRestart != c.play.readyTick
                || c.play.restartType() != com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.CORNER_KICK) {
            return false;
        }
        int k = c.tactics[c.side[i]].restartTaker;
        int j = k >= 0 && k < 11 ? c.member[c.side[i]][k] : -1;
        return j >= 0 && c.poss.lastTouchIndex == c.index[j];
    }

    /** The ball is (nearly) at his feet: pick and arm the best action, run onto the ball. */
    private void withBall(int i, double d) {
        BodyComponent b = c.body[i];
        ActionCommand ac = c.act[i];
        PerceptionComponent pc = c.perception[i];
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        double hl = c.hl;
        double hw = c.hw;
        int s = tc.attackSign;
        if (ac.armed() && ac.intent.isKick()) {
            c.go(i, pc.ballX, pc.ballY, Math.max(c.cruise(i), 0.75 * c.athlete[i].topSpeed));
            return;
        }
        SkillComponent sk = c.skill[i];
        RandomSource rnd = c.whims[i];
        double bx = pc.ballX;
        double by = pc.ballY;
        double fwd = s * bx;
        r.gatherOpponents(pc, c.side[i]); // E-19b-b: one gather for the carrier's ~30 opponent scans below
        double nearest = r.nearestGathered(b.x, b.y);
        double pressure = AiGeometry.clamp01(1 - nearest / 5);
        // B-19: what his team-mates told him ("time!", "shoot!", "away!", "here!"), null with the voices off
        com.rndmodgames.futtoboru.match.ecs.voice.VoiceComponent vc = c.voice;
        long now = c.world.tickCount();
        com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams vp = c.world.params().voice;
        if (vc != null && vc.eased(i, now)) {
            pressure *= 1 - vp.timeEase;
        }
        double shoutShot = vc != null && vc.urgedToShoot(i, now) ? vp.shootBonus : 0;
        double shoutClear = vc != null && vc.toldToClear(i, now) ? vp.awayBonus : 0;
        int calledFor = vc == null ? -1 : vc.calledFor(i, now);
        bestU = -1;
        bestIntent = ActionIntent.NONE;
        bestMate = -1;
        bestThrough = false;
        // B-06H S1-06/S1-07: his brain profile (utility multipliers, stick) and current choice
        BrainTuning t = c.tuning(i);
        BrainComponent brain = c.brain[i];
        double stick = t.stick;
        double shotU = -1;
        stepU = -1;
        PlanRole plans = c.plans;
        // B-06H IQ-09: a man of low or mid Football sense sees only his first few pass options; era simplicity
        boolean capped = markSeen(i, pressure);
        double simple = p.sense ? (1 - c.senseEff) * p.senseSimplicity * p.eraSimplicity : 0;

        // TAC66-05: the counter-attack window (off for a side without the order)
        // CAL-TAC66-B: a side that played through the other's press is on the counter whatever its orders
        boolean counter = c.pressBroken(c.side[i]) || !c.tacticOf(c.side[i]).neutral() && c.counterWindow(c.side[i]);
        // TAC66-08: a side ahead with "keep the ball" shoots less and keeps it safe (0 for the default, level or behind)
        double keep = LeadPlay.keepBall(c.tacticOf(c.side[i]), c.play, tc.team);
        // TAC66-11: the role of his slot, if the tactic gives it one (0 for every knob without roles)
        boolean roles = tc.hasSlotRoles();
        int mySlot = tc.slotOf[b.slot];
        double roleShot = roles ? tc.slotRole(TacticKnobs.Knob.W_SHOT, mySlot) : 0;
        double roleCut = roles ? tc.slotRole(TacticKnobs.Knob.CUT_INSIDE, mySlot) : 0;
        double roleHold = roles ? tc.slotRole(TacticKnobs.Knob.TARGET_WEIGHT, mySlot) : 0;

        // shoot
        double wShot = rnd.nextDouble() * p.whim;
        double gx = s * hl;
        double dg = AiGeometry.dist(bx, by, gx, 0);
        double pick = rnd.nextDouble(); // B-02: tips close calls between a high and a low aim
        // FIX-ECS65-RED: the wide man who cuts inside shoots from further out (0 for every other man: exact as before)
        double shotRange = p.shotRangeM + tc.talkEffect.shotRangeM() + (roleShot > 0 ? CUT_SHOT_RANGE_M * roleShot : 0);
        if (dg < shotRange) {
            double angle = AiGeometry.clamp01(Math.abs(gx - bx) / (dg + 1e-9) * 1.2);
            double q = aimShot(i, bx, by, gx, sk.kicking, pressure, pick);
            double u = (p.wShot * t.uShot * (1 - dg / shotRange) * (0.5 + 0.5 * sk.kicking) * (0.7 + 0.3 * (1 - pressure))
                    * angle + (dg < 14 ? 0.4 : 0)) * (0.7 + 0.8 * q);
            if (counter) {
                u *= 1 + COUNTER_SHOT; // TAC66-05: on the counter he shoots before they are back
            }
            if (keep > 0) {
                u *= Math.max(0, 1 - LeadPlay.SHOT_CUT * keep);
            }
            if (roleShot != 0) {
                u *= 1 + SHOT_GAIN * roleShot; // TAC66-11: the wide man who cuts inside has a go
            }
            shotU = u + wShot + shoutShot;
            consider(shotU + sticky(brain, stick, ActionIntent.SHOT, -1), ActionIntent.SHOT, -1, gx, shotY, shotZ,
                    shotPower);
        }

        // TAC-03: the tactic's utility multipliers for him (the side's, plus his place note); 1 for the default
        TacticKnobs tk = c.tacticOf(c.side[i]);
        boolean tactic = !tk.neutral();
        Position at = tactic ? tc.slot(tc.slotOf[b.slot]).position() : null;
        double mPass = tactic ? 1 + tk.of(TacticKnobs.Knob.PASS_FACTOR, at) : 1;
        double mLoft = tactic ? Math.max(0, 1 + tk.of(TacticKnobs.Knob.LOFT_UTILITY, at)) : 1;
        double mClear = tactic ? Math.max(0, 1 + tk.of(TacticKnobs.Knob.CLEAR_UTILITY, at)) : 1;
        double mDribble = tactic ? Math.max(0, 1 + tk.of(TacticKnobs.Knob.DRIBBLE_FACTOR, at)) : 1;
        double crossEarly = tactic ? tk.of(TacticKnobs.Knob.CROSS_EARLY, at) : 0;
        if (roles) {
            crossEarly += tc.slotRole(TacticKnobs.Knob.CROSS_EARLY, mySlot); // TAC66-11: hug the line's early cross
        }
        double mCross = Math.max(0, 1 + crossEarly);
        double switchGain = tactic ? tk.of(TacticKnobs.Knob.CROSS_FIELD_WEIGHT, at) : 0;
        // TAC66-05: tempo and the counter-attack window (both 0 / off for a side without the orders: exact as before)
        double tempo = tactic ? tk.of(TacticKnobs.Knob.TEMPO, at) : 0;
        if (tempo < 0 && s * bx < -hl / 3) {
            // CAL-TAC66-B: in his own third a patient side plays its usual game (the safe ball round the back still lost
            // it in front of goal: ~0.3 goals a match more against on the same fixtures, as many for)
            tempo = 0;
        }
        double progressGain = 1 + (tempo < 0 ? TEMPO_PATIENT_PROGRESS : TEMPO_PROGRESS) * tempo
                + (counter ? COUNTER_PROGRESS : 0);
        double laneExp = 1 - TEMPO_LANE * Math.max(0, tempo);
        double patience = Math.max(0, -tempo);
        double mThrough = Math.max(0, 1 + TEMPO_THROUGH * tempo + (counter ? COUNTER_THROUGH : 0));
        double mLong = Math.max(0, 1 + TEMPO_LOFT * tempo + (counter ? COUNTER_LOFT : 0));
        double mTempoDribble = Math.max(0, 1 - TEMPO_DRIBBLE * Math.max(0, tempo) + (counter ? COUNTER_DRIBBLE : 0));
        boolean paced = tempo != 0 || counter;

        // pass, along the ground or lofted
        double wGround = rnd.nextDouble() * p.whim;
        double wLofted = rnd.nextDouble() * p.whim;
        double style = (tc.style == TeamStyle.COMBINATION ? p.passStyleCombination : p.passStyleDribbling)
                * (1 + p.teamworkPassGain * (sk.teamwork - 0.5)); // B-14: teamwork gives the pass
        int giver = giver(i); // B-14 one-twos: the man who just passed to him gets the return
        double shortM = (tc.style == TeamStyle.COMBINATION ? p.shortPassCombinationM : p.shortPassDribblingM)
                + tc.instruction.shortPassBiasM() + tc.talkEffect.shortPassM()
                + (tactic ? tk.of(TacticKnobs.Knob.SHORT_PASS_BIAS_M, at) : 0);
        if (tempo != 0) {
            // TAC66-05: patient keeps it short, quick goes longer (CAL-TAC66-B: the sign was the wrong way round, so a
            // patient side played the longer ball and a quick one the shorter)
            shortM += TEMPO_SHORT_M * tempo;
        }
        double boxTarget = 0;
        // TAC66-25: the man on the ball looks for the full back overlapping him (-1: no overlap on)
        int overlapper = c.overlapCarrier(c.side[i]) == i ? c.overlapRunner(c.side[i]) : -1;
        double overlapGain = overlapper < 0 ? 1 : 1 + p.brains.overlap().passGain() * c.overlapStrength();
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j)) {
                continue;
            }
            int sj = tc.slotOf[c.body[j].slot];
            double outlet = roles ? tc.slotRole(TacticKnobs.Knob.OUTLET_WEIGHT, sj) : 0;
            double target = roles ? tc.slotRole(TacticKnobs.Knob.TARGET_WEIGHT, sj) : 0;
            if (target > boxTarget && AiGeometry.dist(pc.x(j), pc.y(j), gx - s * 9, 0) < TARGET_BOX_M) {
                boxTarget = target; // TAC66-11: the target man is in the goalmouth for a cross
            }
            if (sj == 0 && pressure < 0.7) {
                continue; // back to the keeper only in trouble
            }
            if (capped && !seen[j]) {
                continue; // IQ-09: he does not see this man
            }
            planBall(i, j, bx, by, dg, gx, s, sk, t, style, shortM, wGround, brain, stick); // ENG-FIX1
            double mx = pc.x(j) + pc.vx(j) * 0.6;
            double my = pc.y(j) + pc.vy(j) * 0.6;
            double dp = AiGeometry.dist(bx, by, mx, my);
            if (dp < 6 || dp > 50 || Math.abs(mx) > hl - 1 || Math.abs(my) > hw - 1) {
                continue;
            }
            // progress: upfield, or in shooting range nearer the goal
            double gain = dg < (p.shotRangeM + tc.talkEffect.shotRangeM()) + 8 ? dg - AiGeometry.dist(mx, my, gx, 0) : s * (mx - bx);
            if (paced && (gain > 0 || progressGain > 1)) {
                // TAC66-05: a quick side, or one on the counter, looks forward first; CAL-TAC66: patient weighs the
                // forward ball less but never makes a ball back toward his own goal as good as one forward
                gain *= progressGain;
            }
            double progress = AiGeometry.clamp(0.5 + gain / 30, 0.1, 1.5);
            if (keep > 0) {
                progress += LeadPlay.PROGRESS_FLATTEN * Math.min(1, keep) * (1 - progress); // TAC66-08: safe, not far
            }
            double open = AiGeometry.clamp01(r.nearestGathered(mx, my) / 8);
            double tech = 0.6 + 0.4 * sk.technique;
            double len = dp <= shortM ? 1 : shortM / dp;
            // B-03: a ground pass leads him by its own rolling time at its weight (not a fixed 0.6 s), then races
            double tg = groundTime(dp);
            double gmx = c.clampX(pc.x(j) + pc.vx(j) * tg);
            double gmy = c.clampY(pc.y(j) + pc.vy(j) * tg);
            double lane = passRace(bx, by, gmx, gmy, AiGeometry.dist(bx, by, gmx, gmy));
            if (tempo > 0 && lane > 0) {
                lane = StrictMath.pow(lane, laneExp); // TAC66-05: quick risks a tight lane
            }
            double gPower = passPower;
            boolean believedOnside = s * pc.x(j) <= c.onside + p.passOffsideToleranceM;
            double stickJ = sticky(brain, stick, ActionIntent.PASS, j);
            double u = p.wPass * t.uPass * style * progress * open * lane * len * tech
                    * (believedOnside ? 1 : p.offsidePassFactor);
            // ENG-SIGHT-b: a long ball to a mate he sees dimly (far in fog, in an unlit patch) is trusted less;
            // the pass along the ground is not (a short ball is the safe one when he cannot see far)
            double clarity = pc.clarity(mx, my);
            // TAC-03: the passing game's pass weight, and the cross-field switch ("switch the play")
            double mSwitch = switchGain != 0 && by * my < 0 && Math.abs(my - by) > hw ? 1 + switchGain : 1;
            if (tactic) {
                u *= mPass * mSwitch;
                if (keep > 0) {
                    u *= Math.max(0, 1 - LeadPlay.LANE_CARE * keep * (1 - lane)); // TAC66-08: the pass that arrives
                }
            }
            if (patience > 0) {
                u *= Math.max(0, 1 + TEMPO_SAFE * patience * (2 * lane * open - 1)); // TAC66-05: the safe ball
            }
            if (outlet != 0) {
                u *= 1 + OUTLET_GAIN * outlet; // TAC66-11: team-mates look for the playmaker
            }
            if (j == overlapper) {
                u *= overlapGain; // TAC66-25: the ball to the overlapping full back
            }
            if (c.index[j] == giver) {
                u *= 1 + p.oneTwoGain * (sk.oneTwos + c.skill[j].oneTwos - 1);
            }
            if (j == calledFor) {
                u *= 1 + vp.hereGain; // B-19: he called "here!"
            }
            double pb = plans.bonus(i, ActionIntent.PASS, j, true, 0, 0); // S3-04: the plan's pass
            if (pb > 0 && u > stepU) {
                stepU = u;
            }
            consider(u + wGround + stickJ + pb, ActionIntent.PASS, j, gmx, gmy, 0, gPower);
            if (dp > 15) {
                double ul = p.wLoft * tc.instruction.loftGain() * t.uLoft * style * progress * open * tech * (dp <= 40 ? 1 : 40 / dp)
                        * (believedOnside ? 1 : p.offsidePassFactor) * clarity + (dp > 30 ? simple * clarity : 0);
                if (tactic) {
                    ul *= mLoft * mSwitch; // TAC-03: pass height, the long game, the switch
                    if (keep > 0) {
                        ul *= Math.max(0, 1 - LeadPlay.RISK_CUT * keep); // TAC66-08: no long ball with the lead
                    }
                }
                if (paced) {
                    ul *= mLong; // TAC66-05
                }
                if (outlet != 0 || target != 0) {
                    // TAC66-11: the playmaker is looked for; the long ball goes up to the target man
                    ul *= (1 + OUTLET_GAIN * outlet) * (1 + TARGET_LOFT_GAIN * target);
                }
                if (j == overlapper) {
                    ul *= overlapGain; // TAC66-25
                }
                consider(ul + wLofted + stickJ, ActionIntent.PASS, j, mx, my, 1.0, 0.5);
            }
            // through ball: into the path of a man running in behind who is onside as the passer sees him
            if (believedOnside && s * pc.vx(j) > p.throughMinSpeedMps && s * (pc.x(j) - bx) > 0) {
                double lx = pc.x(j) + pc.vx(j) * p.throughLeadS;
                double ly = pc.y(j) + pc.vy(j) * p.throughLeadS;
                double dl = AiGeometry.dist(bx, by, lx, ly);
                if (dl >= 8 && dl <= 45 && Math.abs(lx) < hl - 3 && Math.abs(ly) < hw - 1) {
                    double gainT = dg < (p.shotRangeM + tc.talkEffect.shotRangeM()) + 8 ? dg - AiGeometry.dist(lx, ly, gx, 0) : s * (lx - bx);
                    if (paced) {
                        gainT *= progressGain; // TAC66-05
                    }
                    double laneT = passRace(bx, by, lx, ly, dl);
                    double ut = p.wThrough * t.uPass * style * AiGeometry.clamp(0.5 + gainT / 30, 0.1, 1.5)
                            * AiGeometry.clamp01(r.nearestGathered(lx, ly) / 8)
                            * laneT * tech
                            * (dl <= shortM ? 1 : shortM / dl) * pc.clarity(lx, ly); // ENG-SIGHT-b
                    if (tactic) {
                        ut *= mPass;
                        if (keep > 0) {
                            ut *= Math.max(0, 1 - LeadPlay.RISK_CUT * keep); // TAC66-08: no through ball either
                        }
                    }
                    if (paced) {
                        ut *= mThrough; // TAC66-05: quick and the counter play it in behind
                    }
                    if (outlet != 0) {
                        ut *= 1 + OUTLET_GAIN * outlet; // TAC66-11
                    }
                    if (j == overlapper) {
                        ut *= overlapGain; // TAC66-25: the ball into his path
                    }
                    if (pb > 0 && ut > stepU) {
                        stepU = ut;
                    }
                    throughOption = true; // TAC65-06: the stat of the through ball (no effect on the choice)
                    consider(ut + wGround + stickJ + pb, ActionIntent.PASS, j, lx, ly, 0, passPower);
                    throughOption = false;
                }
            }
        }

        // cross from wide in the last third
        double wCross = rnd.nextDouble() * p.whim;
        if (fwd > hl - (tactic ? CROSS_FROM_M + CROSS_EARLY_M * crossEarly : CROSS_FROM_M)
                && Math.abs(by) > CROSS_WIDE_M) { // TAC-03: "middle it early" crosses from further out
            double cx = gx - s * 7;
            double cy = by > 0 ? -2 : 2;
            double cz = 1.7;
            double cq;
            ActionIntent ci = ActionIntent.CROSS;
            double cPower = 0.5;
            if (p.goalmouth) {
                // B-10: near post, far post or a low ball across, by who is and will be there
                cq = crossTarget(i, bx, by, s);
                cx = crossX;
                cy = crossY;
                cz = crossZ;
                if (crossLow) {
                    ci = ActionIntent.PASS;
                    cPower = crossPower;
                }
            } else {
                cq = attackersNear(i, gx - s * 9, 0, 12) > 0 ? 1 : 0;
            }
            double u = p.wCross * t.uCross * (0.5 + 0.5 * sk.technique) * (0.3 + 0.7 * cq);
            if (tactic) {
                u *= mCross;
            }
            if (boxTarget != 0) {
                u *= 1 + TARGET_CROSS_GAIN * boxTarget; // TAC66-11: a man in the middle to aim at
            }
            double cb = plans.bonus(i, ActionIntent.CROSS, -1, false, 0, 0); // S3-05: the channel run's cross
            if (cb > 0 && u > stepU) {
                stepU = u;
            }
            consider(u + wCross + cb + sticky(brain, stick, ci, -1), ci, -1, cx, cy, cz, cPower);
        }

        // clear from the own third
        double wClear = rnd.nextDouble() * p.whim;
        if (fwd < -hl + 30) {
            double u = p.wClear * tc.instruction.loftGain() * t.uClear * (tactic ? mClear : 1) * (0.25 + pressure)
                    + simple + shoutClear;
            consider(u + wClear + sticky(brain, stick, ActionIntent.CLEAR, -1), ActionIntent.CLEAR, -1, c.clearX(bx + s * 45, s), by >= 0 ? hw * 0.6 : -hw * 0.6, 0, 1);
        } else if (pressure > 0.8) {
            // a man hustled anywhere boots it on (kick and rush), FIX-DEADBALL: to land in play, not on the goal line
            // (it did from the other half, and rolled dead: ~57 goal kicks a match)
            consider(0.35 * pressure * t.uClear * (tactic ? mClear : 1) + simple + shoutClear + wClear + sticky(brain, stick, ActionIntent.CLEAR, -1),
                    ActionIntent.CLEAR, -1, c.clearX(bx + s * 40, s), c.clampY(by), 0, 1);
        }

        // dribble (B-05 close control): touch size from the pressure and his dribbling, direction scored over a half
        // circle toward goal (and back), or a shield with a man on top of him
        double wDribble = rnd.nextDouble() * p.whim;
        double gdx = s;
        double gdy = 0;
        boolean cutting = false;
        if (fwd > hl - 30) {
            double ux = gx - bx;
            double uy = -by;
            double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
            gdx = ux / n;
            gdy = uy / n;
        } else if (roleCut > 0 && fwd > 0 && Math.abs(by) > CUT_WIDE_M) {
            // TAC66-11: the wide man who cuts inside aims his carry in toward goal, off the line
            double ux = gx - bx;
            double uy = -by;
            double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
            double w = Math.min(1, CUT_TURN * roleCut);
            double vx = (1 - w) * gdx + w * ux / n;
            double vy = (1 - w) * gdy + w * uy / n;
            double m = Math.sqrt(vx * vx + vy * vy) + 1e-9;
            gdx = vx / m;
            gdy = vy / m;
            cutting = true;
        }
        double close = AiGeometry.clamp01(1 - nearest / p.closeControlM);
        double tight = AiGeometry.lerp(p.touchPowerTightWorst, p.touchPowerTightBest, sk.dribbling);
        double ddx = gdx;
        double ddy = gdy;
        double bestV = -1;
        double bestScore = -1;
        double bestSpace = 0;
        for (int k = 0; k < DRIBBLE_DIRS; k++) {
            double cx = gdx * DIR_COS[k] - gdy * DIR_SIN[k];
            double cy = gdx * DIR_SIN[k] + gdy * DIR_COS[k];
            double px = b.x + cx * p.dribbleLookM;
            double py = b.y + cy * p.dribbleLookM;
            if (Math.abs(px) > hl - 1 || Math.abs(py) > hw - 1) {
                continue; // over a line
            }
            double space = AiGeometry.clamp01(r.nearestGathered(px, py) / p.dribbleSpaceM);
            double v = space * (0.35 + 0.65 * (0.5 + 0.5 * (cx * gdx + cy * gdy)));
            // ENG-FIX1: a carry or turn step's bonus counts in the direction choice too (it was read only on the
            // best direction, which inside the last 30 m points at the goal, so up the wing to the line never had it)
            double score = v + plans.bonus(i, ActionIntent.DRIBBLE_TOUCH, -1, false, cx, cy);
            if (cutting) {
                score += CUT_IN_GAIN * roleCut * Math.max(0, cx * gdx + cy * gdy); // FIX-ECS65-RED: in toward goal
            }
            if (score > bestScore) {
                bestScore = score;
                bestV = v;
                bestSpace = space;
                ddx = cx;
                ddy = cy;
            }
        }
        if (bestV < 0) {
            bestV = 0;
        }
        double dPower = AiGeometry.lerp(p.touchPowerOpen * (0.6 + 0.4 * bestSpace), tight, close);
        double goX = bx + ddx * 0.6;
        double goY = by + ddy * 0.6;
        // shield: roll it away from the nearest man and keep the body between him and the ball
        double shieldV = p.shieldValue * close * (0.5 + 0.5 * sk.dribbling)
                * (roleHold != 0 ? 1 + TARGET_HOLD_GAIN * roleHold : 1); // TAC66-11: the target man holds it up
        if (shieldV > bestV && r.gatheredCount() > 0) {
            int nk = nearestGatheredIndex(b.x, b.y);
            double ax = bx - r.gatheredX(nk);
            double ay = by - r.gatheredY(nk);
            double an = Math.sqrt(ax * ax + ay * ay);
            if (an > 1e-6) {
                ddx = ax / an;
                ddy = ay / an;
                bestV = shieldV;
                dPower = 0;
                goX = bx - ddx * 0.45;
                goY = by - ddy * 0.45;
            }
        }
        // FIX-BYLINE (found by B-08: an unpressed dribbler ran the ball over the goal line, ~30 goal kicks a match):
        // near a line along his touch he plays it short and slows down, and such a dribble is worth less than a
        // cross or a pass
        double room = roomAlong(bx, by, ddx, ddy);
        double dribbleSpeed = c.sprint(i);
        double roomShare = 1;
        if (dPower > 0 && room < p.lineRoomM) {
            roomShare = room / p.lineRoomM;
            dPower = Math.min(dPower, tight);
            dribbleSpeed = Math.max(1.5, dribbleSpeed * roomShare);
        }
        double dStyle = tc.style == TeamStyle.DRIBBLING ? p.dribbleStyleDribbling : p.dribbleStyleCombination;
        double u = p.wDribble * t.uDribble * (tactic ? mDribble : 1) * dStyle * (0.35 + 0.65 * sk.dribbling)
                * (0.25 + 0.75 * bestV) * (1 - p.dribblePressurePenalty * pressure) * (0.5 + 0.5 * roomShare)
                * (roleCut != 0 ? 1 + CUT_DRIBBLE_GAIN * roleCut : 1) + simple; // TAC66-11: he takes them on
        if (paced) {
            u *= mTempoDribble; // TAC66-05: a quick side lets it go, the counter carries it
        }
        // TAC66-23: the libero steps into midfield with the ball only when no opponent is near (dated free radius);
        // with one near he plays it (a pass or a clear), short of halfway plus carryToM; beyond it he plays as anyone
        int libero = liberoCarry(i, fwd, nearest);
        if (libero > 0) {
            u = Math.max(u, p.brains.sweeper().carryUtility());
        }
        double tx = c.clampX(bx + ddx * 8);
        double ty = c.clampY(by + ddy * 8);
        double dStick = brain.isChoice(ActionIntent.DRIBBLE_TOUCH, -1, ddx, ddy) ? stick : 0;
        double db = plans.bonus(i, ActionIntent.DRIBBLE_TOUCH, -1, false, ddx, ddy); // S3-05: turn, carry
        if (db > 0 && u > stepU) {
            stepU = u;
        }
        if (libero >= 0 || bestIntent == ActionIntent.NONE) {
            consider(u + wDribble + dStick + db, ActionIntent.DRIBBLE_TOUCH, -1, tx, ty, 0, dPower);
        }

        // S1-06 dribble commitment: a chosen dribble holds (the whims above were all drawn, their result unused)
        long tick = c.world.tickCount();
        boolean lostControl = c.poss.lastTouchTick > brain.choiceSince && c.poss.lastTouchIndex != c.index[i];
        // ENG-FIX1: nor over a plan step's kick (the one-two's return, the cut-back): it held the return 1 in 5
        boolean planKick = bestIntent != ActionIntent.DRIBBLE_TOUCH
                && plans.bonus(i, bestIntent, bestMate, bestZ == 0, 0, 0) > 0;
        if (bestIntent != ActionIntent.DRIBBLE_TOUCH && !planKick && libero >= 0 && brain.dribbleHeld(tick, t.dribbleHoldTicks,
                pressure, p.dribbleBreakPressure, shotU, p.shotBreakU, lostControl)) {
            bestIntent = ActionIntent.DRIBBLE_TOUCH;
            bestMate = -1;
            bestThrough = false;
            bestX = tx;
            bestY = ty;
            bestZ = 0;
            bestPower = dPower;
        }
        brain.choose(bestIntent, bestMate, ddx, ddy, pressure, tick);
        plans.played(i, bestIntent, bestMate, stepU, tick); // S3-04: a step that came off, the shot, the review

        ac.set(bestIntent, bestX, bestY, bestZ, bestPower, c.armTicks);
        ac.through = bestThrough && bestIntent == ActionIntent.PASS; // TAC65-06: a stat only
        if (bestIntent == ActionIntent.DRIBBLE_TOUCH) {
            c.go(i, goX, goY, dribbleSpeed);
        } else {
            c.go(i, bx, by, Math.max(c.cruise(i), 0.75 * c.athlete[i].topSpeed));
        }
    }

    /**
     * TAC66-23: the libero's carry on the ball: 1 when he may step into midfield with it (no opponent within the
     * season's {@code sweeperCarry} free radius as he sees them, {@code nearest}, and short of halfway plus
     * {@code sweeperCarryToM}, {@code fwd} in his attacking frame), -1 when an opponent is near there (he plays it, no
     * dribble), 0 for any other man, beyond that line, or in a season before the first row (as before).
     */
    private int liberoCarry(int i, double fwd, double nearest) {
        com.rndmodgames.futtoboru.match.ecs.ai.brain.SweeperKnobs k = p.brains.sweeper();
        if (fwd > k.carryToM() || !c.sweeper(i)) {
            return 0;
        }
        double free = k.carryFreeM(c.world.params().rules.seasonStartYear());
        if (free <= 0) {
            return 0;
        }
        return nearest >= free ? 1 : -1;
    }

    // B-10: the chosen cross (no allocation)
    private double crossX, crossY, crossZ, crossPower;
    private boolean crossLow;

    /**
     * B-10 the cross: scores the near post, the far post and a low ball across the goalmouth on his beliefs: team-mates
     * there now or arriving ({@link AiParams#crossLeadS} ahead), room from the defenders, and for a high ball the keeper's
     * reach (a ball dropping on him is his). The near and far post come in at {@link AiParams#crossHighZ} when a man
     * who heads ({@link AiContext#willHead}) is there, else at {@link AiParams#crossLowZ}; the low ball is a ground pass raced
     * like any other. The best goes to {@link #crossX} etc.; returns its value 0..1. Beliefs only, no draws.
     */
    private double crossTarget(int i, double bx, double by, int s) {
        PerceptionComponent pc = c.perception[i];
        double side = by >= 0 ? 1 : -1;
        int k = r.opponentKeeper(i);
        boolean keeper = k >= 0 && c.onField(k);
        double kx = keeper ? pc.x(k) : s * c.hl;
        double ky = keeper ? pc.y(k) : 0;
        double best = -1;
        for (int cand = 0; cand < 3; cand++) {
            double tx;
            double ty;
            if (cand == 0) {
                tx = s * (c.hl - p.postDepthM);
                ty = side * p.nearPostM;
            } else if (cand == 1) {
                tx = s * (c.hl - p.postDepthM - 1);
                ty = -side * p.farPostM;
            } else {
                tx = s * (c.hl - 9);
                ty = -side * 1.0;
            }
            double men = 0;
            boolean header = false;
            for (int j = 0; j < c.cached; j++) {
                if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.athlete[j].isKeeper()) {
                    continue;
                }
                double mx = pc.x(j) + pc.vx(j) * p.crossLeadS;
                double my = pc.y(j) + pc.vy(j) * p.crossLeadS;
                double dm = AiGeometry.dist(mx, my, tx, ty);
                if (dm < 5) {
                    men += 1 - dm / 5;
                    header |= c.willHead(j, tx, ty);
                }
            }
            double room = 0.4 + 0.6 * AiGeometry.clamp01(r.nearestGathered(tx, ty) / 4);
            double v;
            double z;
            double power = 0.5;
            if (cand < 2) {
                double kp = AiGeometry.clamp01(1 - AiGeometry.dist(kx, ky, tx, ty) / 5);
                v = Math.min(1, men) * room * (1 - 0.7 * kp);
                z = header ? p.crossHighZ : p.crossLowZ;
            } else {
                double lane = passRace(bx, by, tx, ty, AiGeometry.dist(bx, by, tx, ty));
                power = passPower;
                v = Math.min(1, men) * room * lane;
                z = 0;
            }
            if (v > best) {
                best = v;
                crossX = tx;
                crossY = ty;
                crossZ = z;
                crossLow = cand == 2;
                crossPower = power;
            }
        }
        return AiGeometry.clamp01(best);
    }

    /**
     * B-02: scores the five shot candidates from (bx, by) at the goal line x = gx and keeps the best in
     * {@link #shotY}, {@link #shotZ}, {@link #shotPower}; returns its value 0..1 (on target x beats the keeper x clear
     * lane). Beliefs only, no draws: {@code pick} (0..1) is the caller's draw.
     */
    private double aimShot(int i, double bx, double by, double gx, double kicking, double pressure, double pick) {
        PerceptionComponent pc = c.perception[i];
        int k = r.opponentKeeper(i);
        boolean keeper = k >= 0 && c.onField(k);
        double kx = keeper ? pc.x(k) : gx;
        double ky = keeper ? pc.y(k) : 0;
        double ballR = c.world.params().ballRadiusM;
        double inside = c.postY - p.shotPostInsideM;
        double near = ky >= 0 ? inside : -inside; // the post on the keeper's side
        double footFull = AiGeometry.lerp(ap.footSpeedMin, ap.footSpeedMax, kicking) * 1.1;
        double press = 1 + ap.pressureGain * pressure;
        double dirSig = ap.noiseScale * AiGeometry.lerp(ap.dirSigmaWorst, ap.dirSigmaBest, kicking) * press;
        double elevSig = ap.noiseScale * AiGeometry.lerp(ap.elevSigmaWorst, ap.elevSigmaBest, kicking) * press;
        // what an average keeper covers: standing reach, then the dive (B-01) once he has reacted
        double stand = c.bp.radiusByPosition[Position.GOALKEEPER.ordinal()] + ap.handReachM;
        double diveReach = 0.5 * (ap.diveReachMinM + ap.diveReachMaxM);
        double diveSpeed = 0.5 * (c.bp.diveSpeedMin + c.bp.diveSpeedMax);
        double struck = 0.85 + 0.15 * kicking;
        double best = -1;
        for (int cand = 0; cand < 5; cand++) {
            double y = cand < 2 ? near : -near;
            boolean high = cand == 1 || cand == 3;
            double z = high ? p.shotHighZ : p.shotLowZ;
            double power = cand == 4 ? p.shotPlacedPower : struck;
            double v = AiGeometry.lerp(ap.shotPowerMin, ap.shotPowerMax, power) * footFull;
            double sx = gx - bx;
            double sy = y - by;
            double len = Math.sqrt(sx * sx + sy * sy) + 1e-9;
            double noise = AiGeometry.lerp(ap.shotNoiseAtSoft, 1, power);
            double sigY = len * dirSig * noise + 0.05;
            double sigZ = len * elevSig * noise + 0.05;
            double onY = AiGeometry.clamp01(0.5 + 0.4 * (c.postY - Math.abs(y) - ballR) / sigY);
            double onZ = high ? AiGeometry.clamp01(0.5 + 0.4 * (c.barZ - z - ballR) / sigZ) : 1;
            double beat = 1;
            double clear = 1;
            if (keeper) {
                double tk = AiGeometry.clamp01(((kx - bx) * sx + (ky - by) * sy) / (len * len));
                double qx = bx + sx * tk - kx;
                double qy = by + sy * tk - ky;
                double miss = Math.sqrt(qx * qx + qy * qy);
                double tArrive = tk * len / v;
                double cover = stand + (high ? -0.2 : 0) + diveReach
                        + diveSpeed * AiGeometry.clamp(tArrive - p.shotKeeperReactS, 0, c.bp.diveFlightS);
                beat = AiGeometry.clamp01(0.5 + (miss - cover) / 1.5);
                clear = AiGeometry.clamp01(r.laneGatheredSkip(bx, by, gx, y, kx, ky) / 1.5);
            } else {
                clear = AiGeometry.clamp01(r.laneGathered(bx, by, gx, y) / 1.5);
            }
            double value = onY * onZ * (0.2 + 0.8 * beat) * (0.3 + 0.7 * clear) + 0.05 * (high ? pick : 1 - pick);
            if (value > best) {
                best = value;
                shotY = y;
                shotZ = z;
                shotPower = power;
            }
        }
        return AiGeometry.clamp01(best);
    }

    /**
     * B-03: the safety 0..1 of a ground pass from (x0, y0) to (x1, y1), {@code d} metres, as a race
     * ({@link AiReading#raceGathered}); its weight (power) goes to {@link #passPower}: firmer the longer it is, and
     * firm when that makes a tight lane safer.
     */
    private double passRace(double x0, double y0, double x1, double y1, double d) {
        double arrive = Math.min(p.passArrivalMaxMps,
                ap.passArrivalMps + p.passArrivalPerM * Math.max(0, d - p.passArrivalFromM));
        double margin = r.raceGathered(x0, y0, x1, y1, arrive);
        if (margin < p.passFirmBelowS && arrive < ap.passArrivalFirmMps) {
            double firm = r.raceGathered(x0, y0, x1, y1, ap.passArrivalFirmMps);
            if (firm > margin) {
                margin = firm;
                arrive = ap.passArrivalFirmMps;
            }
        }
        passPower = ap.groundPower(arrive);
        return AiGeometry.clamp01(0.5 + margin / p.passRaceSpanS);
    }

    /**
     * B-03: the believed rolling time of a ground pass over {@code d} metres at the weight {@link #passRace} starts
     * from (rolling at {@link AiParams#rollDecelBelief}), s, at most 2.5.
     */
    private double groundTime(double d) {
        double arrive = Math.min(p.passArrivalMaxMps,
                ap.passArrivalMps + p.passArrivalPerM * Math.max(0, d - p.passArrivalFromM));
        double a = p.rollDecelBelief;
        return Math.min(2.5, (Math.sqrt(arrive * arrive + 2 * a * d) - arrive) / a);
    }

    /** FIX-BYLINE: metres from (x, y) along the unit direction (dx, dy) to the nearest goal or touch line. */
    private double roomAlong(double x, double y, double dx, double dy) {
        double room = AiGeometry.INF;
        if (dx > 1e-9) {
            room = (c.hl - x) / dx;
        } else if (dx < -1e-9) {
            room = (-c.hl - x) / dx;
        }
        if (dy > 1e-9) {
            room = Math.min(room, (c.hw - y) / dy);
        } else if (dy < -1e-9) {
            room = Math.min(room, (-c.hw - y) / dy);
        }
        return Math.max(0, room);
    }

    /** B-05: the gathered opponent nearest (x, y). */
    private int nearestGatheredIndex(double x, double y) {
        int best = 0;
        double bd = Double.POSITIVE_INFINITY;
        for (int k = 0; k < r.gatheredCount(); k++) {
            double dx = x - r.gatheredX(k);
            double dy = y - r.gatheredY(k);
            double d2 = dx * dx + dy * dy;
            if (d2 < bd) {
                bd = d2;
                best = k;
            }
        }
        return best;
    }

    /**
     * B-06H IQ-09: marks in {@link #seen} the first N pass candidates of player i (N by his Football sense band:
     * 2 low, 4 mid, all high), ordered by the angle off his facing (dot product, no trig), then distance, then index.
     * Candidates are the mates the pass loop would score (the keeper only under pressure). False when he sees all.
     */
    private boolean markSeen(int i, double pressure) {
        if (!p.sense) {
            return false;
        }
        int cap = com.rndmodgames.futtoboru.match.ecs.ai.brain.Sense.optionsSeen(c.senseBand);
        int n = c.cached;
        if (seen.length < n) {
            seen = new boolean[n];
            cand = new int[n];
            candKey = new double[n];
            candDist = new double[n];
        }
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        int m = 0;
        for (int j = 0; j < n; j++) {
            seen[j] = false;
            if (j == i || c.side[j] != c.side[i] || !c.onField(j)
                    || tc.slotOf[c.body[j].slot] == 0 && pressure < 0.7) {
                continue;
            }
            double dx = pc.x(j) - b.x;
            double dy = pc.y(j) - b.y;
            double d = Math.sqrt(dx * dx + dy * dy) + 1e-9;
            double key = (dx * b.fx + dy * b.fy) / d;
            // insertion by (key desc, distance asc, index asc)
            int k = m++;
            while (k > 0 && (candKey[k - 1] < key || candKey[k - 1] == key && candDist[k - 1] > d)) {
                cand[k] = cand[k - 1];
                candKey[k] = candKey[k - 1];
                candDist[k] = candDist[k - 1];
                k--;
            }
            cand[k] = j;
            candKey[k] = key;
            candDist[k] = d;
        }
        if (m <= cap) {
            return false;
        }
        for (int k = 0; k < cap; k++) {
            seen[cand[k]] = true;
        }
        // ENG-FIX1: the man his plan is built round is always seen (his partner, or the one-two giver he returns to):
        // the cap hid him, and the give and the return never had an option to bonus
        int mate = c.brain[i].planPartner;
        if (c.brain[i].planId != 0 && mate >= 0) {
            seen[mate] = true;
        }
        if (p.plans && c.phases[c.side[i]] != null) {
            PlanBoard board = c.phases[c.side[i]].board;
            int k = board.partnerSlot(i, c.world.tickCount());
            if (k >= 0 && board.owner[k] >= 0) {
                seen[board.owner[k]] = true;
            }
        }
        return true;
    }

    /** S1-06: the stick bonus when this option (not a dribble) is his current choice, else 0. */
    /**
     * B-14: the creation index of the team-mate whose pass reached player i within {@link AiParams#oneTwoWindowS}
     * (the last touch, or the one before i's own touches), -1 when none.
     */
    private int giver(int i) {
        PossessionComponent ps = c.poss;
        int me = c.index[i];
        int pass = ActionIntent.PASS.ordinal();
        long now = c.world.tickCount();
        int side = c.side[i];
        if (ps.lastTouchIndex != me) {
            return ps.lastTouchTeam == side && ps.lastTouchIntent == pass && ps.lastTouchIndex >= 0
                    && now - ps.lastTouchTick <= c.oneTwoWindowTicks ? ps.lastTouchIndex : -1;
        }
        return ps.prevTouchTeam == side && ps.prevTouchIntent == pass && ps.prevTouchIndex >= 0
                && now - ps.prevTouchTick <= c.oneTwoWindowTicks ? ps.prevTouchIndex : -1;
    }

    private static double sticky(BrainComponent brain, double stick, ActionIntent intent, int mate) {
        return brain.isChoice(intent, mate, 0, 0) ? stick : 0;
    }

    /** TAC65-06: the option being considered is a through ball; the best one so far was one (a stat only). */
    private boolean throughOption;
    private boolean bestThrough;

    private void consider(double u, ActionIntent intent, int mate, double x, double y, double z, double power) {
        if (u > bestU) {
            bestThrough = throughOption;
            bestU = u;
            bestIntent = intent;
            bestMate = mate;
            bestX = x;
            bestY = y;
            bestZ = z;
            bestPower = power;
        }
    }

    private int nearestMateAhead(int i) {
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        int best = -1;
        double bd = 30;
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j)) {
                continue;
            }
            if (s * (pc.x(j) - c.body[i].x) < 0) {
                continue;
            }
            double d = AiGeometry.dist(c.body[i].x, c.body[i].y, pc.x(j), pc.y(j));
            if (d < bd) {
                bd = d;
                best = j;
            }
        }
        return best;
    }

    private int attackersNear(int i, double x, double y, double radius) {
        PerceptionComponent pc = c.perception[i];
        int n = 0;
        for (int j = 0; j < c.cached; j++) {
            if (j != i && c.side[j] == c.side[i] && c.onField(j) && AiGeometry.dist(pc.x(j), pc.y(j), x, y) < radius) {
                n++;
            }
        }
        return n;
    }
}
