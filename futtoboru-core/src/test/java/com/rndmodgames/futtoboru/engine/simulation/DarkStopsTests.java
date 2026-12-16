package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.Postponements;
import com.rndmodgames.futtoboru.match.ecs.view.AtmosphereEra;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ENG-DARKSTOP: from the IFAB law of 1889 the referee may stop a match that runs into the dark; a League or cup match
 * stopped early is replayed (only the replay counts), a League match stopped late keeps its score; both engines stop
 * at the same minute; every club alike.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
public class DarkStopsTests extends BaseTest {

    /** A December Saturday of 1889, after the law, and one of 1888, before it. */
    private static final LocalDate DEC_1889 = LocalDate.of(1889, 12, 14);
    private static final LocalDate DEC_1888 = LocalDate.of(1888, 12, 15);

    private static AtmosphereEra era() {
        AtmosphereEra era = application.getDatabase().getGameData().atmosphere();
        assertNotNull(era, "the shipped atmosphere table");
        return era;
    }

    /** Stops in {@code n} seeds of a match kicked off at {@code kickOff} on the default (Lancashire) ground. */
    private static int stops(LocalDateTime kickOff, int late, int n) {
        RandomSource root = RandomSource.seeded(11);
        int stops = 0;
        for (int i = 0; i < n; i++) {
            stops += DarkStops.stopMinute(kickOff, late, Double.NaN, Double.NaN, root.fork("s" + i), params()) > 0 ? 1 : 0;
        }
        return stops;
    }

    private static Match fixture(Club home, Club away, LocalDateTime kickOff) {
        Match m = new Match();
        m.setId(9001L);
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(kickOff);
        return m;
    }

    /** The first seed (from 1) whose darkness stream stops {@code match} inside (from, to), with that minute. */
    private static long[] seedStopping(EngineTestWorld world, Match match, int from, int to) {
        for (long seed = 1; seed < 500; seed++) {
            int minute = DarkStops.decide(era(), match, world.club(0), false, null,
                    RandomSource.seeded(seed).fork("darkstop:" + MatchSimulator.matchKeyOf(match)));
            if (minute > from && minute < to) {
                return new long[] { seed, minute };
            }
        }
        throw new AssertionError("no seed stops the match between " + from + " and " + to);
    }

    @Test
    void noStopBeforeTheLawAndPlayGoesOnInTheGloom() {
        AtmosphereEra era = era();
        assertFalse(DarkStops.lawInForce(era, LocalDate.of(1889, 5, 31), null), "before the IFAB law of June 1889");
        assertTrue(DarkStops.lawInForce(era, LocalDate.of(1889, 6, 1), null), "from the law");
        assertFalse(DarkStops.lawInForce(null, DEC_1889, null), "no data: no law known");

        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match before = fixture(world.club(0), world.club(1), DEC_1888.atTime(16, 0));
        Match after = fixture(world.club(0), world.club(1), DEC_1889.atTime(16, 0));
        int stoppedAfter = 0;
        for (int i = 0; i < 100; i++) {
            assertEquals(0, DarkStops.decide(era, before, world.club(0), false, null, RandomSource.seeded(i)),
                    "1888: the match is played out in the gloom");
            stoppedAfter += DarkStops.decide(era, after, world.club(0), false, null, RandomSource.seeded(i)) > 0 ? 1
                    : 0;
        }
        assertTrue(stoppedAfter > 50, "a 4 pm kick-off in December 1889 is mostly stopped: " + stoppedAfter);
    }

    @Test
    void theChanceRisesWithTheDarkness() {
        assertEquals(0, DarkStops.hazard(-5, params()), 0, "light enough until the civil dusk is over");
        assertEquals(params().maxHazard(), DarkStops.hazard(-12, params()), 1e-12, "full gloom");
        assertTrue(DarkStops.hazard(-7, params()) < DarkStops.hazard(-9, params()) && DarkStops.hazard(-9, params()) < DarkStops.hazard(-10.5, params()));

        int onTime = stops(DEC_1889.atTime(15, 0), 0, 2000);
        int halfHourLate = stops(DEC_1889.atTime(15, 0), 30, 2000);
        int hourLate = stops(DEC_1889.atTime(15, 0), 60, 2000);
        assertTrue(onTime < 40, "a 3 pm December kick-off is seldom stopped: " + onTime);
        assertTrue(onTime < halfHourLate && halfHourLate < hourLate,
                "later is darker: " + onTime + " < " + halfHourLate + " < " + hourLate);
        assertTrue(hourLate > 1500, "an hour late in December the light goes: " + hourLate);
        assertEquals(0, stops(LocalDate.of(1889, 9, 14).atTime(15, 0), 60, 500), "September: light to the end");
        assertEquals(0, stops(DEC_1889.atTime(19, 30), 0, 500), "kicked off in the dark: an evening under lamps");
    }

