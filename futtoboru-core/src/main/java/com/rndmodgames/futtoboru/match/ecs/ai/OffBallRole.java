package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/**
 * Outfielders off the ball (B-06 split of {@link DecisionSystem}): the shape anchor of a slot ({@link #anchor}),
 * support when his side has the ball (backing up the dribbler, the short option at an angle, a forward's run in behind
 * the line he believes in) and defending when the other side has it (backs and halves blend the anchor with a
 * goal-side mark on the nearest opponent).
 */
final class OffBallRole {

    private final AiContext c;
    private final AiParams p;

    OffBallRole(AiContext c) {
        this.c = c;
        this.p = c.p;
    }

    void support(int i, int slot, TeamTacticsComponent tc) {
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent br = c.brain[i];
        long now = c.world.tickCount();
        if (now < br.planRunUntil && (br.planId != 0 || c.plans.partner(i, now))) {
            // B-06H stage 3: a plan's partner to his spot, the one-two giver into the space ahead
            c.go(i, br.planTx, br.planTy, c.athlete[i].stamina > 0.4 ? 0.9 * c.athlete[i].topSpeed : c.cruise(i));
            return;
        }
        anchor(i, slot, true, pc.ballX, pc.ballY);
        int s = tc.attackSign;
        Position.Line line = tc.shape.slot(slot).position().getLine();
        double tx = c.ax;
        double ty = c.ay;
        double dBall = AiGeometry.dist(b.x, b.y, pc.ballX, pc.ballY);
        int rank = c.rank;
        if (tc.style == TeamStyle.DRIBBLING && rank <= p.backersUp && line != Position.Line.BACK && dBall < 30) {
            // backing up: a pack behind and beside the dribbler
            double sideY = rank == 1 ? -1 : (rank == 2 ? 1 : 0);
            double behind = rank == 3 ? 2 * p.backUpBehindM : p.backUpBehindM;
            tx = pc.ballX - s * behind;
            ty = c.clampY(pc.ballY + s * sideY * p.backUpSideM);
        } else if (tc.style == TeamStyle.COMBINATION && rank == 1 && dBall < 30) {
            // the short option at an angle, on his own side of the ball
            double sideY = c.ay >= pc.ballY ? 1 : -1;
            tx = pc.ballX + s * p.shortOptionM * 0.6;
            ty = c.clampY(pc.ballY + sideY * p.shortOptionM * 0.8);
        } else if (line == Position.Line.FORWARD && forwardRun(i, dBall)) {
            // a run in behind the third-last man for a through ball, in his own lane
            tx = s * Math.min(c.onside + p.runBeyondM, c.hl - 8);
            ty = c.clampY(c.ay);
            c.go(i, c.clampX(tx), ty, c.sprint(i));
            return;
        }
        tx = c.clampX(tx);
        double far = AiGeometry.dist(b.x, b.y, tx, ty);
        c.go(i, tx, ty, far > 12 && c.athlete[i].stamina > 0.5 ? 0.85 * c.athlete[i].topSpeed : c.cruise(i));
    }

    /**
     * A forward off the ball times a run beyond the offside line (E-16b): when his side has the ball behind him within
     * {@link AiParams#runCarrierRangeM}, at each think he may set off ({@link AiParams#runStartChance}) as long as he
     * believes he is onside now; the run lasts {@link AiParams#runSeconds}. Early starts and a misread line are what
     * the umpires then judge. True while he is running.
     */
    private boolean forwardRun(int i, double dBall) {
        long tick = c.world.tickCount();
        if (tick < c.runUntil[i]) {
            return true;
        }
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double draw = c.whims[i].nextDouble();
        double me = s * pc.x(i);
        double ballT = s * pc.ballX;
        double onside = c.onside;
        if (dBall > p.runCarrierRangeM || ballT > me || me < onside - p.runFromBehindM || me > onside
                || onside > c.hl - 12 || draw >= c.runStartByPhase[c.phases[c.side[i]].phase]) {
            return false;
        }
        c.runUntil[i] = tick + Math.round(p.runSeconds * c.world.params().tickHz);
        return true;
    }

