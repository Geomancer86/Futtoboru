package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * Dead balls (B-06 split of {@link DecisionSystem}), read from the laws' {@link PlayStateComponent}: one taker of the
 * restart side (kick-off: the kicker slot; throw-in and free kick: the nearest outfielder; penalty kick: the side's
 * penalty man, ECS-PEN-TAKER, else the nearest outfielder; goal kick: the nearest back; corner: the nearest forward)
 * goes to the ball and plays it once the restart is ready; everybody else takes position (kick-off: own half, the
 * other side ten yards off; corner: forwards in the goalmouth; penalty kick: six yards behind the ball) and plays
 * nothing.
 */
final class SetPieceRole {

    /** ECS-PEN-TAKER: the 1891 law: at a penalty kick the other men stand at least this far behind the ball (yd). */
    static final double PENALTY_STAND_BACK_YD = 6;

    private final AiContext c;
    private final AiReading r;
    private final OffBallRole offBall;
    private final KeeperRole keeper;
    private final AiParams p;

    SetPieceRole(AiContext c, AiReading r, OffBallRole offBall, KeeperRole keeper) {
        this.c = c;
        this.r = r;
        this.offBall = offBall;
        this.keeper = keeper;
        this.p = c.p;
    }

    /** Once per tick at a dead ball: the restart side's taker for this restart. */
    void pickTaker() {
        PlayStateComponent play = c.play;
        if (play.restartTeam() == null) {
            return;
        }
        TeamTacticsComponent tc = c.tactics[play.restartTeam];
        if (tc.takerForRestart == play.readyTick) {
            return;
        }
        int team = tc.team.ordinal();
        int pick = -1;
        if (play.restartType() == RestartType.KICK_OFF) {
            pick = tc.playerIn(tc.shape.kickerSlot());
            if (pick >= 0 && !c.onField(c.member[team][pick])) {
                pick = -1;
            }
        } else if (play.restartType() == RestartType.PENALTY_KICK) {
            // ECS-PEN-TAKER: the sheet's penalty man, else the next of the side's order still on the field
            for (int k : tc.penaltyOrder) {
                int j = c.member[team][k];
                if (j >= 0 && c.onField(j)) {
                    pick = k;
                    break;
                }
            }
        }
        if (pick < 0) {
            double best = AiGeometry.INF;
            for (int pass = 0; pass < 2 && pick < 0; pass++) {
                for (int k = 0; k < 11; k++) {
                    int j = c.member[team][k];
                    if (j < 0 || !c.onField(j)) {
                        continue;
                    }
                    int slot = tc.slotOf[k];
                    Position.Line line = tc.shape.slot(slot).position().getLine();
                    boolean fits;
                    switch (play.restartType()) {
                        case GOAL_KICK:
                            fits = line == Position.Line.BACK || pass == 1;
                            break;
                        case CORNER_KICK:
                        case KICK_OFF:
                            fits = line == Position.Line.FORWARD || pass == 1 && slot != 0;
                            break;
                        default:
                            fits = slot != 0 || pass == 1;
                            break;
                    }
                    if (!fits) {
                        continue;
                    }
                    double d = AiGeometry.dist(c.body[j].x, c.body[j].y, play.restartX, play.restartY);
                    if (d < best) {
                        best = d;
                        pick = k;
                    }
                }
            }
        }
        tc.restartTaker = pick;
        tc.takerForRestart = play.readyTick;
    }

    /** Once per tick at a dead ball: nobody but the taker keeps an armed action. */
    void cancelNonTakers() {
        for (int i = 0; i < c.cached; i++) {
            if (c.act[i].armed() && !isTaker(i)) {
                c.act[i].cancel();
            }
        }
    }

    private boolean isTaker(int i) {
        PlayStateComponent play = c.play;
        if (play.restartTeam < 0) {
            return false;
        }
        TeamTacticsComponent tc = c.tactics[play.restartTeam];
        return c.side[i] == tc.team.ordinal() && tc.restartTaker == c.body[i].slot
                && tc.takerForRestart == play.readyTick;
    }

