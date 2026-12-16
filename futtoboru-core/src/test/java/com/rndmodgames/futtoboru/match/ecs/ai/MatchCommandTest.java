package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.core.Family;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** F-01: the manager's orders, logged and applied by the sim at a given tick. */
@Tag("slow") // D111: 41 s, over the 2 s of a per-merge test
class MatchCommandTest {

    private static final EcsMatchInput INPUT = new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY));

    private static RandomSource rng() {
        return RandomSource.seeded(1888L).fork("match:m1");
    }

    private static TeamTacticsComponent tactics(EcsMatchEngine.Live live, Team side) {
        for (Entity e : live.world().engine().getEntitiesFor(Family.all(TeamTacticsComponent.class).get())) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == side) {
                return tc;
            }
        }
        throw new AssertionError("no tactics for " + side);
    }

    private static void tickTo(EcsMatchEngine.Live live, long tick) {
        while (live.ticksDone() < tick) {
            live.tick();
        }
    }

    @Test
    void aCommandAtTickTChangesTheShapeFromThenOn() {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(INPUT, rng());
        live.command(MatchCommand.shape(3000, Team.HOME, Shape.TWO_TWO_SIX));
        live.command(MatchCommand.style(3000, Team.AWAY, TeamStyle.COMBINATION));
        TeamStyle awayBefore = tactics(live, Team.AWAY).style;
        tickTo(live, 3000);
        assertEquals(Shape.TWO_THREE_FIVE, tactics(live, Team.HOME).shape, "not before its tick");
        assertEquals(awayBefore, tactics(live, Team.AWAY).style);
        long half = live.totalTicks() / 2 + 600; // a dead ball (half-time) has come by now at the latest
        tickTo(live, half);
        assertEquals(Shape.TWO_TWO_SIX, tactics(live, Team.HOME).shape);
        assertEquals(Shape.TWO_THREE_FIVE, tactics(live, Team.AWAY).shape, "the other side is untouched");
        assertEquals(TeamStyle.COMBINATION, tactics(live, Team.AWAY).style);
        assertEquals(List.of(MatchCommand.shape(3000, Team.HOME, Shape.TWO_TWO_SIX),
                MatchCommand.style(3000, Team.AWAY, TeamStyle.COMBINATION)), live.commands());
    }

    @Test
    void sameSeedAndCommandsPlayTheSameMatchAndOrdersGivenLiveReplayFromTheLog() {
        List<MatchCommand> orders = List.of(
                MatchCommand.shape(100, Team.HOME, Shape.ONE_TWO_SEVEN),
                MatchCommand.instruction(81_000, Team.HOME, TeamInstruction.PRESS));
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchResult a = engine.replay(INPUT, rng(), orders);
        assertEquals(a, engine.replay(INPUT, rng(), orders));

        EcsMatchEngine.Live live = engine.start(INPUT, rng());
        tickTo(live, 100);
        live.order(Team.HOME, MatchCommand.Kind.SHAPE, Shape.ONE_TWO_SEVEN.ordinal());
        tickTo(live, 81_000);
        live.order(Team.HOME, MatchCommand.Kind.INSTRUCTION, TeamInstruction.PRESS.ordinal());
        while (!live.finished()) {
            live.tick();
        }
        assertEquals(orders, live.commands());
        assertEquals(a, engine.replay(INPUT, rng(), MatchCommand.decode(MatchCommand.encode(live.commands()))));
        assertEquals(a, live.result());
    }

    @Test
    void noCommandsIsTheMatchOfToday() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchResult plain = engine.play(INPUT, rng());
        assertEquals(plain, engine.replay(INPUT, rng(), List.of()));
        EcsMatchResult ordered = engine.replay(INPUT, rng(),
                List.of(MatchCommand.shape(0, Team.AWAY, Shape.TWO_TWO_SIX)));
        assertNotEquals(plain.finalStateHash(), ordered.finalStateHash(), "an order changes the match");
    }

    @Test
    void commandsEncodeAndRejectBadOnes() {
        List<MatchCommand> orders = List.of(MatchCommand.shape(5, Team.AWAY, Shape.TWO_TWO_SIX),
                MatchCommand.instruction(9, Team.HOME, TeamInstruction.WINGS));
        assertEquals(orders, MatchCommand.decode(MatchCommand.encode(orders)));
        assertEquals(List.of(), MatchCommand.decode(null));
        assertThrows(IllegalArgumentException.class, () -> new MatchCommand(1, Team.HOME, MatchCommand.Kind.STYLE, 2));
        EcsMatchEngine.Live live = new EcsMatchEngine().start(INPUT, rng());
        tickTo(live, 10);
        assertThrows(IllegalArgumentException.class, () -> live.command(MatchCommand.shape(3, Team.HOME, Shape.TWO_TWO_SIX)));
    }
}
