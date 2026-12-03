package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

/**
 * The man on the ball or going for it, and the pressers (B-06 split of {@link DecisionSystem}). On the ball: utility
 * scores, the highest wins, plus a small whim per option from the player's {@code ai:decision:<index>} fork, drawn in
 * a fixed order (shot, ground pass, lofted pass, cross, clear, dribble): shoot, pass along the ground or lofted, a
 * through ball, cross, clear, or dribble. B-06H S1-06: the option equal to his current choice gets his profile's
 * stick bonus, and a chosen dribble holds for the profile's dribble hold (the whims are still drawn). Off it but first to it: run to the interception point, head or cushion a
 * high ball, and shoulder-charge the opposing carrier.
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

    OnBallRole(AiContext c, AiReading r) {
        this.c = c;
        this.r = r;
        this.p = c.p;
        this.ap = c.ap;
    }

    void onBall(int i, boolean ourBall) {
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
        if (headable && d <= b.radius + ap.headReachM + 1.2 && !c.act[i].armed()) {
            header(i);
        } else if (!low && !headable && d < 2.5 && pc.ballVz < 0 && !c.act[i].armed()) {
            // a dropping ball between foot and head: cushion it down when it comes into reach
            c.act[i].set(ActionIntent.DRIBBLE_TOUCH, b.x + c.tactics[c.side[i]].attackSign * 3, b.y, 0, 0.2,
                    c.armTicks);
        }
        c.go(i, c.ix, c.iy, c.sprint(i));
        if (!ourBall) {
            chargeCarrier(i);
        }
    }

    void press(int i) {
        c.go(i, c.ix, c.iy, c.sprint(i));
        chargeCarrier(i);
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
        if (d < p.chargeRangeM * c.tactics[c.side[i]].talkEffect.chargeRange() && !behind) { // charging from behind is a foul (1869)
            c.move[i].charge = true;
            c.move[i].toward(b.x, b.y, pc.x(carrier), pc.y(carrier), c.sprint(i));
        }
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
        bestU = -1;
        bestIntent = ActionIntent.NONE;
        bestMate = -1;
        // B-06H S1-06/S1-07: his brain profile (utility multipliers, stick) and current choice
        BrainTuning t = c.tuning(i);
        BrainComponent brain = c.brain[i];
        double stick = t.stick;
        double shotU = -1;

        // shoot
        double wShot = rnd.nextDouble() * p.whim;
        double gx = s * hl;
        double dg = AiGeometry.dist(bx, by, gx, 0);
        double aimZ = 0.2 + 1.2 * rnd.nextDouble();
        if (dg < (p.shotRangeM + tc.talkEffect.shotRangeM())) {
            double angle = AiGeometry.clamp01(Math.abs(gx - bx) / (dg + 1e-9) * 1.2);
            double u = p.wShot * t.uShot * (1 - dg / (p.shotRangeM + tc.talkEffect.shotRangeM())) * (0.5 + 0.5 * sk.kicking) * (0.7 + 0.3 * (1 - pressure))
                    * angle + (dg < 14 ? 0.4 : 0);
            shotU = u + wShot;
            consider(shotU + sticky(brain, stick, ActionIntent.SHOT, -1), ActionIntent.SHOT, -1, gx, r.keeperSideAim(i),
                    aimZ, 0.85 + 0.15 * sk.kicking);
        }

        // pass, along the ground or lofted
        double wGround = rnd.nextDouble() * p.whim;
        double wLofted = rnd.nextDouble() * p.whim;
        double style = tc.style == TeamStyle.COMBINATION ? p.passStyleCombination : p.passStyleDribbling;
        double shortM = (tc.style == TeamStyle.COMBINATION ? p.shortPassCombinationM : p.shortPassDribblingM)
                + tc.instruction.shortPassBiasM() + tc.talkEffect.shortPassM();
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j)) {
                continue;
            }
            int sj = tc.slotOf[c.body[j].slot];
            if (sj == 0 && pressure < 0.7) {
                continue; // back to the keeper only in trouble
            }
            double mx = pc.x(j) + pc.vx(j) * 0.6;
            double my = pc.y(j) + pc.vy(j) * 0.6;
            double dp = AiGeometry.dist(bx, by, mx, my);
            if (dp < 6 || dp > 50 || Math.abs(mx) > hl - 1 || Math.abs(my) > hw - 1) {
                continue;
            }
            // progress: upfield, or in shooting range nearer the goal
            double gain = dg < (p.shotRangeM + tc.talkEffect.shotRangeM()) + 8 ? dg - AiGeometry.dist(mx, my, gx, 0) : s * (mx - bx);
            double progress = AiGeometry.clamp(0.5 + gain / 30, 0.1, 1.5);
            double open = AiGeometry.clamp01(r.nearestGathered(mx, my) / 8);
            double tech = 0.6 + 0.4 * sk.technique;
            double len = dp <= shortM ? 1 : shortM / dp;
            double lane = AiGeometry.clamp01(r.laneGathered(bx, by, mx, my) / 3);
            boolean believedOnside = s * pc.x(j) <= c.onside + p.passOffsideToleranceM;
            double stickJ = sticky(brain, stick, ActionIntent.PASS, j);
            double u = p.wPass * t.uPass * style * progress * open * lane * len * tech
                    * (believedOnside ? 1 : p.offsidePassFactor);
            consider(u + wGround + stickJ, ActionIntent.PASS, j, mx, my, 0, 0.5);
            if (dp > 15) {
                double ul = p.wLoft * t.uLoft * style * progress * open * tech * (dp <= 40 ? 1 : 40 / dp)
                        * (believedOnside ? 1 : p.offsidePassFactor);
                consider(ul + wLofted + stickJ, ActionIntent.PASS, j, mx, my, 1.0, 0.5);
            }
            // through ball: into the path of a man running in behind who is onside as the passer sees him
            if (believedOnside && s * pc.vx(j) > p.throughMinSpeedMps && s * (pc.x(j) - bx) > 0) {
                double lx = pc.x(j) + pc.vx(j) * p.throughLeadS;
                double ly = pc.y(j) + pc.vy(j) * p.throughLeadS;
                double dl = AiGeometry.dist(bx, by, lx, ly);
                if (dl >= 8 && dl <= 45 && Math.abs(lx) < hl - 3 && Math.abs(ly) < hw - 1) {
                    double gainT = dg < (p.shotRangeM + tc.talkEffect.shotRangeM()) + 8 ? dg - AiGeometry.dist(lx, ly, gx, 0) : s * (lx - bx);
                    double ut = p.wThrough * t.uPass * style * AiGeometry.clamp(0.5 + gainT / 30, 0.1, 1.5)
                            * AiGeometry.clamp01(r.nearestGathered(lx, ly) / 8)
                            * AiGeometry.clamp01(r.laneGathered(bx, by, lx, ly) / 3) * tech
                            * (dl <= shortM ? 1 : shortM / dl);
                    consider(ut + wGround + stickJ, ActionIntent.PASS, j, lx, ly, 0, 0.5);
                }
            }
        }

        // cross from wide in the last third
        double wCross = rnd.nextDouble() * p.whim;
        if (fwd > hl - 28 && Math.abs(by) > 15) {
            int inBox = attackersNear(i, gx - s * 9, 0, 12);
            double u = p.wCross * t.uCross * (0.5 + 0.5 * sk.technique) * (inBox > 0 ? 1 : 0.3);
            consider(u + wCross + sticky(brain, stick, ActionIntent.CROSS, -1), ActionIntent.CROSS, -1, gx - s * 7, by > 0 ? -2 : 2, 1.7, 0.5);
        }

        // clear from the own third
        double wClear = rnd.nextDouble() * p.whim;
        if (fwd < -hl + 30) {
            double u = p.wClear * t.uClear * (0.25 + pressure);
            consider(u + wClear + sticky(brain, stick, ActionIntent.CLEAR, -1), ActionIntent.CLEAR, -1, c.clearX(bx + s * 45, s), by >= 0 ? hw * 0.6 : -hw * 0.6, 0, 1);
        } else if (pressure > 0.8) {
            // a man hustled anywhere boots it on (kick and rush), FIX-DEADBALL: to land in play, not on the goal line
            // (it did from the other half, and rolled dead: ~57 goal kicks a match)
            consider(0.35 * pressure * t.uClear + wClear + sticky(brain, stick, ActionIntent.CLEAR, -1),
                    ActionIntent.CLEAR, -1, c.clearX(bx + s * 40, s), c.clampY(by), 0, 1);
        }

        // dribble
        double wDribble = rnd.nextDouble() * p.whim;
        double dx = s;
        double dy = 0;
        if (fwd > hl - 30) {
            double ux = gx - bx;
            double uy = -by;
            double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
            dx = ux / n;
            dy = uy / n;
        }
        double space = 12;
        double avoidY = 0;
        for (int j = 0; j < c.cached; j++) {
            if (c.side[j] == c.side[i] || !c.onField(j)) {
                continue;
            }
            double ox = pc.x(j) - b.x;
            double oy = pc.y(j) - b.y;
            double ahead = ox * dx + oy * dy;
            if (ahead <= 0) {
                continue;
            }
            double od = Math.sqrt(ox * ox + oy * oy);
            if (ahead > 0.3 * od && od < space) {
                space = od;
                double across = -ox * dy + oy * dx;
                avoidY = across >= 0 ? -1 : 1;
            }
        }
        double space01 = space / 12;
        double ddx = dx - dy * avoidY * (1 - space01) * 0.8;
        double ddy = dy + dx * avoidY * (1 - space01) * 0.8;
        double dn = Math.sqrt(ddx * ddx + ddy * ddy);
        ddx /= dn;
        ddy /= dn;
        double dStyle = tc.style == TeamStyle.DRIBBLING ? p.dribbleStyleDribbling : p.dribbleStyleCombination;
        double u = p.wDribble * t.uDribble * dStyle * (0.35 + 0.65 * sk.dribbling) * (0.25 + 0.75 * space01)
                * (1 - p.dribblePressurePenalty * pressure);
        double tx = c.clampX(bx + ddx * 8);
        double ty = c.clampY(by + ddy * 8);
        double dPower = 0.2 + 0.5 * space01;
        double dStick = brain.isChoice(ActionIntent.DRIBBLE_TOUCH, -1, ddx, ddy) ? stick : 0;
        consider(u + wDribble + dStick, ActionIntent.DRIBBLE_TOUCH, -1, tx, ty, 0, dPower);

        // S1-06 dribble commitment: a chosen dribble holds (the whims above were all drawn, their result unused)
        long tick = c.world.tickCount();
        boolean lostControl = c.poss.lastTouchTick > brain.choiceSince && c.poss.lastTouchIndex != c.index[i];
        if (bestIntent != ActionIntent.DRIBBLE_TOUCH && brain.dribbleHeld(tick, t.dribbleHoldTicks, pressure,
                p.dribbleBreakPressure, shotU, p.shotBreakU, lostControl)) {
            bestIntent = ActionIntent.DRIBBLE_TOUCH;
            bestMate = -1;
            bestX = tx;
            bestY = ty;
            bestZ = 0;
            bestPower = dPower;
        }
        brain.choose(bestIntent, bestMate, ddx, ddy, pressure, tick);

        ac.set(bestIntent, bestX, bestY, bestZ, bestPower, c.armTicks);
        if (bestIntent == ActionIntent.DRIBBLE_TOUCH) {
            c.go(i, bx + ddx * 0.6, by + ddy * 0.6, c.sprint(i));
        } else {
            c.go(i, bx, by, Math.max(c.cruise(i), 0.75 * c.athlete[i].topSpeed));
        }
    }

    /** S1-06: the stick bonus when this option (not a dribble) is his current choice, else 0. */
    private static double sticky(BrainComponent brain, double stick, ActionIntent intent, int mate) {
        return brain.isChoice(intent, mate, 0, 0) ? stick : 0;
    }

    private void consider(double u, ActionIntent intent, int mate, double x, double y, double z, double power) {
        if (u > bestU) {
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
