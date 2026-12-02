package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FC-01c: the gate book: the forecast is fixed at agreement and kept; the book reads expected, taken, paid, net. */
public class GateBookTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 9, 3);

    private Message firstOffer(SaveGame game, FriendlyArranger arranger) {
        for (int week = 0; week < 12; week++) {
            game.setGameDate(MONDAY.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
            for (Message m : game.getAllMessages()) {
                if (FriendlyArranger.MESSAGE_INVITATION.equals(m.getMessageType())) {
                    return m;
                }
            }
        }
        return null;
    }

    @Test
    void theOfferNamesTheExpectedGateAndTheForecastIsNotChangedAfter() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstOffer(game, arranger);
        assertNotNull(letter);
        assertTrue(letter.getPlainTextMessage().contains("Expected gate"), letter.getPlainTextMessage());
        Long id = ((Number) letter.getActionData()).longValue();
        Club manager = game.getCurrentClub();
        Match offered = null;
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getProposedMatches()) {
                if (id.equals(m.getId())) {
                    offered = m;
                }
            }
        }
        assertNotNull(offered);
        ExpectedGate fixed = offered.getExpectedGate();
        assertNotNull(fixed);
        assertTrue(fixed.getLow().signum() > 0);
        assertTrue(fixed.getHigh().compareTo(fixed.getLow()) >= 0);

        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerInvitation(id, true));
        assertSame(fixed, offered.getExpectedGate(), "accepting keeps the forecast of the offer");
        game.setGameDate(game.getGameDate().plusDays(1));
        assertSame(fixed, GateBook.fix(game, offered), "a later fix never moves it");
        assertTrue(manager.getScheduledMatches().contains(offered));
    }

    @Test
    void aiFriendliesCarryAForecastToo() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(MONDAY.atStartOfDay());
        List<Match> fixed = new FriendlyArranger(application).arrangeAiFriendlies();
        assertFalse(fixed.isEmpty());
        for (Match m : fixed) {
            assertNotNull(m.getExpectedGate(), "D31: the AI side keeps the same book");
        }
    }

    @Test
    void thePageShowsExpectedTakenPaidAndNetOnceTheMatchIsPlayed() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(MONDAY.atStartOfDay());
        List<Match> fixed = new FriendlyArranger(application).arrangeAiFriendlies();
        Match m = fixed.get(0);
        Club home = game.getClubById(m.getHomeClubId());
        Club away = game.getClubById(m.getAwayClubId());
        GateBook.Row upcoming = GateBook.of(game, home).rows().stream().filter(r -> r.matchId().equals(m.getId()))
                .findFirst().get();
        assertFalse(upcoming.played());
        assertTrue(upcoming.home());

        m.setIsPlayed(true);
        m.setMatchRevenue(new BigDecimal("40.00"));
        FriendlyGuarantee.book(game, m, home, away);
        GateBook.Row homeRow = GateBook.of(game, home).rows().stream().filter(r -> r.matchId().equals(m.getId()))
                .findFirst().get();
        assertTrue(homeRow.played());
        assertEquals(0, new BigDecimal("40.00").compareTo(homeRow.taken()));
        assertEquals(0, m.getGuarantee().compareTo(homeRow.visitors()));
        assertEquals(0, new BigDecimal("40.00").subtract(m.getGuarantee()).compareTo(homeRow.net()));
        assertSame(m.getExpectedGate(), homeRow.expected());

        GateBook.Row awayRow = GateBook.of(game, away).rows().stream().filter(r -> r.matchId().equals(m.getId()))
                .findFirst().get();
        assertFalse(awayRow.home());
        assertEquals(0, m.getGuarantee().compareTo(awayRow.net()), "the visitors' net is what they were paid");
    }
}
