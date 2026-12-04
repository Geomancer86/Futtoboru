package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PatchPitch;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.engine.grounds.GroundPitches;
import com.rndmodgames.futtoboru.match.ecs.view.PitchMap;

/** PITCH-01b, played matches (slow): the downhill side changes at half time; same seed, same match on a sloping, worn ground. */
@Tag("slow")
class PitchFeedPlayTest {

    private static final LocalDateTime OCT_1888 = LocalDateTime.of(1888, 10, 6, 15, 30);
    private static final MatchWeather WET = new MatchWeather(Surface.WET, PitchConditions.RAIN);

    private static Club clubAt(String groundId, long id) {
        Stadium ground = new Stadium();
        ground.setDataId(groundId);
        Club club = new Club();
        club.setId(id);
        club.setStadium(ground);
        return club;
    }

    @Test
    void theDownhillSideChangesAtHalfTime() {
        EcsMatchInput input = new EcsMatchInput("slope", new UniformPitch(Surface.DRY, 0)).withSlope(0.015);
        EcsMatchEngine.Live live = new EcsMatchEngine().start(input, RandomSource.seeded(5).fork("match:slope"));
        Team first = live.downhillAttacker();
        assertNotNull(first);
        assertEquals(live.firstHalfEnds().attackerOf(com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd.EAST), first);
        assertEquals(1.5 * 0.015, live.world().engine()
                .getSystem(com.rndmodgames.futtoboru.match.ecs.body.LocomotionSystem.class).slopeRun(), 1e-12);
        assertEquals(1.0 * 0.015, live.world().engine()
                .getSystem(com.rndmodgames.futtoboru.match.ecs.action.ActionSystem.class).slopeShot(), 1e-12);
        while (!live.inSecondHalf() && !live.finished()) {
            live.tick();
        }
        assertTrue(live.inSecondHalf());
        assertEquals(first.other(), live.downhillAttacker(), "the other side goes downhill after the break");
        // a level ground has no downhill side
        assertNull(new EcsMatchEngine().start(new EcsMatchInput("flat", new UniformPitch(Surface.DRY, 0)),
                RandomSource.seeded(5).fork("match:flat")).downhillAttacker());
    }

    @Test
    void sameSeedSameMatchOnASlopingWornGround() {
        Club home = clubAt("leamington-road", 7L);
        float[] wear = new float[EngineSnapshot.CELLS];
        java.util.Arrays.fill(wear, 0.6f);
        home.getStadium().setTurf(wear);
        MatchFixture f = new MatchFixture("det", home, clubAt(null, 8L), OCT_1888, WET, false, new TeamSheet(),
                new TeamSheet());
        MatchOutcome a = new EcsMatchEngineAdapter().play(f, RandomSource.seeded(1888).fork("match:det"));
        MatchOutcome b = new EcsMatchEngineAdapter().play(f, RandomSource.seeded(1888).fork("match:det"));
        assertEquals(a.homeGoals(), b.homeGoals());
        assertEquals(a.awayGoals(), b.awayGoals());
        assertEquals(a.eventLog(), b.eventLog());
        assertEquals(a.engineSnapshot(), b.engineSnapshot());
        assertArrayEquals(EcsMatchEngineAdapter.bareOf(f), EngineSnapshot.decode(a.engineSnapshot()).bare());
    }
}
