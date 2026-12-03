package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ECS-INJ: an ECS match's men hurt come from the engine's INJURY events (once each, days by severity, drawn the same
 * every time) plus the rolled men it played weakened, never a man twice; the stored stats count the same men.
 */
class EcsInjuriesTests {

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
        EcsInjuries.Split home = EcsInjuries.of(log, Team.HOME, HOME, List.of(), RULES, RandomSource.seeded(9));
        EcsInjuries.Split away = EcsInjuries.of(log, Team.AWAY, AWAY, null, RULES, RandomSource.seeded(9));

        assertEquals(eventMen(log, Team.HOME, HOME), men(home.merged()));
        assertEquals(eventMen(log, Team.AWAY, AWAY), men(away.merged()));
        assertEquals(Arrays.asList(107L, null, 109L),
                home.merged().stream().map(MatchInjury::getPersonId).toList(),
                "in the order first hurt; the stand-in unnamed");

        MatchInjury m107 = home.merged().get(0);
        assertEquals(InjuryKind.CARRIED_OFF, m107.getKindEnum(), "a knock then carried off: out as carried off");
        assertEquals(log.get(4).minute(), m107.getMinute().intValue(), "the minute of his worst");
        assertTrue(m107.isInPlay());
        assertNull(m107.getReturnedMinute());
        MatchInjury m109 = home.merged().get(2);
        assertEquals(InjuryKind.PASSENGER, m109.getKindEnum(), "a later knock does not lessen a passenger");
        assertEquals(log.get(5).minute(), m109.getMinute().intValue());
        assertEquals(InjuryKind.PASSENGER, away.merged().get(0).getKindEnum());
    }

    @Test
    void daysOutFollowTheSeverityAndAreDrawnTheSameEveryTime() {
        InjuryRules narrow = InjuryRules.of(new InjuryRules.Rule(InjuryKind.KNOCK, 0.03, 0, 0, 0, 1),
                new InjuryRules.Rule(InjuryKind.PASSENGER, 0.008, 10, 10, 0, 0.4),
                new InjuryRules.Rule(InjuryKind.CARRIED_OFF, 0.006, 40, 40, 0.3, 0.4));
        MatchEventLog log = log();
        EcsInjuries.Split home = EcsInjuries.of(log, Team.HOME, HOME, List.of(), narrow, RandomSource.seeded(1));
        assertEquals(40, home.merged().get(0).getDaysOut().intValue(), "carried off: the carried-off days");
        assertEquals(10, home.merged().get(2).getDaysOut().intValue(), "passenger: the passenger days");

        for (long seed = 0; seed < 50; seed++) {
            for (MatchInjury i : EcsInjuries.of(log, Team.HOME, HOME, List.of(), RULES, RandomSource.seeded(seed))
                    .merged()) {
                InjuryRules.Rule r = RULES.get(i.getKindEnum());
                assertTrue(i.getDaysOut() >= r.minDays && i.getDaysOut() <= r.maxDays, i.getDaysOut() + " days");
            }
        }
        List<Integer> a = days(EcsInjuries.of(log, Team.HOME, HOME, List.of(), RULES, RandomSource.seeded(5)));
        List<Integer> b = days(EcsInjuries.of(log, Team.HOME, HOME, List.of(), RULES, RandomSource.seeded(5)));
        assertEquals(a, b, "one stream per match: the same days");
    }

    private static List<Integer> days(EcsInjuries.Split s) {
        List<Integer> out = new ArrayList<>();
        s.merged().forEach(i -> out.add(i.getDaysOut()));
        return out;
    }

    @Test
    void rolledMenPlayedWeakenedStayOnceAndARolledKnockIsDropped() {
        MatchInjury passenger = new MatchInjury(103L, InjuryKind.PASSENGER, 30, null, 12); // weakened, not in play
        MatchInjury knock = new MatchInjury(105L, InjuryKind.KNOCK, 40, null, 2); // costs the engine nothing
        MatchInjury both = new MatchInjury(109L, InjuryKind.CARRIED_OFF, 20, null, 30); // in play as a passenger too
        List<MatchInjury> rolled = List.of(passenger, knock, both);
        EcsInjuries.Split home = EcsInjuries.of(log(), Team.HOME, HOME, rolled, RULES, RandomSource.seeded(3));

        assertEquals(Set.of(103L, 109L), men(home.preMatch()));
        assertEquals(new HashSet<>(Arrays.asList(107L, null, 109L)), men(home.inPlay()));
        assertEquals(new HashSet<>(Arrays.asList(103L, 107L, null, 109L)), men(home.merged()));
        MatchInjury m109 = home.merged().stream().filter(i -> Long.valueOf(109L).equals(i.getPersonId())).findFirst()
                .orElseThrow();
        assertEquals(InjuryKind.CARRIED_OFF, m109.getKindEnum(), "the worse of the two");
        assertFalse(m109.isInPlay());
        assertEquals(30, m109.getDaysOut().intValue());
        assertTrue(home.describe().contains("final"));
        assertEquals(12, passenger.getDaysOut().intValue(), "the roll itself is not written on");
    }

    @Test
    void aManHurtInPlayIsNeverAnEngineInputAgain() {
        MatchInjury inPlay = new MatchInjury(107L, InjuryKind.CARRIED_OFF, 50, null, 30);
        inPlay.setInPlay(Boolean.TRUE);
        MatchInjury rolled = new MatchInjury(103L, InjuryKind.PASSENGER, 30, null, 12);
        assertNull(EcsMatchEngineAdapter.injuryOf(List.of(inPlay, rolled), 107L));
        assertSame(rolled, EcsMatchEngineAdapter.injuryOf(List.of(inPlay, rolled), 103L));
        assertTrue(inPlay.copy().isInPlay());
        assertFalse(rolled.copy().isInPlay());
    }

    @Test
    void theStatsCountTheMenHurtInPlayEachOnceAsTheListHasThem() {
        MatchEventLog log = log();
        MatchStats s = MatchStats.fromEvents(log, null);
        EcsInjuries.Split home = EcsInjuries.of(log, Team.HOME, HOME, List.of(), RULES, RandomSource.seeded(2));
        EcsInjuries.Split away = EcsInjuries.of(log, Team.AWAY, AWAY, List.of(), RULES, RandomSource.seeded(2));
        assertEquals(3, s.value(MatchStats.Row.INJURIES, true), "five events, three men (one a stand-in)");
        assertEquals(home.inPlay().size(), s.value(MatchStats.Row.INJURIES, true));
        assertEquals(away.inPlay().size(), s.value(MatchStats.Row.INJURIES, false));
    }
}
