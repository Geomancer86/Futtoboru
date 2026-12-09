package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STAT-01: each man's count read from a stored ECS event log adds up to the side's stats of the same log; charges,
 * balls won and own goals are counted by the log's rules; an instant match has no count and its views stay as they
 * were; a man's season adds up his counted matches.
 */
class PlayerMatchStatsTests extends BaseTest {

    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Match match;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
        home = world.club(0);
        away = world.club(1);
        match = world.leagueMatch(home, away);
    }

    @Test
    void eachManCountsHisOwnEventsAndTheSidesAddUp() {
        EcsParityTests.playedByEcs(world.game, match, home, away);
        PlayerMatchStats men = PlayerMatchStats.of(match);
        assertNotNull(men);
        assertTrue(men.passesKept());
        // home slot 9 (Ross): three shots, one saved, two goals
        assertEquals(3, men.count(true, 9, Count.SHOTS));
        assertEquals(2, men.count(true, 9, Count.GOALS));
        assertEquals(3, men.count(true, 9, Count.ON_TARGET));
        // the away keeper saved twice (the shot and the penalty kick)
        assertEquals(2, men.count(false, 0, Count.SAVES));
        assertEquals(1, men.count(true, 8, Count.ON_TARGET), "the penalty kick saved was on target");
        assertEquals(1, men.count(false, 8, Count.GOALS));
        assertEquals(1, men.count(false, 3, Count.FOULS));
        assertEquals(1, men.count(false, 9, Count.OFFSIDES));
        assertEquals(1, men.count(true, 5, Count.PASSES));
        assertEquals(1, men.count(true, 5, Count.PASSES_FOUND));
        assertEquals(1, men.count(true, 6, Count.PASSES));
        assertEquals(0, men.count(true, 6, Count.PASSES_FOUND));
        assertEquals(9, men.leader(Count.SHOTS));
        assertEquals(11, men.leader(Count.SAVES), "away slot 0");

        MatchStats side = MatchStats.of(match);
        for (boolean h : new boolean[] { true, false }) {
            assertEquals(side.value(MatchStats.Row.SHOTS, h), men.total(h, Count.SHOTS), "shots " + h);
            assertEquals(side.value(MatchStats.Row.GOALS, h), men.total(h, Count.GOALS), "goals " + h);
            assertEquals(side.value(MatchStats.Row.ON_TARGET, h), men.total(h, Count.ON_TARGET), "on target " + h);
            assertEquals(side.value(MatchStats.Row.SAVES, h), men.total(h, Count.SAVES), "saves " + h);
            assertEquals(side.value(MatchStats.Row.FOULS, h), men.total(h, Count.FOULS), "fouls " + h);
            assertEquals(side.value(MatchStats.Row.OFFSIDES, h), men.total(h, Count.OFFSIDES), "offsides " + h);
            assertEquals(side.value(MatchStats.Row.PASSES, h), men.total(h, Count.PASSES), "passes " + h);
            assertEquals(side.value(MatchStats.Row.PASSES_FOUND, h), men.total(h, Count.PASSES_FOUND), "found " + h);
        }
    }

    @Test
    void chargesBallsWonAndOwnGoalsFollowTheLogsRules() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        int h = Team.HOME.ordinal();
        int a = Team.AWAY.ordinal();
        log.add(10, MatchEventType.CHARGE, h, MatchEvent.ref(h, 2), MatchEvent.ref(a, 7), 0, 0, MatchEvent.CHARGE_FAIR);
        log.add(20, MatchEventType.CHARGE, h, MatchEvent.ref(h, 2), MatchEvent.ref(a, 7), 0, 0, MatchEvent.BALL_WON);
        log.add(30, MatchEventType.CHARGE, a, MatchEvent.ref(a, 4), MatchEvent.ref(h, 9), 0, 0,
                MatchEvent.CHARGE_FORBIDDEN);
        log.add(40, MatchEventType.GOAL, h, MatchEvent.ref(a, 1), -1, 0, 0, 1); // own goal by away slot 1
        log.add(50, MatchEventType.FOUL, a, MatchEvent.ref(a, 5), MatchEvent.ref(h, 9), 0, 0,
                MatchEvent.appeal(0, 0, false, -1, false, 1)); // not given
        log.add(60, MatchEventType.SHOT, a, -1, -1, 0, 0, 0); // nobody named: no man counts it
        PlayerMatchStats men = PlayerMatchStats.fromEvents(log);
        assertEquals(1, men.count(true, 2, Count.FAIR_CHARGES));
        assertEquals(1, men.count(true, 2, Count.TACKLES));
        assertEquals(0, men.count(false, 4, Count.FAIR_CHARGES), "a forbidden charge is no fair charge");
        assertEquals(0, men.count(false, 4, Count.TACKLES));
        assertEquals(0, men.total(true, Count.GOALS) + men.total(false, Count.GOALS), "an own goal credits nobody");
        assertEquals(0, men.count(false, 5, Count.FOULS), "an appeal turned down is no foul");
        assertEquals(0, men.total(false, Count.SHOTS));
        assertTrue(men.passesKept());
        assertEquals(-1, men.leader(Count.SAVES));
    }

    @Test
    void aLogWithoutPassesShowsNoPassColumns() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        log.add(10, MatchEventType.SHOT, 0, MatchEvent.ref(0, 9), -1, 0, 0, 0);
        PlayerMatchStats men = PlayerMatchStats.fromEvents(log);
        assertFalse(men.passesKept());
        assertFalse(men.shown().contains(Count.PASSES));
        assertFalse(men.shown().contains(Count.TACKLES));
        assertTrue(men.shown().contains(Count.SHOTS));
    }

    @Test
    void anInstantMatchHasNoCountAndItsPlayerPageIsUnchanged() {
        match.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        EngineTestWorld.score(match, 1, 0);
        match.getHomeScorerIds().add(home.getPlayers().get(9).getPerson().getId());
        home.getPlayedMatches().add(match);
        assertNull(MatchEvents.of(match));
        assertNull(PlayerMatchStats.of(match), "the instant result keeps no events");
        Player p = home.getPlayers().get(9);
        assertEquals(0, PlayerMatchStats.season(home, p.getId(), LocalDate.of(1888, 11, 1)).matches);
        assertNull(PlayerDetailData.seasonCountText(home, p, LocalDate.of(1888, 11, 1), LanguageModLoader::getValue));
        // and its stats panel stays the goals-only one
        assertTrue(MatchStats.of(match).goalsOnly());
    }

    @Test
    void aMansSeasonAddsUpHisCountedMatches() {
        EcsParityTests.playedByEcs(world.game, match, home, away);
        Match second = world.leagueMatch(home, away);
        EcsParityTests.playedByEcs(world.game, second, home, away);
        second.setMatchDateTime(LocalDateTime.of(1891, 10, 17, 15, 0));
        Player ross = home.getPlayers().get(9);
        PlayerMatchStats.Season s = PlayerMatchStats.season(home, ross.getId(), LocalDate.of(1891, 11, 1));
        assertEquals(2, s.matches);
        assertEquals(6, s.count(Count.SHOTS));
        assertEquals(4, s.count(Count.GOALS));
        assertEquals(0, PlayerMatchStats.season(home, ross.getId(), LocalDate.of(1892, 9, 1)).matches,
                "a new season starts from nothing");
        String line = PlayerDetailData.seasonCountText(home, ross, LocalDate.of(1891, 11, 1),
                LanguageModLoader::getValue);
        assertNotNull(line);
        assertTrue(line.contains(LanguageModLoader.getValue("stats_shots") + " 6"), line);
        assertTrue(line.endsWith("2"), line);
        assertFalse(line.contains("{"), line);
        // the away keeper: his saves on his own club's page
        Player smalley = away.getPlayers().get(0);
        String keeper = PlayerDetailData.seasonCountText(away, smalley, LocalDate.of(1891, 11, 1),
                LanguageModLoader::getValue);
        assertTrue(keeper.contains(LanguageModLoader.getValue("stats_saves") + " 4"), keeper);
    }
}