    @Test
    void aEuropeanTieIsAFloodlitNightNeverStoppedForDusk() {
        // FIX-CONTSLICE: the 19:30 tie of an unlit ground in April was stopped and replayed the next day
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match tie = fixture(world.club(0), world.club(1), DEC_1889.atTime(16, 0));
        int before = 0;
        int after = 0;
        for (int i = 0; i < 100; i++) {
            tie.setCompetitionKind(null);
            before += DarkStops.decide(era(), tie, world.club(0), false, null, RandomSource.seeded(i)) > 0 ? 1 : 0;
            tie.setCompetitionKind(com.rndmodgames.futtoboru.data.CompetitionKind.CONTINENTAL);
            after += DarkStops.decide(era(), tie, world.club(0), false, null, RandomSource.seeded(i)) > 0 ? 1 : 0;
        }
        assertTrue(before > 50, "the same fixture is mostly stopped as a domestic one: " + before);
        assertEquals(0, after, "a continental tie is never stopped for dusk");
    }

    @Test
    void theSameSeedStopsAtTheSameMinuteInBothEngines() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match match = world.leagueMatch(world.club(0), world.club(1));
        match.setMatchType(Match.FRIENDLY_MATCH); // a friendly's score stands: nothing is voided
        match.setMatchDateTime(DEC_1889.atTime(16, 0));
        long[] found = seedStopping(world, match, 0, 90);
        int minute = (int) found[1];
        RandomSource root = RandomSource.seeded(found[0]);
        assertEquals(minute, DarkStops.decide(era(), match, world.club(0), false, null,
                RandomSource.seeded(found[0]).fork("darkstop:" + MatchSimulator.matchKeyOf(match))), "pure");

        MatchSimulator instant = new MatchSimulator(application, root, new InstantMatchEngine());
        MatchSimulator ecs = new MatchSimulator(application, root, new EcsMatchEngineAdapter());
        MatchSimulator.Prepared p = instant.prepare(match);
        assertEquals(minute, p.darkMinute(), "the instant result stops at the drawn minute");
        assertEquals(minute, p.fixture().abandonAtMinute());
        MatchSimulator.Prepared e = ecs.prepare(match);
        assertEquals(minute, e.darkMinute(), "the ECS engine at the same minute");
        MatchOutcome played = ecs.compute(e);
        assertNotNull(played.eventLog(), "played on the ECS engine");
        for (List<Integer> goals : List.of(played.homeGoalMinutes(), played.awayGoalMinutes())) {
            for (Integer g : goals) {
                assertTrue(g <= minute, "the ECS match ends at the stop: " + g);
            }
        }

