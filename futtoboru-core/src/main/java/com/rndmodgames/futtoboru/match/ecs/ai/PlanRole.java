package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Role;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.Sense;
import com.rndmodgames.futtoboru.match.ecs.ai.plan.FootballActions;
import com.rndmodgames.futtoboru.match.ecs.ai.plan.PlanBoard;
import com.rndmodgames.futtoboru.match.ecs.ai.plan.Planner;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;

/**
 * GOAP short plans in the match (B-06H stage 3, MATCH_AI_HYBRID 6): sensing (S3-02), the plan board and partners
 * (S3-03), the plan bonus on the on-ball options (S3-04, S3-05) and the scheduler (S3-06).
 *
 * <p><b>Who plans, and when.</b> Only the man on the ball or the ball coming to him, among his side's quickest to it
 * ({@link AiParams#planMaxRank}), whose brain profile allows plans and whose Football sense allows depth 2 or more
 * (IQ-11: depth 0 / 2 / 3 by band). He plans at his think when he has no plan and his re-plan time
 * ({@link BrainComponent#planCheckAt}, the review period of his sense) has passed, and only if his side has not made a
 * plan this tick (one token a side a tick). A one-step plan is what utility picks anyway: only plans of two or three
 * steps are kept.
 *
 * <p><b>Execution.</b> A plan never commands the body: the current step adds {@link AiParams#planBonus} to the
 * matching on-ball option ({@link #bonus}) and utility still decides. A kick step comes off when that option is played
 * ({@link #played}); a receive, turn or carry when the sensed symbols show it. The one-two: after the give, the giver
 * runs into the space ahead and the partner (in {@code RECEIVE}) gets a bonus on the return to him.
 *
 * <p><b>Invalidation.</b> Possession lost, the partner off the field or off the board, a step over
 * {@link AiParams#planStepMaxS}, the shot chosen, or at a review the step's option scoring below
 * {@link AiParams#planFloorU}. Deterministic: no draws, fixed orders (mates by index), no allocation.
 */
final class PlanRole {

    private final AiContext c;
    private final AiReading r;
    private final AiParams p;
    private final Planner planner = Planner.football();
    private final double[] cost = new double[FootballActions.COUNT];
    private final int[] steps = new int[Planner.MAX_DEPTH];
    /** Allowed actions by brain profile index (+1: index 0 the engine defaults, no plans). */
    private final long[] allowed;
    private final long stepMaxTicks, boardTicks, runTicks;

    // sensed this think (scratch)
    private long state;
    private int mateShort = -1, mateReturn = -1, mateCut = -1;
    /** ENG-FIX1: mates and opponents in the goalmouth (as he believes them), sensed with the mates. */
    private int boxMates, boxOpponents;
    private double pressure;

    PlanRole(AiContext c, AiReading r) {
        this.c = c;
        this.r = r;
        this.p = c.p;
        var profiles = p.brains.profiles();
        this.allowed = new long[profiles.size() + 1];
        for (int k = 0; k < profiles.size(); k++) {
            allowed[k + 1] = FootballActions.allowedMask(profiles.get(k).plans);
        }
        this.stepMaxTicks = c.secondsToTicks(p.planStepMaxS);
        this.boardTicks = c.secondsToTicks(p.planBoardS);
        this.runTicks = c.secondsToTicks(p.planRunS);
    }

    /** Plans made by both sides this match (S3-06 counter). */
    long plans() {
        return c.phases[0] == null ? 0 : c.phases[0].board.plans + c.phases[1].board.plans;
    }

    /** Once a tick: a dead ball or a held ball ends every plan (board slots freed; brains drop at their think). */
    void housekeeping(boolean stoppedOrHeld) {
        if (stoppedOrHeld) {
            for (int t = 0; t < 2; t++) {
                c.phases[t].board.clear();
            }
        }
    }

    /** Drops player i's plan and frees his board slot. */
    void drop(int i) {
        BrainComponent br = c.brain[i];
        if (br.planId != 0) {
            PlanBoard board = c.phases[c.side[i]].board;
            int k = board.slotOf(i);
            if (k >= 0) {
                board.release(k);
            }
            br.planDrop();
        }
    }

