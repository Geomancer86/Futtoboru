package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.injuries.MatchInjuries;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * MATCH-03: the man hurt in the first half at the interval: kept on as a passenger, sent to the wing or taken off;
 * what each costs the second half, the risk his injury gets worse, the trainer's advice as the default and the AI's
 * choice, and nobody hurt = MATCH-02 bit for bit.
 */
class HurtManTests {

    private static final InjuryRules RULES = InjuryRules.DEFAULTS;
    /** Club 1's men are persons 100..113: 100 keeper, 101 / 102 backs, 106 right wing, 108 centre forward. */
    private static final long BACK = 101L;
    private static final long CENTRE = 108L;
    private static final long RIGHT_WING = 106L;

    private static MatchInjury passenger(long person, int minute) {
        return new MatchInjury(person, InjuryKind.PASSENGER, minute, null, 10);
    }

    /** the two sides, built once for the samples (the advice test builds its own: it sets conditions) */
    private static final Club HOME = MatchEngineContractTests.club(1, 100, 13);
    private static final Club AWAY = MatchEngineContractTests.club(2, 200, 13);
    private static final TeamSheet HOME_SHEET = MatchEngineContractTests.sheet(HOME);
    private static final TeamSheet AWAY_SHEET = MatchEngineContractTests.sheet(AWAY);

    private static MatchFixture fixture(String key, List<MatchInjury> homeInjuries) {
        return new MatchFixture(key, HOME, AWAY, LocalDateTime.of(1888, 9, 8, 15, 30), MatchWeather.DRY, false,
                HOME_SHEET, AWAY_SHEET, homeInjuries, List.of(), RULES);
    }

    private static MatchFixture freshFixture(String key, List<MatchInjury> homeInjuries) {
        Club home = MatchEngineContractTests.club(1, 100, 13);
        Club away = MatchEngineContractTests.club(2, 200, 13);
        return new MatchFixture(key, home, away, LocalDateTime.of(1888, 9, 8, 15, 30), MatchWeather.DRY, false,
                MatchEngineContractTests.sheet(home), MatchEngineContractTests.sheet(away), homeInjuries, List.of(),
                RULES);
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:m" + seed);
    }

    /** the home side's hurt man gets {@code call}, nothing else is decided */
    private static IntervalHook call(long person, HurtCall call) {
        return state -> new IntervalDecisions(null, null, Map.of(person, call), Map.of());
    }

    private static double secondHalfMen(MatchInjury i, HurtCall call) {
        List<MatchInjury> after = call == null ? List.of(i)
                : HurtMen.secondHalf(List.of(i), Map.of(i.getPersonId(), call), RULES, new NoWorse());
        return MatchInjuries.effectiveMen(11, after, RULES, 45, 90);
    }

    /** a stream whose draws never make an injury worse */
    private static final class NoWorse implements RandomSource {
        @Override
        public long getSeed() {
            return 0;
        }

        @Override
        public double nextDouble() {
            return 0.999;
        }

        @Override
        public float nextFloat() {
            return 0.999f;
        }

        @Override
        public int nextInt(int bound) {
            return 0;
        }

        @Override
        public int nextInt(int origin, int bound) {
            return origin;
        }

        @Override
        public long nextLong() {
            return 0;
        }

        @Override
        public boolean nextBoolean() {
            return false;
        }

        @Override
        public double nextGaussian() {
            return 0;
        }

        @Override
        public RandomSource fork(String stream) {
            return this;
        }

        @Override
        public java.util.Random asRandom() {
            return new java.util.Random(0);
        }
    }

    @Test
    void eachCallMovesTheSecondHalfsMenTheRightWay() {
        MatchInjury hurt = passenger(BACK, 20);
        double none = secondHalfMen(hurt, null);
        double keep = secondHalfMen(hurt, HurtCall.KEEP);
        double wing = secondHalfMen(hurt, HurtCall.WING);
        double shortSide = secondHalfMen(hurt, HurtCall.SHORT);
        assertEquals(none, keep, 1e-12, "kept on: the passenger he was");
        assertEquals(11 - (1 - RULES.get(InjuryKind.PASSENGER).strengthWhileHurt), keep, 1e-12);
        assertTrue(wing > keep, "the wing costs the side less: " + wing + " vs " + keep);
        assertEquals(10.0, shortSide, 1e-12, "short: ten men all half");
        assertTrue(shortSide < keep, "short costs the most men");
        // the first half never feels the call
        List<MatchInjury> off = HurtMen.secondHalf(List.of(hurt), Map.of(BACK, HurtCall.SHORT), RULES, new NoWorse());
        assertEquals(MatchInjuries.effectiveMen(11, List.of(hurt), RULES, 0, 45),
                MatchInjuries.effectiveMen(11, off, RULES, 0, 45), 1e-12);
    }