        instant.apply(p, instant.compute(p));
        assertEquals(minute, match.getAbandonedAtMinute().intValue());
        assertEquals(DarkStops.WHY, match.getAbandonedWhy());
        for (List<Integer> goals : List.of(match.getHomeGoalMinutes(), match.getAwayGoalMinutes())) {
            for (Integer g : goals) {
                assertTrue(g < minute, "no goal after the stop: " + g);
            }
        }
        assertEquals(match.getHomeGoalMinutes().size(), match.getHomeGoals().intValue());
        assertFalse(DarkStops.replayDue(world.game, match), "a friendly is not replayed");
        assertNotNull(DarkStops.resultLine(match), "the letter says why");
    }

    @Test
    void anAiClubsLeagueMatchStoppedEarlyIsReplayedAndOnlyTheReplayCounts() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club home = world.club(0);
        Club away = world.club(1);
        Person owner = new Person();
        owner.setCurrentClubId(world.club(2).getId()); // the player's club is not in it
        world.game.setOwner(owner);
        world.game.setGameDate(DEC_1889.atTime(9, 0));
        Match match = world.leagueMatch(home, away);
        match.setMatchDateTime(DEC_1889.atTime(16, 0));
        long[] found = seedStopping(world, match, 0, 60);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(found[0]), new InstantMatchEngine());
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        int lettersBefore = world.game.getAllMessages().size();

        recorder.play(match, sim);
        assertFalse(match.getIsPlayed(), "the stopped match does not count");
        assertEquals(0, home.getMatchesPlayed(), "the table counts nothing yet");
        assertEquals(0, away.getMatchesPlayed());
        assertEquals(DarkStops.WHY, match.getPostponedWhy());
        assertEquals(DEC_1889.atTime(16, 0), match.getPostponedFrom());
        assertTrue(match.getMatchDateTime().toLocalDate().isAfter(DEC_1889), "the replay is fixed for a later day");
        assertTrue(home.getScheduledMatches().contains(match) && away.getScheduledMatches().contains(match));
        assertEquals((int) found[1], match.getDarkVoidMinute().intValue());
        assertEquals(1, match.getDarkVoids().intValue());
        assertNull(match.getHomeSheet(), "the replay picks its men again");
        assertEquals(lettersBefore, world.game.getAllMessages().size(), "two AI clubs: no letter to the player");

        // the replay: played out (the fixture is seen through), counted once in the table, on streams of its own
        world.game.setGameDate(match.getMatchDateTime());
        assertTrue(recorder.play(match, sim));
        assertTrue(match.getIsPlayed());
        assertNull(match.getAbandonedAtMinute());
        assertEquals(1, home.getMatchesPlayed());
        assertEquals(1, away.getMatchesPlayed());
        assertTrue(MatchSimulator.matchKeyOf(match).endsWith("#dark1"));
        assertNotNull(DarkStops.resultLine(match), "the replay's letter names the void meeting");
    }

    @Test
    void thePlayersClubReadsWhyItsMatchWasStopped() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        Match match = world.leagueMatch(world.club(0), world.club(1));
        match.setMatchDateTime(DEC_1889.atTime(16, 0));
        long[] found = seedStopping(world, match, 0, 60);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(found[0]), new InstantMatchEngine());
        int before = world.game.getAllMessages().size();
        new MatchResultRecorder(application, world.engine.getMessageManager()).play(match, sim);
        assertEquals(before + 1, world.game.getAllMessages().size());
        Message letter = world.game.getAllMessages().get(world.game.getAllMessages().size() - 1);
        assertEquals(Postponements.MSG_POSTPONED, letter.getMessageType());
        assertTrue(letter.getPlainTextMessage().contains(String.valueOf(found[1])), letter.getPlainTextMessage());
    }

    @Test
    void theLeagueLetsALateStoppedMatchStandAndACupTieIsReplayed() {
        assertEquals(70, EraRules.at(DEC_1889, "football-league").getInt(DarkStops.STANDS_PARAM),
                "placeholder: the League lets the score stand from the 70th minute");
        assertEquals(0, EraRules.at(DEC_1889, "fa-cup").getInt(DarkStops.STANDS_PARAM), "a cup tie is replayed");

        SaveGame game = new SaveGame();
        Competition league = new Competition();
        league.setId(501L);
        league.setDataId("football-league");
        game.getAllLeagues().add(league);
        Competition cup = new Competition();
        cup.setId(502L);
        cup.setDataId("fa-cup");
        game.getAllCups().add(cup);

        Match late = stopped(Match.LEAGUE_MATCH, 501L, 75);
        Match early = stopped(Match.LEAGUE_MATCH, 501L, 60);
        Match tie = stopped(Match.CUP_MATCH, 502L, 85);
        assertFalse(DarkStops.replayDue(game, late), "most of the time played: the score stands");
        assertTrue(DarkStops.replayDue(game, early), "stopped early: replayed");
        assertTrue(DarkStops.replayDue(game, tie), "a cup tie is replayed whenever it was stopped");
        assertTrue(DarkStops.resultLine(late).contains("75"));
    }

    private static Match stopped(int type, long competition, int minute) {
        Match m = new Match();
        m.setMatchType(type);
        m.setCompetitionId(competition);
        m.setMatchDateTime(DEC_1889.atTime(15, 0));
        m.setIsPlayed(true);
        m.setAbandonedAtMinute(minute);
        m.setAbandonedWhy(DarkStops.WHY);
        return m;
    }

    private static DarkParams params() {
        return DarkParams.on(DEC_1889, null);
    }

    /** DATA-DARKPARAMS: the era parameters of the light, put another way, change what the stop does. */
    private static DarkParams changed(String param, double value) {
        return DarkParams.of(EraRules.on(DEC_1889, null).with(java.util.Map.of(param, value), "test"));
    }

    @Test
    void theNumbersAreEraDataAndAChangedParamChangesTheStop() {
        DarkParams p = params();
        assertEquals(-6, p.startElevation(), 0);
        assertEquals(-11, p.fullElevation(), 0);
        assertEquals(0.05, p.maxHazard(), 0);
        assertEquals(1, p.maxVoids());
        assertEquals(15, p.kickOffHour());
        assertEquals(0.5, DarkStops.hazard(-12, changed(DarkParams.MAX_HAZARD, 0.5)), 1e-12, "full gloom");
        assertEquals(0, DarkStops.hazard(-7, changed(DarkParams.START_ELEVATION, -8)), 0, "the dusk starts later");
        assertTrue(DarkStops.hazard(-7, p) > 0);
        assertTrue(DarkStops.hazard(-10, changed(DarkParams.FULL_ELEVATION, -20)) < DarkStops.hazard(-10, p),
                "the gloom is full only deeper in the night");
        LocalDateTime dateOnly = DEC_1889.atStartOfDay();
        assertEquals(15, DarkStops.startOf(dateOnly, 0, p).getHour());
        assertEquals(13, DarkStops.startOf(dateOnly, 0, changed(DarkParams.KICK_OFF_HOUR, 13)).getHour(),
                "a date-only fixture kicks off at the era's hour");
        assertTrue(stops(DEC_1889.atTime(15, 0), 60, 300) > 200);
        assertEquals(0, DarkStops.stopMinute(DEC_1889.atTime(15, 0), 60, Double.NaN, Double.NaN,
                RandomSource.seeded(1), changed(DarkParams.MAX_HAZARD, 0)), "no hazard, no stop");
    }
}
