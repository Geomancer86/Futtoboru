package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.tables.match.result.MinuteTicker;

/** MATCH-01: the instant result in two halves, the half-time state and the interval hook. */
class InstantMatchHalvesTest {

    private static MatchFixture fixture(String key, List<MatchInjury> homeHurt) {
        Club home = MatchEngineContractTests.club(1, 100, 13);
        Club away = MatchEngineContractTests.club(2, 200, 12);
        return new MatchFixture(key, home, away, LocalDateTime.of(1888, 9, 8, 15, 30), MatchWeather.DRY, false,
                MatchEngineContractTests.sheet(home), MatchEngineContractTests.sheet(away), homeHurt, List.of(),
                InjuryRules.current());
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:m" + seed);
    }

    @Test
    void theHalvesAddUpToTheFullResult() {
        InstantMatchEngine engine = new InstantMatchEngine();
        int secondHalfGoals = 0;
        for (int seed = 0; seed < 300; seed++) {
            MatchFixture f = fixture("m" + seed, List.of());
            InstantMatchEngine.Halves h = engine.playHalves(f, stream(seed));
            MatchOutcome full = engine.play(f, stream(seed));
            HalfTime ht = h.halfTime();
            assertEquals(full, h.outcome(), "play is the two halves");
            assertEquals(new MatchOutcome.HalfScore(ht.homeGoals(), ht.awayGoals()), full.halfTime());
            assertTrue(ht.homeGoals() <= full.homeGoals() && ht.awayGoals() <= full.awayGoals(), full.toString());
            // the first half's scorers come first, in goal order
            assertEquals(ht.homeScorerIds(), full.homeScorerIds().subList(0, ht.homeScorerIds().size()));
            assertEquals(ht.awayScorerIds(), full.awayScorerIds().subList(0, ht.awayScorerIds().size()));
            secondHalfGoals += full.homeGoals() + full.awayGoals() - ht.homeGoals() - ht.awayGoals();
        }
        assertTrue(secondHalfGoals > 0, "goals come in the second half too");
    }

    @Test
    void halfTimeIsTheSameForTheSameSeed() {
        InstantMatchEngine engine = new InstantMatchEngine();
        List<String> scores = new ArrayList<>();
        for (int seed = 0; seed < 50; seed++) {
            HalfTime a = engine.playHalves(fixture("m" + seed, List.of()), stream(seed)).halfTime();
            HalfTime b = engine.playHalves(fixture("m" + seed, List.of()), stream(seed)).halfTime();
            assertEquals(a.homeGoals(), b.homeGoals());
            assertEquals(a.awayGoals(), b.awayGoals());
            assertEquals(a.homeScorerIds(), b.homeScorerIds());
            assertEquals(a.awayScorerIds(), b.awayScorerIds());
            scores.add(a.homeGoals() + "-" + a.awayGoals());
        }
        assertTrue(scores.stream().distinct().count() > 3, "half-time scores vary by seed: " + scores);
    }

    @Test
    void theIntervalHookIsCalledOnceWithTheHalfTimeState() {
        MatchInjury early = new MatchInjury(101L, InjuryKind.PASSENGER, 20, null, 7);
        MatchInjury late = new MatchInjury(102L, InjuryKind.CARRIED_OFF, 70, null, 14);
        List<HalfTime> calls = new ArrayList<>();
        InstantMatchEngine engine = new InstantMatchEngine(state -> {
            calls.add(state);
            return IntervalDecisions.NONE;
        });
        MatchFixture f = fixture("hook", List.of(early, late));
        MatchOutcome o = engine.play(f, stream(7));
        assertEquals(1, calls.size());
        HalfTime state = calls.get(0);
        assertSame(f, state.fixture());
        assertEquals(new MatchOutcome.HalfScore(state.homeGoals(), state.awayGoals()), o.halfTime());
        assertEquals(List.of(early), state.homeHurt(), "only the men hurt by the change of ends");
        assertTrue(state.awayHurt().isEmpty());
        assertTrue(state.homeCondition() > 0 && state.awayCondition() > 0);
        // a hook that decides nothing leaves the result as the default engine plays it
        assertEquals(new InstantMatchEngine().play(f, stream(7)), o);
        assertEquals(o, new InstantMatchEngine(s -> null).play(f, stream(7)), "a null answer is no decision");
    }

    @Test
    void theHalvesWeighTheMenHurtInsideEach() {
        InjuryRules rules = InjuryRules.current();
        List<MatchInjury> hurt = List.of(new MatchInjury(1L, InjuryKind.PASSENGER, 30, null, 5),
                new MatchInjury(2L, InjuryKind.CARRIED_OFF, 40, 60, 5),
                new MatchInjury(3L, InjuryKind.CARRIED_OFF, 75, null, 5));
        double full = MatchInjuries.effectiveMen(11, hurt, rules);
        double first = MatchInjuries.effectiveMen(11, hurt, rules, 0, 45);
        double second = MatchInjuries.effectiveMen(11, hurt, rules, 45, 90);
        assertEquals(full, (first + second) / 2, 1e-9, "the two halves average to the match");
        assertTrue(second < first, "the second half carries more of the hurt men");
        assertEquals(11, MatchInjuries.effectiveMen(11, List.of(hurt.get(2)), rules, 0, 45), 1e-9,
                "a man hurt after the change of ends costs nothing before it");
    }

