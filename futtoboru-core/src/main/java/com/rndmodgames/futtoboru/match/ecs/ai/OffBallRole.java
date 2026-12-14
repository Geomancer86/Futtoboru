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

    /** TAC-03 (placeholder D30): a centre half's slot is within this share of half the width of the middle. */
    static final double CENTRE_LATERAL = 0.15;
    /** TAC-03 (placeholder D30): the duty radius grows by this share per unit of marking weight ordered. */
    static final double COMBINED_DUTY_GAIN = 2.0;
    /** TAC66-24 (placeholder D30): a man-marker further than this (metres) from his spot on his man runs to it. */
    static final double MAN_MARK_CLOSE_M = 2.0;
    /** TAC66-24 (placeholder D30): the share of his top speed a man-marker runs at to get back on his man. */
    static final double MAN_MARK_PACE = 1.0;
    /** TAC66-24 (placeholder D30): a man-marker stands this share nearer his man than the stopper's goal-side gap. */
    static final double MAN_MARK_TIGHTEN = 0.5;
    /** TAC66-24 (placeholder D30): a man-marker goes with his man no further up than this many metres short of halfway. */
    static final double MAN_MARK_HOME_M = 5.0;
    /**
     * TAC-NE (placeholder D30), mixed marking ({@code zonePickUp}): a man who comes within this share of the marking
     * radius of a back's spot is picked up at {@link #ZONE_PICK_WEIGHT} per unit of the knob: across the pitch always,
     * along it only when he is behind the line (the back holds the line's depth).
     */
    static final double ZONE_PICK_RADIUS = 1.0;
    static final double ZONE_PICK_WEIGHT = 0.8;
    /** TAC-03 (placeholder D30): the offside line's step, metres per unit of noise, and its beat in ticks. */
    static final double LINE_NOISE_M = 10;
    static final long LINE_BEAT_TICKS = 60;
    /** TAC66-07: places on a sheet. */
    private static final int SLOTS = 11;
    /**
     * ERA-25 (placeholder D30): with a third back the full backs' width grows by this share (2-3-5 backs at a quarter of
     * half the width go out to about 0.45, toward the wingers they now mark; Herbert Chapman, Wikipedia: "the
     * full-backs pushed wider").
     */
    static final double THIRD_BACK_WIDEN = 0.8;
    /**
     * TAC66-11 (placeholder D30): the free role, per unit of {@code freedom}: the share of the way his spot moves to
     * the ball's side (across) and toward the ball (along), where along means the ball's depth plus
     * {@link #FREE_AHEAD_M}, and the step either side he looks at for the spot with the most room.
     */

    static final double FREE_ACROSS = 0.9, FREE_ALONG = 0.4, FREE_AHEAD_M = 8, FREE_LOOK_M = 7;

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
        if (overlapRun(i, tc)) {
            return; // TAC66-25: the overlapping full back and the holding man who covers him
        }
        anchor(i, slot, true, pc.ballX, pc.ballY);
        int s = tc.attackSign;
        Position.Line line = c.lineOf(c.side[i], slot); // ERA-25: a third back stays home like the backs
        double tx = c.ax;
        double ty = c.ay;
        double dBall = AiGeometry.dist(b.x, b.y, pc.ballX, pc.ballY);
        int rank = c.rank;
        boolean backer = tc.style == TeamStyle.DRIBBLING && rank <= p.backersUp && line != Position.Line.BACK
                && dBall < 30;
        com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent ph = c.phases[c.side[i]];
        int spot = backer ? -1 : ph.spotOf(i);
        boolean free = tc.slotRole(TacticKnobs.Knob.FREEDOM, slot) > 0;
        if (spot >= 0) {
            if (ph.spotKind[spot] == com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent.SPOT_RUSH) {
                rush(i, now);
                return;
            }
            // B-09 / B-10: his support spot, or his post in the goalmouth
            tx = ph.spotX[spot];
            ty = ph.spotY[spot];
            double far = AiGeometry.dist(b.x, b.y, tx, ty);
            c.go(i, tx, ty, far > 8 && c.athlete[i].stamina > 0.5 ? 0.9 * c.athlete[i].topSpeed : c.cruise(i));
            return;
        }
        if (backer) {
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
        } else if (line == Position.Line.FORWARD && !free
                && forwardRun(i, dBall)) { // TAC66-11: the free role drops off to find space, he makes no run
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
     * TAC66-25: when his side's overlap is on ({@link AiContext#overlapRunner}) the full back runs past the man on the
     * ball on the outside: {@code aheadM} x strength beyond him, no further than a metre short of the onside line as he
     * reads it (never behind the carrier), {@code outsideM} nearer the touchline than him, at a sprint. The holding man
     * ({@link AiContext#overlapCover}) drops into the space the full back left: his back line's mean depth less
     * {@code coverDropM}, at the full back's own width. True when player i did either. No draws.
     */
    private boolean overlapRun(int i, TeamTacticsComponent tc) {
        int t = c.side[i];
        int runner = c.overlapRunner(t);
        if (runner < 0 || runner != i && c.overlapCover(t) != i) {
            return false;
        }
        com.rndmodgames.futtoboru.match.ecs.ai.brain.OverlapKnobs k = p.brains.overlap();
        int s = tc.attackSign;
        PerceptionComponent pc = c.perception[i];
        BodyComponent b = c.body[i];
        if (i == runner) {
            int carrier = c.overlapCarrier(t);
            double cx = s * pc.x(carrier);
            double cy = s * pc.y(carrier);
            double x = Math.max(cx, Math.min(cx + k.aheadM() * c.overlapStrength(), c.onside - 1));
            x = Math.min(x, c.hl - 6);
            double side = cy >= 0 ? 1 : -1;
            double y = side * Math.min(c.hw - 2, Math.abs(cy) + k.outsideM());
            c.go(i, c.clampX(s * x), c.clampY(s * y), c.athlete[i].stamina > 0.4 ? c.sprint(i) : c.cruise(i));
            return true;
        }
        Shape.Slot rs = tc.slot(tc.slotOf[c.body[runner].slot]);
        double sum = 0;
        int n = 0;
        for (int q = 0; q < c.cached; q++) {
            if (q == runner || q == i || c.side[q] != t || !c.onField(q) || c.athlete[q].isKeeper()) {
                continue;
            }
            int sq = tc.slotOf[c.body[q].slot];
            if (sq != TeamTacticsComponent.NO_SLOT && c.lineOf(t, sq) == Position.Line.BACK) {
                sum += s * pc.x(q);
                n++;
            }
        }
        double x = (n > 0 ? sum / n : s * b.x) - k.coverDropM();
        double y = rs.lateral() * c.hw * 0.9;
        double tx = c.clampX(s * x);
        double ty = c.clampY(s * y);
        double far = AiGeometry.dist(b.x, b.y, tx, ty);
        c.go(i, tx, ty, far > 6 && c.athlete[i].stamina > 0.4 ? 0.85 * c.athlete[i].topSpeed : c.cruise(i));
        return true;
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
        double me = s * pc.x(i);
        double ballT = s * pc.ballX;
        double onside = c.onside;
        if (dBall > p.runCarrierRangeM || ballT > me || me < onside - p.runFromBehindM || me > onside
                || onside > c.hl - 12) {
            return false;
        }
        if (p.supportSpots) {
            if (!runTrigger(i, tick)) {
                return false; // B-09: runs by the carrier's facing and time on the ball, not by a coin
            }
        } else if (c.whims[i].nextDouble() >= c.runStartByPhase[c.phaseOf(i)]) {
            return false;
        }
        c.runUntil[i] = tick + Math.round(p.runSeconds * c.world.params().tickHz);
        return true;
    }

    /**
     * B-09: a forward sets off when his side's carrier faces upfield ({@link AiParams#runFacingCos}) and has had the
     * ball {@link AiParams#runTriggerS} x (1.5 - Football sense) (a clever man reads it sooner), the phase allows runs,
     * and fewer than {@link AiParams#maxRunners} of his side are running. The carrier's facing is what the runner sees
     * of his body shape. No draws.
     */
    /** TAC66-05 (placeholder D30): share of the run trigger's wait a counter-attacking side's forwards skip. */
    static final double COUNTER_RUN_SOONER = 0.6;

    private boolean runTrigger(int i, long tick) {
        int side = c.side[i];
        com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent ph = c.phases[side];
        int carrier = ph.carrier;
        if (carrier < 0 || carrier == i || c.runStartByPhase[c.phaseOf(i)] <= 0) {
            return false;
        }
        int s = c.tactics[side].attackSign;
        // TAC66-05: on the counter the forwards go sooner, and one more of them (off for a side without the order)
        boolean counter = c.counterWindow(side);
        double trigger = p.runTriggerS * (1.5 - c.senseEff);
        if (counter) {
            trigger *= 1 - COUNTER_RUN_SOONER;
        }
        if (s * c.body[carrier].fx < p.runFacingCos || tick - ph.carrierSince < c.secondsToTicks(trigger)) {
            return false;
        }
        int running = 0;
        for (int j = 0; j < c.cached; j++) {
            if (j != i && c.side[j] == side && tick < c.runUntil[j]) {
                running++;
            }
        }
        return running < p.maxRunners + (counter ? 1 : 0);
    }

    /**
     * B-10 rushing the keeper: the forward sent to rush him goes at him and charges as he gathers (the ball coming to
     * within {@link AiParams#rushChargeM} of him in the air, or in his hands); from 1892 ({@code keeperChargeProtected})
     * only while he plays it (in his hands or within his reach). Otherwise he stands a step goal-side of him.
     */
    private void rush(int i, long tick) {
        int t = c.side[i];
        int k = c.tactics[1 - t].keeperPlayer();
        int keeper = k < 0 ? -1 : c.member[1 - t][k];
        if (keeper < 0 || !c.onField(keeper)) {
            return;
        }
        PerceptionComponent pc = c.perception[i];
        double kx = pc.x(keeper);
        double ky = pc.y(keeper);
        double dBallKeeper = AiGeometry.dist(pc.ballX, pc.ballY, kx, ky);
        boolean protectedKeeper = c.world.params().rules.keeperChargeProtected();
        boolean gathering = protectedKeeper ? dBallKeeper < 1.5 : dBallKeeper < p.rushChargeM && pc.ballZ > 0.3;
        BodyComponent b = c.body[i];
        if (gathering && AiGeometry.dist(b.x, b.y, kx, ky) < p.chargeRangeM * 2 + keeperChargeM(i)) {
            c.move[i].charge = true;
            c.move[i].toward(b.x, b.y, kx, ky, c.sprint(i));
            return;
        }
        int s = c.tactics[t].attackSign;
        c.go(i, c.clampX(kx - s * 1.0), ky, c.sprint(i));
    }

    /**
     * B-10: while the opposing keeper holds the ball, the forward sent to rush him (still within his rush time)
     * charges him: fair in 1888-89; from 1892 too, as he is playing it. True if player i did.
     */
    boolean rushKeeper(int i, int holder, long tick) {
        com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent ph = c.phases[c.side[i]];
        if (!p.goalmouth || ph.rusher != i || tick >= ph.rushUntil || !c.athlete[holder].isKeeper()) {
            return false;
        }
        BodyComponent b = c.body[i];
        PerceptionComponent pc = c.perception[i];
        double kx = pc.x(holder);
        double ky = pc.y(holder);
        if (AiGeometry.dist(b.x, b.y, kx, ky) > p.rushChargeM + keeperChargeM(i)) {
            return false;
        }
        c.move[i].charge = true;
        c.move[i].toward(b.x, b.y, kx, ky, c.sprint(i));
        return true;
    }

    /**
     * TAC-03 "Rush the keeper" (and the centre forward's "charge the keeper" note): metres added to the range a rusher
     * charges the keeper from (0 for the default tactic; never below a body's reach).
     */
    private double keeperChargeM(int i) {
        TacticKnobs tk = c.tacticOf(c.side[i]);
        if (tk.neutral()) {
            return 0;
        }
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        int s = tc.slotOf[c.body[i].slot];
        Position at = s == TeamTacticsComponent.NO_SLOT ? null : tc.slot(s).position();
        return Math.max(-p.chargeRangeM, tk.of(TacticKnobs.Knob.CHARGE_KEEPER_RANGE, at));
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
        Position.Line line = tc.slot(slot).position().getLine();
        Shape.Anchors anchors = tc.anchors();
        Shape.Duty slotDuty = anchors == null ? null : anchors.duty(slot);
        boolean following = false; // TAC66-24: a man-marker on his man this tick
        if (slotDuty != null && slotDuty.sweeps()) {
            sweep(i, tc); // TAC65-06: the libero takes no man; he covers behind the line
            tx = c.ax;
            ty = c.ay;
        } else if (line == Position.Line.BACK || line == Position.Line.HALF) {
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
            double weight = Math.min(1, c.knobsOf(i)[BrainProfiles.K_MARK_WEIGHT]
                    + tc.instruction.markWeightBias()); // B-17: "every man to his man"
            int duty = i < c.duty.length ? c.duty[i] : -1;
            TacticKnobs tk = c.tacticOf(c.side[i]);
            // TAC-03 "Combined (man for man)": each man follows his duty man further from his place
            double dutyRadius = tk.neutral() ? p.dutyRadiusM
                    : p.dutyRadiusM * (1 + COMBINED_DUTY_GAIN * Math.max(0, tk.value(TacticKnobs.Knob.MARK_WEIGHT)));
            TeamUnderstanding u = tc.understanding();
            if (!u.neutral()) {
                // TAC-08: combined marking fails "when players are new to one another" (Walters): a duty man is let
                // go sooner; in a confusion spell the duties are mixed up (each takes the nearest man)
                boolean combined = !tk.neutral() && tk.value(TacticKnobs.Knob.MARK_WEIGHT) > 0;
                double deficit = u.cohesionDeficit((u.backs() + u.halfBacks()) / 2);
                dutyRadius *= 1 - p.understandingDutyLoss * deficit * (combined ? 1 : p.understandingIndependentShare);
                if (tc.confused(c.world.tickCount())) {
                    duty = -1;
                }
            }
            boolean stopper = slotDuty != null && slotDuty.marksTight();
            // TAC-NE mixed marking (the back line): he holds the line and picks up the man who comes into his zone
            double zonePick = tk.neutral() || stopper || line != Position.Line.BACK ? 0
                    : Math.max(0, tk.of(TacticKnobs.Knob.ZONE_PICK_UP, tc.slot(slot).position()));
            if (stopper) {
                dutyRadius *= p.brains.sweeper().stopperRadiusGain(); // TAC65-06: a stopper follows his man further
            }
            // TAC66-24: a man-marker (a MARK slot from the season's manMarking row) drops his zone: no leash
            double manMark = stopper && duty >= 0 ? c.manMarking(i) : 0;
            if (duty >= 0 && c.onField(duty)
                    && (manMark > 0 || AiGeometry.dist(ax, ay, pc.x(duty), pc.y(duty)) <= dutyRadius)) {
                mark = duty; // B-08: his duty man, followed while he stays within the duty radius of the anchor
                weight = stopper ? p.brains.sweeper().stopperWeight() : p.dutyWeight; // TAC65-06: and tighter
                c.brain[i].roleTarget = duty;
            } else if (p.roleHolds) {
                mark = keepMark(i, mark, md, ax, ay);
            }
            double pickW = -1; // TAC-NE: across to the man in his zone (and goal-side of one who is behind the line)
            boolean pickDepth = false;
            if (zonePick > 0 && mark >= 0
                    && AiGeometry.dist(ax, ay, pc.x(mark), pc.y(mark)) <= p.markRadiusM * ZONE_PICK_RADIUS) {
                pickW = Math.min(1, ZONE_PICK_WEIGHT * zonePick);
                pickDepth = tc.attackSign * (pc.x(mark) - ax) < 0;
            }
            if (mark >= 0) {
                double gx = -tc.attackSign * c.hl;
                double manX = pc.x(mark);
                double manY = pc.y(mark);
                double goalSide = p.markGoalSideM;
                if (stopper && mark == duty) {
                    // TAC65-06: a stopper goes with his man's run (where he will be) and a step deeper
                    double lead = p.throughLeadS * p.brains.sweeper().stopperLeadShare();
                    manX = c.clampX(manX + pc.vx(mark) * lead);
                    manY = c.clampY(manY + pc.vy(mark) * lead);
                    goalSide = p.brains.sweeper().stopperGoalSideM()
                            * (1 - MAN_MARK_TIGHTEN * manMark); // TAC66-24: the man-marker stands tighter
                }
                double lapse = c.lapse(i); // CAL-LATE: a tired marker reacts late to his man's run
                if (lapse > 0) {
                    double trail = c.bp.biteTrailS * lapse;
                    manX = c.clampX(manX - pc.vx(mark) * trail);
                    manY = c.clampY(manY - pc.vy(mark) * trail);
                }
                double ux = gx - manX;
                double uy = -manY;
                double n = Math.sqrt(ux * ux + uy * uy) + 1e-9;
                double mx = manX + ux / n * goalSide;
                double my = manY + uy / n * goalSide;
                double w = AiGeometry.clamp01(weight
                        * (1 + p.markingWeightGain * (c.skill[i].marking - 0.5))); // B-14: marking
                if (manMark > 0 && mark == duty) {
                    w = Math.max(w, manMark); // TAC66-24: on his man whatever his marking
                    following = !trapping;
                }
                w *= 1 - c.bp.biteMark * lapse; // CAL-LATE: and lets him drift off (marking slack)
                double wx = w;
                double wy = w;
                if (pickW > w) {
                    wy = pickW; // TAC-NE: he steps across to the man in his zone but keeps the line's depth,
                    wx = pickDepth ? pickW : w; // unless the man is behind it: then he drops goal-side of him
                }
                tx = trapping ? ax : ax + (mx - ax) * wx; // TAC66-07: stepping up he leaves his man for the line
                ty = ay + (my - ay) * wy;
                if (following && tc.attackSign * tx > -MAN_MARK_HOME_M) {
                    tx = -tc.attackSign * MAN_MARK_HOME_M; // TAC66-24: he lets his man go into their own half
                }
            }
        }
        if (line == Position.Line.FORWARD) {
            TacticKnobs tk = c.tacticOf(c.side[i]);
            double shadow = tk.neutral() ? 0 : tk.of(TacticKnobs.Knob.SHADOW_WEIGHT, tc.slot(slot).position());
            if (shadow > 0) {
                // TAC-03 place note "shadow the centre half": he stays on the man nearest his place
                int near = -1;
                double nd = p.markRadiusM;
                for (int j = 0; j < c.cached; j++) {
                    if (c.side[j] != c.side[i] && c.onField(j)) {
                        double d = AiGeometry.dist(ax, ay, pc.x(j), pc.y(j));
                        if (d < nd) {
                            nd = d;
                            near = j;
                        }
                    }
                }
                if (near >= 0) {
                    double w = AiGeometry.clamp01(shadow);
                    tx += (pc.x(near) - tx) * w;
                    ty += (pc.y(near) - ty) * w;
                }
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
        boolean sharp = far > recover || danger || trapping // TAC66-07: the step-up is made at speed
                || following && far > MAN_MARK_CLOSE_M; // TAC66-24: he goes with his man, not at a jog
        double pace = following && far > MAN_MARK_CLOSE_M ? MAN_MARK_PACE : 0.85; // TAC66-24: he races his man
        // CAL-TAC66-B: a presser the ball went past turns and jogs back (no sprint until the window ends)
        c.go(i, tx, ty, sharp && c.athlete[i].stamina > 0.4 && !c.pressBeaten(i) ? pace * c.athlete[i].topSpeed
                : c.cruise(i));
    }

    /**
     * TAC65-06: the libero's spot when the other side has the ball (into {@link AiContext#ax}, {@link AiContext#ay},
     * from his anchor already there): no deeper than his anchor, {@code behindM} goal-side of his deepest team-mate in
     * the back line and {@code goalSideM} goal-side of the deepest opposing outfielder (as he sees them), slid
     * {@code ballPull} of the way across toward that man. He reads a run: when an opponent runs at his goal faster than
     * a through ball's runner ({@code throughMinSpeedMps}), he goes toward the spot a through ball to the deepest such
     * man would be played to (brains.json {@code markingSweeper}). No draws.
     */
    private void sweep(int i, TeamTacticsComponent tc) {
        PerceptionComponent pc = c.perception[i];
        com.rndmodgames.futtoboru.match.ecs.ai.brain.SweeperKnobs k = p.brains.sweeper();
        int t = c.side[i];
        int s = tc.attackSign;
        double x = s * c.ax; // his own frame: his goal at -hl
        double deepest = Double.POSITIVE_INFINITY;
        double deepY = pc.ballY;
        int runner = -1;
        double runnerX = Double.POSITIVE_INFINITY;
        for (int j = 0; j < c.cached; j++) {
            if (j == i || !c.onField(j) || c.athlete[j].isKeeper()) {
                continue;
            }
            double xj = s * pc.x(j);
            if (c.side[j] == t) {
                int sj = tc.slotOf[c.body[j].slot];
                if (sj != TeamTacticsComponent.NO_SLOT && c.lineOf(t, sj) == Position.Line.BACK) {
                    x = Math.min(x, xj - k.behindM());
                }
            } else {
                x = Math.min(x, xj - k.goalSideM());
                if (xj < deepest) {
                    deepest = xj;
                    deepY = pc.y(j);
                }
                // a man running at his goal, the deepest of them: the one a through ball looks for
                if (-s * pc.vx(j) > p.throughMinSpeedMps && xj < runnerX) {
                    runnerX = xj;
                    runner = j;
                }
            }
        }
        double y = c.ay + (deepY - c.ay) * k.ballPull();
        if (runner >= 0) {
            // he reads the run: to the spot a through ball would be played to, ahead of the runner
            double lx = s * (pc.x(runner) + pc.vx(runner) * p.throughLeadS);
            x = Math.min(x, lx);
            double ly = pc.y(runner) + pc.vy(runner) * p.throughLeadS;
            y = c.ay + (ly - c.ay) * k.ballPull();
        }
        x = Math.max(x, -c.hl + 3);
        c.ax = s * x;
        c.ay = c.clampY(y);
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
    /** ERA-25: the kick-off depth of the side's full backs (the first back slot), else {@code otherwise}. */
    private static double backDepth(TeamTacticsComponent tc, double otherwise) {
        for (int s = 0; s < tc.size; s++) {
            if (tc.slot(s).position() == Position.FULL_BACK) {
                return tc.slot(s).depth();
            }
        }
        return otherwise;
    }

    /**
     * TAC66-07: the man who calls side {@code team}'s offside trap: of its two centre halves on the field, the better
     * leader (the first in slot order on a tie); -1 when the shape is not a flat back four (four in the back line, two
     * centre halves, no sweeper) or neither centre half is on the field. The old shapes never get here.
     */
    int trapLeader(int team, TeamTacticsComponent tc) {
        int backs = 0;
        int centre = 0;
        int leader = -1;
        for (int s = 0; s < SLOTS; s++) {
            Position at = tc.slot(s).position();
            if (at == Position.SWEEPER) {
                return -1;
            }
            if (at.getLine() == Position.Line.BACK) {
                backs++;
            }
            if (at == Position.CENTRE_HALF) {
                centre++;
                int k = c.member[team][s];
                if (k >= 0 && c.onField(k) && (leader < 0 || c.skill[k].leadership > c.skill[leader].leadership)) {
                    leader = k;
                }
            }
        }
        return backs == 4 && centre == 2 ? leader : -1;
    }

    /**
     * TAC66-07: metres player i steps up with the trap now: the knob's share of {@link AiParams#trapStepM}. The leader
     * calls it when he sees the ball go back or square ahead of the line, and the four hold the higher line for
     * {@link AiParams#trapHoldS} after his last call ({@link TeamTacticsComponent#trapUntil}); else 0. On each call one
     * man may miss it, by a counter hash of the call's tick (no draw) against a chance that grows with the backs'
     * cohesion and the side's familiarity deficits; he holds his place and plays the runners on.
     */
    double trapStep(int i, TeamTacticsComponent tc, TacticKnobs tk, int leader) {
        PerceptionComponent lp = c.perception[leader];
        int s = tc.attackSign;
        double vx = s * lp.ballVx;
        double vy = lp.ballVy;
        double speed = Math.sqrt(vx * vx + vy * vy);
        long now = c.world.tickCount();
        if (speed >= p.trapTriggerSpeed && vx >= -p.trapSquareShare * speed
                && s * lp.ballX >= s * c.body[leader].x + p.trapBallAheadM) {
            if (now >= tc.trapUntil) {
                tc.trapFrom = now; // a new call
            }
            tc.trapUntil = now + c.secondsToTicks(p.trapHoldS);
        }
        if (now >= tc.trapUntil) {
            return 0;
        }
        int team = c.side[i];
        TeamUnderstanding u = tc.understanding();
        double deficit = Math.max(u.cohesionDeficit(u.backs()), u.familiarityDeficit(u.kickOff()));
        double chance = p.trapMisstepBase + p.trapMisstepGain * deficit;
        long h = com.rndmodgames.futtoboru.engine.random.SplittableRandomSource.mix64(tc.trapFrom * 0x9E3779B9L
                + team * 31L + 0x7A9L);
        if ((h & 0xFFFF) / 65536.0 < chance && i == misstep(team, tc, leader, h >>> 16)) {
            return 0;
        }
        return p.trapStepM * tk.trapStep();
    }

    /** TAC66-07: the back-line man (not the leader) who misses the step for hash {@code h}, -1 with none on the field. */
    private int misstep(int team, TeamTacticsComponent tc, int leader, long h) {
        int n = 0;
        for (int pass = 0; pass < 2; pass++) {
            int pick = pass == 0 ? -1 : (int) Long.remainderUnsigned(h, n);
            int seen = 0;
            for (int s = 0; s < SLOTS; s++) {
                int k = c.member[team][s];
                if (tc.slot(s).position().getLine() == Position.Line.BACK && k >= 0 && k != leader && c.onField(k)) {
                    if (seen++ == pick) {
                        return k;
                    }
                }
            }
            n = seen;
            if (n == 0) {
                return -1;
            }
        }
        return -1;
    }

    /**
     * TAC66-11: the free role's lateral (his side's frame): moved {@link #FREE_ACROSS} x freedom of the way to the ball's
     * lateral, then the one of that spot and a step either side with the most room from the nearest opponent he sees
     * (ties: the first). No draws.
     */
    private double freeLateral(int i, int s, double x, double y, double byT, double freedom) {
        double w = Math.min(1, FREE_ACROSS * freedom);
        double base = (1 - w) * y + w * byT;
        PerceptionComponent pc = c.perception[i];
        double best = base;
        double bestRoom = -1;
        for (int k = -1; k <= 1; k++) {
            double cy = base + k * FREE_LOOK_M;
            double room = Double.MAX_VALUE;
            for (int j = 0; j < c.cached; j++) {
                if (c.side[j] == c.side[i] || !c.onField(j)) {
                    continue;
                }
                room = Math.min(room, AiGeometry.dist(x, cy, s * pc.x(j), s * pc.y(j)));
            }
            if (room > bestRoom) {
                bestRoom = room;
                best = cy;
            }
        }
        return best;
    }

    /** TAC-08: the across drift of the anchor being built (a confusion spell), metres. */
    private double confusedDy;
    /** TAC66-07: the man whose anchor was just built is stepping up with the trap (he leaves his man for the line). */
    private boolean trapping;

    void anchor(int i, int slot, boolean attacking, double ballX, double ballY) {
        TeamTacticsComponent tc = c.tactics[c.side[i]];
        Shape.Slot sl = tc.slot(slot);
        double hl = c.hl;
        double hw = c.hw;
        double onside = c.onside;
        int s = tc.attackSign;
        double bxT = s * ballX;
        double byT = s * ballY;
        double depth = sl.depth();
        double lateral = sl.lateral();
        boolean overlap = false;
        Shape.Anchors anchors = tc.anchors();
        if (anchors != null) {
            // TAC65-05: a 1958-70 shape: the slot's own spot in this phase, from its duty
            Shape.Phase phase = c.phaseOf(i) == com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhase.LOST_BALL.ordinal()
                    ? Shape.Phase.TRANSITION : (attacking ? Shape.Phase.ATTACK : Shape.Phase.DEFEND);
            depth = anchors.depth(slot, sl, phase);
            lateral = anchors.lateral(slot, sl, phase);
            Shape.Duty duty = anchors.duty(slot);
            overlap = attacking && duty != null && duty.overlaps();
        }
        if (tc.hasSlotRoles()) {
            // REV65-11: the disc moved off its spot on the board shifts his anchor (any shape; 0 for a slot without)
            depth = Shape.offsetDepth(depth, tc.slotRole(TacticKnobs.Knob.SLOT_DEPTH, slot));
            lateral = Shape.offsetLateral(lateral, tc.slotRole(TacticKnobs.Knob.SLOT_LATERAL, slot));
        }
        double baseX = -hl + Math.min(depth, 1) * hl;
        Position.Line line = sl.position().getLine();
        TacticKnobs tk = c.tacticOf(c.side[i]);
        boolean centreHalf = line == Position.Line.HALF && Math.abs(sl.lateral()) < CENTRE_LATERAL;
        boolean thirdBack = tk.thirdBack();
        boolean stopper = centreHalf && thirdBack;
        if (stopper) {
            // ERA-25: the third back (1925): the centre-half plays in the back line, level with the full backs
            line = Position.Line.BACK;
            baseX = -hl + Math.min(backDepth(tc, sl.depth()), 1) * hl;
        }
        double[] k = c.knobsOf(i);
        double x;
        double lo;
        double hi;
        if (attacking) {
            x = baseX + k[BrainProfiles.K_SHIFT_ATTACK] * bxT + k[BrainProfiles.K_PUSH];
        } else {
            double shift = line == Position.Line.BACK ? k[BrainProfiles.K_SHIFT_BACKS]
                    : (line == Position.Line.HALF ? k[BrainProfiles.K_SHIFT_HALVES] : k[BrainProfiles.K_SHIFT_FORWARDS]);
            x = baseX + shift * bxT - k[BrainProfiles.K_DROP];
            if (anchors != null && anchors.hasSweeper()
                    && (line == Position.Line.BACK || line == Position.Line.HALF)) {
                x -= p.brains.sweeper().blockDropM(); // TAC65-06: the bolt sits deep
            }
        }
        if (line != Position.Line.GOAL) {
            // B-17: the line height ordered ("backs up to halfway" / "stay home") and the captain's stance
            x += tc.instruction.lineBiasM() + c.p.stanceLineM * c.phases[c.side[i]].stance;
        }
        if (!tk.neutral() && line != Position.Line.GOAL) {
            // TAC-03: the tactic's line height in this phase ("stay home" / "play up for offside")
            x += tk.lineBias(c.phaseOf(i));
            if (stopper) {
                // ERA-25: the third back holds the line; "watch the centre forward" and pushing up do not apply
            } else if (centreHalf) {
                x += tk.of(TacticKnobs.Knob.CENTRE_HALF_DEPTH_M, sl.position()); // "watch the centre forward"
            } else if (line == Position.Line.HALF && attacking) {
                x += tk.of(TacticKnobs.Knob.PUSH_ATTACK_M, sl.position()); // wing halves "push up"
            }
            if (line == Position.Line.BACK) {
                x += tk.of(TacticKnobs.Knob.BACK_LINE_M, sl.position()); // ENG-SIGHT-c: the backs hold deeper in fog
            }
        }
        trapping = false;
        if (line == Position.Line.BACK && !attacking) {
            double noise = tk.neutral() ? 0 : tk.value(TacticKnobs.Knob.OFFSIDE_LINE_NOISE);
            int leader = tk.trapStep() == 0 || anchors == null ? -1 : trapLeader(c.side[i], tc);
            if (leader >= 0) {
                // TAC66-07: the back four steps up together on its leader's call, in place of the static jitter
                noise = 0;
                double step = trapStep(i, tc, tk, leader);
                trapping = step > 0;
                x += step;
            }
            TeamUnderstanding u = tc.understanding();
            if (!u.neutral()) {
                // TAC-08: backs new to each other step up out of time with one another
                noise += p.understandingLineNoise * u.cohesionDeficit(u.backs());
            }
            if (noise != 0) {
                // the line steps up for offside in fits and starts (deterministic, no draws): -1..1 x noise x 10 m
                long beat = c.world.tickCount() / LINE_BEAT_TICKS + slot * 3L;
                x += ((beat % 5) - 2) / 2.0 * noise * LINE_NOISE_M;
            }
        }
        if (line != Position.Line.GOAL && tc.confused(c.world.tickCount())) {
            // TAC-08: a confusion spell: each man's place drifts, fixed for him for the spell ("lost their places")
            long h = com.rndmodgames.futtoboru.engine.random.SplittableRandomSource.mix64(tc.confusedFrom * 31 + slot);
            x += (((h & 0xFFFF) / 65535.0) * 2 - 1) * p.understandingDriftM;
            confusedDy = ((((h >>> 16) & 0xFFFF) / 65535.0) * 2 - 1) * p.understandingDriftM;
        } else {
            confusedDy = 0;
        }
        switch (line) {
            case GOAL:
                lo = -hl + 0.5;
                hi = -hl + 6;
                break;
            case BACK:
                lo = -hl + 5;
                hi = overlap ? hl - 22 : (attacking ? 12 : 0); // TAC65-05: an overlapping full back goes up as a half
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
        double freedom = attacking ? tc.slotRole(TacticKnobs.Knob.FREEDOM, slot) : 0;
        if (freedom > 0) {
            // TAC66-11: the free role leaves his spot: toward the ball, a little ahead of it, between their lines
            double w = Math.min(1, FREE_ALONG * freedom);
            x = (1 - w) * x + w * (bxT + FREE_AHEAD_M);
        }
        x = AiGeometry.clamp(x, lo, hi);
        if (line == Position.Line.FORWARD && x > onside - p.onsideMarginM) {
            x = Math.max(onside - p.onsideMarginM, lo); // keep onside of the third-last man
        }
        double spread = attacking ? (tc.style == TeamStyle.COMBINATION ? k[BrainProfiles.K_SPREAD_COMBINATION]
                : k[BrainProfiles.K_SPREAD_DRIBBLING]) + tc.instruction.spreadBias() : k[BrainProfiles.K_SPREAD_DEFEND];
        if (!tk.neutral() && line == Position.Line.HALF && !centreHalf) {
            spread *= 1 + tk.of(TacticKnobs.Knob.WING_HALF_WIDTH, sl.position()); // TAC-03 wing halves' width
        }
        if (!tk.neutral() && attacking
                && (sl.position() == Position.RIGHT_WING || sl.position() == Position.LEFT_WING)) {
            spread *= 1 + tk.of(TacticKnobs.Knob.WINGER_WIDTH, sl.position()); // ENG-SIGHT-c: infield, to be seen
        }
        if (thirdBack && line == Position.Line.BACK && !stopper) {
            spread *= 1 + THIRD_BACK_WIDEN; // ERA-25: with a third back the full backs go out to the wingers
        }
        double y = lateral * hw * spread + k[BrainProfiles.K_LATERAL] * byT + confusedDy;
        if (freedom > 0) {
            y = freeLateral(i, s, x, y, byT, freedom);
        }
        y = AiGeometry.clamp(y, -(hw - 2), hw - 2);
        c.ax = s * x;
        c.ay = s * y;
        if (i < c.placeX.length) {
            c.placeX[i] = c.ax; // TAC66-26: his place as the interchange reads it
            c.placeY[i] = c.ay;
        }
    }
}
