package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ECS-CMD: orders given at the half-time panel go through the match's logged command path (as the watch screen gives
 * them: {@code Live.order} for the manager's side, the captains and the talks on as {@code EcsMatchEngineAdapter.watch}
 * sets them). The same seed and the same orders give the same state hash and result, a re-watch from the log gives it
 * again, and a match with no orders is the match played today.
 */
@Tag("slow")
class HalfTimeOrdersReplayTest {

    /** 5-minute halves on the default (1888: benchOrders 0) engine. */
    private static final EcsMatchInput SHORT = new EcsMatchInput("ecs-cmd", new UniformPitch(Surface.DRY,
            PitchConditions.DRY), 0.0, 5, EcsMatchInput.Side.stub(), EcsMatchInput.Side.stub(), false, 0);

    private static final List<OrderMenu.Choice> ORDERS = List.of(
            new OrderMenu.Choice(MatchCommand.Kind.SHAPE, Shape.TWO_TWO_SIX.ordinal()),
            new OrderMenu.Choice(MatchCommand.Kind.STYLE, TeamStyle.COMBINATION.ordinal()),
            new OrderMenu.Choice(MatchCommand.Kind.INSTRUCTION, TeamInstruction.BACKS_UP.ordinal()));

    private static RandomSource rng() {
        return RandomSource.seeded(1888L).fork("match:ecs-cmd");
    }

    /** A watched match: the manager (home) gives {@code orders} when the half-time whistle has gone. */
    private static EcsMatchEngine.Live watched(EcsMatchEngine engine, List<OrderMenu.Choice> orders) {
        EcsMatchEngine.Live live = engine.start(SHORT, rng());
        live.autoTalks(Team.HOME, Team.AWAY);
        live.autoCaptains(Team.HOME, Team.AWAY);
        while (live.events().of(MatchEventType.HALF_TIME).isEmpty()) {
            live.tick();
        }
        for (OrderMenu.Choice c : orders) {
            live.order(Team.HOME, c.kind(), c.arg());
        }
        while (!live.finished()) {
            live.tick();
        }
        return live;
    }

    @Test
    void theSameSeedAndTheSameOrdersPlayTheSameMatchAndARewatchGivesItAgain() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchEngine.Live first = watched(engine, ORDERS);
        EcsMatchEngine.Live second = watched(engine, ORDERS);
        EcsMatchResult r = first.result();
        assertEquals(r.finalStateHash(), second.result().finalStateHash());
        assertEquals(r, second.result());
        assertEquals(first.commands(), second.commands());
        assertEquals(r, engine.replay(SHORT, rng(), first.commands()), "a re-watch from the log");
        assertEquals(r, engine.replay(SHORT, rng(),
                MatchCommand.decode(MatchCommand.encode(first.commands()))), "the saved form replays too");
        // the interval is the 1888 bench's window: the new shape and style are in force for the second half
        EcsMatchEngine.OrderState st = first.orderState(Team.HOME);
        assertEquals(Shape.TWO_TWO_SIX.ordinal(), st.shape());
        assertEquals(TeamStyle.COMBINATION.ordinal(), st.style());
        assertEquals(TeamInstruction.BACKS_UP.ordinal(), st.instruction(),
                "the captain leaves the orders to his manager once he has given one");
    }

    @Test
    void noOrdersIsTodaysMatch() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchEngine.Live none = watched(engine, List.of());
        EcsMatchEngine.Live again = watched(engine, List.of());
        EcsMatchResult r = none.result();
        assertEquals(r, again.result());
        assertEquals(r, engine.replay(SHORT, rng(), none.commands()));
        for (MatchCommand c : none.commands()) {
            assertTrue(c.kind() == MatchCommand.Kind.INSTRUCTION || c.kind() == MatchCommand.Kind.TALK,
                    "only the captains' and the talks' orders: " + c);
        }
        EcsMatchEngine.Live ordered = watched(engine, ORDERS);
        assertNotEquals(r.finalStateHash(), ordered.result().finalStateHash(), "the orders change the match");
    }
}
