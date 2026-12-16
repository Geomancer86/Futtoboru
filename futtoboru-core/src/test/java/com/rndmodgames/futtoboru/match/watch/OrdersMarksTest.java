package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.OrderState;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.watch.OrdersMarks.Mark;

/** D-12: the orders panel reads pending vs in force from the engine, read only. */
@Tag("slow") // D111: 2.8 s, over the 2 s of a per-merge test
class OrdersMarksTest {

    @Test
    void nothingWaitingMarksOnlyTheChoicesInForce() {
        OrderState s = new OrderState(0, 0, 0, -1, -1, -1);
        assertEquals(Mark.IN_FORCE, OrdersMarks.mark(s, MatchCommand.Kind.SHAPE, 0));
        assertEquals(Mark.OFF, OrdersMarks.mark(s, MatchCommand.Kind.SHAPE, 1));
        assertFalse(OrdersMarks.anyWaiting(s));
    }

    @Test
    void aGivenOrderWaitsWhileTheOldOneStaysMarked() {
        OrderState s = new OrderState(0, 0, 0, 2, -1, -1);
        assertEquals(Mark.WAITING, OrdersMarks.mark(s, MatchCommand.Kind.SHAPE, 2));
        assertEquals(Mark.IN_FORCE, OrdersMarks.mark(s, MatchCommand.Kind.SHAPE, 0));
        assertEquals(Mark.OFF, OrdersMarks.mark(s, MatchCommand.Kind.SHAPE, 1));
        assertTrue(OrdersMarks.anyWaiting(s));
    }

    /** B-19 V9: in an era whose bench changes shape and style only at the interval, the note says so. */
    @Test
    void theNoteTellsAShapeWaitsForTheInterval() {
        OrderState none = new OrderState(0, 0, 0, -1, -1, -1);
        OrderState shape = new OrderState(0, 0, 0, 2, -1, -1);
        OrderState instruction = new OrderState(0, 0, 0, -1, -1, 3);
        assertEquals("watch_order_in_force", OrdersMarks.noteKey(none, true));
        assertEquals("watch_order_interval", OrdersMarks.noteKey(shape, true));
        assertEquals("watch_order_noted", OrdersMarks.noteKey(shape, false));
        assertEquals("watch_order_noted", OrdersMarks.noteKey(instruction, true), "the captain passes it on");
    }

    @Test
    void anOrderEqualToWhatIsInForceIsNotWaiting() {
        OrderState s = new OrderState(1, 1, 0, 1, -1, -1);
        assertEquals(Mark.IN_FORCE, OrdersMarks.mark(s, MatchCommand.Kind.SHAPE, 1));
        assertFalse(OrdersMarks.anyWaiting(s));
    }

    @Test
    void theEngineAnswersGivenThenAppliedAtTheDeadBallWithoutChangingTheSim() {
        EcsMatchInput input = new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY));
        EcsMatchEngine.Live live = new EcsMatchEngine().start(input, RandomSource.seeded(1888L).fork("match:m1"));
        OrderState before = live.orderState(Team.HOME);
        assertEquals(-1, before.pendingShape());
        live.order(Team.HOME, MatchCommand.Kind.SHAPE, Shape.TWO_TWO_SIX.ordinal());
        live.order(Team.HOME, MatchCommand.Kind.STYLE, TeamStyle.COMBINATION.ordinal());
        live.order(Team.HOME, MatchCommand.Kind.INSTRUCTION, TeamInstruction.PRESS.ordinal());
        OrderState given = live.orderState(Team.HOME);
        assertEquals(Shape.TWO_TWO_SIX.ordinal(), given.pendingShape(), "queued for the next tick counts as waiting");
        assertEquals(before.shape(), given.shape());
        assertEquals(-1, live.orderState(Team.AWAY).pendingShape(), "the other side is untouched");
        while (live.ticksDone() < live.totalTicks() / 2 + 600) {
            live.tick();
        }
        OrderState applied = live.orderState(Team.HOME);
        assertEquals(Shape.TWO_TWO_SIX.ordinal(), applied.shape());
        assertEquals(TeamStyle.COMBINATION.ordinal(), applied.style());
        assertEquals(TeamInstruction.PRESS.ordinal(), applied.instruction());
        assertEquals(-1, applied.pendingShape());
        assertFalse(OrdersMarks.anyWaiting(applied));
    }
}
