package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;

/** F-12b: the stats stored on the match are the live tally, for a watched and an unwatched match alike. */
@Tag("slow")
public class StoredStatsTests extends BaseTest {

    @Test
    void storedStatsAreTheLiveTallyWatchedOrNot() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        Match match = world.leagueMatch(world.club(0), world.club(1));
        MatchSimulator.Prepared prepared = sim.prepare(match);
        WatchedMatch w = sim.watch(prepared);
        assertNotNull(w);
        w.playToEnd();
        String liveStats = MatchStats.fromEvents(w.live().events(), w.live().tally()).encode();
        sim.apply(prepared, w.outcome());
        assertEquals(liveStats, match.getStats());
        MatchStats stored = MatchStats.of(match);
        assertEquals(100, stored.value(MatchStats.Row.POSSESSION, true) + stored.value(MatchStats.Row.POSSESSION, false));
        assertTrue(stored.value(MatchStats.Row.CORNERS, true) >= 0, "corners are counted live, not a dash");

        // the unwatched path (same seed, same clock: E-19d; CAL-WATCHED: the data's watched clock with its tuning)
        // stores the same
        EngineTestWorld world2 = new EngineTestWorld(application, 4);
        MatchSimulator sim2 = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter(
                new com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine(), TickProfiles.loadDefault().watchedEverywhere()));
        MatchResultRecorder recorder = new MatchResultRecorder(application, world2.engine.getMessageManager());
        Match match2 = world2.leagueMatch(world2.club(0), world2.club(1));
        assertTrue(recorder.play(match2, sim2));
        assertEquals(liveStats, match2.getStats());
    }
}
