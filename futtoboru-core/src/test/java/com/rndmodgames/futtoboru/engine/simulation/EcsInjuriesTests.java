package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ECS-INJ / ECS-INJ2: an ECS match's men hurt come only from the engine's INJURY events (once each, days by severity,
 * drawn the same every time; the pre-match roll is not played), never a man twice; the stored stats count the list.
 */
class EcsInjuriesTests extends BaseTest {

    private static final int MIN = 30 * 60;
    private static final InjuryRules RULES = InjuryRules.DEFAULTS;
    /** Home slots 0..10 are men 100..110, slot 4 is a stand-in. */
    private static final List<Long> HOME = Arrays.asList(100L, 101L, 102L, 103L, null, 105L, 106L, 107L, 108L, 109L,
            110L);
    private static final List<Long> AWAY = Arrays.asList(200L, 201L, 202L, 203L, 204L, 205L, 206L, 207L, 208L, 209L,
            210L);

    private static MatchEventLog log() {
        MatchEventLog log = new MatchEventLog(30, 45, Surface.DRY.ordinal(), 0);
        int h = Team.HOME.ordinal();
        int a = Team.AWAY.ordinal();
        log.add(0, MatchEventType.KICK_OFF, h, -1, -1, 0, 0, 1);
        log.add(10 * MIN, MatchEventType.INJURY, h, MatchEvent.ref(h, 7), MatchEvent.ref(a, 3), 0, 0,
                MatchEvent.KNOCK);
        log.add(20 * MIN, MatchEventType.INJURY, a, MatchEvent.ref(a, 3), MatchEvent.ref(h, 7), 0, 0,
                MatchEvent.PASSENGER);
        log.add(30 * MIN, MatchEventType.INJURY, h, MatchEvent.ref(h, 4), -1, 0, 0, MatchEvent.CARRIED_OFF); // stand-in
        log.add(50 * MIN, MatchEventType.INJURY, h, MatchEvent.ref(h, 7), -1, 0, 0, MatchEvent.CARRIED_OFF);
        log.add(60 * MIN, MatchEventType.INJURY, h, MatchEvent.ref(h, 9), -1, 0, 0, MatchEvent.PASSENGER);
        log.add(70 * MIN, MatchEventType.INJURY, h, MatchEvent.ref(h, 9), -1, 0, 0, MatchEvent.KNOCK);
        return log;
    }

    private static Set<Long> eventMen(MatchEventLog log, Team side, List<Long> ids) {
        Set<Long> out = new HashSet<>();
        for (MatchEvent e : log.of(MatchEventType.INJURY)) {
            if (e.side() == side) {
                out.add(ids.get(MatchEvent.refSlot(e.actor()))); // null: the stand-in
            }
        }
        return out;
    }

    private static Set<Long> men(List<MatchInjury> list) {
        Set<Long> out = new HashSet<>();
        for (MatchInjury i : list) {
            assertTrue(out.add(i.getPersonId()), "man " + i.getPersonId() + " counted twice");
        }
        return out;
    }

    @Test
    void theInjuredListIsTheEnginesInjuryEventsOnceEachAtTheirWorst() {
        MatchEventLog log = log();
        List<MatchInjury> home = EcsInjuries.of(log, Team.HOME, HOME, RULES, RandomSource.seeded(9));
        List<MatchInjury> away = EcsInjuries.of(log, Team.AWAY, AWAY, RULES, RandomSource.seeded(9));

        assertEquals(eventMen(log, Team.HOME, HOME), men(home));
        assertEquals(eventMen(log, Team.AWAY, AWAY), men(away));
        assertEquals(Arrays.asList(107L, null, 109L), home.stream().map(MatchInjury::getPersonId).toList(),
                "in the order first hurt; the stand-in unnamed");

        MatchInjury m107 = home.get(0);
        assertEquals(InjuryKind.CARRIED_OFF, m107.getKindEnum(), "a knock then carried off: out as carried off");
        assertEquals(log.get(4).minute(), m107.getMinute().intValue(), "the minute of his worst");
        assertTrue(m107.isInPlay());
        assertNull(m107.getReturnedMinute());
        MatchInjury m109 = home.get(2);
        assertEquals(InjuryKind.PASSENGER, m109.getKindEnum(), "a later knock does not lessen a passenger");
        assertEquals(log.get(5).minute(), m109.getMinute().intValue());
        assertEquals(InjuryKind.PASSENGER, away.get(0).getKindEnum());
    }

