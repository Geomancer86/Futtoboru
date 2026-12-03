package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchManCounts;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.engine.simulation.MatchSimulator;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;

/**
 * ECS-SAVE: an ECS match's event log in the save. It stays whole through its season and while it can be watched
 * again; after that every man's counts are stored and the log keeps only what the report tells, and the match reads
 * the same: facts, per-man counts, team stats, ratings, injuries, penalties, scorers and goal minutes.
 */
@Tag("slow")
class EcsLogPruningTests extends BaseTest {

    /** Two seasons on (season 1890): season 1888's matches are past the full-log window and the replay window. */
    static final LocalDateTime TWO_SEASONS_ON = LocalDateTime.of(1890, 9, 1, 12, 0);

    @AfterEach
    void back() {
        MatchEngines.reset();
    }

    /** Plays {@code n} league matches of a world made with the ECS engine on 1 Sep 1888 (season 1888). */
    private List<Match> playEcs(EngineTestWorld world, int n) {
        MatchEngines.select(MatchEngine.INSTANT);
        WorldOptions.record(world.game, null, MatchEngine.ECS);
        List<Match> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Match m = world.leagueMatch(world.club(2 * i), world.club(2 * i + 1));
            assertTrue(new MatchSimulator(application, RandomSource.seeded(1888 + i)).simulateMatch(m));
            assertNotNull(m.getEventLog(), "played on the ECS engine");
            for (Club c : List.of(world.club(2 * i), world.club(2 * i + 1))) {
                c.getScheduledMatches().remove(m); // filed as the day's play files it
                c.getPlayedMatches().add(m);
            }
            out.add(m);
        }
        return out;
    }

    @Test
    void anOldEcsMatchKeepsItsFactsStatsRatingsInjuriesAndScorersExact() {
        EngineTestWorld world = new EngineTestWorld(application, 6);
        List<Match> played = playEcs(world, 3);
        List<String> before = new ArrayList<>();
        for (Match m : played) {
            before.add(read(world.game, m));
        }
        List<String> logs = played.stream().map(Match::getEventLog).toList();
        SavePruning.Result r = SavePruning.prune(world.game, TWO_SEASONS_ON);

        assertEquals(3, r.replays());
        assertEquals(3, r.eventLogs(), "every old log is compacted");
        for (int i = 0; i < played.size(); i++) {
            Match m = played.get(i);
            assertEquals(before.get(i), read(world.game, m), "match " + i + " reads the same");
            assertTrue(m.getEventLog().length() < logs.get(i).length() / 2,
                    "compacted " + logs.get(i).length() + " -> " + m.getEventLog().length());
            MatchEventLog log = MatchEventLog.decode(m.getEventLog());
            assertNotNull(log, "still a readable log");
            assertEquals(0, log.count(MatchEventType.PASS));
            assertEquals(0, log.count(MatchEventType.BALL_CONTROL));
            assertEquals(0, log.count(MatchEventType.CHARGE));
            MatchEventLog whole = MatchEventLog.decode(logs.get(i));
            assertEquals(whole.count(MatchEventType.GOAL), log.count(MatchEventType.GOAL));
            assertEquals(whole.count(MatchEventType.SHOT), log.count(MatchEventType.SHOT));
            assertEquals(whole.count(MatchEventType.INJURY), log.count(MatchEventType.INJURY));
            assertFalse(MatchSimulator.canWatchAgain(m));
            assertNull(m.getEngineSnapshot());
        }
        String once = played.get(0).getEventLog();
        assertEquals(0, SavePruning.prune(world.game, TWO_SEASONS_ON).eventLogs(), "a second pass changes nothing");
        assertEquals(once, played.get(0).getEventLog());
    }

    @Test
    void theRunningSeasonKeepsTheWholeLogAndTheNextKeepsEveryMansCounts() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match m = playEcs(world, 1).get(0);
        String log = m.getEventLog();
        MatchManCounts counts = MatchManCounts.of(m);
        assertFalse(counts.isEmpty());
        assertTrue(MatchSimulator.canWatchAgain(m));

        // the same season, recent: whole log, can still be watched again
        SavePruning.Result r = SavePruning.prune(world.game, LocalDateTime.of(1889, 1, 15, 12, 0));
        assertEquals(0, r.eventLogs());
        assertEquals(0, r.replays());
        assertEquals(log, m.getEventLog());
        assertTrue(MatchSimulator.canWatchAgain(m));

        // late in the same season: too old to watch again, its whole log kept (the running season)
        r = SavePruning.prune(world.game, LocalDateTime.of(1889, 4, 25, 12, 0));
        assertEquals(1, r.replays());
        assertEquals(0, r.eventLogs());
        assertEquals(log, m.getEventLog());
        assertNull(m.getManCounts(), "read from the whole log");
        assertFalse(MatchSimulator.canWatchAgain(m));

        // the next season: every man's counts stored, the log cut to the report
        r = SavePruning.prune(world.game, LocalDateTime.of(1889, 5, 2, 12, 0));
        assertEquals(1, r.eventLogs());
        assertNotNull(m.getManCounts());
        assertTrue(m.getManCounts().length() + m.getEventLog().length() < log.length() / 2,
                "counts " + m.getManCounts().length() + " + log " + m.getEventLog().length() + " of " + log.length());
        assertEquals(counts, MatchManCounts.of(m), "STAT-01 reads the same per-man counts");
    }

    @Test
    void aMatchWithoutStoredStatsOrRatingsKeepsItsWholeLog() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        List<Match> played = playEcs(world, 2);
        played.get(0).setStats(null);
        played.get(1).setRatings(null);
        List<String> logs = played.stream().map(Match::getEventLog).toList();
        SavePruning.Result r = SavePruning.prune(world.game, TWO_SEASONS_ON);
        assertEquals(0, r.eventLogs());
        assertEquals(logs, played.stream().map(Match::getEventLog).toList(), "the log is all that counts them");
    }

    @Test
    void aSaveWithACompactedLogLoadsAndReadsTheSame() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Match m = playEcs(world, 1).get(0);
        String whole = m.getEventLog();
        world.game.setGameDate(TWO_SEASONS_ON);
        String before = read(world.game, m);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(world.game, "ECS-SAVE", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertNotNull(loaded.getGame(), String.valueOf(loaded.getMessage()));
        Match again = loaded.getGame().getClubById(world.club(0).getId()).getPlayedMatches().stream()
                .filter(x -> m.getId().equals(x.getId())).findFirst().orElseThrow();
        assertTrue(again.getEventLog().length() < whole.length(), "saved compacted");
        assertEquals(before, read(loaded.getGame(), again));
    }

    @Test
    void anOldMatchGivesEveryMansCountsAndSeasonTotalsAsBeforeAlsoAfterLoading() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        for (Club c : world.clubs) {
            for (Player p : c.getPlayers()) {
                p.setId(p.getPerson().getId()); // the sheets name the men by these ids
            }
        }
        List<Match> played = playEcs(world, 2);
        String before = men(world.game, played);
        assertTrue(before.contains("kept true"), before);
        assertTrue(before.contains("player_season_count_line"), "the season totals are read: " + before);

        SavePruning.Result r = SavePruning.prune(world.game, TWO_SEASONS_ON);
        assertEquals(2, r.eventLogs());
        for (Match m : played) {
            assertEquals(0, MatchEventLog.decode(m.getEventLog()).count(MatchEventType.PASS), "the log was cut");
        }
        assertEquals(before, men(world.game, played), "STAT-01's counts read the same from the stored counts");

        world.game.setGameDate(TWO_SEASONS_ON);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(world.game, "ECS-SAVE", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertNotNull(loaded.getGame(), String.valueOf(loaded.getMessage()));
        List<Match> again = new ArrayList<>();
        for (Match m : played) {
            again.add(loaded.getGame().getClubById(m.getHomeClubId()).getPlayedMatches().stream()
                    .filter(x -> m.getId().equals(x.getId())).findFirst().orElseThrow());
        }
        assertEquals(before, men(loaded.getGame(), again), "and after a save and load");
    }

    /** Every man's {@link PlayerMatchStats} of each match, and each man's season totals and "On the count:" line. */
    private static String men(SaveGame game, List<Match> matches) {
        StringBuilder sb = new StringBuilder();
        LocalDate today = LocalDate.of(1888, 12, 1); // the matches' football season
        for (Match m : matches) {
            PlayerMatchStats s = PlayerMatchStats.of(m);
            assertNotNull(s);
            sb.append(m.getId()).append(" kept ").append(s.passesKept()).append(' ').append(s.shown()).append('\n');
            for (int i = 0; i < 2 * TeamShape.SLOTS; i++) {
                for (PlayerMatchStats.Count c : PlayerMatchStats.Count.values()) {
                    sb.append(s.count(i, c)).append(',');
                }
                sb.append('\n');
            }
            for (Long clubId : List.of(m.getHomeClubId(), m.getAwayClubId())) {
                Club club = game.getClubById(clubId);
                for (Player p : club.getPlayers()) {
                    PlayerMatchStats.Season season = PlayerMatchStats.season(club, p.getId(), today);
                    sb.append(p.getId()).append(": ").append(season.matches).append(' ').append(season.passesKept());
                    for (PlayerMatchStats.Count c : PlayerMatchStats.Count.values()) {
                        sb.append(' ').append(season.count(c));
                    }
                    sb.append(" | ").append(PlayerDetailData.seasonCountText(club, p, today, k -> k)).append('\n');
                }
            }
        }
        return sb.toString();
    }

    /** What every reader of an old match sees: facts, stats, ratings, injuries, penalties, scorers, minutes. */
    private static String read(SaveGame game, Match m) {
        MatchStats stats = MatchStats.of(m);
        MatchRatings ratings = MatchRatings.of(m);
        return List.of(MatchFacts.of(game, m), String.valueOf(MatchManCounts.of(m)), stats == null ? "" : stats.encode(),
                ratings == null ? "" : ratings.encode(), injuries(m.getHomeInjuries()), injuries(m.getAwayInjuries()),
                MatchFacts.penalties(game, m), String.valueOf(m.getPenalties()), m.getHomeScorerIds(),
                m.getAwayScorerIds(), m.getHomeGoalMinutes(), m.getAwayGoalMinutes()).toString();
    }

    private static String injuries(List<MatchInjury> list) {
        StringBuilder sb = new StringBuilder();
        for (MatchInjury i : list) {
            sb.append(i.getPersonId()).append(' ').append(i.getKind()).append(' ').append(i.getMinute()).append(' ')
                    .append(i.getReturnedMinute()).append(' ').append(i.getDaysOut()).append(' ').append(i.getCall())
                    .append(' ').append(i.getWorsenedMinute()).append(';');
        }
        return sb.toString();
    }
}
