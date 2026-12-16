package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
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
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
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

    /** QOL-13: a League gate taken at home is in the book with its competition; away, unplayed or neutral it is not. */
    @Test
    void aLeagueGateTakenAtHomeIsInTheBook() {
        com.rndmodgames.futtoboru.engine.EngineTestWorld world =
                new com.rndmodgames.futtoboru.engine.EngineTestWorld(application, 2);
        Club home = world.club(0);
        Club away = world.club(1);
        Match played = world.leagueMatch(home, away);
        played.setCompetitionId(world.league.getId());
        com.rndmodgames.futtoboru.engine.EngineTestWorld.score(played, 2, 0);
        played.setMatchRevenue(new BigDecimal("55.00"));
        Match unplayed = world.leagueMatch(away, home);
        Match neutral = world.leagueMatch(home, away);
        com.rndmodgames.futtoboru.engine.EngineTestWorld.score(neutral, 1, 1);
        neutral.setVenue("kennington-oval");

        List<GateBook.Row> rows = GateBook.of(world.game, home).rows();
        assertEquals(1, rows.size(), "only the League gate taken at home");
        GateBook.Row row = rows.get(0);
        assertEquals(played.getId(), row.matchId());
        assertEquals(Match.LEAGUE_MATCH, row.matchType());
        assertEquals(world.league.getId(), row.competitionId());
        assertFalse(row.friendly());
        assertEquals(0, new BigDecimal("55.00").compareTo(row.gate()));
        assertTrue(GateBook.of(world.game, away).rows().isEmpty(), "no gate for the visitors, none unplayed");
        assertFalse(unplayed.getIsPlayed() != null && unplayed.getIsPlayed());
    }
}
