package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.CaptainsBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * TAC-05: the captain's book in the game: the model (an old standing order migrates into a book trigger), who carries
 * it out and how faithfully (leadership and football sense), and the instant result's reading at the change of ends.
 */
class CaptainsBooksTest {

    /** a club of eleven: man i has leadership and football sense {@code lead[i]}; the captain is slot 9 */
    static Club club(float... lead) {
        Club c = new Club();
        c.setId(7L);
        List<Player> men = new ArrayList<>();
        TeamSheet sheet = new TeamSheet(7L, TeamShape.TWO_THREE_FIVE, null);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            Person person = new Person();
            person.setId(100L + i);
            Player p = new Player();
            p.setId(500L + i);
            p.setPerson(person);
            p.setPosition(TeamShape.TWO_THREE_FIVE.slot(i));
            float v = i < lead.length ? lead[i] : 10f;
            p.setLeadership(v);
            p.setFootballIq(v);
            men.add(p);
            sheet.setPlayerId(i, p.getId());
        }
        sheet.setCaptainId(509L);
        c.setPlayers(men);
        c.setTeamSheet(sheet);
        return c;
    }

    private static Player man(Club c, int slot) {
        return c.getPlayers().get(slot);
    }

    @Test
    void anOldStandingOrderMigratesIntoTheBook() {
        TeamSheet sheet = new TeamSheet();
        assertTrue(sheet.getCaptainsBook().isEmpty(), "an old sheet: an empty book");
        sheet.setStandingOrder(StandingOrder.BEHIND_ATTACK);
        assertFalse(sheet.hasCaptainsBook(), "read, not written");
        assertEquals(List.of(BookTrigger.plan(BookTrigger.When.BEHIND_AT_HALF, 0, BookTrigger.Then.CHASING)),
                sheet.getCaptainsBook().getTriggers());
        CaptainsBook book = sheet.editCaptainsBook();
        assertTrue(sheet.hasCaptainsBook());
        assertEquals(1, book.getTriggers().size(), "the order carried over once");
        assertEquals(StandingOrder.BEHIND_ATTACK, sheet.getStandingOrder(), "the hub's box still reads it");
        sheet.setStandingOrder(StandingOrder.AHEAD_TIGHT); // the hub's box writes the book now
        assertEquals(List.of(BookTrigger.plan(BookTrigger.When.AHEAD_AT_HALF, 0, BookTrigger.Then.HOLDING)),
                sheet.getCaptainsBook().getTriggers());
        sheet.setStandingOrder(StandingOrder.NONE);
        assertTrue(sheet.getCaptainsBook().isEmpty());
        assertEquals(StandingOrder.NONE, sheet.getStandingOrder());

        // frozen with the sheet: a deep copy
        sheet.editCaptainsBook().add(BookTrigger.step(BookTrigger.When.BEHIND_AFTER, 60, "backs", "playUp"));
        sheet.editCaptainsBook().setChasingId("t1");
        TeamSheet frozen = sheet.copy();
        assertEquals(sheet.getCaptainsBook(), frozen.getCaptainsBook());
        assertNotSame(sheet.getCaptainsBook(), frozen.getCaptainsBook());
        sheet.editCaptainsBook().remove(0);
        assertEquals(1, frozen.getCaptainsBook().getTriggers().size(), "the frozen book keeps its line");
    }

    @Test
    void theBookHoldsAFewValidLines() {
        CaptainsBook b = new CaptainsBook();
        assertFalse(b.add(new BookTrigger(BookTrigger.When.BEHIND_AFTER, 60, BookTrigger.Then.STEP)), "no step");
        assertFalse(b.add(BookTrigger.hurt(null)));
        assertTrue(b.add(BookTrigger.hurt(HurtCall.WING)));
        assertFalse(b.add(BookTrigger.hurt(HurtCall.WING)), "the same line twice");
        int minute = 30;
        while (b.getTriggers().size() < CaptainsBook.MAX_TRIGGERS) {
            assertTrue(b.add(BookTrigger.plan(BookTrigger.When.BEHIND_AFTER, minute++, BookTrigger.Then.CHASING)));
        }
        assertFalse(b.add(BookTrigger.plan(BookTrigger.When.LEVEL_AT_HALF, 0, BookTrigger.Then.CHASING)), "full");
        assertTrue(b.remove(0));
        assertFalse(b.remove(99));
        assertNull(CaptainsBooks.triggerOf(new CaptainsBooks.WhenChoice(BookTrigger.When.HEAVY_GROUND, 0),
                new CaptainsBooks.ThenChoice(BookTrigger.Then.HURT_CALL, null, null, HurtCall.SHORT)),
                "a hurt-man call needs a man hurt");
        // every action on the short list goes with "a man hurt" or another situation
        for (CaptainsBooks.ThenChoice t : CaptainsBooks.thenChoices()) {
            BookTrigger made = CaptainsBooks.triggerOf(new CaptainsBooks.WhenChoice(BookTrigger.When.MAN_HURT, 0), t);
            assertNotNull(made, t.toString());
        }
        assertEquals(7, CaptainsBooks.thenChoices().stream().filter(t -> t.then() == BookTrigger.Then.STEP).count(),
                "the seven orders of the day");
    }

    @Test
    void theArmbandCarriesItOutAndABetterCaptainAdheresMore() {
        Club c = club(10, 10, 10, 10, 10, 10, 10, 10, 10, 18, 10);
        TeamSheet sheet = c.getTeamSheet();
        assertSame(man(c, 9), CaptainsBooks.captainOf(sheet, c, null), "the armband");
        Club d = club(10, 10, 10, 10, 20, 10, 10, 10, 10, 18, 10);
        Long armbandPerson = man(d, 9).getPerson().getId();
        assertSame(man(d, 4), CaptainsBooks.captainOf(d.getTeamSheet(), d, Set.of(armbandPerson)),
                "the armband gone off: the best leader left");

        Player strong = man(club(20, 20, 20, 20, 20, 20, 20, 20, 20, 21, 20), 9);
        Player weak = man(club(10, 10, 10, 10, 10, 10, 10, 10, 10, 7, 10), 9);
        assertTrue(CaptainsBooks.adherence(strong) > CaptainsBooks.adherence(weak));
        assertTrue(CaptainsBooks.delayMinutes(strong) < CaptainsBooks.delayMinutes(weak));
        TacticSheetView.Rated top = CaptainsBooks.rated(strong);
        TacticSheetView.Rated low = CaptainsBooks.rated(weak);
        assertTrue(top.stars().lo() > low.stars().lo(), "more stars for the better captain");
        assertTrue(top.wordKey().startsWith("tac_book_adherence_"));
        assertEquals("tac_book_adherence_none", CaptainsBooks.rated(null).wordKey());
        assertFalse(CaptainsBooks.rated(null).stars().seen());
    }

    private static final CaptainsBooks.Situation LEVEL = new CaptainsBooks.Situation(1, 1, false, false, false, false);
    private static final CaptainsBooks.Situation BEHIND = new CaptainsBooks.Situation(0, 2, true, true, false, true);

    @Test
    void theDangerManLineIsOnTheListAndReadsTheirScoring() {
        BookTrigger.When w = BookTrigger.When.DANGER_MAN_UNMARKED;
        assertTrue(CaptainsBooks.whenChoices().stream().anyMatch(c -> c.when() == w && c.minute() == 0));
        assertFalse(w.hasMinute());
        assertFalse(w.atHalf(), "a situation in play, read with the captain's delay");
        assertEquals("tac_book_when_danger_man_unmarked", w.labelKey());
        BookTrigger t = BookTrigger.plan(w, 0, BookTrigger.Then.HOLDING);
        assertTrue(t.isValid());
        assertFalse(CaptainsBooks.holdsAtInterval(t, LEVEL));
        assertTrue(CaptainsBooks.holdsAtInterval(t,
                new CaptainsBooks.Situation(1, 1, false, false, false, false, true)));
    }

    @Test
    void anEmptyBookReadsNothingAndDrawsNothing() {
        Club c = club();
        RandomSource stream = RandomSource.seeded(1L);
        CaptainsBooks.AtInterval r = CaptainsBooks.atInterval(c.getTeamSheet(), c, LEVEL, man(c, 9), stream);
        assertSame(CaptainsBooks.AtInterval.NONE, r);
        assertEquals(RandomSource.seeded(1L).nextDouble(), stream.nextDouble(), "no draw made");
    }

    @Test
    void atTheBreakTheBookSaysItsWordAndPutsItsPlanInForce() {
        Club c = club();
        Tactic chasing = TacticLibrary.add(c, Tactic.fromLegacy("x", TeamShape.ONE_TWO_SEVEN, null, null));
        TeamSheet sheet = c.getTeamSheet();
        CaptainsBook book = sheet.editCaptainsBook();
        book.setChasingId(chasing.getId());
        book.add(BookTrigger.plan(BookTrigger.When.LEVEL_AT_HALF, 0, BookTrigger.Then.CHASING));
        book.add(BookTrigger.plan(BookTrigger.When.AHEAD_AT_HALF, 0, BookTrigger.Then.HOLDING));
        CaptainsBooks.AtInterval r = CaptainsBooks.atInterval(sheet, c, LEVEL, null, RandomSource.seeded(3L));
        assertTrue(r.active());
        assertEquals(IntervalWord.ATTACK, r.word(), "a half-time line is carried out even with nobody to read it");
        assertEquals(TeamShape.ONE_TWO_SEVEN, r.tactic().getShape(), "the chasing plan");
        assertNotSame(chasing, r.tactic(), "a copy, the library untouched");
        CaptainsBooks.AtInterval ahead = CaptainsBooks.atInterval(sheet, c,
                new CaptainsBooks.Situation(2, 0, false, false, false, false), man(c, 9), RandomSource.seeded(3L));
        assertEquals(IntervalWord.TIGHT, ahead.word());
        assertNull(ahead.tactic(), "no holding plan chosen: the word alone");
        CaptainsBooks.AtInterval behind = CaptainsBooks.atInterval(sheet, c, BEHIND, man(c, 9),
                RandomSource.seeded(3L));
        assertTrue(behind.active());
        assertNull(behind.word(), "no line for it: nothing said");
        assertTrue(behind.acted().isEmpty());
    }

    @Test
    void aSituationInPlayIsCarriedOutMoreOftenByABetterCaptain() {
        Club good = club(20, 20, 20, 20, 20, 20, 20, 20, 20, 22, 20);
        Club poor = club(6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6);
        int[] acted = new int[2];
        Club[] clubs = { good, poor };
        for (int k = 0; k < 2; k++) {
            CaptainsBook book = clubs[k].getTeamSheet().editCaptainsBook();
            book.add(BookTrigger.step(BookTrigger.When.BEHIND_AFTER, 60, "backs", "playUp"));
            book.add(BookTrigger.hurt(HurtCall.WING));
            for (int seed = 0; seed < 400; seed++) {
                CaptainsBooks.AtInterval r = CaptainsBooks.atInterval(clubs[k].getTeamSheet(), clubs[k], BEHIND,
                        man(clubs[k], 9), RandomSource.seeded(seed).fork("book"));
                if (r.tactic() != null) {
                    acted[k]++;
                    assertEquals("playUp", r.tactic().getStep("backs"), "the step ordered");
                    assertNull(r.word(), "a step says no word");
                }
                // deterministic: the same stream reads the same
                assertEquals(r, CaptainsBooks.atInterval(clubs[k].getTeamSheet(), clubs[k], BEHIND, man(clubs[k], 9),
                        RandomSource.seeded(seed).fork("book")));
            }
        }
        assertTrue(acted[0] > acted[1] + 40, "good " + acted[0] + " vs poor " + acted[1]);
        assertTrue(acted[1] > 0, "even a poor captain gets to it sometimes");
        assertTrue(acted[0] < 400, "never certain in play");
    }
}
