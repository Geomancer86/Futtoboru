package com.rndmodgames.futtoboru.engine.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.TrainerSearch;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-NAC67-L: the AI trainer review is spread over the turn window; a new trainer writes a letter. */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class FixNac67LTests extends BaseTest {

    @Test
    void clubsReviewOnTheirOwnDayOfTheWindowNotAllOnTheTurnDay() {
        LocalDate turn = null;
        for (LocalDate d = LocalDate.of(1967, 1, 1); d.getYear() == 1967; d = d.plusDays(1)) {
            if (SeasonWindow.isTurnDay(d)) {
                turn = d;
                break;
            }
        }
        assertTrue(turn != null);
        Set<Integer> offsets = new HashSet<>();
        for (int i = 0; i < 40; i++) {
            Club c = new Club("c" + i);
            c.setDataId("club-" + i);
            int off = TrainerHiring.reviewOffset(c);
            assertTrue(off >= 0 && off < TrainerHiring.REVIEW_SPREAD_DAYS);
            offsets.add(off);
            assertTrue(TrainerHiring.isReviewDay(c, turn.plusDays(off)));
            assertFalse(TrainerHiring.isReviewDay(c, turn.plusDays(off + 1)));
        }
        assertTrue(offsets.size() > 10, "spread: " + offsets.size());
    }

    @Test
    void aNewTrainerWritesALetterNamingHimAndHisTerms() {
        application.setSeed(1967L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Person man = new Person();
        man.setName("Juan");
        man.setLastname("Pizzuti");
        TrainerSearch s = new TrainerSearch(mine.getId(), game.getGameDate(), game.getGameDate().plusDays(21));
        s.engage(1L, 600, game.getGameDate());
        int before = game.getAllMessages().size();
        TrainerHiring.engagedLetter(game, mine, man, s, game.getGameDate());
        assertEquals(before + 1, game.getAllMessages().size());
        Message m = game.getAllMessages().get(game.getAllMessages().size() - 1);
        assertEquals(TrainerHiring.MSG_ENGAGED, m.getMessageType());
        assertTrue(m.getPlainTextMessage().contains("Pizzuti"), m.getPlainTextMessage());
    }

    @Test
    void aCupTieGateSaysItsPriceStepAndALeagueGateDoesNot() {
        application.setSeed(1967L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        com.rndmodgames.futtoboru.data.Match cup = new com.rndmodgames.futtoboru.data.Match();
        cup.setMatchType(com.rndmodgames.futtoboru.data.Match.CUP_MATCH);
        cup.setAdmissionCharged(new java.math.BigDecimal("0.10"));
        com.rndmodgames.futtoboru.data.Match league = new com.rndmodgames.futtoboru.data.Match();
        league.setMatchType(com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH);
        league.setMatchDateTime(LocalDateTime.of(1967, 6, 10, 15, 0));
        league.setAdmissionCharged(new java.math.BigDecimal("0.10"));
        assertFalse(com.rndmodgames.futtoboru.engine.finances.GateNote.priceWhy(mine, cup).isEmpty());
        assertTrue(com.rndmodgames.futtoboru.engine.finances.GateNote.priceWhy(mine, league).isEmpty());
    }
}