    /** Whether player i is a live plan partner on his side's board (he takes the {@code RECEIVE} role). */
    boolean partner(int i, long tick) {
        return p.plans && c.phases[c.side[i]].board.partnerSlot(i, tick) >= 0;
    }

    /**
     * Player i's plan housekeeping at his think, his side on the ball: validate, advance the steps that came off, and
     * plan if he may. Runs before his role acts, so {@link #bonus} sees the current step.
     */
    void think(int i, long tick, boolean ourBall) {
        if (!p.plans) {
            return;
        }
        BrainComponent br = c.brain[i];
        if (!ourBall) {
            drop(i);
            return;
        }
        if (br.planId != 0 && !valid(i, br, tick)) {
            drop(i);
        }
        if (br.planId == 0 && mayPlan(i, br, tick)) {
            makePlan(i, br, tick);
        }
    }

    private boolean valid(int i, BrainComponent br, long tick) {
        PlanBoard board = c.phases[c.side[i]].board;
        if (br.planSlot >= 0 && board.owner[br.planSlot] != i) {
            return false; // his slot was freed (a dead ball) or taken
        }
        int mate = br.planPartner;
        if (mate >= 0 && (!c.onField(mate) || c.brain[mate].role == Role.FIRST_DEFENDER.ordinal()
                || br.planSlot >= 0 && tick >= board.expires[br.planSlot])) {
            return false;
        }
        int step = br.planSteps[br.planStep];
        if (FootballActions.partnerStep(step)) {
            return tick - br.planSince <= stepMaxTicks + boardTicks; // waiting on the return
        }
        // advance the steps whose effects now show (a receive, a turn, a carry), then time the step in hand
        sense(i, false);
        while (br.planStep < br.planLen && FootballActions.cameOff(br.planSteps[br.planStep], state)) {
            advance(i, br, tick);
        }
        return br.planStep < br.planLen
                && tick - br.planSince <= stepMaxTicks + c.secondsToTicks(stepTimeS(i, br.planSteps[br.planStep]));
    }

    /**
     * ENG-FIX1: the time a step may take beyond {@link AiParams#planStepMaxS}, measured now (no state): a receive the
     * ball's believed travel to him (at least {@link AiParams#planBallMps}), a carry the distance still to go at
     * {@link AiParams#planCarryMps}; 0 for the rest. A ball that stops short, or a carry that stalls, stops adding
     * time, so the step still runs out.
     */
    private double stepTimeS(int i, int step) {
        PerceptionComponent pc = c.perception[i];
        switch (step) {
            case FootballActions.RECEIVE_ON_TURN, FootballActions.RECEIVE_SAFE: {
                BodyComponent b = c.body[i];
                double v = Math.sqrt(pc.ballVx * pc.ballVx + pc.ballVy * pc.ballVy);
                return AiGeometry.dist(b.x, b.y, pc.ballX, pc.ballY) / Math.max(p.planBallMps, v);
            }
            case FootballActions.CARRY_CHANNEL:
                return toChannelM(i) / p.planCarryMps;
            case FootballActions.CARRY_TO_LINE:
                return toLineM(i) / p.planCarryMps;
            default:
                return 0;
        }
    }

    /** ENG-FIX1: metres the ball still has to go into the channel (wide, and up into the crossing zone). */
    private double toChannelM(int i) {
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double across = Math.max(0, channelY() - Math.abs(pc.ballY));
        double up = Math.max(0, c.hl - OnBallRole.CROSS_FROM_M - s * pc.ballX);
        return across + up;
    }

    /** ENG-FIX1: metres the ball still has to go to the byline zone. */
    private double toLineM(int i) {
        int s = c.tactics[c.side[i]].attackSign;
        return Math.max(0, c.hl - p.planBylineM - s * c.perception[i].ballX);
    }

    /** ENG-FIX1: how wide the channel starts, m from the middle: where a cross is on ({@link OnBallRole}). */
    private double channelY() {
        return Math.max(OnBallRole.CROSS_WIDE_M, c.hw - p.planChannelM);
    }

    private boolean mayPlan(int i, BrainComponent br, long tick) {
        if (tick < br.planCheckAt || c.rank > p.planMaxRank || Sense.planDepth(c.senseBand) < 2
                || allowed[br.profile + 1] == 0 || !c.phases[c.side[i]].board.tokenFree(tick)
                || partner(i, tick)) {
            return false;
        }
        return hasBall(i) || ballComing(i);
    }

