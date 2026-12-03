package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;

/** B-06H stage 1: the role machine (holds, interrupts), the team phase table of 3.1 and confirmed possession. */
class BrainMachinesTest {

    private static final int ON_BALL = Role.ON_BALL.ordinal();
    private static final int SUPPORT = Role.SUPPORT.ordinal();
    private static final int COVER = Role.COVER.ordinal();
    private static final int MARK = Role.MARK.ordinal();
    private static final int SHAPE = Role.SHAPE.ordinal();
    private static final int FIRST = Role.FIRST_DEFENDER.ordinal();

    /** 30 Hz holds of the design table. */
    private static long[] holds() {
        double[] s = {0.4, 1.0, 0.5, 0.6, 0.8, 1.5, 0.5, 1.0, 0};
        long[] t = new long[s.length];
        for (int k = 0; k < s.length; k++) {
            t[k] = Math.round(s[k] * 30);
        }
        return t;
    }

    @Test
    void aRoleIsHeldUntilItsMinimumHoldHasRun() {
        BrainComponent b = new BrainComponent();
        long[] h = holds();
        assertEquals(COVER, RoleMachine.step(b, COVER, 100, h, false));
        assertEquals(100, b.roleSince);
        assertEquals(COVER, RoleMachine.step(b, SHAPE, 110, h, false), "0.33 s into a 0.8 s hold");
        assertEquals(COVER, RoleMachine.step(b, SHAPE, 123, h, false));
        assertEquals(SHAPE, RoleMachine.step(b, SHAPE, 124, h, false), "0.8 s: free to leave");
        assertEquals(124, b.roleSince);
    }

    @Test
    void goingForTheBallInterruptsAndTheKeeperIsAlwaysTheKeeper() {
        long[] h = holds();
        assertEquals(ON_BALL, RoleMachine.decide(SUPPORT, 100, ON_BALL, 101, h, false));
        assertEquals(FIRST, RoleMachine.decide(COVER, 100, FIRST, 101, h, false), "promoted from cover");
        assertEquals(SHAPE, RoleMachine.decide(MARK, 100, SHAPE, 101, h, true), "an interrupt ignores the hold");
        assertEquals(SHAPE, RoleMachine.decide(Role.NONE, 100, SHAPE, 101, h, false), "no role: free pick");
        assertEquals(Role.KEEPER.ordinal(), RoleMachine.decide(MARK, 100, Role.KEEPER.ordinal(), 101, h, false));
    }

    @Test
    void withHoldsOffTheMachinePlaysTheWantedRoleAtOnce() {
        long[] zero = new long[Role.values().length];
        BrainComponent b = new BrainComponent();
        int[] wanted = {ON_BALL, SUPPORT, COVER, SHAPE, MARK, FIRST, SUPPORT};
        for (int k = 0; k < wanted.length; k++) {
            assertEquals(wanted[k], RoleMachine.step(b, wanted[k], 100 + k, zero, false));
        }
    }

    @Test
    void aFlickeringWantedRoleChangesFarLessWithHolds() {
        // a chaser whose wanted role flickers between COVER and SHAPE on every think (10 Hz, 3 ticks) for 2 s
        assertEquals(20, flickerChanges(new long[Role.values().length]), "no holds: every think");
        int held = flickerChanges(holds());
        assertEquals(true, held <= 4, "with holds " + held);
    }

    private static int flickerChanges(long[] h) {
        BrainComponent b = new BrainComponent();
        int changes = 0;
        int last = Role.NONE;
        for (long tick = 0; tick < 60; tick += 3) {
            int r = RoleMachine.step(b, (tick / 3) % 2 == 0 ? COVER : SHAPE, tick, h, false);
            if (r != last) {
                changes++;
                last = r;
            }
        }
        return changes;
    }

    private static final TeamPhase.Limits L = new TeamPhase.Limits(30, 75, 60, 240, 18, 4, 5);

