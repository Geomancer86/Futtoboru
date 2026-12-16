package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PressBook;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * DEPTH-PRESS: the reporter's letter after a defeat (answer, tip, refuse, letter to the editor), the letter to the
 * editor's defeat rule, the paper's stance heard by the committee once a month, AI clubs alike.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class PressLettersTests extends BaseTest {

    /** a Saturday's match, and the Sunday after it */
    private static final LocalDateTime SATURDAY = LocalDateTime.of(1888, 10, 6, 15, 0);
    private static final LocalDateTime SUNDAY = LocalDateTime.of(1888, 10, 7, 9, 0);

    private EngineTestWorld world;
    private Club mine;
    private Club ai;
    private Press.Paper paper;
    private Press press;
    private PressRules rules;

    private static Club withCommittee(Club club, double patience) {
        ClubCommittee c = new ClubCommittee();
        c.setConfidence(50);
        CommitteeMember president = new CommitteeMember();
        president.setName("A.");
        president.setLastname("Chairman");
        president.setRole(CommitteeMember.PRESIDENT);
        president.setPatience(patience);
        president.setGenerosity(0.5);
        c.getMembers().add(president);
        club.setCommittee(c);
        return club;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 3);
        mine = withCommittee(world.club(0), 0.5);
        ai = withCommittee(world.club(1), 0.2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        paper = new Press.Paper("lancashire-post", "The Lancashire Post", "", List.of(), "sober", "newsprint", "heavy",
                "heading", "center", 1, "plain", List.of(), List.of(), 0, List.of(), List.of(), List.of(), List.of(),
                List.of());
        press = Press.of(List.of(paper));
        rules = PressRules.defaults();
    }

    /** {@code home} beat {@code away} 3-0 on Saturday; the match is in both clubs' played lists */
    private void beat(Club home, Club away) {
        Match m = new Match();
        m.setId(world.game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(SATURDAY);
        EngineTestWorld.score(m, 3, 0);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
    }

    @Test
    void aLetterToTheEditorNeedsADefeatInTheWeek() {
        assertEquals("press_no_defeat", PressRelations.whyNot(mine, PressRelations.LETTER_EDITOR, SUNDAY, rules));
        assertNull(PressRelations.whyNot(mine, PressRelations.PRAISE_MEN, SUNDAY, rules));
        assertFalse(PressRelations.give(mine, paper, PressRelations.LETTER_EDITOR, SUNDAY, rules));
        beat(ai, mine);
        assertNull(PressRelations.whyNot(mine, PressRelations.LETTER_EDITOR, SUNDAY, rules));
        assertEquals("press_no_defeat",
                PressRelations.whyNot(mine, PressRelations.LETTER_EDITOR, SATURDAY.plusDays(9), rules), "a week on");
        int mood = mine.getSupporters() != null ? mine.getSupporters().getMood() : 50;
        assertTrue(PressRelations.give(mine, paper, PressRelations.LETTER_EDITOR, SUNDAY, rules));
        assertTrue(PressRelations.relation(mine, paper.id()) < 0, "the paper bristles at being corrected");
        assertEquals(mood + 3, mine.getSupporters().getMood(), "the terraces like the club defended");
        assertEquals(51, mine.getCommittee().getConfidence());
    }

    @Test
    void theDayAfterADefeatThePlayersClubGetsTheReportersLetterAndTheAiClubAnswersAtOnce() {
        beat(world.club(2), mine);
        beat(world.club(2), ai);
        int n = PressLetters.daily(world.game, press, SUNDAY, rules, null);
        assertEquals(2, n);
        PressBook book = mine.getCommittee().getPress();
        assertNotNull(book);
        assertTrue(book.isReporterOpen());
        assertEquals(paper.id(), book.getReporterPaperId());
        assertEquals(0, PressRelations.relation(mine, paper.id()), "nothing said yet");
        // the AI secretary (a short-tempered president) writes to the editor at once
        assertEquals(PressRelations.LETTER_EDITOR, ai.getCommittee().getPress().getLastStatement());
        // no letter on a day that does not follow a defeat
        assertEquals(0, PressLetters.daily(world.game, press, SUNDAY.plusDays(1), rules, null));
    }

    @Test
    void eachAnswerIsAStatementToTheLettersPaperAndClosesIt() {
        beat(world.club(2), mine);
        PressLetters.daily(world.game, press, SUNDAY, rules, null);
        assertFalse(PressLetters.answer(world.game, mine, PressRelations.BLAME_REFEREE, SUNDAY, rules, press),
                "not one of the letter's answers");
        assertTrue(PressLetters.answer(world.game, mine, PressRelations.LEAK_RUMOUR, SUNDAY, rules, press));
        PressBook book = mine.getCommittee().getPress();
        assertFalse(book.isReporterOpen());
        assertEquals(PressRelations.LEAK_RUMOUR, book.getReporterAnswer());
        assertTrue(PressRelations.relation(mine, paper.id()) > 0, "a tip warms the paper");
        assertEquals(48, mine.getCommittee().getConfidence(), "the committee dislikes a leak");
        assertFalse(PressLetters.answer(world.game, mine, PressRelations.NO_COMMENT, SUNDAY, rules, press),
                "answered once");
    }

    @Test
    void anUnansweredLetterLapsesToNoComment() {
        beat(world.club(2), mine);
        PressLetters.daily(world.game, press, SUNDAY, rules, null);
        PressLetters.daily(world.game, press, SUNDAY.plusDays(4), rules, null);
        PressBook book = mine.getCommittee().getPress();
        assertEquals(PressLetters.LAPSED, book.getReporterAnswer());
        assertEquals(PressRelations.NO_COMMENT, book.getLastStatement());
        assertTrue(PressRelations.relation(mine, paper.id()) < 0, "a small snub");
    }

    @Test
    void aSharpPaperCostsTheCommitteeAndTheTerracesOnceAMonthASoftOneHelps() {
        mine.getCommittee().press().entry(paper.id()).setRelation(-40);
        ai.getCommittee().press().entry(paper.id()).setRelation(40);
        int mood = mine.getSupporters() != null ? mine.getSupporters().getMood() : 50;
        int aiMood = ai.getSupporters() != null ? ai.getSupporters().getMood() : 50;
        assertEquals(PressRelations.Stance.SHARP, PressRelations.hearsOf(mine, paper, rules));
        assertEquals(49, mine.getCommittee().getConfidence());
        assertEquals(mood - 1, mine.getSupporters().getMood());
        assertEquals(PressRelations.Stance.SOFT, PressRelations.hearsOf(ai, paper, rules));
        assertEquals(51, ai.getCommittee().getConfidence());
        assertEquals(aiMood + 1, ai.getSupporters().getMood());
    }

    @Test
    void theOpenLetterSurvivesASave() {
        beat(world.club(2), mine);
        PressLetters.daily(world.game, press, SUNDAY, rules, null);
        String text = SaveCodec.encode(world.game, "DEPTH-PRESS", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        PressBook back = loaded.getGame().getCurrentClub().getCommittee().getPress();
        assertTrue(back.isReporterOpen());
        assertEquals(paper.id(), back.getReporterPaperId());
        assertEquals(mine.getCommittee().getPress().getReporterReplyBy(), back.getReporterReplyBy());
    }
}