    private void makePlan(int i, BrainComponent br, long tick) {
        PlanBoard board = c.phases[c.side[i]].board;
        board.takeToken(tick);
        br.planCheckAt = tick + c.secondsToTicks(Sense.reviewS(c.senseBand));
        sense(i, true);
        costs(i);
        int len = planner.plan(state, FootballActions.GOAL, Sense.planDepth(c.senseBand), allowed[br.profile + 1],
                cost);
        if (len < 2) {
            return; // nothing, or one step: utility's own pick
        }
        for (int k = 0; k < len; k++) {
            steps[k] = planner.step(k);
        }
        int mate = -1;
        for (int k = 0; k < len; k++) {
            int s = steps[k];
            if (s == FootballActions.PASS_TO_FEET) {
                mate = mateShort;
            } else if (s == FootballActions.GIVE_AND_GO) {
                mate = mateReturn;
            } else if (s == FootballActions.CUT_BACK) {
                mate = mateCut;
            }
        }
        int slot = -1;
        if (mate >= 0) {
            slot = board.take(i, mate, FootballActions.planOf(steps, len), steps[0], tick, tick + boardTicks);
            if (slot < 0) {
                return; // the board is full, or the mate is in another plan
            }
        }
        board.made++;
        br.planId = FootballActions.planOf(steps, len);
        board.madeBy[br.planId]++;
        br.planLen = len;
        for (int k = 0; k < len; k++) {
            br.planSteps[k] = steps[k];
        }
        br.planStep = 0;
        br.planSince = tick;
        br.planPartner = mate;
        br.planSlot = slot;
        if (mate >= 0) {
            spot(i, mate, steps);
        }
    }

    /** The partner's spot: where he should be for the plan (he runs there in {@code RECEIVE}). */
    private void spot(int i, int mate, int[] steps) {
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        BrainComponent bm = c.brain[mate];
        double mx = pc.x(mate);
        double my = pc.y(mate);
        boolean cut = false;
        for (int k = 0; k < Planner.MAX_DEPTH; k++) {
            cut |= steps[k] == FootballActions.CUT_BACK;
        }
        com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent ph = c.phases[c.side[i]];
        int k = p.supportSpots ? ph.spotOf(mate) : -1;
        if (k >= 0 && ph.spotKind[k] != com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.SPOT_RUSH) {
            mx = ph.spotX[k]; // S3-07 (B-09): the partner runs to his support spot
            my = ph.spotY[k];
        }
        if (cut) {
            mx = s * (c.hl - 11); // toward the penalty spot, from behind the ball's line
            my = 0.6 * my;
        }
        bm.planTx = c.clampX(mx);
        bm.planTy = c.clampY(my);
        bm.planRunUntil = c.world.tickCount() + boardTicks;
    }

    /**
     * The next step. ENG-FIX1: a step that came off renews the board slot's expiry and the partner's run (each step
     * gets {@link AiParams#planBoardS}, not the plan as a whole: a one-two's give, travel and return outlasted it).
     */
    private void advance(int i, BrainComponent br, long tick) {
        br.planStep++;
        br.planSince = tick;
        if (br.planSlot >= 0 && br.planStep < br.planLen) {
            PlanBoard board = c.phases[c.side[i]].board;
            board.step[br.planSlot] = br.planSteps[br.planStep];
            board.expires[br.planSlot] = tick + boardTicks;
            int mate = br.planPartner;
            if (mate >= 0 && c.brain[mate].planRunUntil > 0) {
                c.brain[mate].planRunUntil = tick + boardTicks;
            }
        }
    }

