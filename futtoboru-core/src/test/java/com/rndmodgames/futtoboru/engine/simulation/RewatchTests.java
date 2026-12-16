package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;

/** F-07: a recorded ECS match is rebuilt from its saved data and plays to its saved result; otherwise report only. */
@Tag("slow") // D111: 81 s, over the 2 s of a per-merge test
public class RewatchTests extends BaseTest {

    private Match played(EngineTestWorld world, MatchSimulator sim) {
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        Match match = world.leagueMatch(world.club(0), world.club(1));
        assertTrue(recorder.play(match, sim));
        return match;
    }

    @Test
    void aRecordedMatchIsRebuiltToTheSameScoreScorersAndEvents() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        Match match = played(world, sim);
        assertEquals(EcsMatchEngine.ENGINE_VERSION, match.getEngineVersion());
        assertTrue(MatchSimulator.canWatchAgain(match));

        MatchSimulator.Replay replay = sim.replay(match);
        assertNotNull(replay);
        WatchedMatch w = replay.start();
        w.playToEnd();
        MatchOutcome o = w.outcome();
        assertEquals(match.getHomeGoals().intValue(), o.homeGoals());
        assertEquals(match.getAwayGoals().intValue(), o.awayGoals());
        assertEquals(match.getHomeScorerIds(), o.homeScorerIds());
        assertEquals(match.getAwayScorerIds(), o.awayScorerIds());
        assertEquals(match.getEventLog(), o.eventLog());
        assertTrue(replay.matchesRecord());
    }

    @Test
    void anOlderEngineOrAChangedRecordIsReportOnly() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        Match match = played(world, sim);
        MatchSimulator.Replay replay = sim.replay(match);
        assertTrue(replay.matchesRecord());

        match.setHomeGoals(match.getHomeGoals() + 1);
        assertFalse(replay.matchesRecord(), "a different stored score");
        match.setHomeGoals(match.getHomeGoals() - 1);
        match.setEngineVersion("ecs-0.0");
        assertFalse(replay.matchesRecord(), "a different engine version");
    }

    /** E-19d: a result nobody watched ran at the data's low-rate clock; the clock is saved and the replay uses it. */
    @Test
    void theTickProfileIsStoredAndTheReplayRunsAtIt() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        Match match = played(world, sim);
        com.rndmodgames.futtoboru.match.ecs.TickProfile low = TickProfiles.loadDefault()
                .unwatched(MatchSimulator.competitionDataId(application.getCurrentGame(), match));
        assertEquals(low.encode(), match.getTickProfile(), "the clock it was played at is on the match");

        MatchSimulator.Replay replay = sim.replay(match);
        WatchedMatch w = replay.start();
        assertEquals(1.0 / low.tickHz(), w.live().world().tickSeconds(), 1e-12, "the replay runs at that clock");
        assertTrue(replay.matchesRecord());

        match.setTickProfile(com.rndmodgames.futtoboru.match.ecs.TickProfile.FULL.encode());
        assertFalse(sim.replay(match).matchesRecord(), "at another clock it is another match");
    }

    @Test
    void anInstantMatchCannotBeWatchedAgain() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new InstantMatchEngine());
        Match match = played(world, sim);
        assertFalse(MatchSimulator.canWatchAgain(match));
        assertNull(sim.replay(match));
    }

    @Test
    void theMatchSeedIsStoredAndReplayUsesIt() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        RandomSource root = RandomSource.seeded(7);
        MatchSimulator sim = new MatchSimulator(application, root, new EcsMatchEngineAdapter());
        Match match = played(world, sim);
        assertNotNull(match.getSeed());
        assertEquals(root.fork("match:" + MatchSimulator.matchKeyOf(match)).getSeed(), match.getSeed().longValue());

        assertTrue(sim.replay(match).matchesRecord());
        long real = match.getSeed();
        match.setSeed(real + 1);
        assertFalse(sim.replay(match).matchesRecord(), "the stored seed, not the root's fork, drives the replay");
        match.setSeed(null);
        assertTrue(sim.replay(match).matchesRecord(), "an old match falls back to the root's fork");
    }

    /**
     * FIX-ET-WATCH: extra time is played after the match on the instant result (goals with no scorers or events), so
     * the rebuild plays the ninety minutes to the record and the extra time's goals (record less ninety) follow as a
     * card; a record below the ninety minutes, or a changed score without extra time, stays report only.
     */
    @Test
    void aMatchThatWentToExtraTimeCanBeWatchedAgain() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        Match match = played(world, sim);
        int home90 = match.getHomeGoals();
        int away90 = match.getAwayGoals();
        match.setHomeGoals(home90 + 1); // the tie's resolver: a goal in extra time
        match.setExtraTime(Boolean.TRUE);

        MatchSimulator.Replay replay = sim.replay(match);
        assertNotNull(replay);
        assertTrue(replay.matchesRecord(), "the ninety minutes play to the record");
        WatchedMatch w = replay.start();
        w.playToEnd();
        MatchOutcome o = w.outcome();
        assertEquals(home90, o.homeGoals());
        assertEquals(away90, o.awayGoals());
        int[] et = com.rndmodgames.futtoboru.engine.cup.ExtraTimeScore.goals(match, o.homeGoals(), o.awayGoals());
        assertEquals(1, et[0]);
        assertEquals(0, et[1]);

        match.setHomeGoals(home90 - 1);
        assertFalse(replay.matchesRecord(), "a record below the ninety minutes is another match");
        match.setHomeGoals(home90 + 1);
        match.setExtraTime(null);
        assertFalse(replay.matchesRecord(), "without extra time a different score is a different match");
    }
}