    void deadBall(int i, int slot, long tick) {
        BodyComponent b = c.body[i];
        PlayStateComponent play = c.play;
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        int s = tc.attackSign;
        boolean ours = play.restartTeam == c.side[i];
        if (isTaker(i)) {
            takeRestart(i, s, tick);
            return;
        }
        if (slot == 0) {
            keeper.keeperPosition(i);
            return;
        }
        offBall.anchor(i, slot, ours, play.restartX, play.restartY);
        double tx = c.ax;
        double ty = c.ay;
        Position.Line line = tc.shape.slot(slot).position().getLine();
        switch (play.restartType()) {
            case KICK_OFF:
                if (s * tx > -1.5) {
                    tx = -s * 1.5;
                }
                if (!ours) {
                    double d = AiGeometry.dist(tx, ty, 0, 0);
                    double ring = 10 * 0.9144 + 1.5;
                    if (d < ring) {
                        double k = d < 1e-6 ? 1 : ring / d;
                        tx = d < 1e-6 ? -s * ring : tx * k;
                        ty = d < 1e-6 ? 0 : ty * k;
                    }
                }
                break;
            case CORNER_KICK:
                if (ours && line == Position.Line.FORWARD) {
                    double gx = s * c.hl;
                    tx = gx - s * (6 + 6 * Math.abs(tc.shape.slot(slot).lateral()));
                    ty = tc.shape.slot(slot).lateral() * 14 * s;
                } else if (!ours && line != Position.Line.FORWARD) {
                    double gx = -s * c.hl;
                    tx = gx + s * (4 + 4 * Math.abs(tc.shape.slot(slot).lateral()));
                    ty = -tc.shape.slot(slot).lateral() * 12 * s;
                }
                break;
            case PENALTY_KICK: {
                // ECS-PEN-TAKER: 1891 law: everybody but the taker and the keeper stands at least six yards behind
                // the ball (before this, men at their places stood over the spot and blocked nearly every kick)
                int kickSign = ours ? s : -s;
                double limit = kickSign * play.restartX - (PENALTY_STAND_BACK_YD * 0.9144 + 1.0);
                if (kickSign * tx > limit) {
                    tx = kickSign * limit;
                }
                break;
            }
            default:
                break;
        }
        c.go(i, tx, ty, AiGeometry.dist(b.x, b.y, tx, ty) > 15 ? 0.8 * c.athlete[i].topSpeed : c.cruise(i));
    }