    /**
     * The minute ticker and its feed (CMP-01, MD-01h) over an instant match played in halves: at the change of ends
     * they show the engine's half-time score, before any second-half goal.
     */
    @Test
    void theTickerShowsTheHalfTimeScoreBeforeTheSecondHalf() {
        InstantMatchEngine engine = new InstantMatchEngine();
        int checked = 0;
        for (int seed = 0; seed < 60; seed++) {
            MatchFixture f = fixture("m" + seed, List.of());
            MatchOutcome o = engine.play(f, stream(seed));
            Match m = new Match();
            m.setHomeGoals(o.homeGoals());
            m.setAwayGoals(o.awayGoals());
            GoalMinutes.assign(m, o.halfTime(), RandomSource.seeded(seed).fork("minutes:m" + seed));

            List<MinuteTicker.Goal> goals = new ArrayList<>();
            List<MatchVoices.Goal> told = new ArrayList<>();
            for (int i = 0; i < o.homeGoals(); i++) {
                goals.add(new MinuteTicker.Goal(m.getHomeGoalMinutes().get(i), true, null));
                told.add(new MatchVoices.Goal(m.getHomeGoalMinutes().get(i), true, null, -1));
            }
            for (int i = 0; i < o.awayGoals(); i++) {
                goals.add(new MinuteTicker.Goal(m.getAwayGoalMinutes().get(i), false, null));
                told.add(new MatchVoices.Goal(m.getAwayGoalMinutes().get(i), false, null, -1));
            }
            told.sort(java.util.Comparator.comparingInt(MatchVoices.Goal::minute));

            MinuteTicker ticker = new MinuteTicker(goals);
            ticker.advance(MinuteTicker.SECONDS * MinuteTicker.HALF / MinuteTicker.MINUTES);
            assertEquals(MinuteTicker.HALF, ticker.minute());
            assertEquals(o.halfTime().homeGoals(), ticker.homeScore(), "home at the change of ends, seed " + seed);
            assertEquals(o.halfTime().awayGoals(), ticker.awayScore(), "away at the change of ends, seed " + seed);

            List<MatchVoices.Line> lines = MatchVoices.lines(new MatchVoices.Input("m" + seed, "Home", "Away", told,
                    90, -1, 0, 0, 0, false), k -> k.startsWith("voices_ends") ? "ENDS {2}-{3}" : k);
            int ends = -1;
            for (int i = 0; i < lines.size(); i++) {
                MatchVoices.Line l = lines.get(i);
                if (l.voice() == MatchVoices.Voice.INTERVAL) {
                    ends = i;
                    assertEquals("ENDS " + o.halfTime().homeGoals() + "-" + o.halfTime().awayGoals(), l.text());
                } else if (l.minute() > MinuteTicker.HALF && l.text().startsWith("voices_goal")) {
                    assertTrue(ends >= 0, "a second-half goal is told after the change of ends");
                    checked++;
                }
            }
            assertTrue(ends >= 0, "the change of ends is told");
        }
        assertTrue(checked > 0, "some second-half goals were told");
    }

    @Test
    void goalMinutesFallInTheHalfOfEachGoal() {
        for (int seed = 0; seed < 200; seed++) {
            Match m = new Match();
            m.setHomeGoals(4);
            m.setAwayGoals(3);
            GoalMinutes.assign(m, new MatchOutcome.HalfScore(1, 2), RandomSource.seeded(seed));
            List<Integer> home = m.getHomeGoalMinutes();
            List<Integer> away = m.getAwayGoalMinutes();
            assertEquals(4, home.size());
            assertEquals(3, away.size());
            assertTrue(home.get(0) <= 45 && home.get(1) > 45, home.toString());
            assertTrue(away.get(1) <= 45 && away.get(2) > 45, away.toString());
            for (List<Integer> side : List.of(home, away)) {
                for (int i = 1; i < side.size(); i++) {
                    assertTrue(side.get(i - 1) < side.get(i), "ascending, distinct: " + side);
                }
            }
            assertTrue(GoalMinutes.hasMinutes(m));
        }
        assertNotNull(Double.valueOf(GoalMinutes.FIRST_HALF_SHARE));
        assertTrue(GoalMinutes.FIRST_HALF_SHARE > 0.44 && GoalMinutes.FIRST_HALF_SHARE < 0.48);
    }
}
