package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;

/**
 * One player's behaviour record (B-06H stage 1, MATCH_AI_HYBRID 2): his role and since when, the man he marks, his
 * brain profile (S1-07) and his current on-ball choice (S1-06, sticky utility). Primitives only, fixed size. Later
 * stages append the plan and tree cursor.
 */
public final class BrainComponent implements Component, HashedComponent {

    /** Cosine of 30 degrees: a dribble within this of the current one is the same choice (dot product, no trig). */
    public static final double SAME_DRIBBLE_COS = 0.8660254037844386;

    /** {@link Role} ordinal, {@link Role#NONE} for none. */
    public int role = Role.NONE;
    public long roleSince;
    /** The marked man (AI player order), -1 none. */
    public int roleTarget = -1;
    /** Index into {@code BrainProfiles#profiles()} for his slot line and club style, -1 the engine defaults. */
    public int profile = -1;
    /** Current on-ball choice (S1-06): {@link ActionIntent} ordinal, -1 none; the mate for a pass; since when. */
    public int choiceIntent = -1;
    public int choiceMate = -1;
    public long choiceSince;
    /** The current dribble's direction (unit vector) and the pressure on him when the choice was made. */
    public double choiceDx, choiceDy, choicePressure;
    /**
     * A-07: his time to the ball in his side's shared ranking of this think round (s, from the shared lagged snapshot)
     * and the same time as he misjudges it himself; the round they belong to (-1 none).
     */
    public double rankTime, rankSelf;
    public long rankRound = -1;
    /**
     * B-06H stage 2: the behaviour-tree cursor ({@code BtRunner}): the tree index in {@code BtLibrary} and the root he
     * runs (-1 none), the leaf he is on (-1 start at the root) and since when; the named position he was assigned at
     * this restart (-1 none); the restart the cursor belongs to (its ready tick, -1 none); the keeper's bounces in this
     * spell of holding.
     */
    public int btTree = -1, btRoot = -1, btNode = -1, btSpot = -1;
    public long btSince, btRestart = -1;
    public int btBounces;
    /**
     * B-06H stage 3: the GOAP plan in hand ({@code PlanRole}): plan id ({@code FootballActions.PLAN_*}, 0 none), its
     * steps ({@code FootballActions} indices) and length, the current step and since when, the partner (AI player
     * order, -1 none) and his board slot; the tick of his next plan review (re-plan period, from his Football sense);
     * where a plan sends him off the ball (a partner's spot, the one-two runner's space) and until when.
     */
    public int planId, planLen, planStep, planPartner = -1, planSlot = -1;
    public final int[] planSteps = new int[3];
    public long planSince, planCheckAt;
    public double planTx, planTy;
    public long planRunUntil;
    /** B-06H IQ-10: the tick of his next duty-role review (ball-watching: a low-sense man reviews late). */
    public long nextReview;
    /** B-08: the first defender jockeys (holds goal-side of the carrier) until this tick, 0 none. */
    public long jockeyUntil;
    /**
     * TAC66-27b: his duty in his side's corner set-up, kept from the dead ball into the first seconds of play
     * ({@code CornerSetUp}): {@link #DUTY_NONE}, {@link #DUTY_ZONE} (he attacks the ball that comes into his zone
     * around {@code dutyX, dutyY}) or {@link #DUTY_MAN} (he stays goal-side of attacker {@code dutyMan}, AI player
     * order, and contests his header); the corner it belongs to (its ready tick, -1 none). Hashed only when set, so a
     * side without a set-up hashes as before.
     */
    public int cornerDuty, dutyMan = -1;
    public double dutyX, dutyY;
    public long dutyRestart = -1;
    /** TAC66-27b: his first think in play after that corner (-1 not yet). */
    public long dutyLive = -1;
    /**
     * TAC66-27b: the corner (its ready tick) at which he made a planned run into the goalmouth (attacking side), -1
     * none: he attacks the ball from his run. Hashed only when set.
     */
    public long runRestart = -1;

    public static final int DUTY_NONE = 0, DUTY_ZONE = 1, DUTY_MAN = 2;

    /** TAC66-27b: drops the corner duty. */
    public void dutyEnd() {
        cornerDuty = DUTY_NONE;
        dutyMan = -1;
        dutyRestart = -1;
        dutyLive = -1;
    }

    /** Drops the role (dead ball, a holder, off the field): the next think picks freely. */
    public void clear() {
        role = Role.NONE;
        roleTarget = -1;
        jockeyUntil = 0;
        clearChoice();
    }

    /** Leaves any behaviour tree (the ball back in play, a new restart): the next tree starts at its root. */
    public void btEnd() {
        btTree = -1;
        btRoot = -1;
        btNode = -1;
        btSpot = -1;
        btRestart = -1;
    }

