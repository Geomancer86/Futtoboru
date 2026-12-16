package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * INV-01 (AI side): an AI club's offer to the manager's club, still open when he leaves the club, is answered by the
 * club as an AI club the next day, and its record is closed: no fixture offer stays open past its day.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FixtureOfferLeftClubTests extends BaseTest {

    private static final LocalDate MONDAY = LocalDate.of(1888, 9, 3);

    @Test
    void anOfferToTheClubTheManagerLeftIsClosed() {
        SaveGame game = NewGameFixture.newGame(application);
        FriendlyArranger arranger = new FriendlyArranger(application);
        Message letter = null;
        for (int week = 0; week < 12 && letter == null; week++) {
            game.setGameDate(MONDAY.plusWeeks(week).atStartOfDay());
            arranger.arrangeAiFriendlies();
            for (Message m : game.getAllMessages()) {
                if (FriendlyArranger.MESSAGE_INVITATION.equals(m.getMessageType())) {
                    letter = m;
                }
            }
        }
        assertNotNull(letter, "an AI club invites the manager's club");
        Long id = ((Number) letter.getActionData()).longValue();
        FixtureOffer offer = FixtureOffers.of(game, id);
        assertTrue(offer.isOpen());
        Club proposer = game.getClubById(offer.getFromClubId());

        game.getOwner().setCurrentClubId(null); // dismissed with the letter unanswered
        game.setGameDate(game.getGameDate().plusDays(1));
        arranger.answerProposals(proposer);
        assertFalse(FixtureOffers.of(game, id).isOpen(), "the club answered as an AI club; the offer is closed");
    }
}
