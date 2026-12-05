package com.rndmodgames.futtoboru.match.ecs.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.report.MatchManCounts;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats;
import com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count;
import com.rndmodgames.futtoboru.engine.report.MatchStats.Row;
import com.rndmodgames.futtoboru.engine.report.TallyAccess;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;

/**
 * PASS-WHY: the stats count passes along the ground apart from long balls (lofted kicks to a man and crosses); a
 * clearance is neither. The stored log ({@link StatsDetector}) marks each long ball and gives the same split as the
 * live tally; a log or a saved form from before the split keeps its long balls inside the passes.
 */
class PassWhyCountTests {

    /** Players 0..10 home, 11..21 away; slot = index within the side. */
    private static int[] teams() {
        int[] t = new int[22];
        for (int i = 11; i < 22; i++) {
            t[i] = 1;
        }
        return t;
    }

    private static int[] slots() {
        int[] s = new int[22];
        for (int i = 0; i < 22; i++) {
            s[i] = i % 11;
        }
        return s;
    }

    private static ActionRecord act(long tick, int actor, ActionIntent intent, double targetZ) {
        ActionRecord r = new ActionRecord();
        r.tick = tick;
        r.actor = actor;
        r.team = actor < 11 ? 0 : 1;
        r.intent = intent;
        r.outcome = ActionRecord.KICKED;
        r.targetZ = targetZ;
        return r;
    }

    private static ActionRecord touch(long tick, int actor) {
        return act(tick, actor, ActionIntent.DRIBBLE_TOUCH, 0);
    }

    /** a script: home ground pass found, home lofted pass found, home lofted pass cut out, away cross out of play,
     *  away ground pass cut out, home clearance (no pass), away long ball kicked again at once (no pass) */
    private static List<ActionRecord> script() {
        return List.of(act(10, 2, ActionIntent.PASS, 0), touch(40, 3), // ground, found
                act(50, 3, ActionIntent.PASS, 1.0), touch(90, 7), // lofted, found
                act(100, 7, ActionIntent.PASS, 1.0), touch(140, 14), // lofted, cut out by away
                act(150, 14, ActionIntent.CROSS, 1.7)); // then out of play (law at 180)
    }

    private static List<ActionRecord> script2() {
        return List.of(act(200, 15, ActionIntent.PASS, 0), touch(230, 4), // away ground pass, cut out
                act(240, 4, ActionIntent.CLEAR, 0), touch(280, 16), // a clearance: no pass
                act(290, 16, ActionIntent.PASS, 1.0), act(292, 16, ActionIntent.PASS, 0), touch(320, 17));
        // the away lofted kick met again at once never left him: his ground pass is what he did, found
    }

    private static LawRecord out(long tick) {
        LawRecord r = new LawRecord();
        r.tick = tick;
        r.type = LawRecord.OUT_OF_PLAY;
        r.restartType = RestartType.GOAL_KICK.ordinal();
        r.restartTeam = 0;
        return r;
    }

    @Test
    void longBallsAreLoftedKicksAndCrosses() {
        assertTrue(StatsDetector.isLongBall(act(0, 1, ActionIntent.CROSS, 1.7)));
        assertTrue(StatsDetector.isLongBall(act(0, 1, ActionIntent.PASS, 1.0)));
        assertFalse(StatsDetector.isLongBall(act(0, 1, ActionIntent.PASS, 0)));
        assertFalse(StatsDetector.isLongBall(act(0, 1, ActionIntent.CLEAR, 0)));
    }

    @Test
    void theStoredLogSplitsPassesFromLongBalls() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        StatsDetector d = new StatsDetector(teams(), slots(), log);
        for (ActionRecord r : script()) {
            d.action(r, r.tick);
        }
        d.law(out(180), 180);
        for (ActionRecord r : script2()) {
            d.action(r, r.tick);
        }
        int longs = 0;
        for (MatchEvent e : log.of(MatchEventType.PASS)) {
            longs += e.passLong() ? 1 : 0;
        }
        assertEquals(3, longs, "two lofted kicks and the cross; the kick met again is no pass");
        MatchStats s = MatchStats.fromEvents(log, null);
        assertEquals(1, s.value(Row.PASSES, true));
        assertEquals(1, s.value(Row.PASSES_FOUND, true));
        assertEquals(100, s.value(Row.PASS_PERCENT, true));
        assertEquals(2, s.value(Row.LONG_BALLS, true));
        assertEquals(1, s.value(Row.LONG_FOUND, true));
        assertEquals(2, s.value(Row.PASSES, false));
        assertEquals(1, s.value(Row.PASSES_FOUND, false));
        assertEquals(1, s.value(Row.LONG_BALLS, false));
        assertEquals(0, s.value(Row.LONG_FOUND, false));
        assertTrue(s.shown(Row.LONG_BALLS));

