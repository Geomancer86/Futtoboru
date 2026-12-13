package com.rndmodgames.futtoboru.match.ecs.action;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * What a player wants to do with the ball (E-14): an {@link ActionIntent}, a target point and height, power and
 * spin. Written by the AI (E-15) or tests with {@link #set}; consumed by {@link ActionSystem}, which executes it once
 * the ball is in reach (it stays armed for {@code armTicks}) and writes {@link #result}.
 */
public final class ActionCommand implements Component, HashedComponent {

    /** No command yet. */
    public static final int RESULT_NONE = 0;
    /** Armed, waiting for the ball to come into reach. */
    public static final int RESULT_PENDING = 1;
    /** Executed: the ball was played. */
    public static final int RESULT_DONE = 2;
    /** The ball never came into reach while armed. */
    public static final int RESULT_EXPIRED = 3;
    /** Refused: hands where the season's law forbids them, or hands by an outfield player. */
    public static final int RESULT_ILLEGAL_HANDLING = 4;
    /** Someone played the ball first this tick, or a keeper holds it. */
    public static final int RESULT_CONTESTED = 5;

    public ActionIntent intent = ActionIntent.NONE;
    /** Target point on the pitch and height above the ground, m (axes as the ball). */
    public double targetX, targetY, targetZ;
    /** 0..1: shot pace, dribble touch length, throw effort. */
    public double power;
    /** Wanted side spin, rad/s (positive curls left), for curled passes, crosses and shots. */
    public double spin;
    /** Ticks the command stays armed. */
    public int armTicksLeft;
    /** {@code RESULT_*} of the last command. */
    public int result = RESULT_NONE;
    /** Tick of the last result change. */
    public long resultTick;
    /** B-16: this armed action has had its one instinctive-handball check (an outfielder; reset by {@link #set}). */
    public boolean handChecked;
    /**
     * B-14: the restart this action takes ({@code RestartType} ordinal), -1 in play: the taker's set-piece rating
     * shares in its accuracy. Set by the AI after {@link #set} (which clears it).
     */
    public int setPiece = -1;
    /**
     * TAC65-06: the AI chose this pass as a through ball (into the path of a man running in behind). A stat only
     * ({@link PossessionComponent#throughBalls}): not hashed, never read by play. Set by the AI after {@link #set}
     * (which clears it).
     */
    public boolean through;
    /**
     * TAC66-27b: a corner set-up man's edge at this header (m): a zonal man attacking the ball in his zone, or a
     * marker goal-side of his man, reaches this much further for it, meets it as if this much nearer and adds as much
     * (times {@code ActionParams#setUpDuelW} plus the reach weight) to his aerial duel score; negative (a marker his
     * man got across) only the last two, against him. 0 in open play. Set by the AI after {@link #set} (which clears
     * it); hashed only when set.
     */
    public double edgeM;
    /**
     * TAC66-27b: the edge is a zonal man's set jump at the rim of his zone (the seam with the next): an attacker
     * coming in from a planned run ({@link #runIn}) takes it from him in the aerial duel.
     */
    public boolean edgeZone;
    /**
     * TAC66-27b: this header is an attacker's at the end of his planned corner run (he attacks the ball from his run).
     * Set by the AI after {@link #set} (which clears it); hashed only when set.
     */
    public boolean runIn;

    /** Arms an action for {@code armTicks} ticks (use {@code ActionParams.armTicks} for the default). */
    public ActionCommand set(ActionIntent intent, double targetX, double targetY, double targetZ, double power,
            int armTicks) {
        if (intent == null) {
            throw new IllegalArgumentException("intent");
        }
        this.intent = intent;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
        this.power = power < 0 ? 0 : (power > 1 ? 1 : power);
        this.spin = 0;
        this.armTicksLeft = intent == ActionIntent.NONE ? 0 : armTicks;
        this.result = intent == ActionIntent.NONE ? RESULT_NONE : RESULT_PENDING;
        this.handChecked = false;
        this.setPiece = -1;
        this.through = false;
        this.edgeM = 0;
        this.edgeZone = false;
        this.runIn = false;
        return this;
    }

    public ActionCommand withSpin(double spinRadS) {
        this.spin = spinRadS;
        return this;
    }

    public ActionCommand cancel() {
        intent = ActionIntent.NONE;
        armTicksLeft = 0;
        return this;
    }

    public boolean armed() {
        return intent != ActionIntent.NONE;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("act.intent", intent.ordinal());
        h.mix("act.tx", targetX);
        h.mix("act.ty", targetY);
        h.mix("act.tz", targetZ);
        h.mix("act.power", power);
        h.mix("act.spin", spin);
        h.mix("act.arm", armTicksLeft);
        h.mix("act.result", result);
        h.mix("act.resultTick", resultTick);
        h.mix("act.handChecked", handChecked ? 1 : 0);
        h.mix("act.setPiece", setPiece);
        if (edgeM != 0) { // TAC66-27b: only a corner set-up's header (old matches hash as before)
            h.mix("act.edgeM", edgeM);
            h.mix("act.edgeZone", edgeZone ? 1 : 0);
        }
        if (runIn) {
            h.mix("act.runIn", 1);
        }
    }
}
