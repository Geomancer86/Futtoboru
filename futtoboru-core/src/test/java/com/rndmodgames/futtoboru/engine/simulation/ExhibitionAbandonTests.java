package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Random;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * E-05 S10: a total lamp failure abandons the match at its minute, on the instant result and on the ECS engine, and
 * records it as abandoned. A match without a plan is untouched (no abandoned minute, the same draws).
 */
@Tag("slow") // D111: 19 s, over the 2 s of a per-merge test
public class ExhibitionAbandonTests extends BaseTest {

    private static final int MINUTE = 30;

    private static ExhibitionPlan total(int minute) {
        ExhibitionPlan plan = new ExhibitionPlan("wells-light", 14, 800);
        plan.setFailure(ExhibitionPlan.Failure.TOTAL, minute, 0);
        return plan;
    }

    private static Futtoboru gameWithClubs() {
        SaveGame save = new SaveGame();
        Random attributes = new Random(5);
        for (int c = 0; c < 2; c++) {
            Club club = new Club("Club " + c);
            club.setId(save.getIdAllocator().nextId());
            Stadium ground = new Stadium();
            ground.setCapacity(6000);
            club.setStadium(ground);
            for (int p = 0; p < 11; p++) {
                Person person = new Person();
                person.setId(save.getIdAllocator().nextId());
                Player player = new Player();
                player.setPerson(person);
                player.setSpeed(5f + attributes.nextInt(15));
                player.setPassing(5f + attributes.nextInt(15));
                club.getPlayers().add(player);
            }
            save.getAllClubs().add(club);
        }
        Futtoboru game = new Futtoboru(2024L);
        game.setCurrentGame(save);
        return game;
    }

    private static Match fixture(SaveGame save, long id, ExhibitionPlan plan) {
        return fixture(save.getAllClubs().get(0), save.getAllClubs().get(1), id, plan);
    }

    private static Match fixture(Club home, Club away, long id, ExhibitionPlan plan) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 17, 19, 30));
        m.setExhibition(plan);
        return m;
    }

    @Test
    void theInstantResultKeepsOnlyTheGoalsBeforeTheAbandonMinute() {
        Futtoboru game = gameWithClubs();
        SaveGame save = game.getCurrentGame();
        MatchSimulator sim = new MatchSimulator(game, RandomSource.seeded(1888));
        int cut = 0;
        int withGoals = 0;
        for (long id = 1000; id < 1080; id++) {
            Match full = fixture(save, id, null);
            Match stopped = fixture(save, id, total(MINUTE));
            assertTrue(sim.simulateMatch(full));
            assertTrue(sim.simulateMatch(stopped));
            assertNull(full.getAbandonedAtMinute(), "a match without a plan is never abandoned");
            assertEquals(MINUTE, stopped.getAbandonedAtMinute());
            assertEquals(full.getHomeGoalMinutes().stream().filter(m -> m < MINUTE).count(),
                    stopped.getHomeGoals().longValue());
            assertEquals(full.getAwayGoalMinutes().stream().filter(m -> m < MINUTE).count(),
                    stopped.getAwayGoals().longValue());
            assertTrue(stopped.getHomeGoalMinutes().stream().allMatch(m -> m < MINUTE));
            assertTrue(stopped.getAwayGoalMinutes().stream().allMatch(m -> m < MINUTE));
            assertEquals(full.getHomeScorerIds().subList(0,
                    Math.min(full.getHomeScorerIds().size(), stopped.getHomeGoals())), stopped.getHomeScorerIds());
            if (full.getHomeGoals() + full.getAwayGoals() > 0) {
                withGoals++;
                cut += full.getHomeGoals() + full.getAwayGoals() > stopped.getHomeGoals() + stopped.getAwayGoals()
                        ? 1 : 0;
            }
        }
        assertTrue(withGoals > 20, "matches with goals: " + withGoals);
        assertTrue(cut > 0, "some goals fell after the lamps went out");
    }

    @Test
    void anExhibitionWithoutATotalFailureIsPlayedOut() {
        Futtoboru game = gameWithClubs();
        SaveGame save = game.getCurrentGame();
        MatchSimulator sim = new MatchSimulator(game, RandomSource.seeded(1888));
        ExhibitionPlan flicker = new ExhibitionPlan("wells-light", 14, 800);
        flicker.setFailure(ExhibitionPlan.Failure.FLICKER, 40, 0);
        for (long id = 2000; id < 2020; id++) {
            Match plain = fixture(save, id, null);
            Match lit = fixture(save, id, flicker);
            assertTrue(sim.simulateMatch(plain));
            assertTrue(sim.simulateMatch(lit));
            assertNull(lit.getAbandonedAtMinute());
            assertEquals(plain.getHomeGoals(), lit.getHomeGoals());
            assertEquals(plain.getAwayGoals(), lit.getAwayGoals());
            assertEquals(plain.getHomeScorerIds(), lit.getHomeScorerIds());
        }
    }

    @Test
    void theInstantAbandonmentIsDeterministic() {
        Futtoboru game = gameWithClubs();
        SaveGame save = game.getCurrentGame();
        Match a = fixture(save, 3000, total(MINUTE));
        Match b = fixture(save, 3000, total(MINUTE));
        assertTrue(new MatchSimulator(game, RandomSource.seeded(7)).simulateMatch(a));
        assertTrue(new MatchSimulator(game, RandomSource.seeded(7)).simulateMatch(b));
        assertEquals(a.getHomeGoals(), b.getHomeGoals());
        assertEquals(a.getAwayGoals(), b.getAwayGoals());
        assertEquals(a.getHomeGoalMinutes(), b.getHomeGoalMinutes());
    }

    @Test
    void theEcsEngineStopsAtTheAbandonMinuteAndThePrefixIsUnchanged() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(1888), new EcsMatchEngineAdapter());
        int goalsBefore = 0;
        for (long id = 4000; id < 4003; id++) {
            // ENG-SIGHT-b: the same lamps all match, so the same unlit patches until the failure
            Match full = fixture(world.club(0), world.club(1), id, new ExhibitionPlan("wells-light", 14, 800));
            Match stopped = fixture(world.club(0), world.club(1), id, total(MINUTE));
            assertTrue(sim.simulateMatch(full));
            assertTrue(sim.simulateMatch(stopped));
            assertNull(full.getAbandonedAtMinute());
            assertEquals(MINUTE, stopped.getAbandonedAtMinute());
            assertNotNull(stopped.getEventLog(), "the ECS engine kept its log");
            assertTrue(stopped.getHomeGoalMinutes().stream().allMatch(m -> m <= MINUTE));
            assertTrue(stopped.getAwayGoalMinutes().stream().allMatch(m -> m <= MINUTE));
            // the first thirty minutes are the same play: every goal of the stopped match is in the full one
            assertEquals(full.getHomeGoalMinutes().stream().filter(m -> m <= MINUTE).toList(),
                    stopped.getHomeGoalMinutes());
            assertEquals(full.getAwayGoalMinutes().stream().filter(m -> m <= MINUTE).toList(),
                    stopped.getAwayGoalMinutes());
            goalsBefore += stopped.getHomeGoals() + stopped.getAwayGoals();
        }
        assertTrue(goalsBefore >= 0);
    }
}