        // a match nobody watched equals a watched one, row by row
        MatchStats.Tally t = TallyAccess.tally(teams());
        for (ActionRecord r : script()) {
            TallyAccess.action(t, r);
        }
        TallyAccess.law(t, out(180));
        for (ActionRecord r : script2()) {
            TallyAccess.action(t, r);
        }
        MatchStats live = MatchStats.fromEvents(new MatchEventLog(30, 45, -1, 0), t);
        for (Row row : new Row[] { Row.PASSES, Row.PASSES_FOUND, Row.PASS_PERCENT, Row.LONG_BALLS, Row.LONG_FOUND }) {
            assertEquals(live.value(row, true), s.value(row, true), row + " home");
            assertEquals(live.value(row, false), s.value(row, false), row + " away");
        }
        assertEquals(live.encode(), MatchStats.decode(live.encode()).encode(), "T3 round trip");
    }

    /** the log of {@link #script()} and {@link #script2()} as the stored log keeps it */
    private static MatchEventLog scriptedLog() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        StatsDetector d = new StatsDetector(teams(), slots(), log);
        for (ActionRecord r : script()) {
            d.action(r, r.tick);
        }
        d.law(out(180), 180);
        for (ActionRecord r : script2()) {
            d.action(r, r.tick);
        }
        return log;
    }

    /** the men's counts (from the log and from the stored per-man counts) add up to the team rows, side by side */
    private static void assertMenAddUp(MatchEventLog log) {
        MatchStats team = MatchStats.fromEvents(log, null);
        PlayerMatchStats[] all = { PlayerMatchStats.fromEvents(log),
                PlayerMatchStats.fromCounts(MatchManCounts.decode(MatchManCounts.fromLog(log).encode())) };
        for (PlayerMatchStats men : all) {
            for (boolean home : new boolean[] { true, false }) {
                String side = home ? "home" : "away";
                assertEquals(team.value(Row.PASSES, home), men.total(home, Count.PASSES), "passes " + side);
                assertEquals(team.value(Row.PASSES_FOUND, home), men.total(home, Count.PASSES_FOUND), "found " + side);
                if (team.shown(Row.LONG_BALLS)) {
                    assertEquals(team.value(Row.LONG_BALLS, home), men.total(home, Count.LONG_BALLS), "long " + side);
                    assertEquals(team.value(Row.LONG_FOUND, home), men.total(home, Count.LONG_FOUND),
                            "long found " + side);
                }
            }
            assertEquals(team.shown(Row.LONG_BALLS), men.shown().contains(Count.LONG_BALLS), "long balls shown alike");
        }
    }

    @Test
    void theMensPassesAddUpToTheTeamRows() {
        MatchEventLog log = scriptedLog();
        assertMenAddUp(log);
        PlayerMatchStats men = PlayerMatchStats.fromEvents(log);
        assertEquals(1, men.count(true, 2, Count.PASSES), "the home ground pass");
        assertEquals(1, men.count(true, 3, Count.LONG_BALLS));
        assertEquals(1, men.count(true, 3, Count.LONG_FOUND));
        assertEquals(1, men.count(false, 3, Count.LONG_BALLS), "the away cross");
        assertEquals(Count.LONG_FOUND, PlayerMatchStats.foundOf(Count.LONG_BALLS));
        assertEquals(Count.PASSES_FOUND, PlayerMatchStats.foundOf(Count.PASSES));
    }

    @Test
    void aLogFromBeforeTheSplitKeepsItsLongBallsInThePasses() {
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        log.add(10, MatchEventType.PASS, 0, MatchEvent.ref(0, 2), MatchEvent.ref(0, 3), 0, 0, MatchEvent.PASS_FOUND);
        log.add(50, MatchEventType.PASS, 0, MatchEvent.ref(0, 3), -1, 0, 0, 0);
        MatchStats s = MatchStats.fromEvents(log, null);
        assertEquals(2, s.value(Row.PASSES, true));
        assertEquals(MatchStats.UNKNOWN, s.value(Row.LONG_BALLS, true));
        assertFalse(s.shown(Row.LONG_BALLS));
        assertFalse(s.unknownRows(1888).contains(Row.LONG_BALLS), "not listed as uncounted");
        assertMenAddUp(log); // the men keep the combined figure too
        assertEquals(2, PlayerMatchStats.fromEvents(log).total(true, Count.PASSES));

        MatchStats t2 = MatchStats.decode("T2:55,2,9,5,4,3,2,1,2,3,0,120,80,67,6,4,45,1,6,3,2,2,3,2,1,3,1,100,60,60,5,3");
        assertEquals(120, t2.value(Row.PASSES, true));
        assertFalse(t2.shown(Row.LONG_FOUND));
        assertTrue(t2.unknownRows(1888).isEmpty(), "a T2 match has every row it shows counted");
    }
}
