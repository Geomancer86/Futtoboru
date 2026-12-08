package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionParams;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;

/**
 * The keeper, or the outfielder who took over in goal (B-06 split of {@link DecisionSystem}): on the line between ball
 * and goal centre a few metres out; across to a shot's line arming a catch (a punch when the ball is high and an
 * opponent close); out for a loose ball near goal when he gets there first. Holding the ball he stands still and
 * releases it in time (the 1883 two-step law) with a throw to a free man, else a punt.
 *
 * <p><b>B-01 the dive.</b> A shot that will cross his depth within {@link AiParams#keeperDiveLeadS}, on target or
 * near it, beyond what he reaches standing: he throws himself at the crossing point ({@link MoveCommand#dive}) with a
 * catch armed for the flight. Committed: in the air and on the ground after it he decides nothing (the flight, the
 * longer hand reach and the time to get up are the body's and the action's, B-01 in LocomotionSystem and
 * ActionSystem). Reads only his beliefs; no draws.
 */
final class KeeperRole {

    /** TAC-03 (placeholder D30): a long-kicking keeper's punt goes this much further per unit of throw weight off. */
    static final double PUNT_GAIN = 0.4;
    private static final int PENALTY_KICK = com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.PENALTY_KICK.ordinal();

    private final AiContext c;
    private final AiReading r;
    private final AiParams p;
    private final ActionParams ap;
    /**
     * S2-08 (B-12): he comes further for long balls into his half (hands anywhere in his own half, and the stage 2
     * keeper tree loaded; without trees the pre-stage-2 keeper).
     */
    private final boolean longRush;

    KeeperRole(AiContext c, AiReading r) {
        this.c = c;
        this.r = r;
        this.p = c.p;
        this.longRush = c.world.params().rules.keeperHandsOwnHalf() && c.p.trees.keeper() >= 0;
        this.ap = c.ap;
    }

    /** A keeper holding the ball stands still and lets it go in time (the 1883 two-step law). Once per tick. */
    void keeperHolding(long tick) {
        int h = holdingKeeper();
        if (h >= 0 && releaseDue(h, tick)) {
            release(h);
        }
    }

    /**
     * The keeper holding the ball, stopped, if he is free to decide this tick (no release armed, not diving); -1
     * otherwise. Once per tick.
     */
    int holdingKeeper() {
        PossessionComponent poss = c.poss;
        if (!poss.held) {
            return -1;
        }
        int h = c.byIndex(poss.holderIndex);
        if (h < 0) {
            return -1;
        }
        c.move[h].stop();
        if (c.act[h].armed() && c.act[h].intent != ActionIntent.KEEPER_CATCH) {
            return -1;
        }
        if (c.body[h].isDiving()) {
            return -1; // B-01: caught in a dive, he gets up before he lets it go
        }
        return h;
    }

    /** He has held the ball long enough, or his steps are nearly up. */
    boolean releaseDue(int h, long tick) {
        PossessionComponent poss = c.poss;
        double steps = poss.carrySteps(c.ap.stepLengthM);
        return tick - poss.lastTouchTick >= c.keeperHoldTicks || steps >= p.keeperReleaseSteps;
    }

    /** Lets the ball go now: a throw to a free back or half, else a punt. */
    void release(int h) {
        BodyComponent b = c.body[h];
        PerceptionComponent pc = c.perception[h];
        int s = c.tactics[c.side[h]].attackSign;
        int best = -1;
        double bestScore = 0;
        for (int j = 0; j < c.cached; j++) {
            if (j == h || c.side[j] != c.side[h] || !c.onField(j)) {
                continue;
            }
            double d = AiGeometry.dist(b.x, b.y, pc.x(j), pc.y(j));
            if (d < 8 || d > 30) {
                continue;
            }
            double open = r.nearestOpponent(pc, c.side[h], pc.x(j), pc.y(j));
            double score = Math.min(1, open / 10) * (1 - d / 40);
            if (open > 7 && score > bestScore) {
                bestScore = score;
                best = j;
            }
        }
        // TAC-03 "Keeper's ball: kick long" (and the "fist it out" note): a throw only to a man well free, else a
        // longer punt (the default tactic: unchanged)
        TacticKnobs tk = c.tacticOf(c.side[h]);
        double w = tk.neutral() ? 0 : tk.of(TacticKnobs.Knob.KEEPER_THROW_WEIGHT,
                com.rndmodgames.futtoboru.data.Position.GOALKEEPER);
        if (best >= 0 && (w >= 0 || bestScore >= -w)) {
            c.act[h].set(ActionIntent.THROW_IN, pc.x(best), pc.y(best), 0, 0.6, c.armTicks);
        } else {
            double ty = b.y >= 0 ? c.hw * 0.5 : -c.hw * 0.5;
            double reach = w < 0 ? 50 * (1 - PUNT_GAIN * w) : 50;
            c.act[h].set(ActionIntent.CLEAR, c.clearX(b.x + s * reach, s), ty, 0, 1, c.armTicks);
        }
    }