    @Test
    void daysOutFollowTheSeverityAndAreDrawnTheSameEveryTime() {
        InjuryRules narrow = InjuryRules.of(new InjuryRules.Rule(InjuryKind.KNOCK, 0.03, 0, 0, 0, 1),
                new InjuryRules.Rule(InjuryKind.PASSENGER, 0.008, 10, 10, 0, 0.4),
                new InjuryRules.Rule(InjuryKind.CARRIED_OFF, 0.006, 40, 40, 0.3, 0.4));
        MatchEventLog log = log();
        List<MatchInjury> home = EcsInjuries.of(log, Team.HOME, HOME, narrow, RandomSource.seeded(1));
        assertEquals(40, home.get(0).getDaysOut().intValue(), "carried off: the carried-off days");
        assertEquals(10, home.get(2).getDaysOut().intValue(), "passenger: the passenger days");

        for (long seed = 0; seed < 50; seed++) {
            for (MatchInjury i : EcsInjuries.of(log, Team.HOME, HOME, RULES, RandomSource.seeded(seed))) {
                InjuryRules.Rule r = RULES.get(i.getKindEnum());
                assertTrue(i.getDaysOut() >= r.minDays && i.getDaysOut() <= r.maxDays, i.getDaysOut() + " days");
            }
        }
        List<Integer> a = days(EcsInjuries.of(log, Team.HOME, HOME, RULES, RandomSource.seeded(5)));
        List<Integer> b = days(EcsInjuries.of(log, Team.HOME, HOME, RULES, RandomSource.seeded(5)));
        assertEquals(a, b, "one stream per match: the same days");
    }

    private static List<Integer> days(List<MatchInjury> list) {
        List<Integer> out = new ArrayList<>();
        list.forEach(i -> out.add(i.getDaysOut()));
        return out;
    }

    @Test
    void everyManOnTheListWasHurtInPlay() {
        for (MatchInjury i : EcsInjuries.of(log(), Team.HOME, HOME, RULES, RandomSource.seeded(3))) {
            assertTrue(i.isInPlay(), i.getPersonId() + " in play");
            assertTrue(i.copy().isInPlay());
        }
        assertEquals("[107:carried-off, null:carried-off, 109:passenger]",
                EcsInjuries.describe(EcsInjuries.of(log(), Team.HOME, HOME, RULES, RandomSource.seeded(3))));
    }

    @Test
    void theStatsCountTheMenHurtInPlayEachOnceAsTheListHasThem() {
        MatchEventLog log = log();
        MatchStats s = MatchStats.fromEvents(log, null);
        List<MatchInjury> home = EcsInjuries.of(log, Team.HOME, HOME, RULES, RandomSource.seeded(2));
        List<MatchInjury> away = EcsInjuries.of(log, Team.AWAY, AWAY, RULES, RandomSource.seeded(2));
        assertEquals(3, s.value(MatchStats.Row.INJURIES, true), "five events, three men (one a stand-in)");
        assertEquals(home.size(), s.value(MatchStats.Row.INJURIES, true));
        assertEquals(away.size(), s.value(MatchStats.Row.INJURIES, false));
    }

    /**
     * ECS-INJ2 (FUT-03): real league matches played by the ECS engine. The pre-match roll is neither played nor
     * listed: every stored record is an in-play one and the stored stats count exactly the list, on every seed.
     */
    @Test
    @Tag("slow")
    void anEcsMatchListsOnlyItsInPlayMenAndTheStatsCountTheList() {
        int hurt = 0;
        for (long seed : new long[] { 5, 6, 9, 33 }) {
            EngineTestWorld world = new EngineTestWorld(application, 2);
            MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(seed),
                    new EcsMatchEngineAdapter());
            Match match = world.leagueMatch(world.club(0), world.club(1));
            MatchSimulator.Prepared prepared = sim.prepare(match);
            sim.apply(prepared, sim.compute(prepared));
            MatchStats stats = MatchStats.of(match);
            for (boolean home : new boolean[] { true, false }) {
                List<MatchInjury> list = home ? match.getHomeInjuries() : match.getAwayInjuries();
                for (MatchInjury i : list) {
                    assertTrue(i.isInPlay(), "seed " + seed + ": no rolled man on an ECS match: " + i.getPersonId());
                }
                assertEquals(list.size(), stats.value(MatchStats.Row.INJURIES, home),
                        "seed " + seed + (home ? " home" : " away") + ": the stats count the list");
                hurt += list.size();
            }
        }
        assertTrue(hurt > 0, "the engine hurt someone on these seeds");
    }

    /**
     * ECS-INJ2: a man carried in hurt from an earlier match is still kept out (the availability rules), whatever the
     * engine; the ECS side never has him on its sheet.
     */
    @Test
    @Tag("slow")
    void aManCarriedInHurtIsStillOutOfAnEcsMatch() {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club home = world.club(0);
        Player hurt = home.getPlayers().get(0);
        hurt.setInjury(new PlayerInjury(InjuryKind.CARRIED_OFF, world.game.getGameDate().minusDays(2), 20, null));
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(5), new EcsMatchEngineAdapter());
        Match match = world.leagueMatch(home, world.club(1));
        MatchSimulator.Prepared prepared = sim.prepare(match);
        assertFalse(match.getHomeSheet().isSelected(hurt.getId()), "out injured: not on the frozen sheet");
        assertFalse(EcsMatchEngineAdapter.Eleven.of(match.getHomeSheet(), home, prepared.fixture()).personIds
                .contains(hurt.getPerson().getId()), "not among the ECS side's men");
        sim.apply(prepared, sim.compute(prepared));
        assertTrue(match.getHomeInjuries().stream().noneMatch(i -> hurt.getPerson().getId().equals(i.getPersonId())),
                "not hurt again in a match he did not play");
    }
}
