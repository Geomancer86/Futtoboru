package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * E06-PLUMB: the world's engine choice drives {@link MatchSimulator}: the ECS engine by default since E06-FLIP (D53),
 * the instant result when the player picked it (the same outcome, draw for draw, as before), the ECS engine when the world was made with it (a complete outcome for both
 * clubs), the instant result again when the ECS engine fails, and a save made with ECS on loads and plays on.
 */
@Tag("slow")
class EcsPlumbingTests extends BaseTest {

    @AfterEach
    void back() {
        MatchEngines.reset();
    }

    @Test
    void theEcsEngineIsTheDefaultOfANewCareer() {
        assertTrue(WorldOptions.ECS_BY_DEFAULT, "flipped at E-06 (D53, 3 Dec 2026)");
        assertTrue(new NewCareerChoices().ecsEngine());
        MatchEngines.select(MatchEngine.INSTANT);
        SaveGame game = new SaveGame();
        WorldOptions.record(game, null, WorldOptions.engineOf(new NewCareerChoices().ecsEngine(), MatchEngines.selectedId()));
        assertEquals(MatchEngine.ECS, MatchEngines.idFor(game));
        assertTrue(WorldOptions.nonDefault(game).isEmpty(), "the default is not badged");
        assertTrue(WorldOptions.enginePicked(game));
    }

