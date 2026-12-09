package com.rndmodgames.futtoboru.match.ecs.ai.plan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import static com.rndmodgames.futtoboru.match.ecs.ai.plan.FootballActions.*;

/** B-06H S3-01/S3-02: the GOAP planner and the football action set (MATCH_AI_HYBRID 6, 11). */
class PlannerTest {

    private static final long ALL_PLANS = FootballActions.allowedMask(FootballActions.PLAN_NAMES);

    private static double[] ones() {
        double[] c = new double[COUNT];
        Arrays.fill(c, 1.0);
        return c;
    }

    private static int[] steps(Planner p) {
        int[] s = new int[p.length()];
        for (int k = 0; k < s.length; k++) {
            s[k] = p.step(k);
        }
        return s;
    }

    @Test
    void theFourProducerPlansFallOutOfTheActionSet() {
        Planner p = Planner.football();
        // receive-turn-pass: the ball coming, an open man short
        long s = state(false, true, false, false, false, true, false, false, false, false, false);
        assertEquals(2, p.plan(s, GOAL, 3, ALL_PLANS, ones()));
        assertEquals(List.of(RECEIVE_ON_TURN, PASS_TO_FEET), List.of(p.step(0), p.step(1)));
        assertEquals(PLAN_RECEIVE_TURN_PASS, planOf(steps(p), p.length()));
        // one-two: a mate ready to return, nobody open short
        s = state(true, false, false, false, false, false, true, false, false, false, false);
        assertEquals(2, p.plan(s, GOAL, 3, ALL_PLANS, ones()));
        assertEquals(List.of(GIVE_AND_GO, RETURN_PASS), List.of(p.step(0), p.step(1)));
        assertEquals(PLAN_ONE_TWO, planOf(steps(p), p.length()));
        // channel run then cross: space ahead, a man in the goalmouth
        s = state(true, false, false, false, true, false, false, false, false, true, false);
        assertEquals(2, p.plan(s, GOAL, 3, ALL_PLANS, ones()));
        assertEquals(List.of(CARRY_CHANNEL, CROSS), List.of(p.step(0), p.step(1)));
        assertEquals(PLAN_CHANNEL_CROSS, planOf(steps(p), p.length()));
        // carry to the line then cut back: nobody in the goalmouth, a mate for the cut-back (depth 3)
        s = state(true, false, false, false, true, false, false, false, false, false, true);
        assertEquals(3, p.plan(s, GOAL, 3, ALL_PLANS, ones()));
        assertEquals(List.of(CARRY_CHANNEL, CARRY_TO_LINE, CUT_BACK), List.of(p.step(0), p.step(1), p.step(2)));
        assertEquals(PLAN_CARRY_CUTBACK, planOf(steps(p), p.length()));
        // ... which a mid-sense man (depth 2) cannot see
        assertEquals(0, p.plan(s, GOAL, 2, ALL_PLANS, ones()));
    }

    @Test
    void sameInputsSamePlanAndTiesGoToTheEarlierAction() {
        Planner p = Planner.football();
        // both receive actions lead on to a pass; at equal cost the earlier action (RECEIVE_ON_TURN) wins
        long s = state(false, true, true, false, false, true, false, false, false, false, false);
        int len = p.plan(s, GOAL, 3, ALL_PLANS, ones());
        int[] first = steps(p);
        assertEquals(2, len);
        assertEquals(RECEIVE_ON_TURN, first[0]);
        for (int k = 0; k < 100; k++) {
            assertEquals(len, p.plan(s, GOAL, 3, ALL_PLANS, ones()));
            assertTrue(Arrays.equals(first, steps(p)));
        }
        // a cheaper later action wins on cost
        double[] c = ones();
        c[RECEIVE_ON_TURN] = 3;
        p.plan(s, GOAL, 3, ALL_PLANS, c);
        assertEquals(RECEIVE_SAFE, p.step(0));
    }

    @Test
    void aProfileVetoesThePlansItDoesNotAllow() {
        Planner p = Planner.football();
        long s = state(true, false, false, false, true, false, true, false, false, true, false);
        long backs = FootballActions.allowedMask(List.of());
        assertEquals(0, p.plan(s, GOAL, 3, backs, ones()));
        long dribblers = FootballActions.allowedMask(List.of("channel-run-cross", "carry-cutback"));
        assertEquals(2, p.plan(s, GOAL, 3, dribblers, ones()));
        assertEquals(CARRY_CHANNEL, p.step(0), "no one-two for a dribbling forward");
    }

