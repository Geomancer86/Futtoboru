package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.tables.match.preview.CaptainOrders;

/** MATCH-02: the standing order, the word at the interval, the AI captains' words and their effect on the result. */
@Tag("slow") // D111: 2.3 s, over the 2 s of a per-merge test
class IntervalWordsTests {

    private static final int SEEDS = 1000;

    private static MatchFixture fixture(String key, StandingOrder homeOrder) {
        Club home = MatchEngineContractTests.club(1, 100, 13);
        Club away = MatchEngineContractTests.club(2, 200, 12);
        TeamSheet homeSheet = MatchEngineContractTests.sheet(home);
        homeSheet.setStandingOrder(homeOrder);
        return new MatchFixture(key, home, away, LocalDateTime.of(1888, 9, 8, 15, 30), MatchWeather.DRY, false,
                homeSheet, MatchEngineContractTests.sheet(away), List.of(), List.of(), InjuryRules.current());
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:m" + seed);
    }

    /** both sides say {@code home} / {@code away} */
    private static IntervalHook words(IntervalWord home, IntervalWord away) {
        return state -> new IntervalDecisions(home, away);
    }

    /** second-half goals, home and away, over the sample */
    private static int[] secondHalf(IntervalHook hook) {
        InstantMatchEngine engine = new InstantMatchEngine(hook);
        int[] goals = new int[2];
        for (int seed = 0; seed < SEEDS; seed++) {
            MatchOutcome o = engine.play(fixture("m" + seed, null), stream(seed));
            goals[0] += o.homeGoals() - o.halfTime().homeGoals();
            goals[1] += o.awayGoals() - o.halfTime().awayGoals();
        }
        return goals;
    }

    @Test
    void eachWordMovesTheSecondHalfFactorsTheRightWay() {
        IntervalDecisions tight = new IntervalDecisions(IntervalWord.TIGHT, null);
        assertTrue(tight.homeGoalFactor() < 1 && tight.awayGoalFactor() < 1, "tight lowers both");
        IntervalDecisions attack = new IntervalDecisions(IntervalWord.ATTACK, null);
        assertTrue(attack.homeGoalFactor() > 1 && attack.awayGoalFactor() > 1, "attacking raises both");
        assertTrue(attack.homeGoalFactor() > attack.awayGoalFactor(), "more for the side that goes at them");
        IntervalDecisions steady = new IntervalDecisions(IntervalWord.STEADY, null);
        assertEquals(1.0, steady.homeGoalFactor());
        assertTrue(steady.awayGoalFactor() < 1, "steady lets in a touch less");
        assertEquals(1.0, new IntervalDecisions(IntervalWord.SILENT, IntervalWord.SILENT).homeGoalFactor());
        assertEquals(1.0, IntervalDecisions.NONE.homeGoalFactor());
        assertEquals(1.0, IntervalDecisions.NONE.awayGoalFactor());
    }

    @Test
    void eachWordMovesTheSecondHalfGoalsTheRightWay() {
        int[] none = secondHalf(IntervalHook.NONE);
        int[] tight = secondHalf(words(IntervalWord.TIGHT, null));
        int[] attack = secondHalf(words(IntervalWord.ATTACK, null));
        int[] steady = secondHalf(words(IntervalWord.STEADY, null));
        assertTrue(tight[0] < none[0] && tight[1] < none[1], "tight: fewer at both ends " + tight[0] + "-"
                + tight[1] + " vs " + none[0] + "-" + none[1]);
        assertTrue(attack[0] > none[0] && attack[1] > none[1], "attack: more at both ends " + attack[0] + "-"
                + attack[1] + " vs " + none[0] + "-" + none[1]);
        assertEquals(none[0], steady[0], "steady leaves the own attack as it was (no draw moves)");
        assertTrue(steady[1] < none[1], "steady lets in fewer");
    }