    /**
     * S3-04/S3-05: the plan bonus on an on-ball option of player i (the owner's current step, or the partner's return
     * pass): {@code intent}, the mate of a pass ({@code ground} along the ground) and the dribble direction (unit).
     */
    double bonus(int i, ActionIntent intent, int mate, boolean ground, double dx, double dy) {
        if (!p.plans) {
            return 0;
        }
        BrainComponent br = c.brain[i];
        int s = c.tactics[c.side[i]].attackSign;
        if (br.planId == 0) {
            if (intent == ActionIntent.PASS && ground) {
                PlanBoard board = c.phases[c.side[i]].board;
                int k = board.partnerSlot(i, c.world.tickCount());
                if (k >= 0 && board.step[k] == FootballActions.RETURN_PASS && board.owner[k] == mate) {
                    return p.planBonus; // the return of a one-two
                }
            }
            return 0;
        }
        int step = br.planSteps[br.planStep];
        switch (step) {
            case FootballActions.PASS_TO_FEET, FootballActions.GIVE_AND_GO, FootballActions.CUT_BACK:
                return intent == ActionIntent.PASS && ground && mate == br.planPartner ? p.planBonus : 0;
            case FootballActions.CROSS:
                return intent == ActionIntent.CROSS ? p.planBonus : 0;
            case FootballActions.TURN, FootballActions.RECEIVE_ON_TURN, FootballActions.CARRY_TO_LINE:
                return intent == ActionIntent.DRIBBLE_TOUCH && s * dx >= 0.7 ? p.planBonus : 0;
            case FootballActions.CARRY_CHANNEL: {
                if (intent != ActionIntent.DRIBBLE_TOUCH) {
                    return 0;
                }
                if (Math.abs(c.perception[i].ballY) >= channelY()) {
                    return s * dx >= 0.7 ? p.planBonus : 0; // ENG-FIX1: wide already: straight up the wing
                }
                double wing = c.perception[i].ballY >= 0 ? 1 : -1; // toward his touchline
                return (s * dx + wing * dy) * 0.70710678118654752 >= 0.5 ? p.planBonus : 0;
            }
            default:
                return 0;
        }
    }

    /**
     * After player i's on-ball choice: a kick step that was played comes off (the plan ends, or for the give-and-go
     * the giver runs and the partner's return is next); the shot breaks a plan; at a review, a step option scoring
     * below the floor ({@code stepU}, bonus excluded, -1 none) drops it.
     */
    void played(int i, ActionIntent intent, int mate, double stepU, long tick) {
        if (!p.plans) {
            return;
        }
        BrainComponent br = c.brain[i];
        if (br.planId == 0) {
            PlanBoard board = c.phases[c.side[i]].board;
            int k = board.partnerSlot(i, tick);
            if (k >= 0 && board.step[k] == FootballActions.RETURN_PASS && intent == ActionIntent.PASS
                    && mate == board.owner[k]) {
                int own = board.owner[k];
                board.done[board.plan[k]]++;
                board.release(k); // the one-two came off
                c.brain[own].planDrop();
                c.brain[own].planRunUntil = 0;
            }
            return;
        }
        if (intent == ActionIntent.SHOT) {
            drop(i);
            return;
        }
        int step = br.planSteps[br.planStep];
        if (FootballActions.partnerStep(step)) {
            // ENG-FIX1: the giver still near the ball he just gave waits on the return: no step of his to review
            // (it scored "none" and dropped every one-two before the partner had the ball)
            return;
        }
        boolean kick = switch (step) {
            case FootballActions.PASS_TO_FEET, FootballActions.GIVE_AND_GO, FootballActions.CUT_BACK ->
                intent == ActionIntent.PASS && mate == br.planPartner;
            // ENG-FIX1: the B-10 low ball across is the cross option played as a pass with no mate
            case FootballActions.CROSS -> intent == ActionIntent.CROSS || intent == ActionIntent.PASS && mate < 0;
            default -> false;
        };
        if (kick) {
            if (step == FootballActions.GIVE_AND_GO && br.planStep + 1 < br.planLen) {
                advance(i, br, tick);
                // the giver goes into the space ahead for the return. ENG-FIX1: beyond his partner (the give went
                // forward, so 12 m on from the ball left him behind the man who was to return it: the return
                // scored no progress and lost to the dribble), but not past the offside line he reads
                PerceptionComponent pc = c.perception[i];
                int s = c.tactics[c.side[i]].attackSign;
                double ahead = Math.max(s * pc.ballX + 12, s * pc.x(mate) + p.planRunPastM);
                br.planTx = c.clampX(s * Math.min(ahead, Math.max(s * pc.ballX, c.onside - 0.5)));
                br.planTy = c.clampY(pc.ballY);
                br.planRunUntil = tick + runTicks;
                return;
            }
            c.phases[c.side[i]].board.done[br.planId]++; // the move came off
            drop(i);
            return;
        }
        if (tick >= br.planCheckAt) {
            br.planCheckAt = tick + c.secondsToTicks(Sense.reviewS(c.senseBand));
            if (stepU < p.planFloorU) {
                drop(i);
            }
        }
    }

