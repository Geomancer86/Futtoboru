package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.CaptainsBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.match.ecs.ai.CaptainBook;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/**
 * TAC-05: the captain's book on the instant result (read at the change of ends, its plan played in the second half,
 * the first half untouched, an AI club's book in place of the AI captain's reading) and its copy for the ECS engine.
 */
class CaptainsBookMatchTest {

    private static final LocalDateTime KICK_OFF = LocalDateTime.of(1888, 9, 8, 15, 30);

    private static MatchFixture fixture(String key, Club home, Club away, TeamSheet homeSheet, TeamSheet awaySheet) {
        return new MatchFixture(key, home, away, KICK_OFF, MatchWeather.DRY, false, homeSheet, awaySheet, List.of(),
                List.of(), InjuryRules.current());
    }

    private static RandomSource stream(int seed) {
        return RandomSource.seeded(seed).fork("match:m" + seed);
    }

    /** the home side's book: level or behind at the break, the chasing plan (1-2-7, long passing and rushes) */
    private static Tactic chasingBook(Club club, TeamSheet sheet) {
        Tactic chasing = Tactic.fromLegacy("x", TeamShape.ONE_TWO_SEVEN, null, null);
        chasing.setStep("passing", "longRushes");
        chasing = TacticLibrary.add(club, chasing);
        CaptainsBook book = sheet.editCaptainsBook();
        book.setChasingId(chasing.getId());
        book.add(BookTrigger.plan(BookTrigger.When.LEVEL_AT_HALF, 0, BookTrigger.Then.CHASING));
        book.add(BookTrigger.plan(BookTrigger.When.BEHIND_AT_HALF, 0, BookTrigger.Then.CHASING));
        return chasing;
    }

    @Test
    void theInstantResultReadsTheBookAtTheBreakAndPlaysItsPlan() {
        Club home = MatchEngineContractTests.club(1, 100, 13);
        Club away = MatchEngineContractTests.club(2, 200, 13);
        TeamSheet homeSheet = MatchEngineContractTests.sheet(home);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        TeamSheet plainHome = homeSheet.copy();
        Tactic chasing = chasingBook(home, homeSheet);
        InstantMatchEngine engine = new InstantMatchEngine(IntervalWords.hook(1L, null));
        int switched = 0;
        int moved = 0;
        for (int seed = 0; seed < 300; seed++) {
            MatchOutcome withBook = engine.play(fixture("m" + seed, home, away, homeSheet, awaySheet), stream(seed));
            MatchOutcome plain = engine.play(fixture("m" + seed, home, away, plainHome, awaySheet), stream(seed));
            assertEquals(plain.halfTime(), withBook.halfTime(), "the first half never moves");
            int h = withBook.halfTime().homeGoals();
            int a = withBook.halfTime().awayGoals();
            if (h <= a) {
                switched++;
                assertEquals(IntervalWord.ATTACK, withBook.interval().homeWord(), "chasing: go at them");
                assertEquals(TeamShape.ONE_TWO_SEVEN, withBook.interval().homeTactic().getShape());
                assertEquals(chasing.getStep("passing"), withBook.interval().homeTactic().getStep("passing"));
            } else {
                assertNull(withBook.interval().homeTactic(), "ahead: no line for it");
                assertNull(withBook.interval().homeWord());
            }
            assertNull(plain.interval().homeTactic(), "no book: no tactic changed");
            assertNull(plain.interval().homeWord(), "no book, no standing order: nothing said");
            assertEquals(plain.interval().awayWord(), withBook.interval().awayWord(), "the AI side as before");
            if (plain.homeGoals() != withBook.homeGoals() || plain.awayGoals() != withBook.awayGoals()) {
                moved++;
            }
        }
        assertTrue(switched > 100, "level or behind often: " + switched);
        assertTrue(moved > 0, "the book changes second halves");
    }

    @Test
    void anAiClubsBookTakesThePlaceOfTheAiCaptainsReading() {
        Club home = MatchEngineContractTests.club(1, 100, 13);
        Club away = MatchEngineContractTests.club(2, 200, 12);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        awaySheet.editCaptainsBook().add(BookTrigger.plan(BookTrigger.When.AHEAD_AT_HALF, 0, BookTrigger.Then.CHASING));
        MatchFixture f = fixture("ai", home, away, MatchEngineContractTests.sheet(home), awaySheet);
        HalfTime ahead = new HalfTime(f, 0, 2, List.of(), List.of(), List.of(), List.of(), 1, 1);
        HalfTime behind = new HalfTime(f, 2, 0, List.of(), List.of(), List.of(), List.of(), 1, 1);
        assertEquals(IntervalWord.ATTACK, IntervalWords.wordFor(ahead, false, 1L, null), "its book, not TIGHT");
        assertNull(IntervalWords.wordFor(behind, false, 1L, null), "its book has no line for it");
        assertEquals(IntervalWords.aiWord(2, 0), IntervalWords.wordFor(behind, true, null, null),
                "a side with no book: the AI captain");
    }

    @Test
    void theEngineGetsTheBookAsRulesAPlanAndTheArmband() {
        Club club = MatchEngineContractTests.club(1, 100, 13);
        TeamSheet sheet = MatchEngineContractTests.sheet(club);
        assertSame(CaptainBook.NONE, EcsMatchEngineAdapter.bookOf(sheet, club, null), "an empty book: B-17");
        chasingBook(club, sheet);
        sheet.editCaptainsBook().add(BookTrigger.step(BookTrigger.When.BEHIND_AFTER, 70, "backs", "playUp"));
        sheet.editCaptainsBook().add(BookTrigger.step(BookTrigger.When.AHEAD_AFTER, 70, "height", "lofted"));
        MatchFixture f = new MatchFixture("e", club, club, KICK_OFF,
                new MatchWeather(com.rndmodgames.futtoboru.match.ecs.Surface.MUDDY, 0.8, MatchWeather.Wind.CALM, false),
                false, sheet, sheet, List.of(), List.of(), InjuryRules.current());
        CaptainBook b = EcsMatchEngineAdapter.bookOf(sheet, club, f);
        assertEquals(3, b.rules().size(), "a step with no order of the day is left out: " + b.rules());
        assertEquals(new CaptainBook.Rule(CaptainBook.When.BEHIND_AFTER, 70, CaptainBook.Then.ORDER,
                TeamInstruction.BACKS_UP), b.rules().get(2));
        assertEquals(sheet.slotOf(sheet.getCaptainId()), b.captainSlot());
        assertNotNull(b.chasing());
        assertEquals(Shape.ONE_TWO_SEVEN, b.chasing().shape());
        assertEquals(TeamInstruction.values().length, b.chasing().knobs().size());
        assertNull(b.holding(), "no holding plan chosen");
        assertTrue(b.heavyGround());
    }
}
