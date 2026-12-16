package com.rndmodgames.futtoboru.engine.morale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.FanStanding;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers;
import com.rndmodgames.futtoboru.system.SaveGame;

/** GP-02: a discontented man asks to be sold; list him, or refuse (costs); AI clubs decide by one rule. */
@Tag("slow") // D111: 24 s, over the 2 s of a per-merge test
class TransferRequestsTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1888, 11, 5, 4, 0);
    private SaveGame game;
    private Club preston;
    private Player man;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        man = preston.getPlayers().get(4);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setLowSince(null);
            p.setAwayUntil(null);
        }
        game.getUnrestRequests().clear();
    }

    @Test
    void aDiscontentedManAsksAndAContentOneDoesNot() {
        // FIX-REQUESTS-FLOOD: low spirits alone are no cause: a wage far short of his worth is his reason
        preston.getContractForPlayer(man.getId()).setWeeklyWage(com.rndmodgames.futtoboru.data.ContractBand.ofShillings(1)); // paid, but far under any 1888 ask
        assertNull(TransferRequests.discontent(game, preston, man, MONDAY), "content at the level");
        man.setSpirits(10.0);
        assertNotNull(TransferRequests.discontent(game, preston, man, MONDAY));
        UnrestRequest r = null;
        for (int week = 0; week < 20 && r == null; week++) {
            man.setSpirits(10.0);
            r = TransferRequests.weekly(game, preston, MONDAY.plusWeeks(week), application.random(),
                    application.getGameEngine().getMessageManager());
        }
        assertNotNull(r, "he asks within twenty weeks");
        assertEquals(UnrestRequest.TRANSFER, r.getKind());
        assertNotNull(r.getLetterId(), "the player's club gets a letter");
        assertTrue(r.isOpen());
    }

    @Test
    void listingPutsHimOnTheListAtHisAskingPrice() {
        man.setSpirits(10.0);
        UnrestRequest r = TransferRequests.raise(game, preston, man, TransferRequests.BIGGER_CLUB, MONDAY,
                application.random(), application.getGameEngine().getMessageManager());
        double before = Spirits.of(man);
        assertNull(UnrestRequests.answer(game, r, UnrestRequests.Answer.LIST, MONDAY, null));
        assertTrue(OpenToOffers.isOpen(preston, man));
        assertTrue(Spirits.of(man) > before);
        assertEquals("LIST", r.getAnswer());
        assertFalse(com.rndmodgames.futtoboru.engine.recruitment.AskingPrice
                .of(game, preston, man, MONDAY.toLocalDate()).willNotSell(), "listed: his price is his asking price");
    }

    @Test
    void refusingCostsSpiritsTheTeamAndAFavouritesCrowd() {
        man.setSpirits(30.0);
        man.setFans(new FanStanding(0, TransferRequests.FAVOURITE_TIER));
        Player other = preston.getPlayers().get(5);
        double otherBefore = Spirits.of(other);
        int mood = Supporters.of(preston).getMood();
        UnrestRequest r = TransferRequests.raise(game, preston, man, TransferRequests.BIGGER_CLUB, MONDAY,
                application.random(), application.getGameEngine().getMessageManager());
        assertNull(UnrestRequests.answer(game, r, UnrestRequests.Answer.REFUSE, MONDAY, null));
        assertEquals(30.0 + TransferRequests.REFUSE_SHIFT, Spirits.of(man), 1e-9);
        assertEquals(otherBefore + TransferRequests.TEAM_SHIFT, Spirits.of(other), 1e-9);
        assertEquals(mood - TransferRequests.CROWD_DIP, Supporters.of(preston).getMood());
        assertFalse(OpenToOffers.isOpen(preston, man));
        assertFalse(r.isOpen());
    }

    /** GAPS-1: a youth-minded AI manager keeps an under-21 requester that a cautious one would list */
    @Test
    void aYouthMindedClubKeepsAnUnder21RequesterACautiousOneLists() {
        Club ai = game.getAllClubs().stream().filter(c -> c != preston && c.getPlayers().size() > 13).findFirst()
                .orElseThrow();
        Player spare = null;
        for (Player p : ai.getPlayers()) {
            if (TransferRequests.rank(ai, p) == ai.getPlayers().size() - 1) {
                spare = p;
            }
        }
        spare.getPerson().setBirthDate(game.getGameDate().minusYears(19));
        if (ai.getBoard() == null) {
            ai.setBoard(new com.rndmodgames.futtoboru.data.BoardBook());
        }
        ai.getBoard().setManagerTrait("cautious");
        // the dressing room must not hold the line: a cautious club lists a spare man
        UnrestRequests.Answer cautious = TransferRequests.advise(game, ai, spare);
        ai.getBoard().setManagerTrait(com.rndmodgames.futtoboru.engine.recruitment.AiOffers.YOUTH_MINDED);
        assertEquals(UnrestRequests.Answer.REFUSE, TransferRequests.advise(game, ai, spare));
        spare.getPerson().setBirthDate(game.getGameDate().minusYears(25));
        assertEquals(cautious, TransferRequests.advise(game, ai, spare), "a man of 25 is judged as any other");
    }

    @Test
    void anAiClubListsAManItCanSpareAndRefusesAKeyMan() {
        Club ai = game.getAllClubs().stream().filter(c -> c != preston && c.getPlayers().size() > 13).findFirst()
                .orElseThrow();
        Player key = null;
        Player spare = null;
        for (Player p : ai.getPlayers()) {
            int rank = TransferRequests.rank(ai, p);
            if (rank == 0) {
                key = p;
            } else if (rank == ai.getPlayers().size() - 1) {
                spare = p;
            }
        }
        assertEquals(UnrestRequests.Answer.REFUSE, TransferRequests.advise(game, ai, key));
        UnrestRequest r = TransferRequests.raise(game, ai, spare, TransferRequests.BIGGER_CLUB, MONDAY,
                application.random(), application.getGameEngine().getMessageManager());
        assertFalse(r.isOpen(), "an AI club answers at once");
        assertEquals(TransferRequests.advise(game, ai, spare).name(), r.getAnswer());
        assertNull(r.getLetterId());
    }
}