    /** In play, ball not held: needs {@link AiReading#ranking} with {@code keeper = true} first. */
    void keeper(int i, boolean ourBall) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        ActionCommand ac = c.act[i];
        if (b.isDiving()) {
            c.move[i].stop(); // B-01: committed to the dive, in the air or getting up
            return;
        }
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
                // CAL-25: facing a penalty kick nobody has touched since, he holds his ground and dives late
                boolean penalty = c.play.directFrom == PENALTY_KICK && c.play.restartTeam != c.side[i];
                if (dive(i, depth, toward, s, hl, postY, penalty ? p.penaltyKeeperDiveLeadS : p.keeperDiveLeadS)) {
                    return;
                }
                if (penalty) {
                    c.move[i].stop();
                    if (d < 7 && !ac.armed()) {
                        armSave(i, d);
                    }
                    return;
                }
                c.go(i, gx + s * 0.6, AiGeometry.clamp(yl, -postY + 0.3, postY - 0.3), c.athlete[i].topSpeed);
                if (d < 7 && !ac.armed()) {
                    armSave(i, d);
                }
                return;
            }
        }
        // come out for a loose ball near goal when he is there first; S2-08 (B-12): where he may handle in his own
        // half (until 1912), a long ball played into his half from the other side brings him further out
        double rushM = p.keeperRushM;
        if (longRush && !ourBall && toward > p.keeperLongBallMps && depth < hl) {
            rushM = Math.max(rushM, AiGeometry.lerp(p.keeperLongRushMinM, p.keeperLongRushMaxM, c.skill[i].rushingOut));
        }
        rushM *= 1 - keeperHome(i); // ENG-SIGHT-c: in fog and dusk he comes out less far
        double tKeeper = loose && depth < rushM && Math.abs(by) < 22 ? r.quickTime(pc, b.x, b.y, c.sprint(i)) : AiGeometry.INF;
        if (loose && depth < rushM && Math.abs(by) < 22 && c.tMateBest + 0.3 > tKeeper
                && tKeeper < c.tOppBest - AiGeometry.lerp(p.rushMarginWorstS, p.rushMarginBestS, c.skill[i].rushingOut)) {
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

    /**
     * B-01: dive now if the shot (believed) crosses his depth within the lead time, on target or near it, low enough to
     * reach, and wider of him than his standing reach. True if he dived.
     */
    private boolean dive(int i, double depth, double toward, int s, double hl, double postY, double leadS) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        double myDepth = s * b.x + hl;
        double t = (depth - myDepth) / toward; // the ball reaches his depth
        if (t <= 0 || t > leadS) {
            return false;
        }
        double yAt = pc.ballY + pc.ballVy * t;
        double zAt = pc.ballZ + pc.ballVz * t - 0.5 * c.world.params().gravity * t * t;
        double tLine = depth / toward;
        double yLine = pc.ballY + pc.ballVy * tLine;
        if (Math.abs(yLine) > postY + 0.5 || zAt > ap.handMaxZ + ap.keeperJumpMaxM) {
            return false; // going wide or over: let it go
        }
        double lateral = yAt - b.y;
        double gap = Math.abs(lateral);
        if (gap <= b.radius + ap.handReachM) {
            return false; // he takes it standing
        }
        double fwd = AiGeometry.clamp(depth - myDepth, 0, 1) * 0.3; // a little toward the ball, never back
        c.move[i].set(s * fwd, lateral >= 0 ? 1 : -1);
        c.move[i].dive = true;
        c.act[i].set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, Math.max(c.armTicks, diveArmTicks()));
        return true;
    }

    /** A catch armed for the whole flight and a tick more. */
    private int diveArmTicks() {
        return (int) Math.round(c.world.params().body.diveFlightS * c.world.params().tickHz) + 2;
    }

    private void armSave(int i, double d) {
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        int s = c.tactics[c.side[i]].attackSign;
        // B-14: a keeper who commands his area catches among bodies; a timid one punches
        boolean crowded = r.nearestOpponent(pc, c.side[i], b.x, b.y)
                < p.areaControlCrowdM * (1.5 - c.skill[i].areaControl);
        if (pc.ballZ > 1.9 && crowded) {
            c.act[i].set(ActionIntent.KEEPER_PUNCH, c.clampX(b.x + s * 25), pc.ballY >= 0 ? c.hw * 0.7 : -c.hw * 0.7,
                    0, 1, c.armTicks);
        } else {
            c.act[i].set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 2 * c.armTicks);
        }
    }

    /** On the line from the goal centre to the ball, a few metres out. */
    /**
     * ENG-SIGHT-c: the share of his ground the keeper gives up (the sight adaptation's {@code keeperHome}); 0 for any
     * tactic without it, so he plays as before.
     */
    private double keeperHome(int i) {
        TacticKnobs tk = c.tacticOf(c.side[i]);
        return tk.neutral() ? 0
                : AiGeometry.clamp01(tk.of(TacticKnobs.Knob.KEEPER_HOME, com.rndmodgames.futtoboru.data.Position.GOALKEEPER));
    }

    void keeperPosition(int i) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double gx = -s * c.hl;
        double ux = pc.ballX - gx;
        double uy = pc.ballY;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        double out = AiGeometry.clamp(0.12 * n * (1 + p.areaPositioningGain * (c.skill[i].areaPositioning - 0.5)),
                0.8, 5); // B-14: area positioning narrows the angle
        out *= 1 - keeperHome(i); // ENG-SIGHT-c: nearer his line when he cannot see the play well
        double tx = gx + ux / n * out;
        double ty = AiGeometry.clamp(uy / n * out, -c.postY, c.postY);
        c.go(i, tx, ty, Math.min(c.athlete[i].topSpeed * 0.7, 0.5 + 2 * AiGeometry.dist(b.x, b.y, tx, ty)));
    }
}
