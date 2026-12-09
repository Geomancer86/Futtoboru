package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LD-04: a league at quick depth plays its AI-v-AI matches on the instant result on an ECS world (scores and scorers
 * saved, no event log); a full league (England) plays as before, the same seeded match to the event.
 */
@Tag("slow")
class QuickLeaguesTests extends BaseTest {

    private static final String SCOTLAND = "scottish-league";
    private static final String ENGLAND = "football-league";

    @AfterEach
    void back() {
        QuickLeagues.useDepth(null);
        MatchEngines.reset();
    }

    private static LeagueDepth scotlandQuick(String league, int season) {
        return SCOTLAND.equals(league) ? LeagueDepth.QUICK : LeagueDepth.FULL;
    }

    @Test
    void onlyAnAiLeagueMatchOfAQuickLeagueInItsSeasonPlaysQuick() {
        QuickLeagues.useDepth((league, season) -> SCOTLAND.equals(league) && season == 1890
                ? LeagueDepth.QUICK : LeagueDepth.FULL);
        SaveGame game = new SaveGame();
        game.getAllLeagues().add(league(1L, SCOTLAND));
        game.getAllLeagues().add(league(2L, ENGLAND));

        Match m = match(1L, 10L, 11L, LocalDateTime.of(1890, 9, 6, 15, 0));
        assertTrue(QuickLeagues.playsQuick(game, m));
        assertFalse(QuickLeagues.playsQuick(game, match(2L, 10L, 11L, m.getMatchDateTime())), "a full league");
        assertFalse(QuickLeagues.playsQuick(game, match(1L, 10L, 11L, LocalDateTime.of(1891, 9, 5, 15, 0))),
                "another season");
        Match cup = match(1L, 10L, 11L, m.getMatchDateTime());
        cup.setMatchType(Match.CUP_MATCH);
        assertFalse(QuickLeagues.playsQuick(game, cup), "not a league match");
        assertFalse(QuickLeagues.playsQuick(game, match(null, 10L, 11L, m.getMatchDateTime())), "no competition");
        assertFalse(QuickLeagues.playsQuick(null, m));
    }

    private static Competition league(Long id, String dataId) {
        Competition c = new Competition();
        c.setId(id);
        c.setDataId(dataId);
        c.setCompetitionType(Competition.COMPETITION_LEAGUE);
        return c;
    }

    private static Match match(Long competitionId, Long home, Long away, LocalDateTime at) {
        Match m = new Match();
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setCompetitionId(competitionId);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(at);
        return m;
    }

    /** Six clubs: a Scottish league of four (clubs 0-3), an English one of two (clubs 4-5), on the ECS engine. */
    private static final class World {
        final EngineTestWorld w;
        final Competition scots;
        final Competition england;
        final List<Match> scottish = new ArrayList<>();
        Match english;

        World() {
            MatchEngines.select(MatchEngine.INSTANT);
            w = new EngineTestWorld(application, 6);
            WorldOptions.record(w.game, null, MatchEngine.ECS);
            w.clubs.forEach(c -> c.getPlayers().forEach(World::grown));
            england = league(w.game.getIdAllocator().nextId(), ENGLAND);
            scots = league(w.game.getIdAllocator().nextId(), SCOTLAND);
            w.game.getAllLeagues().add(england);
            w.game.getAllLeagues().add(scots);

            english = w.leagueMatch(w.club(4), w.club(5));
            english.setCompetitionId(england.getId());
            int[][] rounds = { { 0, 1, 2, 3 }, { 0, 2, 1, 3 }, { 0, 3, 1, 2 } };
            LocalDateTime day = w.game.getGameDate();
            for (int[] r : rounds) {
                for (int i = 0; i < r.length; i += 2) {
                    Match m = w.leagueMatch(w.club(r[i]), w.club(r[i + 1]));
                    m.setCompetitionId(scots.getId());
                    m.setMatchDateTime(day);
                    scottish.add(m);
                }
                day = day.plusDays(1);
            }
        }

        static void grown(Player p) {
            Person person = p.getPerson();
            p.setId(person.getId()); // a sheet and the scorers want the men's ids
            person.setBirthDate(LocalDateTime.of(1865, 1, 1, 0, 0));
            for (java.lang.reflect.Field f : Player.class.getDeclaredFields()) {
                if (f.getType() == Float.class) {
                    try {
                        f.setAccessible(true);
                        f.set(p, 10f);
                    } catch (ReflectiveOperationException e) {
                        throw new IllegalStateException(e);
                    }
                }
            }
        }

        void playDays(int days) {
            for (int d = 0; d < days; d++) {
                w.engine.continueGame();
            }
        }
    }

    @Test
    void aQuickScottishSeasonPlaysItsRoundsOnTheInstantResult() {
        QuickLeagues.useDepth(QuickLeaguesTests::scotlandQuick);
        World world = new World();
        world.playDays(3);

        for (Match m : world.scottish) {
            assertTrue(Boolean.TRUE.equals(m.getIsPlayed()), "played: " + m.getId());
            assertNotNull(m.getHomeGoals());
            assertEquals(m.getHomeGoals().intValue(), m.getHomeScorerIds().size(), "home scorers saved");
            assertEquals(m.getAwayGoals().intValue(), m.getAwayScorerIds().size(), "away scorers saved");
            assertNull(m.getEventLog(), "no match log");
            assertNull(m.getEngineVersion(), "the instant result");
            Club home = world.w.game.getClubById(m.getHomeClubId());
            assertTrue(home.getPlayedMatches().contains(m), "recorded");
            assertFalse(home.getScheduledMatches().contains(m));
        }
        for (int i = 0; i < 4; i++) {
            assertEquals(3, world.w.club(i).getMatchesPlayed().intValue(), "the table counts three rounds");
        }
        assertTrue(Boolean.TRUE.equals(world.english.getIsPlayed()));
        assertNotNull(world.english.getEventLog(), "a full league keeps the ECS engine");
    }

    @Test
    void englandAtFullDepthPlaysTheSameSeededMatch() {
        QuickLeagues.useDepth((league, season) -> LeagueDepth.FULL);
        World full = new World();
        full.playDays(1);
        MatchEngines.reset();

        QuickLeagues.useDepth(QuickLeaguesTests::scotlandQuick);
        World quick = new World();
        quick.playDays(1);

        Match a = full.english;
        Match b = quick.english;
        assertEquals(a.getId(), b.getId());
        assertTrue(Boolean.TRUE.equals(a.getIsPlayed()) && Boolean.TRUE.equals(b.getIsPlayed()));
        assertEquals(a.getHomeGoals(), b.getHomeGoals());
        assertEquals(a.getAwayGoals(), b.getAwayGoals());
        assertEquals(a.getHomeScorerIds(), b.getHomeScorerIds());
        assertEquals(a.getAwayScorerIds(), b.getAwayScorerIds());
        assertNotNull(a.getEventLog());
        assertEquals(a.getEventLog(), b.getEventLog());
        assertNotNull(full.scottish.get(0).getEventLog(), "at full depth the Scots play on the ECS engine too");
        assertNull(quick.scottish.get(0).getEventLog());
    }
}