    @Test
    void phaseTableOfSection31() {
        // dead balls
        assertEquals(TeamPhase.SET_PIECE_FOR, TeamPhase.next(TeamPhase.BUILD_UP, 0, true, true, true, 1, 0, false, L));
        assertEquals(TeamPhase.SET_PIECE_AGAINST,
                TeamPhase.next(TeamPhase.BUILD_UP, 0, true, true, false, 1, 0, false, L));
        assertEquals(TeamPhase.DEAD_BALL, TeamPhase.next(TeamPhase.PRESS, 0, true, false, true, 1, 0, false, L));
        // back in play
        assertEquals(TeamPhase.BUILD_UP, TeamPhase.next(TeamPhase.DEAD_BALL, 0, false, false, true, 0, 0, false, L));
        assertEquals(TeamPhase.FINAL_THIRD,
                TeamPhase.next(TeamPhase.SET_PIECE_FOR, 0, false, false, true, 1, 40, false, L));
        assertEquals(TeamPhase.DEFEND_SHAPE,
                TeamPhase.next(TeamPhase.DEAD_BALL, 0, false, false, false, 0, 0, false, L));
        // build-up to final third with hysteresis and hold
        assertEquals(TeamPhase.BUILD_UP, TeamPhase.next(TeamPhase.BUILD_UP, 100, false, false, true, 1, 21, false, L));
        assertEquals(TeamPhase.BUILD_UP, TeamPhase.next(TeamPhase.BUILD_UP, 10, false, false, true, 1, 23, false, L));
        assertEquals(TeamPhase.FINAL_THIRD,
                TeamPhase.next(TeamPhase.BUILD_UP, 30, false, false, true, 1, 23, false, L));
        assertEquals(TeamPhase.FINAL_THIRD,
                TeamPhase.next(TeamPhase.FINAL_THIRD, 100, false, false, true, 1, 15, false, L));
        assertEquals(TeamPhase.BUILD_UP,
                TeamPhase.next(TeamPhase.FINAL_THIRD, 100, false, false, true, 1, 13, false, L));
        // loss, then press or shape
        assertEquals(TeamPhase.LOST_BALL, TeamPhase.next(TeamPhase.FINAL_THIRD, 0, false, false, true, -1, 30, false, L));
        assertEquals(TeamPhase.LOST_BALL, TeamPhase.next(TeamPhase.LOST_BALL, 74, false, false, true, -1, 30, true, L));
        assertEquals(TeamPhase.PRESS, TeamPhase.next(TeamPhase.LOST_BALL, 75, false, false, true, -1, 30, true, L));
        assertEquals(TeamPhase.DEFEND_SHAPE,
                TeamPhase.next(TeamPhase.LOST_BALL, 75, false, false, true, -1, 30, false, L));
        assertEquals(TeamPhase.PRESS, TeamPhase.next(TeamPhase.DEFEND_SHAPE, 60, false, false, true, -1, 3, true, L));
        assertEquals(TeamPhase.PRESS, TeamPhase.next(TeamPhase.PRESS, 100, false, false, true, -1, -4, false, L));
        assertEquals(TeamPhase.DEFEND_SHAPE,
                TeamPhase.next(TeamPhase.PRESS, 100, false, false, true, -1, -6, false, L));
        assertEquals(TeamPhase.DEFEND_SHAPE,
                TeamPhase.next(TeamPhase.PRESS, 240, false, false, true, -1, 10, true, L));
        // regain
        assertEquals(TeamPhase.BUILD_UP, TeamPhase.next(TeamPhase.PRESS, 1, false, false, false, 1, 0, false, L));
        // unconfirmed possession changes nothing
        assertEquals(TeamPhase.BUILD_UP, TeamPhase.next(TeamPhase.BUILD_UP, 1, false, false, true, 0, 0, false, L));
    }

    @Test
    void aDeflectionDoesNotConfirmPossessionButTwoTouchesOrTimeDo() {
        TeamPhaseComponent home = new TeamPhaseComponent(0);
        PossessionComponent poss = new PossessionComponent();
        poss.touch(1, 0, ActionIntent.PASS, 10);
        home.confirm(poss, 10, 12);
        poss.touch(2, 0, ActionIntent.PASS, 11);
        home.confirm(poss, 11, 12);
        assertEquals(1, home.owner(), "two touches in a row");
        poss.touch(14, 1, ActionIntent.DRIBBLE_TOUCH, 20); // a deflection off an opponent
        home.confirm(poss, 20, 12);
        assertEquals(1, home.owner());
        poss.touch(3, 0, ActionIntent.PASS, 25); // back to us
        home.confirm(poss, 25, 12);
        assertEquals(1, home.owner(), "the flicker never moved the owner");
        poss.touch(15, 1, ActionIntent.DRIBBLE_TOUCH, 30);
        home.confirm(poss, 35, 12);
        assertEquals(1, home.owner());
        home.confirm(poss, 42, 12);
        assertEquals(-1, home.owner(), "theirs after holding the last touch 0.4 s");
        assertEquals(42, home.ownerSince);
    }

    @Test
    void phaseComponentStepsAndHashes() {
        TeamPhaseComponent ph = new TeamPhaseComponent(1);
        assertEquals(TeamPhase.DEAD_BALL, ph.phase());
        ph.step(5, false, false, true, 0, false, L);
        assertEquals(TeamPhase.BUILD_UP, ph.phase());
        assertEquals(5, ph.phaseSince);
        StateHash a = new StateHash();
        a.begin(null);
        ph.hashInto(a);
        BrainComponent b = new BrainComponent();
        StateHash c = new StateHash();
        c.begin(null);
        b.hashInto(c);
        b.role = SHAPE;
        StateHash d = new StateHash();
        d.begin(null);
        b.hashInto(d);
        assertEquals(false, c.value() == d.value());
    }

    // ---- S1-06 sticky utility -------------------------------------------------------------------------------------