    @Test
    void theRiskOfWorseningFallsFromKeepToWingToShort() {
        assertTrue(HurtMen.risk(HurtCall.KEEP) > HurtMen.risk(HurtCall.WING));
        assertTrue(HurtMen.risk(HurtCall.WING) > HurtMen.risk(HurtCall.SHORT));
        assertEquals(0.0, HurtMen.risk(HurtCall.SHORT));
        int[] worse = new int[HurtCall.values().length];
        int n = 1500;
        MatchInjury hurt = passenger(BACK, 20);
        for (int seed = 0; seed < n; seed++) {
            for (HurtCall c : HurtCall.values()) {
                MatchInjury after = HurtMen.secondHalf(List.of(hurt), Map.of(BACK, c), RULES,
                        RandomSource.seeded(seed).fork("hurt:home")).get(0);
                assertNotSame(hurt, after, "the kick-off record is never written on");
                assertEquals(c, after.getCallEnum());
                if (after.getWorsenedMinute() != null) {
                    worse[c.ordinal()]++;
                    int m = after.getWorsenedMinute();
                    assertTrue(m > 45 && m < 90, "worse in the second half: " + m);
                    assertTrue(after.getDaysOut() >= hurt.getDaysOut(), "a worse injury lasts at least as long");
                    assertEquals(InjuryKind.CARRIED_OFF, after.lastingKind(), "out as carried off");
                    assertTrue(MatchInjuries.effectiveMen(11, List.of(after), RULES, 45, 90)
                            < secondHalfMen(hurt, c), "a worse injury costs men");
                }
            }
        }
        assertNull(hurt.getCall(), "untouched");
        assertEquals(0, worse[HurtCall.SHORT.ordinal()], "off: no further risk");
        assertEquals(HurtMen.KEEP_RISK, worse[HurtCall.KEEP.ordinal()] / (double) n, 0.04);
        assertEquals(HurtMen.WING_RISK, worse[HurtCall.WING.ordinal()] / (double) n, 0.03);
    }

    @Test
    void theCallMovesTheSecondHalfGoalsAndNeverTheFirst() {
        int seeds = 1200;
        int[] second = new int[HurtCall.values().length];
        for (int seed = 0; seed < seeds; seed++) {
            MatchFixture f = fixture("m" + seed, List.of(passenger(CENTRE, 30)));
            MatchOutcome base = new InstantMatchEngine().play(f, stream(seed));
            for (HurtCall c : List.of(HurtCall.KEEP, HurtCall.WING, HurtCall.SHORT)) { // SUB-04: no substitute in 1888
                MatchOutcome o = new InstantMatchEngine(call(CENTRE, c)).play(f, stream(seed));
                assertEquals(base.halfTime(), o.halfTime(), "the first half draws the same");
                second[c.ordinal()] += o.homeGoals() - o.halfTime().homeGoals();
                if (c == HurtCall.SHORT) {
                    List<Long> secondScorers = o.homeScorerIds().subList(o.halfTime().homeGoals(),
                            o.homeScorerIds().size());
                    assertTrue(!secondScorers.contains(CENTRE), "a man taken off scores no more");
                }
                assertEquals(c.name(), o.homeInjuries().get(0).getCall(), "the call is on the record");
            }
        }
        assertTrue(second[HurtCall.SHORT.ordinal()] < second[HurtCall.KEEP.ordinal()],
                "short scores less than a passenger: " + second[HurtCall.SHORT.ordinal()] + " vs "
                        + second[HurtCall.KEEP.ordinal()]);
    }

    @Test
    void theWingPutsHimAtOutsideForwardAndTheWingerInHisPlace() {
        MatchFixture f = fixture("wing", List.of());
        TeamSheet sheet = f.homeSheet();
        Long captain = sheet.getCaptainId();
        long backPlayer = BACK + 5000;
        long wingPlayer = RIGHT_WING + 5000;
        int backSlot = sheet.slotOf(backPlayer);
        int wingSlot = sheet.slotOf(wingPlayer);
        assertEquals(Position.RIGHT_WING, sheet.getShape().slot(wingSlot));
        TeamSheet moved = InstantMatchEngine.toWing(sheet, f.home(), BACK, Set.of(BACK));
        assertEquals(backPlayer, moved.getPlayerId(wingSlot), "the hurt man on the right wing");
        assertEquals(wingPlayer, moved.getPlayerId(backSlot), "the winger in his place");
        assertEquals(captain, moved.getCaptainId(), "the captaincy stays");
        assertEquals(backPlayer, sheet.getPlayerId(backSlot), "the frozen sheet is untouched");
        assertSame(sheet, InstantMatchEngine.toWing(sheet, f.home(), RIGHT_WING, Set.of(RIGHT_WING)),
                "a winger stays where he is");
    }