    @Test
    void thePickedInstantResultPlaysAsBefore() {
        MatchEngines.select(MatchEngine.INSTANT);
        EngineTestWorld world = new EngineTestWorld(application, 2);
        WorldOptions.record(world.game, null, MatchEngine.INSTANT);
        assertEquals(MatchEngine.INSTANT, MatchEngines.idFor(world.game));
        assertEquals(MatchEngine.INSTANT, MatchEngines.idFor(new SaveGame()), 
                "a world made neither at New Career nor by a load (an older save is switched on load: EngineSwitchTests)");

        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888));
        assertTrue(sim.engine() instanceof InstantMatchEngine);
        assertTrue(sim.hasInterval());
        MatchSimulator.Prepared p = sim.prepare(world.leagueMatch(world.club(0), world.club(1)));
        // before E06-PLUMB: the instant engine with the MATCH-02 hook for the secretary's club (none here)
        MatchSimulator before = new MatchSimulator(application, RandomSource.seeded(1888),
                new InstantMatchEngine(IntervalWords.hook(null, null)));
        assertSame(before.compute(p), sim.compute(p));
        assertFalse(MatchEngines.watchAvailableIn(world.game));
    }

    @Test
    void aWorldMadeWithEcsPlaysEveryMatchOnItCompleteForBothClubs() {
        MatchEngines.select(MatchEngine.INSTANT);
        EngineTestWorld world = new EngineTestWorld(application, 2);
        WorldOptions.record(world.game, null, WorldOptions.engineOf(true, MatchEngines.selectedId()));
        assertEquals(MatchEngine.ECS, MatchEngines.idFor(world.game));
        assertTrue(MatchEngines.watchAvailableIn(world.game));

        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888));
        assertTrue(sim.engine() instanceof EcsMatchEngineAdapter);
        Match m = world.leagueMatch(world.club(0), world.club(1));
        assertTrue(sim.simulateMatch(m));
        assertComplete(m);
        assertNotNull(m.getEventLog(), "played on the ECS engine");
        assertNotNull(m.getEngineVersion());

        // same seed, same game
        EngineTestWorld again = new EngineTestWorld(application, 2);
        WorldOptions.record(again.game, null, MatchEngine.ECS);
        Match m2 = again.leagueMatch(again.club(0), again.club(1));
        m2.setId(m.getId());
        assertTrue(new MatchSimulator(application, RandomSource.seeded(1888)).simulateMatch(m2));
        assertEquals(m.getHomeGoals(), m2.getHomeGoals());
        assertEquals(m.getAwayGoals(), m2.getAwayGoals());
        assertEquals(m.getEventLog(), m2.getEventLog());
    }

    @Test
    void anEcsFailurePlaysTheInstantResultAndTheSeasonGoesOn() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        MatchEngine broken = new MatchEngine() {
            @Override
            public String id() {
                return MatchEngine.ECS;
            }

            @Override
            public MatchOutcome play(MatchFixture fixture, RandomSource rng) {
                throw new IllegalStateException("cannot build the fixture");
            }
        };
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888), broken);
        Match m = world.leagueMatch(world.club(0), world.club(1));
        MatchSimulator.Prepared p = sim.prepare(m);
        MatchOutcome o = sim.compute(p);
        assertSame(sim.fallback(p), o);
        assertNull(o.eventLog(), "the instant result");
        assertEquals(1, sim.computeAll(List.of(p)).size(), "the day goes on");
        sim.apply(p, o);
        assertComplete(m);
        assertNull(m.getEngineVersion());
    }

    @Test
    void theOptionIsSavedBadgedAndLoaded() {
        SaveGame game = new SaveGame();
        WorldOptions.record(game, null, WorldOptions.engineOf(true, MatchEngine.INSTANT));
        assertNull(WorldOptions.nonDefault(game).get(WorldOptions.MATCH_ENGINE), "the default since D53: not badged");
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "E06", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertNotNull(loaded.getGame(), String.valueOf(loaded.getMessage()));
        assertEquals(MatchEngine.ECS, loaded.getGame().getWorld().get(WorldOptions.MATCH_ENGINE));
        assertEquals(MatchEngine.ECS, MatchEngines.idFor(loaded.getGame()));

        SaveGame off = new SaveGame();
        WorldOptions.record(off, null, WorldOptions.engineOf(false, MatchEngine.INSTANT));
        assertEquals(MatchEngine.INSTANT, off.getWorld().get(WorldOptions.MATCH_ENGINE));
        assertEquals(MatchEngine.INSTANT, WorldOptions.nonDefault(off).get(WorldOptions.MATCH_ENGINE),
                "the legacy mode is badged since D53");
        LoadResult back = SaveCodec.decode(SaveCodec.encode(off, "E06", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertEquals(MatchEngine.INSTANT, MatchEngines.idFor(back.getGame()), "a picked legacy mode stays");
        // Settings (or the flag) already on ECS: the world is made with it, as before E06-PLUMB
        assertEquals(MatchEngine.ECS, WorldOptions.engineOf(false, MatchEngine.ECS));
    }

    @Test
    void aSaveMadeWithEcsOnLoadsAndContinues() {
        MatchEngines.select(MatchEngine.INSTANT);
        EngineTestWorld world = new EngineTestWorld(application, 4);
        WorldOptions.record(world.game, null, MatchEngine.ECS);
        Match first = world.leagueMatch(world.club(0), world.club(1));
        assertTrue(new MatchSimulator(application, RandomSource.seeded(1888)).simulateMatch(first));
        Match next = world.leagueMatch(world.club(2), world.club(3));

        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(world.game, "E06", LocalDateTime.of(2000, 1, 1, 0, 0)));
        SaveGame game = loaded.getGame();
        assertNotNull(game, String.valueOf(loaded.getMessage()));
        application.setCurrentGame(game);
        try {
            Club home = game.getClubById(world.club(2).getId());
            Match again = home.getScheduledMatches().stream().filter(x -> next.getId().equals(x.getId())).findFirst()
                    .orElseThrow();
            MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888));
            assertTrue(sim.engine() instanceof EcsMatchEngineAdapter, "the loaded world still plays on ECS");
            assertTrue(sim.simulateMatch(again));
            assertComplete(again);
            assertNotNull(again.getEventLog());
        } finally {
            application.setCurrentGame(world.game);
        }
    }

    private static void assertSame(MatchOutcome a, MatchOutcome b) {
        assertEquals(a.homeGoals(), b.homeGoals());
        assertEquals(a.awayGoals(), b.awayGoals());
        assertEquals(a.homeScorerIds(), b.homeScorerIds());
        assertEquals(a.awayScorerIds(), b.awayScorerIds());
        assertEquals(a.homeGoalMinutes(), b.homeGoalMinutes());
        assertEquals(a.awayGoalMinutes(), b.awayGoalMinutes());
        assertEquals(a.halfTime(), b.halfTime());
        assertEquals(a.eventLog(), b.eventLog());
    }

    private static void assertComplete(Match m) {
        assertTrue(m.getIsPlayed());
        assertNotNull(m.getHomeGoals());
        assertNotNull(m.getAwayGoals());
        assertNotNull(m.getHomeSheet(), "home kick-off sheet");
        assertNotNull(m.getAwaySheet(), "away kick-off sheet");
        assertTrue(m.getHomeScorerIds().size() <= m.getHomeGoals());
        assertTrue(m.getAwayScorerIds().size() <= m.getAwayGoals());
        assertEquals(m.getHomeGoals(), m.getHomeGoalMinutes().size(), "a minute for every home goal");
        assertEquals(m.getAwayGoals(), m.getAwayGoalMinutes().size(), "a minute for every away goal");
        assertNotNull(m.getAttendance());
        assertNotNull(m.getSeed());
    }
}
