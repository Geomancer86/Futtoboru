package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.StepOrders;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC66-14: a STEP order on the ECS engine. It changes the side's knobs from the next tick (no dead ball waited for),
 * a later step in the same setting replaces it, a code the side was not offered changes nothing, and the logged
 * orders replay the same match state for state; the log keeps the appended kind, and the older kinds decode as before.
 */
class StepOrderEcsTest {

    private static final int HALF_MINUTES = 2;
    private static final int HIGH = 101, DEEP = 102, QUICK = 103;

    private static TeamSheet sheet(double r) {
        List<AthleteInputs> men = new ArrayList<>();
        for (Shape.Slot s : Shape.FOUR_TWO_FOUR.slots()) {
            men.add(new AthleteInputs(s.position(), r, r, r, r, r, r, 25, 1.0, null, r, r, r, r, r, r, r,
                    Traits.uniform(r)));
        }
        return new TeamSheet(Shape.FOUR_TWO_FOUR, men);
    }

    private static StepOrders table() {
        Map<Integer, StepOrders.Entry> t = new TreeMap<>();
        t.put(HIGH, new StepOrders.Entry("backs", TacticKnobs.deltas(Map.of("lineBiasM", 8.0))));
        t.put(DEEP, new StepOrders.Entry("backs", TacticKnobs.deltas(Map.of("lineBiasM", -6.0))));
        t.put(QUICK, new StepOrders.Entry("tempo", TacticKnobs.deltas(Map.of("tempo", 1.0))));
        return StepOrders.of(t);
    }

    private static EcsMatchInput input() {
        EcsMatchInput.Side home = new EcsMatchInput.Side(sheet(15), TeamStyle.COMBINATION, List.of(), null)
                .withSteps(table());
        EcsMatchInput.Side away = new EcsMatchInput.Side(sheet(15), TeamStyle.COMBINATION, List.of(), null);
        return new EcsMatchInput("steps", new UniformPitch(Surface.DRY, 0.2), 0.0, HALF_MINUTES, home, away, false,
                0);
    }

    private static RandomSource rng() {
        return RandomSource.seeded(1965L).fork("match:steps");
    }

    private static TeamTacticsComponent tactics(EcsMatchEngine.Live live, Team side) {
        for (Entity e : live.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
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
    void aStepOrderChangesTheKnobFromTheNextTickAndReplaysIdentically() {
        EcsMatchInput in = input();
        EcsMatchEngine.Live live = new EcsMatchEngine().start(in, rng());
        TeamTacticsComponent tc = tactics(live, Team.HOME);
        tickTo(live, 100);
        assertEquals(0.0, tc.knobs().value(TacticKnobs.Knob.LINE_BIAS_M));
        MatchCommand high = live.order(Team.HOME, MatchCommand.Kind.STEP, HIGH);
        assertEquals(100, high.tick());
        assertEquals(Map.of("backs", HIGH), live.stepsOrdered(Team.HOME), "shown as ordered before it is played");
        assertEquals(0.0, tc.knobs().value(TacticKnobs.Knob.LINE_BIAS_M), "nothing moves before the next tick");
        live.tick();
        assertEquals(8.0, tc.knobs().value(TacticKnobs.Knob.LINE_BIAS_M), "in force from the next tick");

        tickTo(live, 400);
        live.order(Team.HOME, MatchCommand.Kind.STEP, QUICK);
        live.order(Team.HOME, MatchCommand.Kind.STEP, 999_999); // not offered: nothing changes
        live.tick();
        assertEquals(1.0, tc.knobs().value(TacticKnobs.Knob.TEMPO));
        assertEquals(8.0, tc.knobs().value(TacticKnobs.Knob.LINE_BIAS_M), "another setting keeps its step");

        tickTo(live, 700);
        live.order(Team.HOME, MatchCommand.Kind.STEP, DEEP);
        live.tick();
        assertEquals(-6.0, tc.knobs().value(TacticKnobs.Knob.LINE_BIAS_M), "the same setting: replaced");
        assertEquals(Map.of("backs", DEEP, "tempo", QUICK), live.stepsOrdered(Team.HOME));
        assertEquals(0.0, tactics(live, Team.AWAY).knobs().value(TacticKnobs.Knob.LINE_BIAS_M), "only that side");

        tickTo(live, live.totalTicks());
        EcsMatchResult r = live.result();
        List<MatchCommand> log = MatchCommand.decode(MatchCommand.encode(live.commands()));
        assertEquals(live.commands(), log, "the log keeps the STEP kind");

        EcsMatchEngine.Live again = new EcsMatchEngine().start(in, rng());
        for (MatchCommand c : log) {
            again.command(c);
        }
        tickTo(again, again.totalTicks());
        assertEquals(-1, StateTrail.firstDivergence(live.trail(), again.trail()),
                StateTrail.report(live.trail(), again.trail()));
        assertEquals(r.finalStateHash(), again.result().finalStateHash(), "the watched match replays identically");
        assertEquals(r.finalStateHash(), new EcsMatchEngine().replay(in, rng(), log).finalStateHash());

        EcsMatchResult plain = new EcsMatchEngine().play(in, rng());
        assertNotEquals(plain.finalStateHash(), r.finalStateHash(), "the orders changed the match");
    }

    @Test
    void theOlderKindsKeepTheirOrdinalsAndAStepNeedsANonNegativeCode() {
        assertEquals(List.of("SHAPE", "STYLE", "INSTRUCTION", "TALK", "TACTIC", "SUBSTITUTE", "STEP"),
                java.util.Arrays.stream(MatchCommand.Kind.values()).map(Enum::name).toList());
        MatchCommand old = MatchCommand.decode("120:0:2:4").get(0);
        assertEquals(MatchCommand.Kind.INSTRUCTION, old.kind());
        assertEquals(MatchCommand.step(5, Team.AWAY, Integer.MAX_VALUE),
                MatchCommand.decode(MatchCommand.step(5, Team.AWAY, Integer.MAX_VALUE).encode()).get(0));
        assertThrows(IllegalArgumentException.class, () -> MatchCommand.step(0, Team.HOME, -1));
    }
}
