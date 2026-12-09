package com.rndmodgames.futtoboru.engine.report;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * TAC66-18: results per instruction. The counts an ECS match makes for the steps on a sheet, the per-step record that
 * accumulates (an instant match adds the result alone), the why line that names a step with a clear effect and none
 * for a neutral sheet, and an old pack that has no step entries.
 */
class StepResultsTest extends BaseTest {

    private static final int HZ = 10;
    private static final int HOME = 0;
    private static final int AWAY = 1;

    private EngineTestWorld world;
    private Club home;
    private Club away;
    private Match match;

    @BeforeEach
    void world() {
        world = new EngineTestWorld(application, 2);
        home = world.club(0);
        away = world.club(1);
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        match.setHomeSheet(sheet(home));
        match.setAwaySheet(sheet(away));
    }

    private TeamSheet sheet(Club club) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < club.getPlayers().size() && i < 11; i++) {
            Player p = club.getPlayers().get(i);
            if (p.getId() == null) {
                p.setId(world.game.getIdAllocator().nextId());
            }
            sheet.setPlayerId(i, p.getId());
        }
        return sheet;
    }

    private static void step(TeamSheet sheet, String setting, String step) {
        com.rndmodgames.futtoboru.data.Tactic t = sheet.getTactic().copy();
        t.setStep(setting, step);
        sheet.applyTactic(t);
    }

    private static MatchEventLog log() {
        return new MatchEventLog(HZ, 45, Surface.DRY.ordinal(), 0);
    }

    private static void ballWon(MatchEventLog log, long tick, int side, double x) {
        log.add(tick, MatchEventType.CHARGE, side, MatchEvent.ref(side, 5), MatchEvent.ref(1 - side, 3), x, 0,
                MatchEvent.BALL_WON);
    }

    private static void shot(MatchEventLog log, long tick, int side) {
        log.add(tick, MatchEventType.SHOT, side, MatchEvent.ref(side, 9), -1, 0, 0, 0);
    }

    /** the home side presses high and wins the ball in their half six times; one win in its own half does not count */
    private MatchEventLog pressLog() {
        MatchEventLog log = log();
        for (int i = 0; i < 6; i++) {
            ballWon(log, 100 + i * 50, HOME, 30);
        }
        ballWon(log, 800, HOME, -20);
        ballWon(log, 900, AWAY, 30); // the other side's, in the home half of the pitch (x > 0 is its own)
        return log;
    }

    @Test
    void anEcsMatchCountsTheStepsInPlayAndNothingForANeutralSheet() {
        MatchEventLog log = pressLog();
        match.setEventLog(log.encode());
        assertTrue(StepCounts.of(match, log, true).isEmpty(), "a neutral sheet counts nothing");

        step(match.getHomeSheet(), "closing", "pressHigh");
        Map<String, Integer> counts = StepCounts.of(match, log, true);
        assertEquals(Map.of("closing:pressHigh", 6), counts);
        assertTrue(StepCounts.of(match, log, false).isEmpty());

        step(match.getHomeSheet(), "transition", "counter");
        MatchEventLog counter = log();
        ballWon(counter, 100, HOME, 0);
        shot(counter, 150, HOME); // 5 s later: a counter
        ballWon(counter, 1000, HOME, 0);
        shot(counter, 1500, HOME); // 50 s later: no
        assertEquals(1, StepCounts.of(match, counter, true).get("transition:counter"));
    }

    @Test
    void theSeasonRecordAccumulatesPerStepAndAnInstantMatchAddsTheResultAlone() {
        step(match.getHomeSheet(), "closing", "pressHigh");
        MatchEventLog log = pressLog();
        match.setEventLog(log.encode());
        EngineTestWorld.score(match, 2, 0);
        ShapeRecords.afterMatch(world.game, match);

        long[] r = ShapeRecords.stepOf(world.game, home, "closing:pressHigh");
        assertEquals(1, r[ShapeRecords.W]);
        assertEquals(2, r[ShapeRecords.GF]);
        assertEquals(6, r[ShapeRecords.COUNT]);
        assertEquals(1, r[ShapeRecords.COUNTED]);
        assertEquals(0, ShapeRecords.stepOf(world.game, away, "closing:pressHigh")[ShapeRecords.W]);

        // a second match, played on the instant result (no log): the record moves, the count does not
        Match next = world.leagueMatch(home, away);
        next.setHomeSheet(sheet(home));
        step(next.getHomeSheet(), "closing", "pressHigh");
        next.setAwaySheet(sheet(away));
        EngineTestWorld.score(next, 1, 1);
        ShapeRecords.afterMatch(world.game, next);
        r = ShapeRecords.stepOf(world.game, home, "closing:pressHigh");
        assertEquals(1, r[ShapeRecords.D]);
        assertEquals(3, r[ShapeRecords.GF]);
        assertEquals(6, r[ShapeRecords.COUNT]);
        assertEquals(1, r[ShapeRecords.COUNTED]);
    }

    @Test
    void aStepWithAClearEffectIsNamedInWordsAndStarsAndANeutralSheetIsSilent() {
        MatchEventLog log = pressLog();
        match.setEventLog(log.encode());
        EngineTestWorld.score(match, 1, 0);
        MatchWhy.store(match, home, away);
        for (String code : match.getHomeWhy()) {
            assertFalse(code.startsWith(MatchWhy.STEP + ":"), "neutral sheet: " + code);
        }

        step(match.getHomeSheet(), "closing", "pressHigh");
        MatchWhy.store(match, home, away);
        List<String> why = match.getHomeWhy();
        assertTrue(why.contains(MatchWhy.STEP + ":closing:pressHigh:6"), why.toString());
        String line = MatchWhy.line(why, id -> "Man");
        assertNotNull(line);
        assertTrue(line.contains("the press won the ball back six times"), line);
        assertFalse(line.contains("match_why_"), line);

        // a press that won too little to matter is not named
        MatchEventLog quiet = log();
        ballWon(quiet, 100, HOME, 30);
        match.setEventLog(quiet.encode());
        MatchWhy.store(match, home, away);
        for (String code : match.getHomeWhy()) {
            assertFalse(code.startsWith(MatchWhy.STEP + ":"), code);
        }
    }

    @Test
    void anOldPackWithoutStepsStillLoadsAndKeepsItsRecords() {
        world.game.getShapeRecords().put(String.valueOf(home.getId()),
                "SR1;cs=2-3-5;cb=-;ss=1.0.0.2.0;sb=1.0.0.2.0;h:2-3-5=1.0.0.2.0;b:-=0.1.0.0.2.0");
        ShapeRecords.Record r = ShapeRecords.of(world.game, home);
        assertEquals("2-3-5", r.curShape);
        assertTrue(r.steps.isEmpty());
        assertNull(r.steps.get("closing:pressHigh"));
        assertEquals(0, ShapeRecords.stepOf(world.game, home, "closing:pressHigh")[ShapeRecords.W]);
        // the packed form round-trips with steps in it
        step(match.getHomeSheet(), "closing", "pressHigh");
        EngineTestWorld.score(match, 1, 0);
        ShapeRecords.afterMatch(world.game, match);
        assertEquals(1, ShapeRecords.stepOf(world.game, home, "closing:pressHigh")[ShapeRecords.W]);
        assertFalse(ShapeRecords.of(world.game, home).shapes.isEmpty());
    }
}