    @Test
    void theNodeCapReturnsNoPlan() {
        // 20 actions that each set a bit of their own, none reaching the goal bit 40: depth 3 needs far more than 128
        int n = 20;
        long[] pre = new long[n];
        long[] neg = new long[n];
        long[] add = new long[n];
        long[] del = new long[n];
        double[] cost = new double[n];
        for (int k = 0; k < n; k++) {
            add[k] = 1L << k;
            cost[k] = 1;
        }
        Planner p = new Planner(pre, neg, add, del);
        assertEquals(0, p.plan(0, 1L << 40, 3, -1L, cost));
        assertEquals(Planner.MAX_NODES, p.nodes(), "stopped at the cap");
        // a goal reachable only past the cap: no plan either
        add[n - 1] = (1L << (n - 1)) | (1L << 40);
        pre[n - 1] = (1L << 0) | (1L << 1);
        p = new Planner(pre, neg, add, del);
        cost[n - 1] = 1;
        assertEquals(0, p.plan(0, 1L << 40, 3, -1L, cost));
    }

    @Test
    void noAllocationOverTenThousandPlans() {
        Planner p = Planner.football();
        double[] c = ones();
        long[] states = {
            state(false, true, false, false, false, true, false, false, false, false, false),
            state(true, false, false, false, false, false, true, false, false, false, false),
            state(true, false, false, false, true, false, false, false, false, true, false),
            state(true, false, false, false, true, false, false, false, false, false, true)};
        for (int k = 0; k < 2000; k++) {
            p.plan(states[k & 3], GOAL, 3, ALL_PLANS, c); // warm-up
        }
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        for (int k = 0; k < 50; k++) {
            mx.getThreadAllocatedBytes(tid);
        }
        long b0 = mx.getThreadAllocatedBytes(tid);
        int total = 0;
        for (int k = 0; k < 10_000; k++) {
            total += p.plan(states[k & 3], GOAL, 3, ALL_PLANS, c);
        }
        long bytes = mx.getThreadAllocatedBytes(tid) - b0;
        assertTrue(total > 0);
        assertTrue(bytes < 1024, "allocated " + bytes + " bytes over 10 000 plans");
    }

    @Test
    void sensingTableAndCameOff() {
        long s = state(true, false, true, false, true, true, false, true, false, true, false);
        assertTrue(has(s, HAS_BALL) && has(s, FACING_UPFIELD) && has(s, SPACE_AHEAD) && has(s, MATE_SHORT_OPEN)
                && has(s, IN_CHANNEL) && has(s, CROSS_TARGET));
        assertTrue(!has(s, BALL_COMING) && !has(s, UNDER_PRESSURE) && !has(s, NEAR_BYLINE) && !has(s, CHANCE));
        assertEquals(SYMBOLS.size(), CHANCE + 1);
        assertEquals(ACTIONS.size(), COUNT);
        assertTrue(cameOff(CARRY_CHANNEL, s) && cameOff(TURN, s) && cameOff(RECEIVE_SAFE, s));
        assertTrue(!cameOff(CARRY_TO_LINE, s) && !cameOff(PASS_TO_FEET, s));
        assertTrue(partnerStep(RETURN_PASS) && !partnerStep(GIVE_AND_GO));
    }

    @Test
    void planBoardSlotsPartnersAndExpiry() {
        PlanBoard b = new PlanBoard();
        assertTrue(b.tokenFree(5));
        b.takeToken(5);
        assertTrue(!b.tokenFree(5) && b.tokenFree(6));
        assertEquals(0, b.take(3, 7, PLAN_ONE_TWO, GIVE_AND_GO, 5, 50));
        assertEquals(0, b.partnerSlot(7, 10));
        assertEquals(-1, b.take(4, 7, PLAN_ONE_TWO, GIVE_AND_GO, 5, 50), "a partner is in one plan at a time");
        assertEquals(1, b.take(4, 8, PLAN_RECEIVE_TURN_PASS, PASS_TO_FEET, 5, 50));
        assertEquals(-1, b.take(5, 9, PLAN_ONE_TWO, GIVE_AND_GO, 5, 50), "two slots a side");
        assertEquals(-1, b.partnerSlot(7, 50), "expired");
        assertEquals(0, b.take(5, 9, PLAN_ONE_TWO, GIVE_AND_GO, 60, 100), "an expired slot is free again");
        b.release(0);
        assertEquals(-1, b.slotOf(5));
        b.clear();
        assertEquals(-1, b.partnerSlot(8, 60));
    }
}