    private static long hashOf(BrainComponent b) {
        StateHash h = new StateHash();
        h.begin(null);
        b.hashInto(h);
        return h.value();
    }

    @Test
    void theCurrentChoiceIsTheSameIntentMateAndDribbleDirection() {
        BrainComponent b = new BrainComponent();
        b.choose(ActionIntent.PASS, 7, 0, 0, 0.2, 100);
        assertEquals(true, b.isChoice(ActionIntent.PASS, 7, 0, 0));
        assertEquals(false, b.isChoice(ActionIntent.PASS, 8, 0, 0), "a pass to another mate");
        assertEquals(false, b.isChoice(ActionIntent.SHOT, -1, 0, 0));
        b.choose(ActionIntent.DRIBBLE_TOUCH, -1, 1, 0, 0.2, 110);
        assertEquals(110, b.choiceSince);
        assertEquals(true, b.isChoice(ActionIntent.DRIBBLE_TOUCH, -1, 0.9, Math.sqrt(1 - 0.81)), "about 26 degrees");
        assertEquals(false, b.isChoice(ActionIntent.DRIBBLE_TOUCH, -1, 0.8, 0.6), "about 37 degrees");
        b.choose(ActionIntent.DRIBBLE_TOUCH, -1, 0.9, Math.sqrt(1 - 0.81), 0.5, 113);
        assertEquals(110, b.choiceSince, "the same dribble keeps its clock");
        assertEquals(0.2, b.choicePressure, 0, "and the pressure it began under");
        assertEquals(0.9, b.choiceDx, 0, "while it steers on");
    }

    @Test
    void stickinessKeepsANearEqualOptionUntilTheOtherIsClearlyBetter() {
        // two options within the whim of each other: with the stick on the current one he keeps it
        BrainComponent b = new BrainComponent();
        b.choose(ActionIntent.PASS, 4, 0, 0, 0, 0);
        double stick = 0.15;
        double keep = 0.50 + (b.isChoice(ActionIntent.PASS, 4, 0, 0) ? stick : 0);
        double other = 0.58 + (b.isChoice(ActionIntent.PASS, 9, 0, 0) ? stick : 0);
        assertEquals(true, keep > other);
        double clearlyBetter = 0.70;
        assertEquals(true, clearlyBetter > keep, "an option better by more than the stick wins");
    }

    @Test
    void aChosenDribbleHoldsUnlessPressureShotOrControlBreakIt() {
        BrainComponent b = new BrainComponent();
        b.choose(ActionIntent.DRIBBLE_TOUCH, -1, 1, 0, 0.3, 100);
        long hold = 12; // 0.4 s at 30 Hz
        assertEquals(true, b.dribbleHeld(105, hold, 0.4, 0.3, 0.5, 0.9, false));
        assertEquals(true, b.dribbleHeld(111, hold, 0.6, 0.3, 0.9, 0.9, false), "pressure up 0.3, shot at 0.9");
        assertEquals(false, b.dribbleHeld(112, hold, 0.4, 0.3, 0.5, 0.9, false), "the hold has run");
        assertEquals(false, b.dribbleHeld(105, hold, 0.7, 0.3, 0.5, 0.9, false), "pressure rose by 0.4");
        assertEquals(false, b.dribbleHeld(105, hold, 0.4, 0.3, 0.95, 0.9, false), "a shot scores above 0.9");
        assertEquals(false, b.dribbleHeld(105, hold, 0.4, 0.3, 0.5, 0.9, true), "the ball left his control");
        assertEquals(false, b.dribbleHeld(105, 0, 0.4, 0.3, 0.5, 0.9, false), "holds off");
        b.choose(ActionIntent.PASS, 3, 0, 0, 0.3, 106);
        assertEquals(false, b.dribbleHeld(107, hold, 0.4, 0.3, 0.5, 0.9, false), "not a dribble any more");
    }

    @Test
    void aNewRoleOrADeadBallDropsTheChoiceAndTheChoiceIsHashed() {
        BrainComponent b = new BrainComponent();
        long[] h = holds();
        RoleMachine.step(b, ON_BALL, 100, h, false);
        long before = hashOf(b);
        b.choose(ActionIntent.DRIBBLE_TOUCH, -1, 0, 1, 0.1, 101);
        assertEquals(false, before == hashOf(b), "the choice is part of the state hash");
        long chose = hashOf(b);
        b.profile = 2;
        assertEquals(false, chose == hashOf(b), "so is the profile");
        RoleMachine.step(b, ON_BALL, 104, h, false);
        assertEquals(ActionIntent.DRIBBLE_TOUCH.ordinal(), b.choiceIntent, "same role: the choice stays");
        RoleMachine.step(b, SUPPORT, 105, h, true);
        assertEquals(-1, b.choiceIntent, "a new role starts with no choice");
        b.choose(ActionIntent.SHOT, -1, 0, 0, 0, 106);
        b.clear();
        assertEquals(-1, b.choiceIntent);
        assertEquals(-1, b.choiceMate);
    }
}