    private void takeRestart(int i, int s, long tick) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        PlayStateComponent play = c.play;
        double hl = c.hl;
        double hw = c.hw;
        double sx = play.restartX;
        double sy = play.restartY;
        ActionIntent intent;
        double tx;
        double ty;
        double tz = 0;
        double power = 0.5;
        switch (play.restartType()) {
            case KICK_OFF: {
                intent = ActionIntent.PASS;
                int mate = nearestMate(i, sx, sy, 4, 25);
                tx = mate >= 0 ? pc.x(mate) + s * 3 : sx + s * 8;
                ty = mate >= 0 ? pc.y(mate) : 6;
                break;
            }
            case THROW_IN: {
                intent = ActionIntent.THROW_IN;
                int mate = throwMate(i, sx, sy, 25);
                // no open man: up the line, out of his own corner
                tx = mate >= 0 ? pc.x(mate) : c.clampX(s * Math.max(s * sx + 12, -hl + p.throwOwnLineMarginM));
                ty = mate >= 0 ? pc.y(mate) : sy * 0.7;
                power = 0.6;
                break;
            }
            case GOAL_KICK:
                intent = ActionIntent.CLEAR;
                tx = c.clearX(sx + s * 45, s);
                ty = sy >= 0 ? hw * 0.5 : -hw * 0.5;
                power = 1;
                break;
            case FREE_KICK:
            case PENALTY_KICK: {
                double fwd = s * sx;
                if (play.restartType() == RestartType.PENALTY_KICK || play.restartGoalDirect && fwd > hl - 25) {
                    intent = ActionIntent.SHOT;
                    tx = s * hl;
                    ty = r.keeperSideAim(i);
                    tz = 0.6;
                    power = 0.9;
                } else if (fwd < -hl / 3) {
                    intent = ActionIntent.CLEAR;
                    tx = c.clearX(sx + s * 45, s);
                    ty = sy >= 0 ? hw * 0.5 : -hw * 0.5;
                    power = 1;
                } else if (fwd > hl - 35) {
                    // indirect near goal (every free kick in 1888-89): lift it into the goalmouth
                    intent = ActionIntent.CROSS;
                    tx = s * (hl - 7);
                    ty = 0;
                    tz = 1.7;
                } else {
                    intent = ActionIntent.PASS;
                    int mate = openMate(i, sx, sy, 30);
                    tx = mate >= 0 ? pc.x(mate) : c.clampX(sx + s * 15);
                    ty = mate >= 0 ? pc.y(mate) : sy;
                }
                break;
            }
            default: // corner
                intent = ActionIntent.CROSS;
                tx = s * (hl - 6);
                ty = sy > 0 ? -1.5 : 1.5;
                tz = 1.7;
                break;
        }
        // stand just behind the ball, facing the target
        double ux = tx - sx;
        double uy = ty - sy;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        double back = intent == ActionIntent.THROW_IN ? b.radius + 0.3 : b.radius + 0.25;
        double px = sx - ux / n * back;
        double py = sy - uy / n * back;
        double d = AiGeometry.dist(b.x, b.y, px, py);
        if (!play.restartReady(tick) || d > 0.6) {
            c.go(i, px, py, d > 8 ? 0.85 * c.athlete[i].topSpeed : Math.max(1.0, c.cruise(i)));
            return;
        }
        c.go(i, sx, sy, 1.5);
        if (!c.act[i].armed()) {
            c.act[i].set(intent, tx, ty, tz, power, c.armTicks).setPiece = play.restartType().ordinal(); // B-14
        }
    }

    private int nearestMate(int i, double x, double y, double min, double max) {
        PerceptionComponent pc = c.perception[i];
        int best = -1;
        double bd = max;
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.tactics[c.side[i]].slotOf[c.body[j].slot] == 0) {
                continue;
            }
            double d = AiGeometry.dist(x, y, pc.x(j), pc.y(j));
            if (d >= min && d < bd) {
                bd = d;
                best = j;
            }
        }
        return best;
    }

    /**
     * FIX-DEADBALL: the open team-mate for a throw-in, never one deep by his own goal line or back toward it from his
     * own half (such throws ran on over his own goal line: a corner given away); -1 = none, throw up the line.
     */
    private int throwMate(int i, double x, double y, double max) {
        int s = c.tactics[c.side[i]].attackSign;
        PerceptionComponent pc = c.perception[i];
        int best = -1;
        double bs = 0;
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.tactics[c.side[i]].slotOf[c.body[j].slot] == 0) {
                continue;
            }
            double fwdJ = s * pc.x(j);
            if (fwdJ < -c.hl + p.throwOwnLineMarginM || s * x < 0 && fwdJ < s * x - p.throwBackM) {
                continue;
            }
            double d = AiGeometry.dist(x, y, pc.x(j), pc.y(j));
            if (d < 4 || d > max) {
                continue;
            }
            double score = AiGeometry.clamp01(r.nearestOpponent(pc, c.side[i], pc.x(j), pc.y(j)) / 6) * (1 - d / (max + 10));
            if (score > bs) {
                bs = score;
                best = j;
            }
        }
        return best;
    }

    private int openMate(int i, double x, double y, double max) {
        PerceptionComponent pc = c.perception[i];
        int best = -1;
        double bs = 0;
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.tactics[c.side[i]].slotOf[c.body[j].slot] == 0) {
                continue;
            }
            double d = AiGeometry.dist(x, y, pc.x(j), pc.y(j));
            if (d < 4 || d > max) {
                continue;
            }
            double score = AiGeometry.clamp01(r.nearestOpponent(pc, c.side[i], pc.x(j), pc.y(j)) / 6) * (1 - d / (max + 10));
            if (score > bs) {
                bs = score;
                best = j;
            }
        }
        return best;
    }
}
