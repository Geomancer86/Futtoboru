package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.random.SplittableRandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Sight;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.PerceptionSystem;

/**
 * ENG-SIGHT-a neutrality: the same seed and input with the day's sight set (thick fog, an exhibition night's unlit
 * patches and a partial lamp failure) and with it absent play byte-identical event logs, the same final state hash and
 * the same forked streams in the same order: sight draws nothing and moves nothing while its weight is 0.
 */
@Tag("slow")
class SightNeutralityTest {

    private static final long SEED = 18881107L;

    private record Run(EcsMatchResult result, List<String> forks, Sight seen) {
    }

    private static Run play(EcsMatchInput input) {
        List<String> forks = new ArrayList<>();
        Sight[] seen = new Sight[1];
        SplittableRandomSource.setForkProbe(forks::add);
        try {
            EcsMatchResult r = new EcsMatchEngine().play(input,
                    RandomSource.seeded(SEED).fork("match:" + input.matchKey()),
                    world -> seen[0] = world.engine().getSystem(PerceptionSystem.class).sight());
            return new Run(r, forks, seen[0]);
        } finally {
            SplittableRandomSource.setForkProbe(null);
        }
    }

    @Test
    void sightSetOrAbsentPlaysTheSameMatch() {
        ExhibitionPlan plan = new ExhibitionPlan("wells-light", 8, 800);
        plan.setFailure(ExhibitionPlan.Failure.PARTIAL, 12, 0b101);
        Sight sight = MatchSight.of(new MatchWeather(Surface.WET, PitchConditions.RAIN), plan, 100, 64);
        assertTrue(sight.foggy() && !sight.darkZones().isEmpty(), "the test plays a foggy night under lamps");

        EcsMatchInput absent = new EcsMatchInput("sight", new UniformPitch(Surface.WET, PitchConditions.RAIN), 0.0,
                25);
        Run without = play(absent);
        Run with = play(absent.withSight(sight));

        assertNull(without.seen(), "absent: perception has no sight");
        assertSame(sight, with.seen(), "set: perception reads it");
        assertTrue(with.result().events().size() > 50, "a real match was played");
        assertEquals(without.result().events(), with.result().events(), "event logs byte for byte");
        assertEquals(without.result().events().events().toString(), with.result().events().events().toString());
        assertEquals(without.result().finalStateHash(), with.result().finalStateHash());
        assertEquals(without.result().ticks(), with.result().ticks());
        assertEquals(without.result().goals(), with.result().goals());
        assertEquals(without.result().stats(), with.result().stats());
        assertFalse(without.forks().isEmpty());
        assertEquals(without.forks(), with.forks(), "the same streams forked in the same order");
    }
}