    /** Drops the plan in hand (not the board slot: the caller frees it). */
    public void planDrop() {
        planId = 0;
        planLen = 0;
        planStep = 0;
        planPartner = -1;
        planSlot = -1;
    }

    /** Forgets the on-ball choice (a new role, the ball lost): the next choice gets no stickiness. */
    public void clearChoice() {
        choiceIntent = -1;
        choiceMate = -1;
    }

    /**
     * S1-06: whether an option is his current choice: the same intent; for a pass the same mate; for a dribble a
     * direction within 30 degrees of the current one ({@code dx, dy} a unit vector).
     */
    public boolean isChoice(ActionIntent intent, int mate, double dx, double dy) {
        if (choiceIntent != intent.ordinal()) {
            return false;
        }
        if (intent == ActionIntent.PASS) {
            return mate == choiceMate;
        }
        return intent != ActionIntent.DRIBBLE_TOUCH || dx * choiceDx + dy * choiceDy >= SAME_DRIBBLE_COS;
    }

    /**
     * S1-06 dribble commitment: a chosen dribble still holds at {@code tick} ({@code holdTicks} from its choice) unless
     * the pressure on him rose by more than {@code pressureBreak}, a shot scores above {@code shotBreakU}, or the ball
     * left his control ({@code lostControl}).
     */
    public boolean dribbleHeld(long tick, long holdTicks, double pressure, double pressureBreak, double shotU,
            double shotBreakU, boolean lostControl) {
        return choiceIntent == ActionIntent.DRIBBLE_TOUCH.ordinal() && tick - choiceSince < holdTicks
                && pressure - choicePressure <= pressureBreak && shotU <= shotBreakU && !lostControl;
    }

    /** Records the option played this think: a new choice starts its clock; the same one keeps it (and steers on). */
    public void choose(ActionIntent intent, int mate, double dx, double dy, double pressure, long tick) {
        if (!isChoice(intent, mate, dx, dy)) {
            choiceIntent = intent.ordinal();
            choiceMate = intent == ActionIntent.PASS ? mate : -1;
            choiceSince = tick;
            choicePressure = pressure;
        }
        if (intent == ActionIntent.DRIBBLE_TOUCH) {
            choiceDx = dx;
            choiceDy = dy;
        }
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("brain.role", role);
        h.mix("brain.since", roleSince);
        h.mix("brain.target", roleTarget);
        h.mix("brain.profile", profile);
        h.mix("brain.choice", choiceIntent);
        h.mix("brain.choiceMate", choiceMate);
        h.mix("brain.choiceSince", choiceSince);
        h.mix("brain.choiceDx", choiceDx);
        h.mix("brain.choiceDy", choiceDy);
        h.mix("brain.choicePressure", choicePressure);
        h.mix("brain.rankTime", rankTime);
        h.mix("brain.rankSelf", rankSelf);
        h.mix("brain.rankRound", rankRound);
        h.mix("brain.btTree", btTree);
        h.mix("brain.btRoot", btRoot);
        h.mix("brain.btNode", btNode);
        h.mix("brain.btSpot", btSpot);
        h.mix("brain.btSince", btSince);
        h.mix("brain.btRestart", btRestart);
        h.mix("brain.btBounces", btBounces);
        h.mix("brain.planId", planId);
        h.mix("brain.planLen", planLen);
        h.mix("brain.planStep", planStep);
        h.mix("brain.planPartner", planPartner);
        h.mix("brain.planSlot", planSlot);
        for (int k = 0; k < planSteps.length; k++) {
            h.mix("brain.planSteps", planSteps[k]);
        }
        h.mix("brain.planSince", planSince);
        h.mix("brain.planCheckAt", planCheckAt);
        h.mix("brain.planTx", planTx);
        h.mix("brain.planTy", planTy);
        h.mix("brain.planRunUntil", planRunUntil);
        h.mix("brain.nextReview", nextReview);
        h.mix("brain.jockeyUntil", jockeyUntil);
        if (cornerDuty != DUTY_NONE) { // TAC66-27b: only a corner set-up's men (old matches hash as before)
            h.mix("brain.cornerDuty", cornerDuty);
            h.mix("brain.dutyMan", dutyMan);
            h.mix("brain.dutyX", dutyX);
            h.mix("brain.dutyY", dutyY);
            h.mix("brain.dutyRestart", dutyRestart);
            h.mix("brain.dutyLive", dutyLive);
        }
        if (runRestart != -1) {
            h.mix("brain.runRestart", runRestart);
        }
    }
}