    void defend(int i, int slot) {
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        anchor(i, slot, false, pc.ballX, pc.ballY);
        double ax = c.ax;
        double ay = c.ay;
        double tx = ax;
        double ty = ay;
        Position.Line line = tc.shape.slot(slot).position().getLine();
        if (line == Position.Line.BACK || line == Position.Line.HALF) {
            int mark = -1;
            double md = p.markRadiusM;
            for (int j = 0; j < c.cached; j++) {
                if (c.side[j] == c.side[i] || !c.onField(j)) {
                    continue;
                }
                double d = AiGeometry.dist(ax, ay, pc.x(j), pc.y(j));
                if (d < md) {
                    md = d;
                    mark = j;
                }
            }
            if (p.roleHolds) {
                mark = keepMark(i, mark, md, ax, ay);
            }
            if (mark >= 0) {
                double gx = -tc.attackSign * c.hl;
                double ux = gx - pc.x(mark);
                double uy = -pc.y(mark);
                double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
                double mx = pc.x(mark) + ux / n * p.markGoalSideM;
                double my = pc.y(mark) + uy / n * p.markGoalSideM;
                double w = AiGeometry.clamp01(c.knobs(c.side[i])[BrainProfiles.K_MARK_WEIGHT]
                        * (1 + p.markingWeightGain * (c.skill[i].marking - 0.5))); // B-14: marking
                tx = ax + (mx - ax) * w;
                ty = ay + (my - ay) * w;
            }
        }
        if (p.sense) {
            // B-06H IQ-10 ball-watching: his duty target drifts toward the ball by (1 - adherence) * ball pull
            double pull = (1 - com.rndmodgames.futtoboru.match.ecs.ai.brain.Sense.adherence(c.senseEff))
                    * p.senseBallPull;
            tx += (pc.ballX - tx) * pull;
            ty += (pc.ballY - ty) * pull;
        }
        double far = AiGeometry.dist(b.x, b.y, tx, ty);
        boolean danger = tc.attackSign * pc.ballX < -c.hl + 35;
        double recover = p.positioningRecoverM * (1.5 - c.skill[i].positioning); // B-14: positioning
        c.go(i, tx, ty, (far > recover || danger) && c.athlete[i].stamina > 0.4 ? 0.85 * c.athlete[i].topSpeed : c.cruise(i));
    }

    /**
     * B-06H marker hysteresis: he keeps the man he marks ({@code BrainComponent#roleTarget}) until that man is
     * {@code markLeaveM} beyond the mark radius of his anchor, and switches to the nearest only if he is closer by
     * {@code markSwitchM} (his brain profile, S1-07). Records and returns the man he marks, -1 none.
     */
    private int keepMark(int i, int nearest, double nearestD, double ax, double ay) {
        int keep = c.brain[i].roleTarget;
        BrainTuning t = c.tuning(i);
        int mark = nearest;
        if (keep >= 0 && keep < c.cached && keep != nearest && c.side[keep] != c.side[i] && c.onField(keep)) {
            PerceptionComponent pc = c.perception[i];
            double dk = AiGeometry.dist(ax, ay, pc.x(keep), pc.y(keep));
            if (dk < p.markRadiusM + t.markLeaveM && (nearest < 0 || nearestD > dk - t.markSwitchM)) {
                mark = keep;
            }
        }
        c.brain[i].roleTarget = mark;
        return mark;
    }

    /**
     * Anchor of shape slot {@code slot} (into {@link AiContext#ax}, {@link AiContext#ay}): its kick-off depth shifted
     * with the ball, spread across and pulled toward the ball; kept inside the pitch and in line order. The shape knobs
     * are those of his side's current team phase (B-06H S1-03, {@code brains.json} phases).
     */
    void anchor(int i, int slot, boolean attacking, double ballX, double ballY) {
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        Shape.Slot sl = tc.shape.slot(slot);
        double hl = c.hl;
        double hw = c.hw;
        double onside = c.onside;
        int s = tc.attackSign;
        double bxT = s * ballX;
        double byT = s * ballY;
        double baseX = -hl + Math.min(sl.depth(), 1) * hl;
        Position.Line line = sl.position().getLine();
        double[] k = c.knobs(c.side[i]);
        double x;
        double lo;
        double hi;
        if (attacking) {
            x = baseX + k[BrainProfiles.K_SHIFT_ATTACK] * bxT + k[BrainProfiles.K_PUSH];
        } else {
            double shift = line == Position.Line.BACK ? k[BrainProfiles.K_SHIFT_BACKS]
                    : (line == Position.Line.HALF ? k[BrainProfiles.K_SHIFT_HALVES] : k[BrainProfiles.K_SHIFT_FORWARDS]);
            x = baseX + shift * bxT - k[BrainProfiles.K_DROP];
        }
        switch (line) {
            case GOAL:
                lo = -hl + 0.5;
                hi = -hl + 6;
                break;
            case BACK:
                lo = -hl + 5;
                hi = attacking ? 12 : 0;
                break;
            case HALF:
                lo = -hl + 9;
                hi = hl - 22;
                break;
            default:
                lo = -hl + 14;
                hi = hl - 7;
                break;
        }
        if (attacking && line == Position.Line.FORWARD) {
            x = Math.max(x, onside - p.forwardsUpBehindM); // forwards play up against the backs (E-16b)
        }
        x = AiGeometry.clamp(x, lo, hi);
        if (line == Position.Line.FORWARD && x > onside - p.onsideMarginM) {
            x = Math.max(onside - p.onsideMarginM, lo); // keep onside of the third-last man
        }
        double spread = attacking ? (tc.style == TeamStyle.COMBINATION ? k[BrainProfiles.K_SPREAD_COMBINATION]
                : k[BrainProfiles.K_SPREAD_DRIBBLING]) + tc.instruction.spreadBias() : k[BrainProfiles.K_SPREAD_DEFEND];
        double y = sl.lateral() * hw * spread + k[BrainProfiles.K_LATERAL] * byT;
        y = AiGeometry.clamp(y, -(hw - 2), hw - 2);
        c.ax = s * x;
        c.ay = s * y;
    }
}