    @Test
    void noOrdersIsBitIdenticalAndTheFirstHalfNeverMoves() {
        InstantMatchEngine plain = new InstantMatchEngine();
        InstantMatchEngine silent = new InstantMatchEngine(words(IntervalWord.SILENT, IntervalWord.SILENT));
        InstantMatchEngine noOrders = new InstantMatchEngine(IntervalWords.hook(1L, null)); // standing order NONE
        InstantMatchEngine attack = new InstantMatchEngine(words(IntervalWord.ATTACK, IntervalWord.TIGHT));
        for (int seed = 0; seed < 500; seed++) {
            MatchFixture f = fixture("m" + seed, StandingOrder.NONE);
            MatchOutcome base = plain.play(f, stream(seed));
            MatchOutcome s = silent.play(f, stream(seed));
            assertEquals(base.homeGoals(), s.homeGoals());
            assertEquals(base.awayGoals(), s.awayGoals());
            assertEquals(base.homeScorerIds(), s.homeScorerIds());
            assertEquals(base.awayScorerIds(), s.awayScorerIds());
            // the player's side with no standing order says nothing; the AI side may speak, but never in the first half
            MatchOutcome n = noOrders.play(f, stream(seed));
            assertEquals(base.halfTime(), n.halfTime());
            assertEquals(base.halfTime(), attack.play(f, stream(seed)).halfTime(), "the first half draws the same");
            assertNull(n.interval().homeWord(), "no standing order: nothing said");
        }
    }

    @Test
    void theStandingOrderResolvesAgainstTheHalfTimeScore() {
        assertEquals(IntervalWord.TIGHT, StandingOrder.AHEAD_TIGHT.resolve(2, 1));
        assertNull(StandingOrder.AHEAD_TIGHT.resolve(1, 1));
        assertNull(StandingOrder.AHEAD_TIGHT.resolve(0, 1));
        assertEquals(IntervalWord.ATTACK, StandingOrder.BEHIND_ATTACK.resolve(0, 2));
        assertNull(StandingOrder.BEHIND_ATTACK.resolve(3, 0));
        assertEquals(IntervalWord.ATTACK, StandingOrder.LEVEL_ATTACK.resolve(1, 1));
        assertNull(StandingOrder.LEVEL_ATTACK.resolve(1, 0));
        for (int f = 0; f < 4; f++) {
            for (int a = 0; a < 4; a++) {
                assertNull(StandingOrder.NONE.resolve(f, a));
            }
        }
        assertEquals(StandingOrder.NONE, new TeamSheet().getStandingOrder(), "an old sheet has none");
    }

    @Test
    void thePlayersSideFollowsHisWordThenHisStandingOrder() {
        MatchFixture f = fixture("order", StandingOrder.BEHIND_ATTACK);
        HalfTime behind = new HalfTime(f, 0, 1, List.of(), List.of(), List.of(), List.of(), 1, 1);
        HalfTime ahead = new HalfTime(f, 2, 0, List.of(), List.of(), List.of(), List.of(), 1, 1);
        assertEquals(IntervalWord.ATTACK, IntervalWords.wordFor(behind, true, 1L, null), "the standing order");
        assertNull(IntervalWords.wordFor(ahead, true, 1L, null), "the order does not fit: nothing said");
        assertEquals(IntervalWord.STEADY, IntervalWords.wordFor(behind, true, 1L, IntervalWord.STEADY),
                "his own word overrides the order");
        // the other side (AI) reads the score by the AI rule, whatever the player says
        assertEquals(IntervalWords.aiWord(1, 0), IntervalWords.wordFor(behind, false, 1L, IntervalWord.ATTACK));
        // with no club of his own every side is AI
        assertEquals(IntervalWord.ATTACK, IntervalWords.wordFor(behind, true, null, null));
        // the order is stored with the orders to the captain and frozen with the sheet
        TeamSheet sheet = new TeamSheet();
        CaptainOrders.setStandingOrder(sheet, StandingOrder.AHEAD_TIGHT);
        assertEquals(StandingOrder.AHEAD_TIGHT, sheet.copy().getStandingOrder());
        assertEquals("orders_answer_standing_ahead_tight", CaptainOrders.standingAnswerKey(StandingOrder.AHEAD_TIGHT));
        assertEquals("orders_answer_standing_none", CaptainOrders.standingAnswerKey(null));
    }

    /** SHEET-WORD (D31): until the secretary sets the way of playing, his captain reads the score as every other does. */
    @Test
    void anUntouchedClubsCaptainReadsTheScoreUntilTheSecretarySetsTheSide() {
        MatchFixture f = fixture("untouched", null);
        HalfTime behind = new HalfTime(f, 0, 1, List.of(), List.of(), List.of(), List.of(), 1, 1);
        assertNull(IntervalWords.wordFor(behind, true, 1L, null), "a sheet of his own: nothing said");
        f.homeSheet().markSelectorTactic();
        assertEquals(IntervalWord.ATTACK, IntervalWords.wordFor(behind, true, 1L, null));
        assertEquals(IntervalWord.SILENT, IntervalWords.wordFor(behind, true, 1L, IntervalWord.SILENT), "his word wins");
        f.homeSheet().setStandingOrder(StandingOrder.AHEAD_TIGHT);
        assertNull(IntervalWords.wordFor(behind, true, 1L, null), "a standing order is his word: it does not fit");
    }

