package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ECS-PARITY: a match the ECS engine played is read from its own events by every consumer: the stored stats count its
 * shots, saves, corners, fouls, offsides and men hurt; the report's facts take its scorers, minutes, shots and saves;
 * the ticker's voices tell each of its events (a saved penalty kick once, not again as a save). An instant match reads
 * as it did. Fast: the event log is written by hand, as the engine writes it.
 */
public class EcsParityTests extends BaseTest {

    /** Ticks a minute at the engine's 30 Hz. */
    private static final int MIN = 30 * 60;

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
        home.setName("Preston North End");
        away.setName("Everton");
        match = world.leagueMatch(home, away);
        playedByEcs(world.game, match, home, away);
    }

    /**
     * A hand-written ECS match between {@code home} and {@code away}, 2-1, stored on {@code match} as
     * {@code MatchSimulator.apply} stores an ECS outcome: frozen sheets, the event log, the stats counted from it, the
     * scorers and minutes from its GOAL events, the penalty kick from its PENALTY event. Home slot 9 (Ross) scores at
     * 12 and 67, away slot 8 (Farmer) at 40; away slot 4 (Holt) is a passenger from the 30th; the home side has a
     * penalty kick saved by the away keeper (slot 0) in the 75th.
     */
    public static MatchEventLog playedByEcs(SaveGame game, Match match, Club home, Club away) {
        match.setMatchDateTime(LocalDateTime.of(1891, 10, 3, 15, 0));
        match.setHomeSheet(sheet(game, home, "Mills-Roberts", "Howarth", "Holmes", "Robertson", "Russell", "Graham",
                "Gordon", "Drummond", "Goodall", "Ross", "Thomson"));
        match.setAwaySheet(sheet(game, away, "Smalley", "Dick", "Ross J", "Doyle", "Holt", "Dobson", "Fleming",
                "Waugh", "Farmer", "Chadwick", "Costley"));
        MatchEventLog log = new MatchEventLog(30, 45, Surface.WET.ordinal(), 400);
        int h = Team.HOME.ordinal();
        int a = Team.AWAY.ordinal();
        log.add(0, MatchEventType.KICK_OFF, h, -1, -1, 0, 0, 1);
        log.add(MIN / 2, MatchEventType.PASS, h, MatchEvent.ref(h, 5), MatchEvent.ref(h, 9), 0, 0, 1);
        log.add(MIN, MatchEventType.PASS, a, MatchEvent.ref(a, 6), MatchEvent.ref(a, 8), 0, 0, 1);
        log.add(2 * MIN, MatchEventType.PASS, h, MatchEvent.ref(h, 6), -1, 0, 0, 0);
        log.add(3 * MIN, MatchEventType.SHOT, h, MatchEvent.ref(h, 9), -1, 40, 0, 0);
        log.add(3 * MIN + 10, MatchEventType.SAVE, a, MatchEvent.ref(a, 0), MatchEvent.ref(h, 9), 50, 0, 0);
        log.add(5 * MIN, MatchEventType.CORNER, h, -1, -1, 52, 34, 0);
        log.add(8 * MIN, MatchEventType.FOUL, a, MatchEvent.ref(a, 3), MatchEvent.ref(h, 7), 10, 5,
                MatchEvent.appeal(1, 1, false, -1, true, 1));
        log.add(11 * MIN + 50, MatchEventType.SHOT, h, MatchEvent.ref(h, 9), -1, 45, 2, 0);
        log.add(11 * MIN + 60, MatchEventType.GOAL, h, MatchEvent.ref(h, 9), -1, 52, 1, 0);
        log.add(20 * MIN, MatchEventType.OFFSIDE_APPEAL, h, MatchEvent.ref(a, 9), -1, -30, 0,
                MatchEvent.appeal(1, 1, false, -1, true, 0));
        log.add(29 * MIN, MatchEventType.INJURY, a, MatchEvent.ref(a, 4), MatchEvent.ref(h, 5), 0, 0,
                MatchEvent.PASSENGER);
        log.add(39 * MIN, MatchEventType.SHOT, a, MatchEvent.ref(a, 8), -1, -45, 0, 0);
        log.add(39 * MIN + 20, MatchEventType.GOAL, a, MatchEvent.ref(a, 8), -1, -52, 0, 0);
        log.add(42 * MIN, MatchEventType.CORNER, a, -1, -1, -52, 34, 0);
        log.add(45 * MIN, MatchEventType.HALF_TIME, -1, -1, -1, 0, 0, 1 | (1 << 8));
        log.add(45 * MIN + 1, MatchEventType.KICK_OFF, a, -1, -1, 0, 0, 1);
        log.add(66 * MIN, MatchEventType.SHOT, h, MatchEvent.ref(h, 9), -1, 40, 0, 1);
        log.add(66 * MIN + 30, MatchEventType.GOAL, h, MatchEvent.ref(h, 9), -1, 52, 0, 0);
        log.add(74 * MIN, MatchEventType.PENALTY, h, MatchEvent.ref(h, 8), MatchEvent.ref(a, 0), 41, 0,
                MatchEvent.PENALTY_SAVED);
        log.add(74 * MIN, MatchEventType.SAVE, a, MatchEvent.ref(a, 0), MatchEvent.ref(h, 8), 52, 0, 0);
        log.add(80 * MIN, MatchEventType.CORNER, h, -1, -1, 52, -34, 0);
        log.add(90 * MIN, MatchEventType.FULL_TIME, -1, -1, -1, 0, 0, 2 | (1 << 8));
        EngineTestWorld.score(match, 2, 1);
        match.setEventLog(log.encode());
        match.setStats(MatchStats.fromEvents(log, null).encode()); // as EcsMatchEngine stores it (MD-02h)
        match.setEngineVersion("test");
        match.getHomeScorerIds().clear();
        match.getAwayScorerIds().clear();
        match.getHomeScorerIds().add(home.getPlayers().get(9).getPerson().getId());
        match.getHomeScorerIds().add(home.getPlayers().get(9).getPerson().getId());
        match.getAwayScorerIds().add(away.getPlayers().get(8).getPerson().getId());
        match.setHomeGoalMinutes(new ArrayList<>(List.of(12, 67)));
        match.setAwayGoalMinutes(new ArrayList<>(List.of(40)));
        match.setPenalties(PenaltyKicks.encode(List.of(new PenaltyKicks.Kick(75, true,
                home.getPlayers().get(8).getPerson().getId(), PenaltyKicks.Result.SAVED, -1))));
        match.setAttendance(7000);
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        if (!home.getPlayedMatches().contains(match)) {
            home.getPlayedMatches().add(match);
        }
        if (!away.getPlayedMatches().contains(match)) {
            away.getPlayedMatches().add(match);
        }
        return log;
    }

    private static TeamSheet sheet(SaveGame game, Club club, String... surnames) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            Player p = club.getPlayers().get(i);
            if (p.getId() == null) {
                p.setId(game.getIdAllocator().nextId());
            }
            p.getPerson().setName("J.");
            p.getPerson().setLastname(surnames[i]);
            sheet.setPlayerId(i, p.getId());
        }
        return sheet;
    }

    private MatchEventLog log() {
        return MatchEvents.of(match);
    }

    private static int given(MatchEventLog log, MatchEventType type, Team side) {
        int n = 0;
        for (MatchEvent e : log.of(type)) {
            if (e.side() == side && (type != MatchEventType.FOUL && type != MatchEventType.OFFSIDE_APPEAL
                    || e.given())) {
                n++;
            }
        }
        return n;
    }

    @Test
    void theStoredStatsAreTheEventLogsCounts() {
        MatchEventLog log = log();
        MatchStats s = MatchStats.of(match);
        assertFalse(s.goalsOnly());
        for (Team t : Team.values()) {
            boolean h = t == Team.HOME;
            assertEquals(given(log, MatchEventType.GOAL, t), s.value(MatchStats.Row.GOALS, h), t + " goals");
            assertEquals(given(log, MatchEventType.SHOT, t), s.value(MatchStats.Row.SHOTS, h), t + " shots");
            assertEquals(given(log, MatchEventType.SAVE, t), s.value(MatchStats.Row.SAVES, h), t + " saves");
            assertEquals(given(log, MatchEventType.CORNER, t), s.value(MatchStats.Row.CORNERS, h), t + " corners");
            assertEquals(given(log, MatchEventType.FOUL, t), s.value(MatchStats.Row.FOULS, h), t + " fouls");
            assertEquals(given(log, MatchEventType.INJURY, t), s.value(MatchStats.Row.INJURIES, h), t + " hurt");
            // an offside is counted against the side caught, the appeal's other side
            assertEquals(given(log, MatchEventType.OFFSIDE_APPEAL, t.other()), s.value(MatchStats.Row.OFFSIDES, h),
                    t + " offsides");
        }
        assertEquals(2, s.value(MatchStats.Row.CORNERS, true));
        assertEquals(1, s.value(MatchStats.Row.OFFSIDES, false));
    }

    @Test
    void theReportTakesTheScorersMinutesShotsAndSavesFromTheEvents() {
        MatchFacts f = MatchFacts.of(world.game, match);
        assertTrue(f.minutesKnown());
        List<String> goals = new ArrayList<>();
        for (MatchFacts.Goal g : f.goals()) {
            goals.add(g.minute() + (g.home() ? " H " : " A ") + g.scorer());
        }
        assertEquals(List.of("12 H Ross", "40 A Farmer", "67 H Ross"), goals);
        assertNotNull(f.play());
        MatchEventLog log = log();
        assertEquals(given(log, MatchEventType.SHOT, Team.HOME), f.play().homeShots());
        assertEquals(given(log, MatchEventType.SHOT, Team.AWAY), f.play().awayShots());
        assertEquals(given(log, MatchEventType.SAVE, Team.AWAY), f.play().awaySaves());
        assertEquals("Smalley", f.play().awayKeeper());
        assertTrue(f.play().incidents().stream().anyMatch(i -> i.type() == MatchEventType.INJURY
                && "Holt".equals(i.name()) && i.minute() == 30), f.play().incidents().toString());
        List<MatchFacts.Penalty> kicks = MatchFacts.penalties(world.game, match);
        assertEquals(1, kicks.size());
        assertEquals("Goodall", kicks.get(0).taker());
        MatchReport report = MatchReport.of(world.game, match);
        assertFalse(report.getParagraph().isBlank());
        assertEquals(3, report.getGoals().size());
    }

    @Test
    void theTickerTellsEachEventOfTheMatchOnce() {
        MatchVoices.Input in = MatchVoices.inputOf(world.game, match, null);
        assertNull(in.press(), "CMP-02: an ECS match tells its own play, not the instant reporter's sentences");
        List<MatchVoices.Line> play = in.play();
        List<String> got = new ArrayList<>();
        for (MatchVoices.Line l : play) {
            assertEquals(MatchVoices.Voice.REPORTER, l.voice());
            assertFalse(l.text().contains("watch_cm_") || l.text().contains("voices_") || l.text().contains("{"),
                    l.text());
            got.add(l.minute() + " " + l.side());
        }
        // shot+save 4, corner 6, foul 9, shot 12, offside 21, hurt 30, shot 40, corner 43, shot 67, corner 81: the
        // goals, the penalty kick and its own save, the kick-offs and the whistles are told by the voices themselves
        assertEquals(List.of("4 HOME", "4 AWAY", "6 HOME", "9 AWAY", "12 HOME", "21 HOME", "30 AWAY", "40 AWAY",
                "43 AWAY", "67 HOME", "81 HOME"), got);
        assertTrue(play.get(0).text().contains("Ross"), play.get(0).text());
        assertTrue(play.get(1).text().contains("Smalley"), play.get(1).text());
        assertTrue(play.get(2).text().contains("Preston North End"), "a corner names its side: " + play.get(2));
        MatchVoices.Line hurt = play.get(6);
        assertTrue(hurt.key() && hurt.text().contains("Holt"), "a passenger is a key event: " + hurt);
        assertFalse(play.get(0).key(), "a shot is not");

        // the whole feed carries them, a shot told before the goal of its minute
        List<MatchVoices.Line> lines = MatchVoices.lines(in);
        assertTrue(lines.containsAll(play));
        int shot = lines.indexOf(play.get(4));
        int goal = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).minute() == 12 && lines.get(i).key() && lines.get(i).text().contains("Ross")) {
                goal = i;
            }
        }
        assertTrue(shot >= 0 && goal > shot, "shot " + shot + " goal " + goal);
        long penaltyLines = lines.stream().filter(l -> l.minute() == 75).count();
        assertEquals(1, penaltyLines, "the saved kick is told once: " + lines);
        assertEquals(lines, MatchVoices.lines(MatchVoices.inputOf(world.game, match, null)), "the same match reads the same");
    }

    @Test
    void anInstantMatchReadsAsBefore() {
        match.setEventLog(null);
        match.setStats(null);
        match.setEngineVersion(null);
        MatchVoices.Input in = MatchVoices.inputOf(world.game, match, null);
        assertTrue(in.play().isEmpty());
        MatchVoices.Input plain = new MatchVoices.Input(in.matchKey(), in.home(), in.away(), in.goals(), in.length(),
                in.surface(), in.wetness(), in.attendance(), in.capacity(), in.derby(), in.bench(), in.injuries(),
                in.toss(), in.penalties());
        assertNotNull(in.press(), "CMP-02: an instant match gets the reporter's period sentences");
        assertEquals(MatchVoices.lines(plain.withPress(in.press())), MatchVoices.lines(in));
        assertTrue(MatchStats.of(match).goalsOnly());
        assertNull(MatchFacts.of(world.game, match).play());
        assertTrue(MatchVoices.playLines(null, "k", "A", "B", r -> null, null, k -> k).isEmpty());
    }
}
