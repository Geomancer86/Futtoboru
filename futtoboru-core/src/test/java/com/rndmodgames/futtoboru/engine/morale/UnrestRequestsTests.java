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
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.recruitment.OpenToOffers;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** MOR-02: a man long low writes with his reason; each answer uses the existing action; the default and AI clubs. */
@Tag("slow") // D111: 37 s, over the 2 s of a per-merge test
class UnrestRequestsTests extends BaseTest {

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
            p.setInjury(null);
            p.setLowSince(null);
            p.setAwayUntil(null);
            p.setLastWordOn(null);
        }
        game.getUnrestRequests().clear();
        game.getPromises().clear();
    }

    private MessageManager messages() {
        return application.getGameEngine().getMessageManager();
    }

    private UnrestRequest request(String kind) {
        man.setSpirits(5.0);
        return UnrestRequests.raise(game, preston, man, kind, MONDAY, application.random(), messages());
    }

    @Test
    void aManLowForFourWeeksWritesWithAReasonAndTheLetterNeedsAReply() {
        // FIX-REQUESTS-FLOOD: low spirits alone are no cause: a wage far short of his worth is his reason
        preston.getContractForPlayer(man.getId()).setWeeklyWage(com.rndmodgames.futtoboru.data.ContractBand.ofShillings(1)); // paid, but far under any 1888 ask
        man.setSpirits(5.0);
        UnrestRequest made = null;
        for (int week = 0; week < 20 && made == null; week++) {
            LocalDateTime day = MONDAY.plusWeeks(week);
            man.setSpirits(5.0);
            made = UnrestRequests.weekly(game, preston, day, application.random(), messages());
            if (week == 0) {
                assertNull(made, "the first Monday only starts the count");
                assertEquals(day, man.getLowSince());
            }
            if (week < 4) {
                assertNull(made, "not low long enough in week " + week);
            }
        }
        assertNotNull(made, "he writes within twenty weeks (a half chance a week)");
        final UnrestRequest asked = made;
        assertEquals(man.getId(), asked.getPlayerId());
        assertNotNull(asked.getReason());
        Message letter = game.getAllMessages().stream().filter(m -> asked.getLetterId() != null
                && asked.getLetterId().equals(m.getId())).findFirst().orElseThrow();
        assertEquals(UnrestRequests.MSG_REQUEST, letter.getMessageType());
        assertTrue(ReplyMarks.awaiting(game, letter, asked.getRaisedOn().toLocalDate()));
        assertEquals(asked, UnrestRequests.ofLetter(game, letter));
    }

    @Test
    void theReasonIsTheBiggestMover() {
        preston.getContractForPlayer(man.getId()).setWeeklyWage(new java.math.BigDecimal("1000"));
        // no matches, wage met: no reason to name
        assertEquals(UnrestRequests.GENERAL, UnrestRequests.reasonOf(game, preston, man, MONDAY));
        // a promise broken lately is his reason
        com.rndmodgames.futtoboru.data.WordPromise w = new com.rndmodgames.futtoboru.data.WordPromise();
        w.setId(1L);
        w.setClubId(preston.getId());
        w.setPlayerId(man.getId());
        w.setState(com.rndmodgames.futtoboru.data.WordPromise.BROKEN);
        w.setClosedOn(MONDAY.minusDays(3));
        game.getPromises().add(w);
        assertEquals(UnrestRequests.BROKEN_PROMISE, UnrestRequests.reasonOf(game, preston, man, MONDAY));
        // a wage far short of what he asked outweighs it
        preston.getContractForPlayer(man.getId()).setWeeklyWage(com.rndmodgames.futtoboru.data.ContractBand.ofShillings(1)); // paid, but far under any 1888 ask
        assertEquals(UnrestRequests.WAGE, UnrestRequests.reasonOf(game, preston, man, MONDAY));
    }

    @Test
    void releaseHimLetsHimGo() {
        UnrestRequest r = request(UnrestRequest.RELEASE);
        int men = preston.getPlayers().size();
        assertNull(UnrestRequests.answer(game, r, UnrestRequests.Answer.RELEASE, MONDAY, messages()));
        assertEquals(men - 1, preston.getPlayers().size());
        assertEquals("RELEASE", r.getAnswer());
    }

    @Test
    void betterTermsRaisesHisWageAndLiftsHim() {
        UnrestRequest r = request(UnrestRequest.RELEASE);
        java.math.BigDecimal before = preston.getContractForPlayer(man.getId()).getWeeklyWage();
        String why = UnrestRequests.answer(game, r, UnrestRequests.Answer.TERMS, MONDAY, messages());
        if (why == null) {
            assertTrue(preston.getContractForPlayer(man.getId()).getWeeklyWage().compareTo(before) > 0);
            assertEquals(9.0, Spirits.of(man), 0.0001);
            assertFalse(r.isOpen());
        } else {
            assertTrue(r.isOpen(), "a failed action leaves the letter open: " + why);
        }
    }

    @Test
    void promiseAPlaceOpensAPromise() {
        UnrestRequest r = request(UnrestRequest.RELEASE);
        assertNull(UnrestRequests.answer(game, r, UnrestRequests.Answer.PROMISE, MONDAY, messages()));
        assertNotNull(Words.openPromise(game, man));
        assertEquals(10.0, Spirits.of(man), 0.0001);
        assertNull(man.getLowSince());
    }

    @Test
    void listHimOpensHimToOffers() {
        UnrestRequest r = request(UnrestRequest.RELEASE);
        assertNull(UnrestRequests.answer(game, r, UnrestRequests.Answer.LIST, MONDAY, messages()));
        assertTrue(OpenToOffers.isOpen(preston, man));
        assertEquals(7.0, Spirits.of(man), 0.0001);
    }

    @Test
    void refusingCostsSpiritsAndAManWhoSaidHomeGoesAwayThenComesBack() {
        UnrestRequest r = request(UnrestRequest.HOME);
        assertNull(UnrestRequests.answer(game, r, UnrestRequests.Answer.REFUSE, MONDAY, messages()));
        assertEquals(0.0, Spirits.of(man), 0.0001);
        assertFalse(TeamSheets.isAvailable(man));
        assertEquals(Availability.Reason.AWAY, TeamSheets.reasonOut(man));
        assertFalse(Availability.isAvailable(man, MONDAY.plusDays(UnrestRequests.AWAY_DAYS)));
        UnrestRequests.daily(game, MONDAY.plusDays(UnrestRequests.AWAY_DAYS + 1), null, messages());
        assertTrue(TeamSheets.isAvailable(man));
        assertNull(man.getAwayUntil());
    }

    @Test
    void anUnansweredLetterTakesTheDefaultAfterTheReplyDays() {
        UnrestRequest r = request(UnrestRequest.RELEASE);
        assertTrue(r.isOpen());
        UnrestRequests.daily(game, MONDAY.plusDays(UnrestRequests.REPLY_DAYS), null, messages());
        assertTrue(r.isOpen(), "the reply-by day itself is still open");
        UnrestRequests.daily(game, MONDAY.plusDays(UnrestRequests.REPLY_DAYS + 1), null, messages());
        assertEquals("REFUSE", r.getAnswer());
    }

    @Test
    void anAiClubAnswersAtOnceByTheSameFunction() {
        Club other = game.getAllClubs().stream().filter(c -> !c.getId().equals(preston.getId())
                && !TeamSheets.isManaged(c, game)).findFirst().orElseThrow();
        Player p = other.getPlayers().get(2);
        p.setSpirits(5.0);
        UnrestRequest r = UnrestRequests.raise(game, other, p, UnrestRequest.RELEASE, MONDAY, application.random(),
                messages());
        assertFalse(r.isOpen(), "answered when raised");
        assertNull(r.getLetterId());
        UnrestRequests.Answer a = UnrestRequests.advise(game, r, application.random());
        assertEquals(a, UnrestRequests.advise(game, r, application.random()), "same stream, same advice");
    }

    @Test
    void saveRoundTripKeepsRequestsAndTheMansFields() {
        UnrestRequest r = request(UnrestRequest.HOME);
        man.setLowSince(MONDAY.minusDays(30));
        UnrestRequests.answer(game, r, UnrestRequests.Answer.REFUSE, MONDAY, messages());
        String text = SaveCodec.encode(game, "MOR-02", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(1, back.getUnrestRequests().size());
        UnrestRequest b = back.getUnrestRequests().get(0);
        assertEquals(man.getId(), b.getPlayerId());
        assertEquals("REFUSE", b.getAnswer());
        assertEquals(UnrestRequest.HOME, b.getKind());
        assertEquals(r.getReason(), b.getReason());
        Player back4 = back.getCurrentClub().getPlayers().get(4);
        assertEquals(man.getAwayUntil(), back4.getAwayUntil());
        assertEquals(MONDAY.minusDays(30), back4.getLowSince());
        assertNull(back.getCurrentClub().getPlayers().get(0).getAwayUntil());
        NewGameFixture.bind(application, game);
    }
}
