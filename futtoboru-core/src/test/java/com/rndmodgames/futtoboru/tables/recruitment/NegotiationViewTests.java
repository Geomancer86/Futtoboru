package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;

/** NEG-UX: the words and stars of an offer against his ask, and the wage the form opens at. */
class NegotiationViewTests {

    private static Club club(int bandPence) {
        Club club = new Club();
        ClubCommittee c = new ClubCommittee();
        c.setWageBandPence(bandPence);
        club.setCommittee(c);
        return club;
    }

    @Test
    void theOfferAgainstHisAskGivesAWordAndStars() {
        assertEquals("negotiation_word_far", NegotiationView.standing(10 * 12, 35).wordKey());
        assertEquals(2, NegotiationView.standing(10 * 12, 35).halves());
        assertEquals("negotiation_word_short", NegotiationView.standing(28 * 12, 35).wordKey());
        assertEquals("negotiation_word_close", NegotiationView.standing(34 * 12, 35).wordKey());
        assertEquals("negotiation_word_fair", NegotiationView.standing(35 * 12, 35).wordKey());
        assertEquals("negotiation_word_generous", NegotiationView.standing(45 * 12, 35).wordKey());
        assertEquals(10, NegotiationView.standing(45 * 12, 35).rating().lo());
        assertNull(NegotiationView.standing(30 * 12, 0));
    }

    @Test
    void theStarsNeverFallWhenTheOfferRises() {
        int last = 0;
        for (int s = 1; s <= 60; s++) {
            int halves = NegotiationView.standing(s * 12, 35).halves();
            assertTrue(halves >= last, "stars rise with the offer at " + s);
            last = halves;
        }
    }

    @Test
    void theSuggestedWageIsHisAskHeldToTheBand() {
        assertEquals(30 * 12, NegotiationView.suggestedPence(30, club(40 * 12)));
        assertEquals(40 * 12, NegotiationView.suggestedPence(55, club(40 * 12)));
    }
}
