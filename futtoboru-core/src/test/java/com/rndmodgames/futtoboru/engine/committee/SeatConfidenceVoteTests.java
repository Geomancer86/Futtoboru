package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ComisionElection;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.ClubBoardElection;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ASM-08c: a man seated on the board that day is judged by the new comision with his blocs' trust counted; when it
 * still dismisses him the one letter says why and he keeps the seat; a president is never dismissed, he chooses.
 */
@Tag("slow")
class SeatConfidenceVoteTests extends BaseTest {

    private SaveGame game;
    private Club lomas;
    private LocalDateTime day;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1893, 3, 1, 4, 0));
        Country argentina = new Country();
        argentina.setDataId("argentina");
        lomas = new Club("Test Lomas");
        lomas.setId(game.getIdAllocator().nextId());
        lomas.setDataId("test-lomas");
        lomas.setCountry(argentina);
        lomas.setClubBalance(new BigDecimal(200));
        List<Club> clubs = new ArrayList<>(game.getAllClubs());
        clubs.add(lomas);
        game.setAllClubs(clubs);
        if (CommitteeManager.person(game, game.getOwner().getId()) == null) {
            game.getAllPersons().add(game.getOwner());
        }
        CommitteeManager.ensure(game, lomas, RandomSource.seeded(5L));
        game.getOwner().setCurrentClubId(lomas.getId());
        ClubCommittee c = lomas.getCommittee();
        c.setSecretaryId(game.getOwner().getId());
        c.setSecretarySince(LocalDateTime.of(1891, 1, 1, 0, 0));
        day = ComisionElections.dateOf(lomas, 1893).atTime(4, 0);
        game.setGameDate(day);
    }

    private void hold(String office, long seed) {
        game.getBlocs().put("clubboard/office/" + ClubBoardElection.bodyId(lomas), office);
        ComisionElections.hold(game, lomas, lomas.getCommittee(), day, RandomSource.seeded(seed), null);
    }

    /** @return a seed whose vote turns the sitting list out and whose dismissal draw falls under the seat's chance */
    private long seedNewAndSacked(boolean sacked) {
        int confidence = lomas.getCommittee().getConfidence();
        String stream = CommitteeManager.key(lomas) + ":" + day.toLocalDate();
        for (long s = 1; s < 2000; s++) {
            RandomSource r = RandomSource.seeded(s);
            double swing = (r.fork("comision:vote:" + stream).nextDouble() * 2 - 1) * ComisionElections.SWING;
            long share = Math.round(50 + ComisionElections.LEAD + (confidence - 50) * ComisionElections.WEIGHT + swing);
            boolean dismissed = r.fork("comision:dismiss:" + stream).nextDouble()
                    < ComisionElections.dismissChance(game, lomas, confidence);
            if (share < 50 && dismissed == sacked) {
                return s;
            }
        }
        throw new AssertionError("no seed");
    }

    private List<Message> letters(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : game.getAllMessages()) {
            if (m != null && type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    @Test
    void aSeatLowersTheChanceAndTheSackLetterSaysWhyAndTheSeatStays() {
        int conf = lomas.getCommittee().getConfidence();
        double plain = ComisionElections.dismissChance(game, lomas, conf);
        game.getBlocs().put("clubboard/office/" + ClubBoardElection.bodyId(lomas), ClubBoardElection.BOARD);
        assertTrue(ComisionElections.dismissChance(game, lomas, conf) < plain, "his own blocs' trust counts");

        long seed = seedNewAndSacked(true);
        hold(ClubBoardElection.BOARD, seed);
        ComisionElection e = lomas.getCommittee().getElection();
        assertNotNull(e.getDismissed());
        assertEquals("comision_why_seat_board", e.getWhy());
        assertEquals(1, letters(ComisionElections.MSG_RESULT).size(), "one letter");
        String text = letters(ComisionElections.MSG_RESULT).get(0).getPlainTextMessage();
        assertTrue(text.contains(LanguageModLoader.getValue("comision_why_seat_board")), text);
        assertEquals(ClubBoardElection.BOARD, ClubBoardElection.held(game, lomas), "he keeps the seat");
    }

    @Test
    void aPresidentIsNotSackedHeChoosesAndTheSameSeedGivesTheSameOutcome() {
        long seed = seedNewAndSacked(true);
        hold(ClubBoardElection.PRESIDENT, seed);
        ComisionElection e = lomas.getCommittee().getElection();
        assertNull(e.getDismissed());
        assertEquals("comision_why_president", e.getWhy());
        assertEquals(game.getOwner().getId(), lomas.getCommittee().getSecretaryId().equals(game.getOwner().getId())
                ? game.getOwner().getId() : null, "still in the post");
        List<Message> ask = letters(PresidentChoice.MSG);
        assertEquals(1, ask.size());
        assertTrue(PresidentChoice.canAnswer(game, ask.get(0)));

        assertTrue(PresidentChoice.answer(game, ask.get(0), true));
        assertEquals(Boolean.TRUE, PresidentChoice.answerOf(ask.get(0)));
        assertFalse(PresidentChoice.canAnswer(game, ask.get(0)), "answered once");
        assertEquals(ClubBoardElection.PRESIDENT, ClubBoardElection.held(game, lomas), "the presidency stays");
        assertNull(lomas.getCommittee().getSecretaryId(), "the side is handed over");

        // same seed, same outcome
        String why = e.getWhy();
        world();
        hold(ClubBoardElection.PRESIDENT, seed);
        assertEquals(why, lomas.getCommittee().getElection().getWhy());
        assertEquals(1, letters(PresidentChoice.MSG).size());
    }
}