    // ---- sensing (S3-02) ---------------------------------------------------------------------------------------------

    private boolean hasBall(int i) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        double reach = b.radius + c.ap.footReachM + p.decideExtraM;
        return pc.ballZ <= c.ap.footMaxZ * 0.9 && AiGeometry.dist(b.x, b.y, pc.ballX, pc.ballY) <= reach;
    }

    /** A ball played by a mate on its way to him (the side's quickest to it), within {@link AiParams#planBallComingM}. */
    private boolean ballComing(int i) {
        if (c.rank != 0 || c.poss.lastTouchIndex == c.index[i]) {
            return false;
        }
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        double dx = b.x - pc.ballX;
        double dy = b.y - pc.ballY;
        double d2 = dx * dx + dy * dy;
        double toward = dx * pc.ballVx + dy * pc.ballVy;
        return d2 <= p.planBallComingM * p.planBallComingM && toward > 3 * Math.sqrt(d2);
    }

    /** Senses player i's world state into {@link #state} (and the mates for each symbol when {@code mates}). */
    private void sense(int i, boolean mates) {
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        int side = c.side[i];
        int s = c.tactics[side].attackSign;
        r.gatherOpponents(pc, side);
        double near = r.nearestGathered(b.x, b.y);
        pressure = AiGeometry.clamp01(1 - near / 5);
        boolean has = hasBall(i);
        double bx = pc.ballX;
        double by = pc.ballY;
        double gx = s * c.hl;
        boolean facing = s * b.fx >= 0.3;
        boolean space = r.nearestGathered(bx + s * p.planSpaceAheadM, by) > p.planSpaceAheadM;
        // ENG-FIX1: the channel is wide where a cross is on (it was wide anywhere upfield, so a channel run's cross
        // step was planned where no cross option exists, and never came off)
        boolean channel = s * bx > c.hl - OnBallRole.CROSS_FROM_M && Math.abs(by) >= channelY();
        boolean byline = s * bx >= c.hl - p.planBylineM && Math.abs(by) > 10;
        mateShort = -1;
        mateReturn = -1;
        mateCut = -1;
        boxMates = 0;
        boxOpponents = 0;
        boolean crossTarget = false;
        if (mates) {
            double bestShort = -1e9;
            double bestReturn = -1e9;
            double bestCut = 1e9;
            // ENG-FIX1: the cut-back is played from the byline zone, so the mate must be behind that point (the
            // ball's line now was in front of every man while the carrier was still up the channel)
            double cutFrom = Math.max(s * bx, c.hl - 0.5 * p.planBylineM);
            for (int k = 0; k < r.gatheredCount(); k++) {
                if (Math.abs(r.gatheredX(k) - gx) < 18 && Math.abs(r.gatheredY(k)) < 20) {
                    boxOpponents++; // ENG-FIX1: the goalmouth a cross goes into
                }
            }
            // S3-07 (B-09): with live support spots the mates are read at their spots, and only the men sent to one
            com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent ph = c.phases[side];
            boolean spots = p.supportSpots && ph.spotCount > 0;
            for (int j = 0; j < c.cached; j++) {
                if (j == i || c.side[j] != side || !c.onField(j) || c.athlete[j].isKeeper()) {
                    continue;
                }
                double mx = pc.x(j);
                double my = pc.y(j);
                if (Math.abs(mx - gx) < 18 && Math.abs(my) < 20) {
                    crossTarget = true; // a mate in the goalmouth
                    boxMates++;
                }
                if (p.sense && senseOf(j) < p.partnerMinSense) {
                    continue; // a carrier never builds a plan round a man who would not read it
                }
                // ENG-FIX1: the cut-back mate is read where he is (the man trailing in is on no spot: wide in the
                // last third the spots are the posts and the rusher), or at his spot
                double bestHere = cutback(mx, my, gx, s, cutFrom);
                SkillComponent sj = c.skill[j];
                if (spots) {
                    int k = ph.spotOf(j);
                    if (k < 0 || ph.spotKind[k] == com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.SPOT_RUSH) {
                        if (bestHere < bestCut) {
                            bestCut = bestHere;
                            mateCut = j;
                        }
                        continue;
                    }
                    mx = ph.spotX[k];
                    my = ph.spotY[k];
                    bestHere = Math.min(bestHere, cutback(mx, my, gx, s, cutFrom));
                }
                if (bestHere < bestCut) {
                    bestCut = bestHere;
                    mateCut = j;
                }
                double d = AiGeometry.dist(bx, by, mx, my);
                double open = r.nearestGathered(mx, my);
                if (d >= 6 && d <= p.planShortM && open > p.planOpenM && s * (mx - bx) > -3) {
                    double v = open - 0.2 * d + 3 * (s * (mx - bx) > 0 ? 1 : 0);
                    if (v > bestShort) {
                        bestShort = v;
                        mateShort = j;
                    }
                    double w = open + 4 * sj.oneTwos - 0.1 * d;
                    if (w > bestReturn) {
                        bestReturn = w;
                        mateReturn = j;
                    }
                }
            }
        }
        state = FootballActions.state(has, !has && ballComing(i), facing, pressure >= p.planPressure, space,
                mateShort >= 0, mateReturn >= 0, channel, byline, crossTarget, mateCut >= 0);
    }

    /**
     * A cut-back mate at (mx, my): his distance to the penalty spot when he is within {@link AiParams#planCutbackM}
     * of it, behind the point the ball is cut back from ({@code cutFrom}, team frame) and open (half of
     * {@link AiParams#planOpenM}); else a large number.
     */
    private double cutback(double mx, double my, double gx, int s, double cutFrom) {
        double dSpot = AiGeometry.dist(mx, my, gx - s * 11, 0);
        return dSpot <= p.planCutbackM && s * mx < cutFrom && r.nearestGathered(mx, my) > p.planOpenM * 0.5
                ? dSpot : 1e9;
    }

    /** Player j's effective Football sense now (his own think may come later this tick). */
    private double senseOf(int j) {
        return Sense.effective(c.skill[j].sense, c.athlete[j].reserve, c.skill[j].condition,
                c.skill[j].concentration, p.senseConcentrationLoss);
    }

    /** Action costs for this plan, from the sensed situation and his skills (fixed order, positive). */
    private void costs(int i) {
        SkillComponent sk = c.skill[i];
        PerceptionComponent pc = c.perception[i];
        int s = c.tactics[c.side[i]].attackSign;
        double toChannel = toChannelM(i);
        double toLine = toLineM(i);
        double mateOneTwos = mateReturn >= 0 ? c.skill[mateReturn].oneTwos : 0.5;
        double mateTech = mateReturn >= 0 ? c.skill[mateReturn].technique : 0.5;
        cost[FootballActions.RECEIVE_ON_TURN] = 1.0 + pressure + 0.5 * (1 - sk.dribbling);
        cost[FootballActions.RECEIVE_SAFE] = 1.2 + 0.5 * pressure;
        cost[FootballActions.TURN] = 1.0 + 2 * pressure + 0.5 * (1 - sk.dribbling);
        cost[FootballActions.PASS_TO_FEET] = 1.0 + 0.5 * (1 - sk.technique);
        cost[FootballActions.GIVE_AND_GO] = 1.0 + (1 - 0.5 * (sk.oneTwos + mateOneTwos));
        cost[FootballActions.RETURN_PASS] = 1.0 + 0.5 * (1 - mateTech);
        cost[FootballActions.CARRY_CHANNEL] = 1.0 + toChannel / 20 + 0.5 * (1 - sk.dribbling);
        cost[FootballActions.CARRY_TO_LINE] = 1.0 + toLine / 20 + 0.5 * (1 - sk.dribbling);
        // ENG-FIX1: a cross into a goalmouth with more of them than us costs more; the cut-back to an open man is
        // the safer ball (it cost the same as the cross, one step longer, so it was never planned)
        cost[FootballActions.CROSS] = 1.0 + 0.5 * (1 - sk.technique)
                + p.planCrowdCost * Math.max(0, boxOpponents - boxMates);
        cost[FootballActions.CUT_BACK] = p.planCutbackCost + 0.5 * (1 - sk.technique);
        cost[FootballActions.SHOOT] = 9.0;
    }

    /** Test hook: the last sensed state. */
    long sensed() {
        return state;
    }
}
