package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.BoardBook;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/** GP-09a: traits drawn by name, a thrifty chairman's ask in the manager's words, an AI chairman's ask resolved. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class BoardAsksTest extends BaseTest {

    private static GameData data() {
        return DatabaseLoader.getInstance().getGameData();
    }

    @Test
    void traitsAreDrawnByNameAndTheSameSeedGivesTheSameBoard() {
        application.setSeed(1965L);
        EngineTestWorld world = new EngineTestWorld(application, 6);
        world.game.setGameDate(LocalDateTime.of(1965, 4, 1, 9, 0));
        BoardTraits.ensureAll(world.game, data(), RandomSource.seeded(7L));
        StringBuilder first = new StringBuilder();
        for (Club c : world.game.getAllClubs()) {
            assertTrue(BoardTraits.CHAIRMAN.contains(BoardTraits.chairmanOf(c)), c.getName());
            assertTrue(BoardTraits.MANAGER.contains(BoardTraits.managerOf(c)), c.getName());
            first.append(BoardTraits.chairmanOf(c)).append(BoardTraits.managerOf(c));
            c.setBoard(null);
        }
        BoardTraits.ensureAll(world.game, data(), RandomSource.seeded(7L));
        StringBuilder second = new StringBuilder();
        for (Club c : world.game.getAllClubs()) {
            second.append(BoardTraits.chairmanOf(c)).append(BoardTraits.managerOf(c));
        }
        assertEquals(first.toString(), second.toString());
        // a club that has its traits keeps them
        Club one = world.club(0);
        String kept = BoardTraits.chairmanOf(one);
        BoardTraits.ensureAll(world.game, data(), RandomSource.seeded(99L));
        assertEquals(kept, BoardTraits.chairmanOf(one));
    }

    @Test
    void aThriftyChairmanAsksTheManagerToCutTheWageBillAndTheAnswerMovesConfidence() {
        application.setSeed(1965L);
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        world.game.setGameDate(LocalDateTime.of(1965, 4, 1, 9, 0));
        club.setRung(ClubRoles.MANAGER);
        BoardBook b = new BoardBook();
        b.setChairmanTrait("thrifty");
        b.setManagerTrait("cautious");
        club.setBoard(b);
        assertEquals("cut-wages", BoardAsks.askOf("thrifty"));

        Message m = BoardAsks.write(club, "cut-wages", world.game.getGameDate(), 10, null);
        assertEquals(BoardAsks.MSG_ASK, m.getMessageType());
        assertTrue(m.getPlainTextMessage().contains(LanguageModLoader.getValue("board_trait_chairman_thrifty")),
                m.getPlainTextMessage());
        assertFalse(m.getPlainTextMessage().contains("{"), m.getPlainTextMessage());
        assertEquals("cut-wages", b.getOpenAsk());
        assertNull(b.getLastAnswer());

        int before = club.getCommittee() != null ? club.getCommittee().getConfidence() : 50;
        if (club.getCommittee() == null) {
            club.setCommittee(new com.rndmodgames.futtoboru.data.ClubCommittee());
        }
        club.getCommittee().setConfidence(before);
        assertTrue(BoardAsks.answer(data(), club, BoardAsks.NO, world.game.getGameDate()));
        assertEquals(before - 3, club.getCommittee().getConfidence());
        assertEquals(BoardAsks.NO, b.getLastAnswer());
        assertNull(b.getOpenAsk());
        assertFalse(BoardAsks.answer(data(), club, BoardAsks.YES, world.game.getGameDate()), "nothing left to answer");
    }

    @Test
    void anAiChairmansAskIsAnsweredAtOnceByItsManagersTraitAndAnUnansweredLetterLapses() {
        application.setSeed(1965L);
        EngineTestWorld world = new EngineTestWorld(application, 2);
        Club ai = world.club(1);
        LocalDateTime day = LocalDateTime.of(1965, 4, 1, 9, 0);
        world.game.setGameDate(day);
        ai.setRung(ClubRoles.MANAGER);
        BoardBook b = new BoardBook();
        b.setChairmanTrait("ambitious");
        b.setManagerTrait("attacking");
        ai.setBoard(b);
        if (ai.getCommittee() == null) {
            ai.setCommittee(new com.rndmodgames.futtoboru.data.ClubCommittee());
        }
        ai.getCommittee().setConfidence(50);

        assertEquals(BoardAsks.YES, BoardAsks.aiAnswer("attacking", "cup-run"));
        assertEquals(BoardAsks.NO, BoardAsks.aiAnswer("attacking", "pick-man"));
        assertEquals(BoardAsks.PLEAD, BoardAsks.aiAnswer("youth-minded", "cup-run"));

        assertEquals(0, BoardAsks.daily(world.game, data(), day, null), "the first ask is a week or more away");
        LocalDateTime due = day.plusDays(70);
        assertTrue(BoardAsks.daily(world.game, data(), due, null) >= 1);
        assertEquals("cup-run", b.getLastAsk());
        assertEquals(BoardAsks.YES, b.getLastAnswer());
        assertNull(b.getOpenAsk());
        assertEquals(53, ai.getCommittee().getConfidence(), "an ambitious chairman is pleased by an agreeable manager");
        assertNotNull(b.getNextAskOn());

        // a ask left open past its day lapses to a refusal
        b.setOpenAsk("cup-run");
        b.setAskReplyBy(due.toLocalDate().plusDays(1));
        BoardAsks.daily(world.game, data(), due.plusDays(3), null);
        assertEquals(BoardAsks.LAPSED, b.getLastAnswer());
        assertEquals(49, ai.getCommittee().getConfidence());
    }
}
