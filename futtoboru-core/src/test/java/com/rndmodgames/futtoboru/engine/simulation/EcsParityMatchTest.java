package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchEvents;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ECS-PARITY: a league match really played by the ECS engine and written by {@code MatchSimulator.apply}: its stored
 * stats, its report's facts and its ticker read the match's own event log (counts, scorers, minutes, kicks, corners).
 */
@Tag("slow")
class EcsParityMatchTest extends BaseTest {

    private static int count(MatchEventLog log, MatchEventType type, Team side) {
        int n = 0;
        for (MatchEvent e : log.of(type)) {
            boolean appeal = type == MatchEventType.FOUL || type == MatchEventType.OFFSIDE_APPEAL;
            if (e.side() == side && (!appeal || e.given())) {
                n++;
            }
        }
        return n;
    }

    @Test
    void anEcsMatchIsReadFromItsOwnEvents() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        Match match = world.leagueMatch(world.club(0), world.club(1));
        MatchSimulator.Prepared prepared = sim.prepare(match);
        sim.apply(prepared, sim.compute(prepared));
        MatchEventLog log = MatchEvents.of(match);
        assertNotNull(log, "the ECS match keeps its events");

        MatchStats s = MatchStats.of(match);
        assertFalse(s.goalsOnly());
        for (Team t : Team.values()) {
            boolean h = t == Team.HOME;
            assertEquals(count(log, MatchEventType.GOAL, t), s.value(MatchStats.Row.GOALS, h), t + " goals");
            assertEquals(count(log, MatchEventType.SHOT, t), s.value(MatchStats.Row.SHOTS, h), t + " shots");
            assertEquals(count(log, MatchEventType.SAVE, t), s.value(MatchStats.Row.SAVES, h), t + " saves");
            assertEquals(count(log, MatchEventType.CORNER, t), s.value(MatchStats.Row.CORNERS, h), t + " corners");
            assertEquals(count(log, MatchEventType.FOUL, t), s.value(MatchStats.Row.FOULS, h), t + " fouls");
            assertEquals(count(log, MatchEventType.INJURY, t), s.value(MatchStats.Row.INJURIES, h), t + " hurt");
            assertEquals(count(log, MatchEventType.OFFSIDE_APPEAL, t.other()), s.value(MatchStats.Row.OFFSIDES, h),
                    t + " offsides");
        }
        assertEquals(match.getHomeGoals().intValue(), s.value(MatchStats.Row.GOALS, true));
        assertEquals(match.getAwayGoals().intValue(), s.value(MatchStats.Row.GOALS, false));

        // the report: the goals at the engine's minutes, each scorer the man of the GOAL event
        MatchFacts f = MatchFacts.of(world.game, match);
        List<MatchEvent> goals = log.of(MatchEventType.GOAL);
        assertEquals(goals.size(), f.goals().size());
        assertTrue(f.minutesKnown());
        for (int i = 0; i < goals.size(); i++) {
            assertEquals(goals.get(i).minute(), f.goals().get(i).minute(), "goal " + i);
            assertEquals(goals.get(i).side() == Team.HOME, f.goals().get(i).home(), "goal " + i);
        }
        assertEquals(count(log, MatchEventType.SHOT, Team.HOME), f.play().homeShots());
        assertEquals(count(log, MatchEventType.SAVE, Team.AWAY), f.play().awaySaves());
        assertEquals(log.of(MatchEventType.PENALTY).size(), PenaltyKicks.decode(match.getPenalties()).size());

        // the ticker: a line for every corner and every shot, each at an event's minute
        MatchVoices.Input in = MatchVoices.inputOf(world.game, match, null);
        Set<Integer> minutes = new HashSet<>();
        for (MatchEvent e : log.events()) {
            minutes.add(e.minute());
        }
        List<MatchVoices.Line> play = new ArrayList<>(in.play());
        assertTrue(play.size() >= log.count(MatchEventType.SHOT) + log.count(MatchEventType.CORNER),
                play.size() + " lines for " + log.count(MatchEventType.SHOT) + " shots");
        for (MatchVoices.Line l : play) {
            assertTrue(minutes.contains(l.minute()), l.toString());
        }
        assertTrue(MatchVoices.lines(in).containsAll(play));
    }
}
