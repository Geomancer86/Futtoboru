package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.TieResolver;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.EraSchedule;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * INST-PAR (Council FUT-05): the instant result and the ECS engine obey the same laws in every 1965 competition. Both
 * read one resolver ({@code EraRules.matchAt}): substitutes (count, reason), the whole parameter set and the era
 * events (RUL-01's rows included) are equal; a drawn cup tie is settled after the match from its record alone
 * (replay, extra time, aggregate), whichever engine played; and both engines save the same stats line.
 */
class InstantEcsRulesParityTest {

    /** A representative match day of each 1965 competition, with its home country. */
    private record Case(String competition, String country, LocalDate day) {
    }

    private static final List<Case> CASES = List.of(
            new Case("football-league", "england", LocalDate.of(1965, 9, 4)),
            new Case("football-league-second", "england", LocalDate.of(1965, 9, 4)),
            new Case("football-league-cup", "england", LocalDate.of(1965, 10, 13)),
            new Case("fa-cup", "england", LocalDate.of(1966, 1, 22)),
            new Case("fa-cup", "england", LocalDate.of(1966, 11, 26)), // fa-1966-cup-substitute
            new Case("football-league", "england", LocalDate.of(1967, 9, 2)), // any reason from 1967-68
            new Case("scottish-league", "scotland", LocalDate.of(1965, 9, 4)),
            new Case("scottish-cup", "scotland", LocalDate.of(1966, 2, 5)),
            new Case("scottish-league-cup", "scotland", LocalDate.of(1965, 8, 14)),
            new Case("argentine-primera-division", "argentina", LocalDate.of(1965, 6, 6)),
            new Case("european-cup", "england", LocalDate.of(1965, 9, 22)), // CONT-12: none in a UEFA tie
            new Case(null, "england", LocalDate.of(1965, 9, 4))); // a friendly

    private static Club club(long id, String country) {
        Club club = MatchEngineContractTests.club(id, id * 100, 12);
        Country c = new Country();
        c.setDataId(country);
        club.setCountry(c);
        return club;
    }

    private static MatchFixture fixture(Case c) {
        MatchWeather dry = new MatchWeather(Surface.DRY, 0.0);
        MatchFixture sheets = MatchEngineContractTests.fixture(dry);
        return new MatchFixture("inst-par", club(1, c.country()), club(2, c.country()), c.day().atTime(15, 0), dry,
                false, sheets.homeSheet(), sheets.awaySheet(), List.of(), List.of(), null, null, c.competition());
    }

    /** The rules the ECS engine plays a fixture by (its scoped read, as {@code engineFor} builds them). */
    private static EraProfile.Resolved ecsRead(Case c) {
        return EcsMatchEngineAdapter.scopedEra(c.day(), c.competition(), c.country());
    }

    @Test
    void bothEnginesReadTheSameSubstituteRuleInEvery1965Competition() {
        for (Case c : CASES) {
            InstantSubstitutes.Rule instant = InstantSubstitutes.rule(fixture(c));
            RulesProfile ecs = RulesProfile.fromEra(ecsRead(c), c.day().getYear());
            String at = c.competition() + " " + c.day();
            assertEquals(instant.reason(), ecs.substituteReason(), at);
            assertEquals(instant.max(), ecs.maxSubstitutes(), at);
            assertEquals(instant.allows(), ecs.substitutesAllowed(), at);
            // the one resolver: every parameter and every event applied are the same
            EraProfile.Resolved shared = EraRules.matchAt(c.day(), c.competition(), c.country());
            assertEquals(shared.asMap(), ecsRead(c).asMap(), at);
            assertEquals(shared.appliedEvents(), ecsRead(c).appliedEvents(), at);
        }
        // spot checks the cases stand for
        assertTrue(InstantSubstitutes.rule(fixture(CASES.get(0))).allows(), "League 1965-66: one for an injury");
        assertFalse(InstantSubstitutes.rule(fixture(CASES.get(10))).allows(), "European Cup 1965-66: none");
        assertFalse(InstantSubstitutes.rule(fixture(CASES.get(11))).allows(), "a friendly: the era default");
    }

    /**
     * INST-PAR fix: the ECS engine read the shipped era profile on its own, so a career's schedule (Living History
     * holding the League's 1965 substitute rule back) reached the instant result only. Now both read the game's.
     */
    @Test
    void aCareersEraScheduleReachesBothEngines() {
        Case league = CASES.get(0);
        assertTrue(InstantSubstitutes.rule(fixture(league)).allows());
        SaveGame g = new SaveGame();
        Map<String, String> schedule = new HashMap<>();
        schedule.put("league-1965-one-substitute-injury", EraSchedule.PENDING);
        g.setEraSchedule(schedule);
        EraRules.useGame(g);
        try {
            assertFalse(InstantSubstitutes.rule(fixture(league)).allows(), "held back in this career");
            RulesProfile ecs = RulesProfile.fromEra(ecsRead(league), 1965);
            assertFalse(ecs.substitutesAllowed(), "the ECS engine follows the career's schedule too");
            assertEquals(InstantSubstitutes.rule(fixture(league)).max(), ecs.maxSubstitutes());
        } finally {
            EraRules.useGame(null);
        }
    }

    /** A match of a tie as an engine records it: the ECS engine leaves its events and version, the instant none. */
    private static Match played(long id, long home, long away, int hg, int ag, boolean ecs) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        if (ecs) {
            m.setEventLog("ecs-events");
            m.setEngineVersion("ecs");
        }
        return m;
    }

    private static TieResolver.Decision settle(TieRules rules, boolean ecs, int[]... scores) {
        List<TieResolver.Played> legs = new java.util.ArrayList<>();
        for (int i = 0; i < scores.length; i++) {
            boolean aHome = i % 2 == 0;
            Match m = played(i + 1, aHome ? 1 : 2, aHome ? 2 : 1, scores[i][0], scores[i][1], ecs);
            legs.add(TieResolver.Played.of(m, 1L));
        }
        return TieResolver.resolve(rules, legs, null, 1965, RandomSource.seeded(1965));
    }

    private static void sameEitherEngine(String what, TieRules rules, TieResolver.Kind kind, TieRules.Venue venue,
            int[]... scores) {
        assertNotNull(rules, what);
        for (boolean ecs : new boolean[] { false, true }) {
            TieResolver.Decision d = settle(rules, ecs, scores);
            assertEquals(kind, d.kind, what + (ecs ? " (ECS)" : " (instant)"));
            if (venue != null) {
                assertEquals(venue, d.venue, what);
            }
        }
    }

    @Test
    void aDrawnCupTieEndsTheSameWayWhicheverEnginePlayedIt() {
        int[] draw = { 1, 1 };
        sameEitherEngine("FA Cup 1965-66: a replay at the other ground", TieRules.at(LocalDate.of(1966, 1, 22),
                "fa-cup"), TieResolver.Kind.REPLAY, TieRules.Venue.SWAP, draw);
        sameEitherEngine("League Cup 1965-66 round: a replay", TieRules.at(LocalDate.of(1965, 10, 13),
                "football-league-cup"), TieResolver.Kind.REPLAY, TieRules.Venue.SWAP, draw);
        TieRules semi = TieRules.at(LocalDate.of(1965, 12, 1), "football-league-cup", "SF");
        sameEitherEngine("League Cup semi: the second leg", semi, TieResolver.Kind.NEXT_LEG, null, draw);
        sameEitherEngine("League Cup semi level on aggregate: a neutral replay, no away goals", semi,
                TieResolver.Kind.REPLAY, TieRules.Venue.NEUTRAL, new int[] { 2, 1 }, new int[] { 2, 1 });
        sameEitherEngine("Scottish Cup 1965-66: a replay", TieRules.at(LocalDate.of(1966, 2, 5), "scottish-cup"),
                TieResolver.Kind.REPLAY, TieRules.Venue.SWAP, draw);
        sameEitherEngine("Scottish League Cup 1965-66 tie: extra time", TieRules.at(LocalDate.of(1965, 10, 2),
                "scottish-league-cup"), TieResolver.Kind.EXTRA_TIME, null, draw);
        // the leagues have no tie rule: a draw is a draw
        assertNull(TieRules.at(LocalDate.of(1965, 9, 4), "football-league"));
        assertNull(TieRules.at(LocalDate.of(1965, 9, 4), "scottish-league"));
    }

    private static final MatchStats.Row[] SHARED_ROWS = { MatchStats.Row.POSSESSION, MatchStats.Row.GOALS,
            MatchStats.Row.SHOTS, MatchStats.Row.ON_TARGET, MatchStats.Row.CORNERS, MatchStats.Row.INJURIES,
            MatchStats.Row.SUBS };

    @Test
    void bothEnginesSaveTheSameStatsFields() {
        // the instant result plays a League match of 1965-66
        MatchFixture f = fixture(CASES.get(0));
        MatchOutcome instant = new InstantMatchEngine().play(f, RandomSource.seeded(1965).fork("match:inst-par"));
        MatchStats a = MatchStats.decode(instant.stats());
        assertNotNull(a, "the instant result saves a stats line");
        // the ECS engine's line is read from its log (MD-02h): a shot, a corner, a substitution
        MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
        log.add(0, MatchEventType.KICK_OFF, 0, MatchEvent.ref(0, 8), -1, 0, 0, 1);
        log.add(300, MatchEventType.SHOT, 0, MatchEvent.ref(0, 6), -1, 30, 2, 0);
        log.add(400, MatchEventType.CORNER, 1, MatchEvent.ref(1, 6), -1, 0, 0, 0);
        log.add(500, MatchEventType.SUBSTITUTION, 1, MatchEvent.ref(1, 3), -1, 0, 0, 0);
        log.add(900, MatchEventType.FULL_TIME, -1, -1, -1, 0, 0, 1);
        MatchStats b = MatchStats.decode(MatchStats.fromEvents(log, null).encode());
        assertNotNull(b);
        for (MatchStats.Row r : SHARED_ROWS) {
            for (boolean home : new boolean[] { true, false }) {
                assertNotEquals(MatchStats.UNKNOWN, a.value(r, home), "instant " + r);
                assertNotEquals(MatchStats.UNKNOWN, b.value(r, home), "ECS " + r);
            }
        }
        assertFalse(a.goalsOnly(), "an instant match is no longer goals alone");
        assertEquals(instant.homeGoals(), a.value(MatchStats.Row.GOALS, true));
        assertEquals(100, a.value(MatchStats.Row.POSSESSION, true) + a.value(MatchStats.Row.POSSESSION, false));
        assertTrue(a.value(MatchStats.Row.SHOTS, true) >= a.value(MatchStats.Row.ON_TARGET, true));
        assertTrue(a.value(MatchStats.Row.ON_TARGET, true) >= instant.homeGoals());
        assertEquals(1, b.value(MatchStats.Row.SUBS, false));
        assertEquals(1, b.value(MatchStats.Row.CORNERS, false));
        // the same seed, the same line; the score is untouched by the stats draw
        MatchOutcome again = new InstantMatchEngine().play(f, RandomSource.seeded(1965).fork("match:inst-par"));
        assertEquals(instant.stats(), again.stats());
    }

    @Test
    void theSubstitutesRowComesFromTheMatchRecord() {
        Match m = played(1, 1, 2, 1, 0, false);
        m.setStats(MatchStats.instant(1, 0).encode());
        m.addSubstitution(new com.rndmodgames.futtoboru.data.Substitution(2L, 60, 21L, 31L,
                com.rndmodgames.futtoboru.data.Substitution.Reason.INJURY));
        MatchStats s = MatchStats.of(m);
        assertEquals(0, s.value(MatchStats.Row.SUBS, true));
        assertEquals(1, s.value(MatchStats.Row.SUBS, false));
        assertTrue(s.shown(MatchStats.Row.SUBS));
        assertFalse(MatchStats.of(played(2, 1, 2, 0, 0, false)).shown(MatchStats.Row.SUBS), "no line in 1888");
    }
}