    @Test
    void theAiChoiceIsDeterministicFromTheHalfTimeState() {
        assertEquals(IntervalWord.ATTACK, IntervalWords.aiWord(0, 1));
        assertEquals(IntervalWord.ATTACK, IntervalWords.aiWord(1, 3));
        assertNull(IntervalWords.aiWord(1, 1));
        assertEquals(IntervalWord.TIGHT, IntervalWords.aiWord(2, 1));
        assertEquals(IntervalWord.TIGHT, IntervalWords.aiWord(3, 1));
        InstantMatchEngine ai = new InstantMatchEngine(IntervalWords.AI);
        for (int seed = 0; seed < 200; seed++) {
            MatchFixture f = fixture("m" + seed, null);
            MatchOutcome a = ai.play(f, stream(seed));
            MatchOutcome b = new InstantMatchEngine(IntervalWords.AI).play(f, stream(seed));
            assertEquals(a, b, "same seed, same words, same result");
            int h = a.halfTime().homeGoals();
            int w = a.halfTime().awayGoals();
            assertEquals(IntervalWords.aiWord(h, w), a.interval().homeWord());
            assertEquals(IntervalWords.aiWord(w, h), a.interval().awayWord());
        }
    }

    @Test
    void theCaptainSaysAtFullTimeWhetherTheWordWorked() throws Exception {
        assertTrue(IntervalWords.worked(IntervalWord.TIGHT, 0, 0));
        assertFalse(IntervalWords.worked(IntervalWord.TIGHT, 2, 1));
        assertTrue(IntervalWords.worked(IntervalWord.ATTACK, 2, 1));
        assertFalse(IntervalWords.worked(IntervalWord.ATTACK, 1, 1));
        assertTrue(IntervalWords.worked(IntervalWord.STEADY, 1, 1));
        assertFalse(IntervalWords.worked(IntervalWord.STEADY, 0, 1));
        assertNull(IntervalWords.worked(IntervalWord.SILENT, 3, 0));
        assertNull(IntervalWords.worked(null, 3, 0));

        Properties en = new Properties();
        try (InputStream in = getClass().getResourceAsStream("/mods/language/BaseBundle_en_uk.properties")) {
            en.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        // 1-1 at the change (12', 40'), one more for us at 67': going at them worked; keeping it tight held too
        List<MatchVoices.Goal> goals = List.of(new MatchVoices.Goal(12, true, "Goodall", 2),
                new MatchVoices.Goal(40, false, "Farmer", 1), new MatchVoices.Goal(67, true, "Dewhurst", 1));
        for (IntervalWord word : new IntervalWord[] { IntervalWord.ATTACK, IntervalWord.TIGHT, IntervalWord.STEADY }) {
            MatchVoices.Bench bench = new MatchVoices.Bench(true, "Ross", List.of(), MatchVoices.Orders.NONE, null,
                    List.of(), word);
            MatchVoices.Input in = new MatchVoices.Input("k", "Preston", "Everton", goals, 90, Surface.DRY.ordinal(), 0,
                    5000, 10000, false, bench);
            String expected = en.getProperty("voices_cap_interval_" + word.name().toLowerCase() + "_worked_1")
                    .replace("{0}", "Ross");
            assertTrue(MatchVoices.lines(in, k -> en.getProperty(k, k)).stream()
                    .anyMatch(l -> l.minute() == 90 && l.text().equals(expected)), word + ": " + expected);
        }
        // no word, no line
        MatchVoices.Input quiet = new MatchVoices.Input("k", "Preston", "Everton", goals, 90, Surface.DRY.ordinal(), 0,
                5000, 10000, false, new MatchVoices.Bench(true, "Ross", List.of(), MatchVoices.Orders.NONE, null,
                        List.of()));
        assertFalse(MatchVoices.lines(quiet, k -> en.getProperty(k, k)).stream()
                .anyMatch(l -> l.text().contains("after the change") || l.text().contains("at the change")));
    }
}
