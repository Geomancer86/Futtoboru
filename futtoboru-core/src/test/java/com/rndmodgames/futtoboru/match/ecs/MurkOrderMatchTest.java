package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.MurkOrder;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.SightAdaptation;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;

/**
 * ORD-FOG: the murk order plays in the ECS match. The same order and seed play the same match; in fog each order
 * plays its own match and the report's stored shift names it; left to the captain the match is the one ENG-SIGHT-c
 * played; on a clear day no order changes a thing.
 */
class MurkOrderMatchTest {

    private static final Sight THICK_FOG = new Sight(80, List.of());
    private static final TacticKnobs LONG_BALL = TacticKnobs.of(Map.of("loftUtility", 0.5), null, null, null);

    private static EcsMatchInput input(String key, Sight sight, MurkOrder home) {
        EcsMatchInput.Side h = EcsMatchInput.Side.stub().withTactics(List.of(LONG_BALL)).withMurk(home);
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 1, h,
                EcsMatchInput.Side.stub(), false).withSight(sight);
    }

    private static EcsMatchResult play(EcsMatchInput in, long seed) {
        return new EcsMatchEngine(new PhysicsParams()).play(in, RandomSource.seeded(seed).fork("match:" + in.matchKey()));
    }

    @Test
    void eachOrderPlaysItsOwnMatchTheSameEveryTime() {
        EcsMatchResult unset = play(input("murk", THICK_FOG, null), 1890L);
        EcsMatchResult captain = play(input("murk", THICK_FOG, MurkOrder.CAPTAIN), 1890L);
        assertEquals(unset.finalStateHash(), captain.finalStateHash(), "left to the captain: as ENG-SIGHT-c");
        EcsMatchResult ground = play(input("murk", THICK_FOG, MurkOrder.GROUND), 1890L);
        EcsMatchResult usual = play(input("murk", THICK_FOG, MurkOrder.USUAL), 1890L);
        assertEquals(ground.finalStateHash(), play(input("murk", THICK_FOG, MurkOrder.GROUND), 1890L).finalStateHash(),
                "deterministic");
        assertEquals(usual.finalStateHash(), play(input("murk", THICK_FOG, MurkOrder.USUAL), 1890L).finalStateHash());
        assertNotEquals(captain.finalStateHash(), usual.finalStateHash(), "the usual game is another match");
        assertNotEquals(ground.finalStateHash(), usual.finalStateHash());
        assertEquals(MurkOrder.USUAL, SightAdaptation.decode(usual.sight(), true).order(), usual.sight());
        assertTrue(SightAdaptation.decode(usual.sight(), true).held());
        assertEquals(MurkOrder.GROUND, SightAdaptation.decode(ground.sight(), true).order(), ground.sight());
        assertEquals(MurkOrder.CAPTAIN, SightAdaptation.decode(ground.sight(), false).order(), "the away side gave none");
    }

    @Test
    void aClearDayIsTheSameUnderEveryOrder() {
        assertEquals(play(input("murk-clear", Sight.CLEAR, null), 1889L).finalStateHash(),
                play(input("murk-clear", Sight.CLEAR, MurkOrder.USUAL), 1889L).finalStateHash());
    }
}
