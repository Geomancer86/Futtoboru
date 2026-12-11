package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.recruitment.FairOffer;
import com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Odds;

/** UXP-31: the stars and the note of the signing page follow the band of the rule the answer is made by. */
class SigningNoteTests {

    @Test
    void starsFollowTheBand() {
        assertEquals(5, SigningNote.manStars(new FairOffer.Read(Odds.SURE, null)));
        assertEquals(4, SigningNote.manStars(new FairOffer.Read(Odds.LIKELY, null)));
        assertEquals(3, SigningNote.manStars(new FairOffer.Read(Odds.CLOSE, null)));
        assertEquals(2, SigningNote.manStars(new FairOffer.Read(Odds.UNLIKELY, null)));
        assertEquals(1, SigningNote.manStars(new FairOffer.Read(Odds.REFUSE, null)));
    }

    @Test
    void noteNamesTheManAndTheVoteWhenInDoubt() {
        FairOffer.Read read = new FairOffer.Read(Odds.REFUSE, null);
        String quiet = SigningNote.note("Jack", read, new SigningNote.ClubRead(4, "x"));
        String doubtful = SigningNote.note("Jack", read, new SigningNote.ClubRead(2, "x"));
        assertTrue(quiet.contains("Jack"));
        assertTrue(doubtful.startsWith(quiet) && doubtful.length() > quiet.length());
    }
}
