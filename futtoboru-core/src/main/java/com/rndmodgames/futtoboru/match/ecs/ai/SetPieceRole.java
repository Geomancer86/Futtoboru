package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtLeaves;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtLibrary;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtRunner;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtTree;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * Dead balls (B-06 split of {@link DecisionSystem}), read from the laws' {@link PlayStateComponent}: one taker of the
 * restart side (kick-off: the kicker slot; throw-in and free kick: the nearest outfielder; penalty kick: the side's
 * penalty man, ECS-PEN-TAKER, else the nearest outfielder; goal kick: the nearest back; corner: the nearest forward)
 * goes to the ball and plays it once the restart is ready; everybody else takes position (kick-off: own half, the
 * other side ten yards off; corner: forwards in the goalmouth; penalty kick: six yards behind the ball) and plays
 * nothing.
 *
 * <p><b>B-06H stage 2 (MATCH_AI_HYBRID 5).</b> Where {@code AiParams#trees} has a tree for the restart and side, the
 * man plays it instead ({@link BtRunner}; this class is the leaf host): the restart side's tree may pick the taker by
 * a rating among slot lines near the ball (B-13); both sides' trees send their best men by a rating to named
 * positions (two corner balls to near and far post, the goalmouth at an indirect free kick); the other side stands
 * the season's distance from the ball ({@link RulesProfile#restartDistanceYd}). A tree that fails (an era gate off)
 * leaves the man to the built-in routine for that think; one that succeeds starts over at his next think while the
 * ball is dead (an armed kick is kept). The keeper holding the ball plays the keeper's tree each tick
 * ({@link #keeperHolding}, B-12).
 *
 * <p><b>TAC66-12.</b> The sheet's named corner, free-kick and long-throw men ({@link NamedTakers}) take those dead balls
 * (free kicks and throw-ins near the goal attacked); a named man no longer on the field leaves it to the best by
 * attribute. The tactic's routine ({@link TacticKnobs#routine}) picks the restart side's tree
 * ({@code engine/trees/*_<routine>.json}); with no names and no routine every pick is as before.
 */
final class SetPieceRole implements BtLeaves.Host {

    /** ECS-PEN-TAKER: the 1891 law: at a penalty kick the other men stand at least this far behind the ball (yd). */
    static final double PENALTY_STAND_BACK_YD = 6;
    /** 1891 law: the keeper may advance no more than six yards from his goal line at a penalty kick (yd). */
    static final double PENALTY_KEEPER_MAX_YD = 6;
    private static final double YARD = 0.9144;

    /** B-13: a direct free kick within this distance of the goal line is a shot. */
    static final double SHOT_RANGE_M = 25;
    /** ERA-25 (placeholder D30): the free-kick specialist's range for a direct shot. */
    static final double SPECIALIST_SHOT_RANGE_M = 32;
    /**
     * TAC66-12 (placeholder D30): a named free-kick or long-throw man takes the dead ball when it is this near the goal
     * line his side attacks (the trees' "near" zone).
     */
    static final double NAMED_NEAR_GOAL_M = 35;

    private final AiContext c;
    private final AiReading r;
    private final OffBallRole offBall;
    private final KeeperRole keeper;
    private final AiParams p;
    private final BtLibrary trees;
    private final BtRunner runner;
    private final RulesProfile rules;

    // the man a tree runs for in this call, and the aim of his kick (scratch, no allocation)
    private int curSlot;
    private int curSign;
    private long curTick;
    private BtTree curTree;
    private ActionIntent aIntent = ActionIntent.NONE;
    private double aTx, aTy, aTz, aPower;
    /** A named position in the world ({@link #spot}). */
    private double spotX, spotY;

    SetPieceRole(AiContext c, AiReading r, OffBallRole offBall, KeeperRole keeper) {
        this.c = c;
        this.r = r;
        this.offBall = offBall;
        this.keeper = keeper;
        this.p = c.p;
        this.trees = c.p.trees;
        this.runner = new BtRunner(c.world.params().tickHz);
        this.rules = c.world.params().rules;
    }

    /** Once per tick at a dead ball: the restart side's taker for this restart, and the trees' named positions. */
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
            pick = tc.playerIn(tc.kickerSlot());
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
        // TAC66-12: the tactic's routine picks the restart side's tree (no routine: the base tree, as before)
        int forTree = trees.find(play.restartType, BtTree.SIDE_FOR, tc.knobs().routine(play.restartType));
        if (pick < 0) {
            pick = named(team, tc); // TAC66-12: the sheet's corner, free-kick or long-throw man
        }
        if (pick < 0 && play.restartType() == RestartType.FREE_KICK && tc.knobs().freeKickSpecialist()) {
            pick = specialist(team, tc); // ERA-25: the side's free-kick man walks over to take it, wherever it is
        }
        if (pick < 0 && forTree >= 0 && trees.tree(forTree).takerRating != null
                && play.restartType() != RestartType.KICK_OFF) {
            pick = ratedTaker(trees.tree(forTree), team, tc); // B-13: by rating among his lines near the ball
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
                    Position.Line line = tc.slot(slot).position().getLine();
                    boolean fits;
                    switch (play.restartType()) {
                        case GOAL_KICK:
                            fits = line == Position.Line.BACK || pass == 1;
                            break;
                        case CORNER_KICK:
                        case KICK_OFF:
                            fits = line == Position.Line.FORWARD || pass == 1 && !tc.keeperSlot(slot);
                            break;
                        default:
                            fits = !tc.keeperSlot(slot) || pass == 1;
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
        assign(team, forTree, play.readyTick);
        // TAC66-27: the defending side's corner set-up picks its tree (none: the base tree, as before)
        assign(1 - team, againstTree(1 - team), play.readyTick);
    }

    /**
     * ERA-25 "free-kick specialist": the outfielder on the field with the best free kicks (ties: the lower sheet place),
     * -1 none.
     */
    private int specialist(int team, TeamTacticsComponent tc) {
        int pick = -1;
        double best = -1;
        for (int k = 0; k < 11; k++) {
            int j = c.member[team][k];
            if (j < 0 || !c.onField(j)) {
                continue;
            }
            int slot = tc.slotOf[k];
            if (slot == TeamTacticsComponent.NO_SLOT || tc.keeperSlot(slot)) {
                continue;
            }
            double u = c.skill[j].freeKicks;
            if (u > best) {
                best = u;
                pick = k;
            }
        }
        return pick;
    }

    /**
     * TAC66-12: the man the sheet names for this restart (corner; free kick or throw-in within
     * {@link #NAMED_NEAR_GOAL_M} of the goal attacked), or, when he is not on the field (injured, substituted, sent
     * off), the outfielder on it with the best rating for the kick; -1 when nobody is named for it (the rules before
     * TAC66-12 pick).
     */
    private int named(int team, TeamTacticsComponent tc) {
        NamedTakers nt = tc.takers;
        if (nt.none()) {
            return -1;
        }
        PlayStateComponent play = c.play;
        boolean near = tc.attackSign * play.restartX > c.hl - NAMED_NEAR_GOAL_M;
        int slot;
        String rating;
        switch (play.restartType()) {
            case CORNER_KICK:
                slot = nt.corner();
                rating = "cornerKicks";
                break;
            case FREE_KICK:
                slot = near ? nt.freeKick() : -1;
                rating = "freeKicks";
                break;
            case THROW_IN:
                slot = near ? nt.longThrow() : -1;
                rating = "throwIns";
                break;
            default:
                return -1;
        }
        if (slot < 0) {
            return -1;
        }
        return present(team, tc, slot) ? slot : bestBy(team, tc, rating);
    }

    /** TAC66-12: the man named at original slot {@code k} still plays outfield (not off, hurt, replaced, in goal). */
    private boolean present(int team, TeamTacticsComponent tc, int k) {
        int j = k < 11 ? c.member[team][k] : -1;
        if (j < 0 || !c.onField(j) || (tc.replacedMask & (1 << k)) != 0
                || c.injury[j] != null && c.injury[j].state == com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent.PASSENGER) {
            return false;
        }
        int slot = tc.slotOf[k];
        return slot != TeamTacticsComponent.NO_SLOT && !tc.keeperSlot(slot);
    }

    /** TAC66-12: the outfielder on the field with the best {@code rating} (ties: the lower sheet place), -1 none. */
    private int bestBy(int team, TeamTacticsComponent tc, String rating) {
        int pick = -1;
        double best = -1;
        for (int k = 0; k < 11; k++) {
            int j = c.member[team][k];
            if (j < 0 || !c.onField(j)) {
                continue;
            }
            int slot = tc.slotOf[k];
            if (slot == TeamTacticsComponent.NO_SLOT || tc.keeperSlot(slot)) {
                continue;
            }
            double u = rating(c.skill[j], rating);
            if (u > best) {
                best = u;
                pick = k;
            }
        }
        return pick;
    }

    /**
     * B-13: the restart side's taker by the tree's rating: the best of its slot lines within {@code nearM} of the
     * ball (ties: the nearer, then the lower sheet place); -1 none (the built-in rule picks).
     */
    private int ratedTaker(BtTree tree, int team, TeamTacticsComponent tc) {
        PlayStateComponent play = c.play;
        TacticKnobs tk = tc.knobs();
        boolean bestKicker = !tk.neutral() && tk.value(TacticKnobs.Knob.CORNER_TAKER_HALF_BACK) < 0;
        int pick = -1;
        double bestU = -1;
        double bestD = AiGeometry.INF;
        for (int k = 0; k < 11; k++) {
            int j = c.member[team][k];
            if (j < 0 || !c.onField(j)) {
                continue;
            }
            int slot = tc.slotOf[k];
            Position.Line line = slot == TeamTacticsComponent.NO_SLOT ? null : tc.slot(slot).position().getLine();
            // TAC-03 "Corners and throws: best kicker": any outfielder by the tree's rating, not only its lines
            boolean anyLine = bestKicker && line != null && line != Position.Line.GOAL;
            if (line == null || !anyLine && !inPool(tree, line)) {
                continue;
            }
            double d = AiGeometry.dist(c.body[j].x, c.body[j].y, play.restartX, play.restartY);
            if (d > tree.takerNearM) {
                continue;
            }
            double u = rating(c.skill[j], tree.takerRating);
            if (u > bestU || u == bestU && d < bestD) {
                bestU = u;
                bestD = d;
                pick = k;
            }
        }
        return pick;
    }

    private static boolean inPool(BtTree tree, Position.Line line) {
        for (int k = 0; k < tree.takerPool.size(); k++) {
            if (tree.takerPool.get(k).equals(line.name())) {
                return true;
            }
        }
        return false;
    }

    /**
     * New restart: every man of side {@code team} leaves his old tree; if the side has a tree with named positions,
     * each position (in file order) takes the best outfielder left by its rating (ties: the lower sheet place), never
     * the taker or the keeper.
     */
    private void assign(int team, int treeIndex, long readyTick) {
        TeamTacticsComponent tc = c.tactics[team];
        for (int k = 0; k < 11; k++) {
            int j = c.member[team][k];
            if (j >= 0) {
                c.brain[j].btEnd();
                c.brain[j].btRestart = readyTick;
            }
        }
        if (treeIndex < 0 || tc == null) {
            return;
        }
        BtTree tree = trees.tree(treeIndex);
        boolean ours = c.play.restartTeam == team;
        for (int q = 0; q < tree.positions.size(); q++) {
            int best = -1;
            double bestU = -1;
            for (int k = 0; k < 11; k++) {
                int j = c.member[team][k];
                if (j < 0 || !c.onField(j) || tc.keeperSlot(tc.slotOf[k]) || tc.slotOf[k] == TeamTacticsComponent.NO_SLOT
                        || c.brain[j].btSpot >= 0 || ours && tc.restartTaker == k) {
                    continue;
                }
                double u = rating(c.skill[j], tree.assign.get(q));
                if (u > bestU) {
                    bestU = u;
                    best = j;
                }
            }
            if (best >= 0) {
                c.brain[best].btSpot = q;
            }
        }
    }

    /** A rating of {@code BtCompiler#RATINGS} by name (names checked at load; no allocation). */
    static double rating(SkillComponent s, String name) {
        switch (name) {
            case "kicking": return s.kicking;
            case "technique": return s.technique;
            case "heading": return s.heading;
            case "handling": return s.handling;
            case "dribbling": return s.dribbling;
            case "tackling": return s.tackling;
            case "concentration": return s.concentration;
            case "jumping": return s.jumping;
            case "courage": return s.courage;
            case "determination": return s.determination;
            case "leadership": return s.leadership;
            case "perception": return s.perception;
            case "positioning": return s.positioning;
            case "teamwork": return s.teamwork;
            case "longShots": return s.longShots;
            case "trickShots": return s.trickShots;
            case "oneTwos": return s.oneTwos;
            case "freeKicks": return s.freeKicks;
            case "cornerKicks": return s.cornerKicks;
            case "penaltyKicks": return s.penaltyKicks;
            case "throwIns": return s.throwIns;
            case "marking": return s.marking;
            case "areaControl": return s.areaControl;
            case "punching": return s.punching;
            case "rushingOut": return s.rushingOut;
            case "areaPositioning": return s.areaPositioning;
            default: throw new IllegalArgumentException("unknown rating " + name);
        }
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
        PlayStateComponent play = c.play;
        boolean ours = play.restartTeam == c.side[i];
        // TAC66-12: the restart side plays its routine's tree (the same pick as pickTaker)
        int t = ours ? trees.find(play.restartType, BtTree.SIDE_FOR, c.tactics[c.side[i]].knobs().routine(play.restartType))
                : againstTree(c.side[i]);
        c.brain[i].dutyEnd(); // TAC66-27b: a set-up's leaves give him his corner duty again at each think
        if (t >= 0) {
            BtTree tree = trees.tree(t);
            int root = isTaker(i) ? tree.takerRoot : tree.othersRoot;
            if (root >= 0) {
                BrainComponent br = c.brain[i];
                if (br.btRestart != play.readyTick) {
                    br.btEnd(); // defensive: pickTaker resets both sides at each new restart
                    br.btRestart = play.readyTick;
                }
                curSlot = slot;
                curSign = c.tactics[c.side[i]].attackSign;
                curTick = tick;
                curTree = tree;
                if (runner.tick(tree, t, root, br, this, i, tick, c.btRng[i]) != BtLeaves.FAILURE) {
                    return;
                }
                // an era gate off, or a routine that gave up: the built-in routine this think
            }
        }
        builtIn(i, slot, tick);
    }

    /** TAC66-27: the tree side {@code team} plays against the other side's restart: its set-up's, else the base. */
    private int againstTree(int team) {
        PlayStateComponent play = c.play;
        TeamTacticsComponent tc = c.tactics[team];
        int routine = tc == null ? 0 : tc.knobs().defenceRoutine(play.restartType);
        return trees.find(play.restartType, BtTree.SIDE_AGAINST, routine);
    }

    /** The routines before trees: the taker takes it, the keeper keeps goal, the rest take position. */
    private void builtIn(int i, int slot, long tick) {
        if (isTaker(i)) {
            takeRestart(i, c.tactics[c.side[i]].attackSign, tick);
            return;
        }
        if (c.tactics[c.side[i]].keeperSlot(slot)) {
            keeper.keeperPosition(i);
            return;
        }
        position(i, slot, false);
    }

    /**
     * A man not taking the restart, outfield: his built-in place for this restart; {@code retreat}: kept the season's
     * distance from the ball when he is of the other side at a free kick or corner (stage 2).
     */
    private void position(int i, int slot, boolean retreat) {
        BodyComponent b = c.body[i];
        PlayStateComponent play = c.play;
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        int s = tc.attackSign;
        boolean ours = play.restartTeam == c.side[i];
        offBall.anchor(i, slot, ours, play.restartX, play.restartY);
        double tx = c.ax;
        double ty = c.ay;
        Position.Line line = tc.slot(slot).position().getLine();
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
                    tx = gx - s * (6 + 6 * Math.abs(tc.slot(slot).lateral()));
                    ty = tc.slot(slot).lateral() * 14 * s;
                } else if (!ours && line != Position.Line.FORWARD) {
                    double gx = -s * c.hl;
                    tx = gx + s * (4 + 4 * Math.abs(tc.slot(slot).lateral()));
                    ty = -tc.slot(slot).lateral() * 12 * s;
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
        if (retreat) {
            goRetreating(i, tx, ty);
            return;
        }
        c.go(i, tx, ty, AiGeometry.dist(b.x, b.y, tx, ty) > 15 ? 0.8 * c.athlete[i].topSpeed : c.cruise(i));
    }

    /**
     * Stage 2: to (tx, ty), but a man of the other side at a free kick or corner stays the season's restart distance
     * from the ball (out along the line from the ball; straight back toward his goal when on the spot).
     */
    private void goRetreating(int i, double tx, double ty) {
        PlayStateComponent play = c.play;
        RestartType rt = play.restartType();
        if (play.restartTeam != c.side[i] && (rt == RestartType.FREE_KICK || rt == RestartType.CORNER_KICK)) {
            double ring = rules.restartDistanceYd() * YARD + p.retreatMarginM;
            double dx = tx - play.restartX;
            double dy = ty - play.restartY;
            double d = Math.sqrt(dx * dx + dy * dy);
            if (d < ring) {
                if (d < 1e-6) {
                    tx = play.restartX - c.tactics[c.side[i]].attackSign * ring;
                } else {
                    tx = play.restartX + dx / d * ring;
                    ty = play.restartY + dy / d * ring;
                }
                tx = c.clampX(tx);
                ty = c.clampY(ty);
            }
        }
        BodyComponent b = c.body[i];
        c.go(i, tx, ty, AiGeometry.dist(b.x, b.y, tx, ty) > 15 ? 0.8 * c.athlete[i].topSpeed : c.cruise(i));
    }

    private void takeRestart(int i, int s, long tick) {
        aimBuiltIn(i, s);
        strike(i, tick);
    }

    /** The built-in aim of the restart (before trees), into the scratch aim. */
    private void aimBuiltIn(int i, int s) {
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
                    tz = c.crossZ(c.side[i], tx, ty); // B-11: lower when the side heads little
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
                tz = c.crossZ(c.side[i], tx, ty); // B-11
                break;
        }
        aim(intent, tx, ty, tz, power);
    }

    private void aim(ActionIntent intent, double tx, double ty, double tz, double power) {
        aIntent = intent;
        aTx = tx;
        aTy = ty;
        aTz = tz;
        aPower = power;
    }

    /**
     * Plays the aimed restart: stand just behind the ball facing the target and, once the laws say the restart is
     * ready, arm the kick. RUNNING while he gets there or waits, SUCCESS once armed.
     */
    private int strike(int i, long tick) {
        BodyComponent b = c.body[i];
        PlayStateComponent play = c.play;
        double sx = play.restartX;
        double sy = play.restartY;
        ActionIntent intent = aIntent;
        double tx = aTx;
        double ty = aTy;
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
            return BtLeaves.RUNNING;
        }
        c.go(i, sx, sy, 1.5);
        if (!c.act[i].armed()) {
            c.act[i].set(intent, tx, ty, aTz, aPower, c.armTicks).setPiece = play.restartType().ordinal(); // B-14
        }
        return BtLeaves.SUCCESS;
    }

    /** ERA-25: a free kick of a side with the specialist (its taker is the specialist, {@link #pickTaker}). */
    private boolean specialistKick() {
        PlayStateComponent play = c.play;
        return play.restartType() == RestartType.FREE_KICK && play.restartTeam() != null
                && c.tactics[play.restartTeam].knobs().freeKickSpecialist();
    }

    // ---- the leaves (B-06H stage 2) ------------------------------------------------------------------------------

    @Override
    public int leaf(int leaf, int arg, int i) {
        PlayStateComponent play = c.play;
        switch (leaf) {
            case BtLeaves.C_RESTART_READY:
                return ok(play.restartReady(curTick));
            case BtLeaves.C_PENALTIES:
                return ok(rules.penalties());
            case BtLeaves.C_HANDS_OWN_HALF:
                return ok(rules.keeperHandsOwnHalf());
            case BtLeaves.C_CHARGE_PROTECTED:
                return ok(rules.keeperChargeProtected());
            case BtLeaves.C_DIRECT_FREE_KICK:
                return ok(rules.directFreeKicks());
            case BtLeaves.C_MATE_FREE:
                return ok(mateFree(i, arg));
            case BtLeaves.C_ZONE:
                return ok(zone() == arg);
            case BtLeaves.C_GOAL_DIRECT:
                return ok(play.restartGoalDirect && curSign * play.restartX > c.hl - (specialistKick()
                        ? SPECIALIST_SHOT_RANGE_M : SHOT_RANGE_M)); // ERA-25: the specialist shoots from further
            case BtLeaves.C_IS_KEEPER:
                return ok(curSlot == 0);
            case BtLeaves.C_OPPONENT_CLOSE:
                return ok(nearestOpponent(i) < p.keeperChargeM);
            case BtLeaves.C_SPACE_AHEAD:
                // nobody near and well inside his own half, where he may handle in 1888
                return ok(nearestOpponent(i) >= p.keeperSpaceM && curSign * c.body[i].x < -p.keeperSpaceM);
            case BtLeaves.C_HOLD_DUE:
                return ok(keeper.releaseDue(i, curTick));
            case BtLeaves.C_BOUNCES_BELOW:
                return ok(c.brain[i].btBounces < arg); // the value list is "0".."4": index = count
            case BtLeaves.A_TAKE:
                aimBuiltIn(i, curSign);
                return strike(i, curTick);
            case BtLeaves.A_GO_TO_BALL:
                return goToBall(i);
            case BtLeaves.A_KICK:
                aimKick(i, arg);
                return strike(i, curTick);
            case BtLeaves.A_CORNER_TO:
            case BtLeaves.A_CROSS_TO:
                spot(arg, true, curSign);
                aim(ActionIntent.CROSS, spotX, spotY, c.crossZ(c.side[i], spotX, spotY), 0.5); // B-11
                return strike(i, curTick);
            case BtLeaves.A_PASS_TO: // TAC66-12: the short corner, along the ground to the man there
                spot(arg, true, curSign);
                aim(ActionIntent.PASS, spotX, spotY, 0, 0.5);
                return strike(i, curTick);
            case BtLeaves.A_THROW_TO: // TAC66-12: the long throw, lifted into the goalmouth
                spot(arg, true, curSign);
                aim(ActionIntent.THROW_IN, spotX, spotY, c.crossZ(c.side[i], spotX, spotY), 1.0);
                return strike(i, curTick);
            case BtLeaves.A_HOLD_POSITION:
                holdPosition(i);
                return BtLeaves.RUNNING;
            case BtLeaves.A_ATTACK_RUN: // TAC66-27: the planned run to his named position as the corner is struck
                attackRun(i);
                return BtLeaves.RUNNING;
            case BtLeaves.A_MARK_MAN: // TAC66-27: man for man: an attacker in the goalmouth, goal-side
                return markMan(i);
            case BtLeaves.A_HOLD_SHAPE:
                if (curSlot == 0) {
                    keeper.keeperPosition(i);
                } else {
                    position(i, curSlot, true);
                }
                return BtLeaves.RUNNING;
            case BtLeaves.A_KEEPER_STAND:
                keeper.keeperPosition(i);
                return BtLeaves.RUNNING;
            case BtLeaves.A_PENALTY_STAND:
                penaltyStand(i);
                return BtLeaves.RUNNING;
            case BtLeaves.A_RELEASE:
                if (!keeper.releaseDue(i, curTick)) {
                    return BtLeaves.RUNNING;
                }
                keeper.release(i);
                c.brain[i].btBounces = 0;
                return BtLeaves.SUCCESS;
            case BtLeaves.A_RELEASE_NOW:
                keeper.release(i);
                c.brain[i].btBounces = 0;
                return BtLeaves.SUCCESS;
            case BtLeaves.A_BOUNCE:
                return bounce(i);
            default:
                throw new IllegalStateException("leaf " + leaf);
        }
    }

    private static int ok(boolean b) {
        return b ? BtLeaves.SUCCESS : BtLeaves.FAILURE;
    }

    /** Where the free kick is, in the kicking side's frame (the built-in buckets), for either side's tree. */
    private int zone() {
        PlayStateComponent play = c.play;
        double fwd = c.tactics[play.restartTeam].attackSign * play.restartX;
        if (fwd > c.hl - 35) {
            return BtLeaves.ZONE_NEAR;
        }
        return fwd < -c.hl / 3 ? BtLeaves.ZONE_OWN : BtLeaves.ZONE_MID;
    }

    /**
     * Named position {@code q} of the current tree in the world, into {@link #spotX}/{@link #spotY}: out from the goal
     * the side attacks ({@code attacking}) or defends, across toward the ball's flank. {@code s} the side's sign.
     */
    private void spot(int q, boolean attacking, int s) {
        double gx = attacking ? s * c.hl : -s * c.hl;
        double out = curTree.posOut[q];
        spotX = attacking ? gx - s * out : gx + s * out;
        spotY = curTree.posAcross[q] * (c.play.restartY >= 0 ? 1 : -1);
    }

    /** The man sent to position {@code q} (his believed place, as the taker sees it) is there and unmarked. */
    private boolean mateFree(int i, int q) {
        int j = -1;
        for (int k = 0; k < c.cached; k++) {
            if (c.side[k] == c.side[i] && c.brain[k].btSpot == q && c.onField(k)) {
                j = k;
                break;
            }
        }
        if (j < 0) {
            return false;
        }
        spot(q, curTree.side == BtTree.SIDE_FOR, curSign);
        PerceptionComponent pc = c.perception[i];
        return AiGeometry.dist(pc.x(j), pc.y(j), spotX, spotY) < p.spotReachedM
                && r.nearestOpponent(pc, c.side[i], pc.x(j), pc.y(j)) > p.mateFreeM;
    }

    /** To just behind the ball facing the goal he attacks; SUCCESS there. */
    private int goToBall(int i) {
        BodyComponent b = c.body[i];
        PlayStateComponent play = c.play;
        double sx = play.restartX;
        double sy = play.restartY;
        double ux = curSign * c.hl - sx;
        double uy = -sy;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        double back = b.radius + 0.25;
        double px = sx - ux / n * back;
        double py = sy - uy / n * back;
        double d = AiGeometry.dist(b.x, b.y, px, py);
        if (d <= 0.6) {
            return BtLeaves.SUCCESS;
        }
        c.go(i, px, py, d > 8 ? 0.85 * c.athlete[i].topSpeed : Math.max(1.0, c.cruise(i)));
        return BtLeaves.RUNNING;
    }

    /** The aims of {@code kick:}, as the built-in free kick buckets aim them. */
    private void aimKick(int i, int which) {
        PlayStateComponent play = c.play;
        int s = curSign;
        double sx = play.restartX;
        double sy = play.restartY;
        switch (which) {
            case BtLeaves.AIM_SHOT:
            case BtLeaves.AIM_PENALTY:
                aim(ActionIntent.SHOT, s * c.hl, r.keeperSideAim(i), 0.6, 0.9);
                break;
            case BtLeaves.AIM_CROSS:
                aim(ActionIntent.CROSS, s * (c.hl - 7), 0, c.crossZ(c.side[i], s * (c.hl - 7), 0), 0.5); // B-11
                break;
            case BtLeaves.AIM_PASS: {
                PerceptionComponent pc = c.perception[i];
                int mate = openMate(i, sx, sy, 30);
                aim(ActionIntent.PASS, mate >= 0 ? pc.x(mate) : c.clampX(sx + s * 15), mate >= 0 ? pc.y(mate) : sy,
                        0, 0.5);
                break;
            }
            default: // goal kick, clear
                aim(ActionIntent.CLEAR, c.clearX(sx + s * 45, s), sy >= 0 ? c.hw * 0.5 : -c.hw * 0.5, 0, 1);
                break;
        }
    }

    /** His named position if the tree gave him one, else his built-in place (the keeper keeps goal). */
    private void holdPosition(int i) {
        int q = c.brain[i].btSpot;
        if (q >= 0 && q < curTree.positions.size()) {
            spot(q, curTree.side == BtTree.SIDE_FOR, curSign);
            goRetreating(i, spotX, spotY);
            if (setUp()) { // TAC66-27b: a set-up's named man attacks the ball in his zone once it is struck
                duty(i, BrainComponent.DUTY_ZONE, spotX, spotY, -1);
            }
            return;
        }
        if (curSlot == 0) {
            keeper.keeperPosition(i);
            return;
        }
        position(i, curSlot, true);
    }

    /**
     * TAC66-27: a named position with a planned run: he waits on the run's start spot, then sets off for his position
     * so as to reach it at full speed as the restart becomes ready (the corner is struck then, and the ball is live
     * once it is: the run is made before the kick). Without a run, or without a named position, as
     * {@link #holdPosition}.
     */
    private void attackRun(int i) {
        int q = c.brain[i].btSpot;
        if (!curTree.hasRun(q) || curTree.side != BtTree.SIDE_FOR) {
            holdPosition(i);
            return;
        }
        BodyComponent b = c.body[i];
        double top = c.athlete[i].topSpeed;
        double sx = curSign * c.hl - curSign * curTree.runOut[q];
        double sy = curTree.runAcross[q] * (c.play.restartY >= 0 ? 1 : -1);
        spot(q, true, curSign);
        double runS = AiGeometry.dist(sx, sy, spotX, spotY) / Math.max(1.0, RUN_SPEED_SHARE * top) + RUN_START_S;
        c.brain[i].runRestart = c.play.readyTick; // TAC66-27b: he will attack the ball from his run
        if (curTick < c.play.readyTick - c.secondsToTicks(runS)) {
            c.go(i, sx, sy, AiGeometry.dist(b.x, b.y, sx, sy) > 6 ? 0.8 * top : c.cruise(i));
            return;
        }
        c.go(i, spotX, spotY, top);
    }

    /** TAC66-27 (placeholder D30): the planned run's pace, a share of the man's top speed, for its timing. */
    static final double RUN_SPEED_SHARE = 0.85;
    /** TAC66-27 (placeholder D30): the seconds a man takes to get going, added to the run's timing. */
    static final double RUN_START_S = 0.4;
    /** TAC66-27 (placeholder D30): man for man, an attacker is taken within this of the goal line, m. */
    static final double MARK_BOX_OUT_M = 20;
    /** TAC66-27 (placeholder D30): and within this across the goal's middle, m. */
    static final double MARK_BOX_ACROSS_M = 22;
    /** TAC66-27 (placeholder D30): the marker stands this far goal-side of his man, m. */
    static final double MARK_GOAL_SIDE_M = 1.0;

    /**
     * TAC66-27 man for man at a corner: the defenders without a named position (in sheet order) take the attackers in
     * the goalmouth (creation order, never the taker or the keeper), the first defender the first attacker and so
     * on, each standing goal-side of his man as he believes him; a man with a named position, the keeper, or a
     * defender with no attacker left for him holds his place ({@link #holdPosition}). Always RUNNING, so the pairing is
     * read again at every think and a man who moves is followed.
     */
    private int markMan(int i) {
        int side = c.side[i];
        if (c.brain[i].btSpot >= 0 || curSlot == 0) {
            holdPosition(i);
            return BtLeaves.RUNNING;
        }
        TeamTacticsComponent tc = c.tactics[side];
        int rank = 0;
        for (int k = 0; k < 11; k++) {
            int j = c.member[side][k];
            if (j == i) {
                break;
            }
            if (j >= 0 && c.onField(j) && c.brain[j].btSpot < 0 && tc.slotOf[k] != TeamTacticsComponent.NO_SLOT
                    && !tc.keeperSlot(tc.slotOf[k])) {
                rank++;
            }
        }
        int other = 1 - side;
        TeamTacticsComponent oc = c.tactics[other];
        int s = curSign; // the defending side's sign: its goal is at -s * hl
        double gx = -s * c.hl;
        PerceptionComponent pc = c.perception[i];
        int man = -1;
        for (int k = 0; k < 11 && man < 0; k++) {
            int j = c.member[other][k];
            if (j < 0 || !c.onField(j) || oc.slotOf[k] == TeamTacticsComponent.NO_SLOT || oc.keeperSlot(oc.slotOf[k])
                    || c.play.restartTeam == other && oc.restartTaker == k) {
                continue;
            }
            double out = Math.abs(pc.x(j) - gx);
            if (out > MARK_BOX_OUT_M || Math.abs(pc.y(j)) > MARK_BOX_ACROSS_M) {
                continue;
            }
            if (rank-- == 0) {
                man = j;
            }
        }
        if (man < 0) {
            holdPosition(i);
            return BtLeaves.RUNNING;
        }
        duty(i, BrainComponent.DUTY_MAN, 0, 0, man); // TAC66-27b: he stays with him once the corner is struck
        double mx = pc.x(man);
        double my = pc.y(man);
        double ux = gx - mx;
        double uy = -my;
        double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
        goRetreating(i, mx + ux / n * MARK_GOAL_SIDE_M, my + uy / n * MARK_GOAL_SIDE_M);
        return BtLeaves.RUNNING;
    }

    /** TAC66-27b: the current tree is a defending corner set-up (zonal, man for man), not the base tree. */
    private boolean setUp() {
        return curTree.side == BtTree.SIDE_AGAINST && curTree.routine > 0
                && c.play.restartType() == RestartType.CORNER_KICK;
    }

    /** TAC66-27b: man {@code i}'s corner duty for this corner ({@link CornerSetUp} plays it). */
    private void duty(int i, int kind, double x, double y, int man) {
        BrainComponent br = c.brain[i];
        br.cornerDuty = kind;
        br.dutyX = x;
        br.dutyY = y;
        br.dutyMan = man;
        br.dutyRestart = c.play.readyTick;
        br.dutyLive = -1;
    }

    /** 1891 law: at a penalty kick the keeper stands on his line, out at most six yards (B-13). */
    private void penaltyStand(int i) {
        BodyComponent b = c.body[i];
        double out = Math.min(p.penaltyKeeperOutM, PENALTY_KEEPER_MAX_YD * YARD);
        double tx = -curSign * (c.hl - out);
        c.go(i, tx, 0, Math.min(c.athlete[i].topSpeed * 0.7, 0.5 + 2 * AiGeometry.dist(b.x, b.y, tx, 0)));
    }

    /**
     * B-12: the keeper with space walks the ball forward and bounces it before his steps run out (the 1883 law: the
     * bounce starts his steps again). FAILURE if an opponent closes meanwhile; SUCCESS once the bounce is armed.
     */
    private int bounce(int i) {
        if (nearestOpponent(i) < p.keeperChargeM) {
            return BtLeaves.FAILURE;
        }
        BodyComponent b = c.body[i];
        if (c.poss.carrySteps(c.ap.stepLengthM) >= p.keeperReleaseSteps - 0.2) {
            c.move[i].stop();
            c.act[i].set(ActionIntent.DRIBBLE_TOUCH, b.x + curSign * 3, b.y, 0, 0.3, c.armTicks);
            c.brain[i].btBounces++;
            return BtLeaves.SUCCESS;
        }
        c.go(i, b.x + curSign * 4, b.y, Math.max(1.0, 0.5 * c.cruise(i)));
        return BtLeaves.RUNNING;
    }

    private double nearestOpponent(int i) {
        BodyComponent b = c.body[i];
        return r.nearestOpponent(c.perception[i], c.side[i], b.x, b.y);
    }

    /** Once per tick: the keeper holding the ball plays the keeper's tree if there is one (B-12), else the built-in. */
    void keeperHolding(long tick) {
        int t = trees.keeper();
        if (t < 0) {
            keeper.keeperHolding(tick);
            return;
        }
        int h = keeper.holdingKeeper();
        if (h < 0) {
            return;
        }
        BtTree tree = trees.tree(t);
        TeamTacticsComponent tc = c.tactics[c.side[h]];
        curSlot = tc.slotOf[c.body[h].slot];
        curSign = tc.attackSign;
        curTick = tick;
        curTree = tree;
        if (runner.tick(tree, t, tree.takerRoot, c.brain[h], this, h, tick, c.btRng[h]) == BtLeaves.FAILURE
                && keeper.releaseDue(h, tick)) {
            keeper.release(h);
            c.brain[h].btBounces = 0;
        }
    }

    private int nearestMate(int i, double x, double y, double min, double max) {
        PerceptionComponent pc = c.perception[i];
        int best = -1;
        double bd = max;
        for (int j = 0; j < c.cached; j++) {
            if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.tactics[c.side[i]].keeperSlot(c.tactics[c.side[i]].slotOf[c.body[j].slot])) {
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
            if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.tactics[c.side[i]].keeperSlot(c.tactics[c.side[i]].slotOf[c.body[j].slot])) {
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
            if (j == i || c.side[j] != c.side[i] || !c.onField(j) || c.tactics[c.side[i]].keeperSlot(c.tactics[c.side[i]].slotOf[c.body[j].slot])) {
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
