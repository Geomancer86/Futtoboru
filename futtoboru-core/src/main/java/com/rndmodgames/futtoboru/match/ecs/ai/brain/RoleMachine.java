package com.rndmodgames.futtoboru.match.ecs.ai.brain;

/**
 * The player role state machine (B-06H stage 1, MATCH_AI_HYBRID 3.2), pure: each think the man's wanted role (today's
 * cascade) meets his current role and its minimum hold. No random draws, no allocation.
 *
 * <p>Rules: no current role, an interrupt (possession changed, passenger, he kicked the ball), or the wanted role
 * equal to the current one: take the wanted one. Entering a role that goes for the ball ({@link Role#goesForBall()})
 * is never held back: the exit hysteresis on the time-to-ball ranking keeps that stable instead. The keeper is always
 * the keeper. Otherwise he keeps his current role until its hold has run (he keeps playing it with fresh targets).
 */
public final class RoleMachine {

    private RoleMachine() {
    }

    /**
     * @param current   the current role code, {@link Role#NONE} for none
     * @param since     tick the current role began
     * @param wanted    the wanted role code (not NONE)
     * @param holdTicks minimum hold of each role, by ordinal, in ticks
     * @return the role code to play this think
     */
    public static int decide(int current, long since, int wanted, long tick, long[] holdTicks, boolean interrupt) {
        if (current < 0 || interrupt || wanted == current || Role.of(wanted).goesForBall()
                || wanted == Role.KEEPER.ordinal() || current == Role.KEEPER.ordinal()) {
            return wanted;
        }
        return tick - since >= holdTicks[current] ? wanted : current;
    }

    /**
     * Applies {@link #decide} to {@code brain}: the role, and its start tick when it changes (a new role also drops the
     * marked man and the on-ball choice). Returns the role.
     */
    public static int step(BrainComponent brain, int wanted, long tick, long[] holdTicks, boolean interrupt) {
        int next = decide(brain.role, brain.roleSince, wanted, tick, holdTicks, interrupt);
        if (next != brain.role) {
            brain.role = next;
            brain.roleSince = tick;
            brain.roleTarget = -1;
            brain.clearChoice(); // S1-06: stickiness lives inside one role
        }
        return next;
    }
}
