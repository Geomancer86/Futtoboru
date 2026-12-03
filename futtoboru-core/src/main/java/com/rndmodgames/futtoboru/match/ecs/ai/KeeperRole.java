package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

/**
 * The keeper, or the outfielder who took over in goal (B-06 split of {@link DecisionSystem}): on the line between ball
 * and goal centre a few metres out; across to a shot's line arming a catch (a punch when the ball is high and an
 * opponent close); out for a loose ball near goal when he gets there first. Holding the ball he stands still and
 * releases it in time (the 1883 two-step law) with a throw to a free man, else a punt.
 */
final class KeeperRole {

    private final AiContext c;
    private final AiReading r;
    private final AiParams p;

    KeeperRole(AiContext c, AiReading r) {
        this.c = c;
        this.r = r;
        this.p = c.p;
    }

    /** A keeper holding the ball stands still and lets it go in time (the 1883 two-step law). Once per tick. */
    void keeperHolding(long tick) {
        PossessionComponent poss = c.poss;
        if (!poss.held) {
            return;
        }
        int h = c.byIndex(poss.holderIndex);
        if (h < 0) {
            return;
        }
        c.move[h].stop();
        if (c.act[h].armed() && c.act[h].intent != ActionIntent.KEEPER_CATCH) {
            return;
        }
        double steps = poss.carrySteps(c.ap.stepLengthM);
        if (tick - poss.lastTouchTick < c.keeperHoldTicks && steps < p.keeperReleaseSteps) {
            return;
        }
        BodyComponent b = c.body[h];
        PerceptionComponent pc = c.perception[h];
        int s = c.tactics[c.side[h]].attackSign;
        int best = -1;
        double bestScore = 0;
        for (int j = 0; j < c.cached; j++) {
            if (j == h || c.side[j] != c.side[h] || !c.onField(j)) {
                continue;
            }
            double d = AiGeometry.dist(b.x, b.y, pc.x[j], pc.y[j]);
            if (d < 8 || d > 30) {
                continue;
            }
            double open = r.nearestOpponent(pc, c.side[h], pc.x[j], pc.y[j]);
            double score = Math.min(1, open / 10) * (1 - d / 40);
            if (open > 7 && score > bestScore) {
                bestScore = score;
                best = j;
            }
        }
        if (best >= 0) {
            c.act[h].set(ActionIntent.THROW_IN, pc.x[best], pc.y[best], 0, 0.6, c.armTicks);
        } else {
            double ty = b.y >= 0 ? c.hw * 0.5 : -c.hw * 0.5;
            c.act[h].set(ActionIntent.CLEAR, c.clearX(b.x + s * 50, s), ty, 0, 1, c.armTicks);
        }
    }

    /** In play, ball not held: needs {@link AiReading#ranking} with {@code keeper = true} first. */
    void keeper(int i, boolean ourBall) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        ActionCommand ac = c.act[i];
        double hl = c.hl;
        double postY = c.postY;
        int s = c.tactics[c.side[i]].attackSign;
        double gx = -s * hl;
        double bx = pc.ballX;
        double by = pc.ballY;
        double d = AiGeometry.dist(b.x, b.y, bx, by);
        double depth = s * bx + hl; // ball's distance from his goal line
        boolean loose = !ourBall || d < 3;
        // a shot or a ball rolling toward goal
        double toward = -s * pc.ballVx;
        if (toward > 4 && depth < 40) {
            double tg = depth / toward;
            double yl = by + pc.ballVy * tg;
            if (tg < 2.5 && Math.abs(yl) < postY + 2) {
                c.go(i, gx + s * 0.6, AiGeometry.clamp(yl, -postY + 0.3, postY - 0.3), c.athlete[i].topSpeed);
                if (d < 7 && !ac.armed()) {
                    armSave(i, d);
                }
                return;
            }
        }
        // come out for a loose ball near goal when he is there first
        double tKeeper = loose && depth < p.keeperRushM && Math.abs(by) < 22 ? r.quickTime(pc, b.x, b.y, c.sprint(i)) : AiGeometry.INF;
        if (loose && depth < p.keeperRushM && Math.abs(by) < 22 && c.tMateBest + 0.3 > tKeeper
                && tKeeper < c.tOppBest - 0.2) {
            c.go(i, c.ix, c.iy, c.sprint(i));
            if (d < 3 && pc.ballZ < 2.5 && !ac.armed()) {
                armSave(i, d);
            }
            return;
        }
        if (d < 2.5 && pc.ballZ < 2.5 && !ac.armed() && depth < hl) {
            armSave(i, d);
        }
        keeperPosition(i);
    }

    private void armSave(int i, double d) {
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        int s = c.tactics[c.side[i]].attackSign;
        boolean crowded = r.nearestOpponent(pc, c.side[i], b.x, b.y) < 2.5;
        if (pc.ballZ > 1.9 && crowded) {
            c.act[i].set(ActionIntent.KEEPER_PUNCH, c.clampX(b.x + s * 25), pc.ballY >= 0 ? c.hw * 0.7 : -c.hw * 0.7,
                    0, 1, c.armTicks);
        } else {
            c.act[i].set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 2 * c.armTicks);
        }
    }

    /** On the line from the goal centre to the ball, a few metres out. */
    void keeperPosition(int i) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double gx = -s * c.hl;
        double ux = pc.ballX - gx;
        double uy = pc.ballY;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        double out = AiGeometry.clamp(0.12 * n, 0.8, 5);
        double tx = gx + ux / n * out;
        double ty = AiGeometry.clamp(uy / n * out, -c.postY, c.postY);
        c.go(i, tx, ty, Math.min(c.athlete[i].topSpeed * 0.7, 0.5 + 2 * AiGeometry.dist(b.x, b.y, tx, ty)));
    }
}
