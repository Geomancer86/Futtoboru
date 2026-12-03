package com.rndmodgames.futtoboru.match.ecs.ai.plan;

import com.rndmodgames.futtoboru.match.ecs.StateHash;

/**
 * A side's plan board (B-06H S3-03, MATCH_AI_HYBRID 6): two slots for plans with a partner (owner, partner, plan,
 * step, expiry), the one-plan-per-side-per-tick token and the plans counter. Lives on the side's
 * {@code TeamPhaseComponent} and is hashed with it. Men are AI player order indices, -1 none. Fixed size, no
 * allocation.
 */
public final class PlanBoard {

    public static final int SLOTS = 2;

    public final int[] owner = {-1, -1};
    public final int[] partner = {-1, -1};
    public final int[] plan = new int[SLOTS];
    /** The slot's current step ({@link FootballActions} index). */
    public final int[] step = new int[SLOTS];
    public final long[] expires = new long[SLOTS];
    /** The tick a plan was last made on this side (one plan per side per tick), -1 none. */
    public long tokenTick = -1;
    /** Planner runs by this side this match (S3-06 counter: the cost). */
    public long plans;
    /** Plans adopted (two or three steps, partner found) by this side this match. */
    public long made;
    /** Plans that came off (their last step played), by plan id ({@code FootballActions.PLAN_*}). */
    public final long[] done = new long[5];
    /** Plans adopted, by plan id. */
    public final long[] madeBy = new long[5];

    /** Whether the side may still plan this tick. */
    public boolean tokenFree(long tick) {
        return tokenTick != tick;
    }

    /** Takes the token for this tick and counts the planner run. */
    public void takeToken(long tick) {
        tokenTick = tick;
        plans++;
    }

    private boolean live(int k, long tick) {
        return owner[k] >= 0 && tick < expires[k];
    }

    /**
     * Takes a slot for {@code own}'s plan with {@code mate}: his own slot if he has one, else a free or expired one;
     * -1 when both are live (the plan is not made). A partner already on the board for another plan is refused.
     */
    public int take(int own, int mate, int planId, int firstStep, long tick, long until) {
        int k = slotOf(own);
        if (k < 0) {
            for (int s = 0; s < SLOTS; s++) {
                if (!live(s, tick)) {
                    k = s;
                    break;
                }
            }
        }
        if (k < 0) {
            return -1;
        }
        int other = partnerSlot(mate, tick);
        if (other >= 0 && other != k) {
            return -1;
        }
        owner[k] = own;
        partner[k] = mate;
        plan[k] = planId;
        step[k] = firstStep;
        expires[k] = until;
        return k;
    }

    /** The slot {@code own} owns (live or not), -1 none. */
    public int slotOf(int own) {
        for (int k = 0; k < SLOTS; k++) {
            if (owner[k] == own) {
                return k;
            }
        }
        return -1;
    }

    /** The live slot naming {@code mate} as partner, -1 none. */
    public int partnerSlot(int mate, long tick) {
        if (mate < 0) {
            return -1;
        }
        for (int k = 0; k < SLOTS; k++) {
            if (partner[k] == mate && live(k, tick)) {
                return k;
            }
        }
        return -1;
    }

    /** Frees slot {@code k}. */
    public void release(int k) {
        if (k >= 0 && k < SLOTS) {
            owner[k] = -1;
            partner[k] = -1;
            plan[k] = 0;
            step[k] = 0;
            expires[k] = 0;
        }
    }

    /** Frees every slot (possession lost). */
    public void clear() {
        for (int k = 0; k < SLOTS; k++) {
            release(k);
        }
    }

    public void hashInto(StateHash h) {
        for (int k = 0; k < SLOTS; k++) {
            h.mix("plan.owner", owner[k]);
            h.mix("plan.partner", partner[k]);
            h.mix("plan.plan", plan[k]);
            h.mix("plan.step", step[k]);
            h.mix("plan.expires", expires[k]);
        }
        h.mix("plan.token", tokenTick);
        h.mix("plan.count", plans);
        h.mix("plan.made", made);
        for (int k = 0; k < done.length; k++) {
            h.mix("plan.done", done[k]);
            h.mix("plan.madeBy", madeBy[k]);
        }
    }
}
