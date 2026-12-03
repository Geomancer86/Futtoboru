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
            // ECS-INJ: the stats count the men hurt in play, each once: the list's in-play records
            List<com.rndmodgames.futtoboru.data.MatchInjury> hurt = h ? match.getHomeInjuries()
                    : match.getAwayInjuries();
            assertEquals(hurt.stream().filter(com.rndmodgames.futtoboru.data.MatchInjury::isInPlay).count(),
                    s.value(MatchStats.Row.INJURIES, h), t + " hurt");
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

    /**
     * ECS-INJ / ECS-INJ2: the stored list of men hurt (days out, letters, the result screen) is the engine's INJURY
     * events alone, each man once, and the players' days out follow it; the same every time.
     */
    @Test
    void anEcsMatchsInjuredListIsItsInjuryEvents() {
        for (long seed = 1; seed <= 6; seed++) {
            EngineTestWorld world = new EngineTestWorld(application, 2);
            MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(seed),
                    new EcsMatchEngineAdapter());
            Match match = world.leagueMatch(world.club(0), world.club(1));
            MatchSimulator.Prepared prepared = sim.prepare(match);
            List<com.rndmodgames.futtoboru.data.MatchInjury> rolledHome = new ArrayList<>(match.getHomeInjuries());
            MatchOutcome first = sim.compute(prepared);
            MatchOutcome again = sim.compute(prepared);
            sim.apply(prepared, first);
            MatchEventLog log = MatchEvents.of(match);
            for (Team t : Team.values()) {
                List<com.rndmodgames.futtoboru.data.MatchInjury> list = t == Team.HOME ? match.getHomeInjuries()
                        : match.getAwayInjuries();
                List<Long> ids = new ArrayList<>();
                Set<Long> inPlay = new HashSet<>();
                for (com.rndmodgames.futtoboru.data.MatchInjury i : list) {
                    assertFalse(i.getPersonId() != null && ids.contains(i.getPersonId()),
                            "counted twice: " + i.getPersonId()); // null: a stand-in, unnamed
                    ids.add(i.getPersonId());
                    if (i.isInPlay()) {
                        inPlay.add(i.getPersonId());
                        com.rndmodgames.futtoboru.engine.injuries.InjuryRules.Rule r = com.rndmodgames.futtoboru.engine.injuries.InjuryRules
                                .current().get(i.getKindEnum());
                        assertTrue(i.getDaysOut() >= r.minDays && i.getDaysOut() <= r.maxDays, "days by severity");
                    }
                }
                Set<Long> eventMen = new HashSet<>();
                for (MatchEvent e : log.of(MatchEventType.INJURY)) {
                    if (e.side() == t) {
                        Long id = MatchEvents.personId(world.game, match, e.actor());
                        if (id != null) {
                            eventMen.add(id);
                        }
                    }
                }
                assertTrue(ids.containsAll(eventMen), t + " every man the engine hurt is on the list");
                Set<Integer> refs = new HashSet<>();
                log.of(MatchEventType.INJURY).stream().filter(e -> e.side() == t).forEach(e -> refs.add(e.actor()));
                assertEquals(refs.size(), list.stream().filter(com.rndmodgames.futtoboru.data.MatchInjury::isInPlay)
                        .count(), t + " one in-play record per man the engine hurt, stand-ins too");
            }
            // ECS-INJ2: the pre-match roll is not played: none of its records is listed, the stats count the list
            for (com.rndmodgames.futtoboru.data.MatchInjury r : rolledHome) {
                assertTrue(match.getHomeInjuries().stream().noneMatch(i -> i == r || !i.isInPlay()),
                        "a rolled man is not on the list: " + r.getPersonId());
            }
            MatchStats stats = MatchStats.of(match);
            assertEquals(match.getHomeInjuries().size(), stats.value(MatchStats.Row.INJURIES, true));
            assertEquals(match.getAwayInjuries().size(), stats.value(MatchStats.Row.INJURIES, false));
            assertEquals(first.homeInjuries().size(), again.homeInjuries().size());
            for (int k = 0; k < first.homeInjuries().size(); k++) {
                assertEquals(first.homeInjuries().get(k).getPersonId(), again.homeInjuries().get(k).getPersonId());
                assertEquals(first.homeInjuries().get(k).getDaysOut(), again.homeInjuries().get(k).getDaysOut());
            }
        }
    }
}