    @Test
    void theDefaultFollowsTheTrainerAndTheSecretaryMayOverrule() {
        assertEquals(HurtCall.KEEP, HurtMen.advice(90));
        assertEquals(HurtCall.WING, HurtMen.advice(70));
        assertEquals(HurtCall.SHORT, HurtMen.advice(40));
        MatchFixture f = freshFixture("advice", List.of(passenger(BACK, 20)));
        HalfTime ht = new HalfTime(f, 0, 0, List.of(), List.of(), f.homeInjuries(), List.of(), 1, 1);
        for (double cond : new double[] { 95, 72, 30 }) {
            IntervalWords.playerOf(f.home(), BACK).setCondition(cond);
            HurtCall advised = HurtMen.advice(cond);
            assertEquals(advised, IntervalWords.trainerCall(f.home(), BACK));
            assertEquals(Map.of(BACK, advised), IntervalWords.callsFor(ht, true, 1L, Map.of()), "his default");
            assertEquals(Map.of(BACK, advised), IntervalWords.callsFor(ht, true, null, null), "an AI side: same");
            assertEquals(Map.of(BACK, HurtCall.SHORT),
                    IntervalWords.callsFor(ht, true, 1L, Map.of(BACK, HurtCall.SHORT)), "his own call");
            assertEquals(Map.of(BACK, advised),
                    IntervalWords.callsFor(ht, true, 2L, Map.of(BACK, HurtCall.SHORT)), "not his club: the trainer");
        }
        // hurt after the change of ends, or a knock: nothing asked
        MatchFixture late = fixture("late", List.of(passenger(BACK, 60),
                new MatchInjury(CENTRE, InjuryKind.KNOCK, 10, null, 2)));
        HalfTime lateHt = new HalfTime(late, 0, 0, List.of(), List.of(),
                List.of(late.homeInjuries().get(1)), List.of(), 1, 1);
        assertTrue(IntervalWords.callsFor(lateHt, true, 1L, Map.of()).isEmpty());
        // carried off and back on before the interval: he stands; still off at the interval: he does not
        assertEquals(1, HurtMen.standingAtInterval(List.of(
                new MatchInjury(BACK, InjuryKind.CARRIED_OFF, 10, 30, 20),
                new MatchInjury(CENTRE, InjuryKind.CARRIED_OFF, 30, 60, 20))).size());
    }

    @Test
    void aiSidesAreDeterministic() {
        InstantMatchEngine ai = new InstantMatchEngine(IntervalWords.AI);
        for (int seed = 0; seed < 300; seed++) {
            MatchFixture f = fixture("m" + seed, List.of(passenger(BACK, 15)));
            MatchOutcome a = ai.play(f, stream(seed));
            MatchOutcome b = ai.play(f, stream(seed));
            assertEquals(a.homeGoals(), b.homeGoals());
            assertEquals(a.awayGoals(), b.awayGoals());
            assertEquals(a.homeScorerIds(), b.homeScorerIds());
            assertEquals(a.homeInjuries().get(0).getCall(), b.homeInjuries().get(0).getCall());
            assertEquals(a.homeInjuries().get(0).getWorsenedMinute(), b.homeInjuries().get(0).getWorsenedMinute());
            assertEquals(a.interval().homeCalls(), b.interval().homeCalls());
        }
    }

    @Test
    void nobodyHurtIsBitIdenticalToMatch02() {
        InstantMatchEngine words = new InstantMatchEngine(IntervalWords.hook(1L, IntervalWord.ATTACK));
        InstantMatchEngine calls = new InstantMatchEngine(
                IntervalWords.hook(1L, IntervalWord.ATTACK, Map.of(BACK, HurtCall.SHORT)));
        for (int seed = 0; seed < 500; seed++) {
            // nobody hurt, or hurt only after the change of ends: nothing to decide
            List<MatchInjury> late = seed % 2 == 0 ? List.of() : List.of(passenger(BACK, 50));
            MatchFixture f = fixture("m" + seed, late);
            MatchOutcome a = words.play(f, stream(seed));
            MatchOutcome b = calls.play(f, stream(seed));
            assertEquals(a, b, "same outcome");
            assertNull(b.homeInjuries(), "the match keeps its kick-off record");
            assertTrue(b.interval().homeCalls().isEmpty());
        }
    }
}
