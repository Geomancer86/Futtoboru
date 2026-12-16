package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.FriendlyTerms;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.finances.FriendlyGuarantee;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FC-01a: fixture offers with terms; the letter, the answer, the lapse and the AI-to-AI path. */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
public class FixtureOfferTests extends BaseTest {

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
    void offerLetterNamesTermsAndAnswerByAndAcceptingBooksThemAtTheMatch() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstOffer(game, arranger);
        assertNotNull(letter, "an AI club wrote to the manager's club");
        assertTrue(letter.getPlainTextMessage().contains("Answer by"), letter.getPlainTextMessage());
        assertTrue(letter.getPlainTextMessage().contains("guarantee"), letter.getPlainTextMessage());
        Long id = ((Number) letter.getActionData()).longValue();
        FixtureOffer offer = FixtureOffers.of(game, id);
        assertNotNull(offer);
        assertTrue(offer.isOpen());
        FriendlyTerms terms = offer.getTerms();

        assertEquals(FriendlyArranger.Reason.NONE, arranger.answerInvitation(id, true));
        assertEquals(FixtureOffer.ACCEPTED, offer.getStatus());

        Club manager = game.getCurrentClub();
        Match match = manager.getScheduledMatches().stream().filter(m -> id.equals(m.getId())).findFirst().get();
        assertEquals(terms, match.getFriendlyTerms());
        boolean managerHome = manager.getId().equals(match.getHomeClubId());
        Club home = managerHome ? manager : game.getClubById(match.getHomeClubId());
        Club away = managerHome ? game.getClubById(match.getAwayClubId()) : manager;
        match.setMatchRevenue(new BigDecimal("1.00"));
        BigDecimal paid = FriendlyGuarantee.book(game, match, home, away);
        assertEquals(terms.take(new BigDecimal("1.00")), paid, "the terms of the letter are booked, not the economy's");
    }

    @Test
    void anOfferNotAnsweredByItsDayLapses() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = firstOffer(game, arranger);
        assertNotNull(letter);
        Long id = ((Number) letter.getActionData()).longValue();
        FixtureOffer offer = FixtureOffers.of(game, id);
        LocalDate by = offer.getAnswerBy().toLocalDate();

        assertEquals(0, FixtureOffers.lapse(game, by), "still open on its last day");
        assertTrue(offer.isOpen());
        assertEquals(1, FixtureOffers.lapse(game, by.plusDays(1)));
        assertEquals(FixtureOffer.LAPSED, offer.getStatus());
        assertFalse(offer.isOpen());
    }

    @Test
    void aiClubsOfferAndAnswerThroughTheSameFunctions() {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(MONDAY.atStartOfDay());
        FriendlyArranger arranger = new FriendlyArranger(application);
        Club manager = game.getCurrentClub();
        java.util.List<Match> fixed = arranger.arrangeAiFriendlies();
        assertFalse(fixed.isEmpty(), "AI clubs fixed friendlies");
        for (Match m : fixed) {
            FixtureOffer o = FixtureOffers.of(game, m.getId());
            assertNotNull(o, "each went through an offer record");
            assertEquals(FixtureOffer.ACCEPTED, o.getStatus());
            assertNotNull(m.getFriendlyTerms());
            assertFalse(manager.getId().equals(o.getFromClubId()) || manager.getId().equals(o.getToClubId()));
        }
    }

    @Test
    void termsComeFromTheirOwnStream() {
        SaveGame game = NewGameFixture.newGame(application);
        Club visitor = game.getAllClubs().get(1);
        LocalDate day = MONDAY.plusDays(12);
        var root = Futtoboru.randomOf(application);
        FriendlyTerms a = FixtureOffers.termsFor(game, visitor, day, root.fork("fixture-offer:1:" + day));
        FriendlyTerms b = FixtureOffers.termsFor(game, visitor, day, root.fork("fixture-offer:1:" + day));
        assertEquals(a.getGuaranteeShillings(), b.getGuaranteeShillings());
        assertEquals(a.getSharePercent(), b.getSharePercent());
    }
}
