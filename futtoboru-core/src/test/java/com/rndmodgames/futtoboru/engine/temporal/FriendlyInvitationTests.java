package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.finances.FriendlyGuarantee;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * G-13: AI clubs invite the manager's club by letter (Accept / Decline, lapses two days before the match) and the
 * visitors of every friendly, the player's or between AI clubs, are paid their guarantee once (economy.json).
 */
@Tag("slow") // D111: 28 s, over the 2 s of a per-merge test
public class FriendlyInvitationTests extends BaseTest {

    /** Mondays of the 1888 playing season from 3 Sep, until an AI club has written to the manager's club. */
    private Message firstInvitation(SaveGame game, FriendlyArranger arranger) {
        LocalDate monday = LocalDate.of(1888, 9, 3);
        for (int week = 0; week < 12; week++) {
            game.setGameDate(monday.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
            for (Message m : game.getAllMessages()) {
                if (FriendlyArranger.MESSAGE_INVITATION.equals(m.getMessageType())) {
                    return m;
                }
            }
        }
        return null;
    }

    private static Club proposerOf(SaveGame game, Long matchId) {
        for (Club c : game.getAllClubs()) {
            for (Match m : c.getProposedMatches()) {
                if (matchId.equals(m.getId())) {
                    return c;
                }
            }
        }
        return null;
    }

    private static Match proposed(Club club, Long id) {
        return club.getProposedMatches().stream().filter(m -> id.equals(m.getId())).findFirst().orElse(null);
    }

    @Test
    void acceptedInvitationIsScheduledOnBothSidesAndAnsweredOnce() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstInvitation(game, arranger);
        assertNotNull(letter, "an AI club wrote to the manager's club");
        Long id = ((Number) letter.getActionData()).longValue();
        Club from = proposerOf(game, id);
        assertNotNull(from);
        Match match = proposed(from, id);
        assertTrue(arranger.isOpenInvitation(id));
        assertFalse(preston.getScheduledMatches().contains(match), "nothing fixed before the answer");

        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerInvitation(id, true));
        assertTrue(preston.getScheduledMatches().contains(match));
        assertTrue(from.getScheduledMatches().contains(match));
        assertTrue(from.getProposedMatches().isEmpty());
        assertFalse(arranger.isOpenInvitation(id));
        assertEquals(FriendlyArranger.Reason.TOO_LATE, arranger.answerInvitation(id, true), "answered once");
        assertEquals(1, preston.getScheduledMatches().stream().filter(m -> id.equals(m.getId())).count());
    }

    @Test
    void declinedInvitationLeavesNothingFixed() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstInvitation(game, arranger);
        assertNotNull(letter);
        Long id = ((Number) letter.getActionData()).longValue();
        Club from = proposerOf(game, id);
        Match match = proposed(from, id);

        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerInvitation(id, false));
        assertFalse(preston.getScheduledMatches().contains(match));
        assertFalse(from.getScheduledMatches().contains(match));
        assertNull(proposerOf(game, id));
    }

    @Test
    void unansweredInvitationLapsesTwoDaysBeforeTheMatch() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstInvitation(game, arranger);
        assertNotNull(letter);
        Long id = ((Number) letter.getActionData()).longValue();
        Club from = proposerOf(game, id);
        LocalDate day = proposed(from, id).getMatchDateTime().toLocalDate();

        game.setGameDate(day.minusDays(3).atStartOfDay());
        arranger.answerProposals(from);
        assertTrue(arranger.isOpenInvitation(id), "still open three days before");

        game.setGameDate(day.minusDays(2).atStartOfDay());
        arranger.answerProposals(from);
        assertFalse(arranger.isOpenInvitation(id), "lapsed two days before");
        assertEquals(1, game.getAllMessages().stream()
                .filter(m -> FriendlyArranger.MESSAGE_LAPSED.equals(m.getMessageType())).count());
        assertTrue(preston.getScheduledMatches().stream().noneMatch(m -> id.equals(m.getId())));
        assertEquals(FriendlyArranger.Reason.TOO_LATE, arranger.answerInvitation(id, true));
    }

    private static Match played(SaveGame game, Club home, Club away, String revenue) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDate.of(1888, 9, 15).atTime(15, 0));
        m.setMatchRevenue(new BigDecimal(revenue));
        return m;
    }

    @Test
    void guaranteeIsBookedOnceToTheVisitors() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = game.getCurrentClub();
        Club away = game.getAllClubs().stream().filter(c -> c != home && c.getStadium() != null).findFirst().get();
        Match match = played(game, home, away, "2.00");
        BigDecimal homeBefore = home.getClubBalance();
        BigDecimal awayBefore = away.getClubBalance();

        BigDecimal paid = FriendlyGuarantee.book(game, match, home, away);
        assertNotNull(paid);
        assertTrue(paid.signum() > 0, "the shipped economy has a guarantee");
        assertTrue(paid.compareTo(new BigDecimal("1.00")) >= 0, "never less than half the gate");
        assertEquals(0, homeBefore.subtract(paid).compareTo(home.getClubBalance()));
        assertEquals(0, awayBefore.add(paid).compareTo(away.getClubBalance()));
        assertEquals(0, paid.compareTo(match.getGuarantee()));

        assertNull(FriendlyGuarantee.book(game, match, home, away), "booked once");
        assertEquals(0, homeBefore.subtract(paid).compareTo(home.getClubBalance()));
        assertEquals(0, awayBefore.add(paid).compareTo(away.getClubBalance()));
    }

    @Test
    void guaranteeIsTheLargerOfTheFixedSumAndHalfTheGate() {
        SaveGame game = NewGameFixture.newGame(application);
        Club home = game.getCurrentClub();
        Club away = game.getAllClubs().stream().filter(c -> c != home && c.getStadium() != null).findFirst().get();
        BigDecimal small = FriendlyGuarantee.book(game, played(game, home, away, "0.50"), home, away);
        BigDecimal big = FriendlyGuarantee.book(game, played(game, home, away, "400.00"), home, away);
        assertTrue(small.compareTo(new BigDecimal("0.25")) > 0, "the fixed guarantee beats half a tiny gate");
        assertEquals(0, new BigDecimal("200.00").compareTo(big), "half a big gate beats the fixed guarantee");
    }

    @Test
    void aiFriendlyBetweenTwoAiClubsPaysTheGuarantee() {
        SaveGame game = NewGameFixture.newGame(application);
        Club manager = game.getCurrentClub();
        List<Club> ai = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            if (c != manager && c.getStadium() != null && ai.size() < 2) {
                ai.add(c);
            }
        }
        Match match = played(game, ai.get(0), ai.get(1), "5.00");
        BigDecimal homeBefore = ai.get(0).getClubBalance();
        BigDecimal awayBefore = ai.get(1).getClubBalance();
        BigDecimal paid = FriendlyGuarantee.book(game, match, ai.get(0), ai.get(1));
        assertTrue(paid.signum() > 0);
        assertEquals(0, homeBefore.subtract(paid).compareTo(ai.get(0).getClubBalance()));
        assertEquals(0, awayBefore.add(paid).compareTo(ai.get(1).getClubBalance()));
    }

    /** What the AI planner fixes over the first Mondays: the pairs and the invitation, as text. */
    private String plan() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        StringBuilder out = new StringBuilder();
        LocalDate monday = LocalDate.of(1888, 9, 3);
        for (int week = 0; week < 4; week++) {
            game.setGameDate(monday.plusWeeks(week).atStartOfDay());
            for (Match m : arranger.arrangeAiFriendlies()) {
                out.append(m.getHomeClubId()).append('-').append(m.getAwayClubId()).append('@')
                        .append(m.getMatchDateTime()).append(';');
            }
            for (Club c : game.getAllClubs()) {
                for (Match m : c.getProposedMatches()) {
                    out.append("inv ").append(c.getId()).append(' ').append(m.getHomeClubId()).append('@')
                            .append(m.getMatchDateTime()).append(';');
                }
            }
        }
        return out.toString();
    }

    @Test
    void theSameSeedPlansTheSameFriendliesAndInvitations() {
        String first = plan();
        assertFalse(first.isEmpty());
        assertEquals(first, plan());
    }
}
