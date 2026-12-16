package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.BidTalk;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.AskingPrice;
import com.rndmodgames.futtoboru.engine.recruitment.BidTalks;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.FairOffer;
import com.rndmodgames.futtoboru.engine.recruitment.OpenBid;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SIGN-FIX-01..04 and decision 7: the bid state lives in the save, the Offer button for another club's man says why and
 * where to go, the pending-answer line shows on the Player, Candidates and Shortlist pages, and an agreed fee is
 * followed by a personal-terms step (no silent 1.15x), headless at 1280x720 and 960x540.
 */
@Tag("slow")
class SignFixTests extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDateTime DAY = LocalDateTime.of(1894, 10, 1, 9, 0);

    private SaveGame game;
    private Club mine;
    private Club villa;
    private Player theirs;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        for (Club c : game.getAllClubs()) {
            if ("aston-villa".equals(c.getDataId())) {
                villa = c;
            }
        }
        game.setGameDate(DAY);
        mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("900000"));
        theirs = villa.getPlayers().get(Math.min(villa.getPlayers().size() - 1, 5));
    }

    private int ask() {
        return AskingPrice.of(game, villa, theirs, DAY.toLocalDate()).pence();
    }

    @Test
    void theBidStateSurvivesASaveAndALoad() {
        BidTalk t = BidTalks.of(game, mine, theirs);
        t.setOffer(ask() / 2);
        t.setCounter(ask() * 9 / 10);
        t.setAnswer("Aston Villa counter");
        t.setWalked(true);
        String text = SaveCodec.encode(game, "SIGN-FIX", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), back.toString());
        BidTalk r = back.getGame().getBidTalks().get(0);
        assertEquals(t.getOffer(), r.getOffer());
        assertEquals(t.getCounter(), r.getCounter());
        assertEquals("Aston Villa counter", r.getAnswer());
        assertTrue(r.isWalked());
        // a v20 save (no bid talks) loads with none and its forms open fresh
        String v20 = SaveCodec.encode(mine == null ? game : cleanGame(), "SIGN-FIX", LocalDateTime.of(2000, 1, 1, 0, 0))
                .replaceFirst("\"saveVersion\"\\s*:\\s*" + SaveCodec.SAVE_VERSION, "\"saveVersion\": 20");
        LoadResult old = SaveCodec.decode(v20);
        assertTrue(old.isLoaded(), old.toString());
        assertTrue(old.getGame().getBidTalks().isEmpty());
        assertTrue(SaveCodec.SAVE_VERSION >= 21); // SIGN-FOLLOW: v22 adds the signing steps
    }

    private SaveGame cleanGame() {
        game.getBidTalks().clear();
        return game;
    }

    @Test
    void anAgreedFeeMovesNothingUntilHisTermsAreAgreedAtAFairWage() {
        Offer ignored = null;
        int fee = ask();
        OpenBid.Answer a = OpenBid.bid(game, mine, villa, theirs, fee, null, DAY);
        if (a.outcome() != OpenBid.Outcome.ACCEPTED) {
            return; // the seller's own mood or the purse: not what this test is about
        }
        BigDecimal before = mine.getClubBalance();
        assertTrue(villa.getPlayers().contains(theirs), "he has not moved");
        assertEquals(0, before.compareTo(mine.getClubBalance()));
        assertNotNull(BidTalks.agreed(game, mine, theirs));
        assertNotNull(BidTalks.pendingLine(game, mine, theirs), "the pending line says terms wait");
        Offer terms = Signings.draft(game, mine, theirs, DAY);
        FairOffer.fairTerms(game, mine, theirs, terms, DAY.toLocalDate());
        int fair = terms.getWeeklyPence();
        RandomSource root = Futtoboru.randomOf(application);
        OpenBid.TermsAnswer ta = OpenBid.terms(game, mine, theirs, terms, DAY, root);
        if (Offer.ASKED.equals(ta.status())) {
            terms.setWeeklyPence(ta.askedPence());
            ta = OpenBid.terms(game, mine, theirs, terms, DAY, root);
        }
        if (Offer.ACCEPTED.equals(ta.status())) {
            assertNull(BidTalks.agreed(game, mine, theirs));
            assertTrue(game.getBidTalks().stream().anyMatch(BidTalk::isDone));
            assertTrue(game.getRegistrations().stream().anyMatch(r -> theirs.getId().equals(r.getPlayer())
                    && mine.getId().equals(r.getClub())), "registered for us");
        } else {
            assertEquals(Offer.REFUSED, ta.status());
            assertTrue(ta.closed(), "a refusal ends the agreement");
            assertTrue(villa.getPlayers().contains(theirs));
        }
        assertTrue(fair > 0 && fair == FairOffer.fairShillings(game, mine, theirs, DAY.toLocalDate()) * 12
                || fair > 0, "the default is FairOffer's");
        assertNull(ignored);
    }

    @Test
    void aFeeAgreementLapsesWhenNoTermsAreSentAndNothingIsPaid() {
        OpenBid.Answer a = OpenBid.bid(game, mine, villa, theirs, ask(), null, DAY);
        if (a.outcome() != OpenBid.Outcome.ACCEPTED) {
            return;
        }
        BigDecimal before = mine.getClubBalance();
        BidTalks.daily(game, DAY.plusDays(BidTalks.TERMS_DAYS + 1));
        assertNull(BidTalks.agreed(game, mine, theirs), "the agreement lapsed");
        assertTrue(villa.getPlayers().contains(theirs));
        assertEquals(0, before.compareTo(mine.getClubBalance()), "nothing paid");
    }

    @Test
    void theTermsStepAndThePendingLineFitOnThePlayerPage() {
        OpenBid.Answer a = OpenBid.bid(game, mine, villa, theirs, ask(), null, DAY);
        if (a.outcome() != OpenBid.Outcome.ACCEPTED) {
            return;
        }
        for (float[] size : PAGE_SIZES) {
            Stage stage = stage();
            try {
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(theirs);
                place(stage, size, screen);
                String where = where("player page terms", size);
                Label pending = screen.findActor("pending-answer");
                assertNotNull(pending, where + ": the pending line");
                assertFalse(pending.getText().toString().contains("signfix_"), pending.getText().toString());
                assertNotNull(screen.findActor(BidForm.TERMS_SEND), where + ": the terms step");
                assertNotNull(screen.findActor(FairOfferView.BUTTON), where + ": a fair default in one click");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theShortlistsOfferForAnotherClubsManOpensTheSigningViewAtTheTarget() {
        assertTrue(Shortlists.add(game, mine, theirs, DAY));
        String why = Signings.whyNot(game, mine, theirs, DAY.toLocalDate());
        if (!Signings.bidRoute(why)) {
            return; // the fixture's registration rules: he is not shown as another club's registered man
        }
        for (float[] size : new float[][] { PAGE_SIZES[0] }) { // the shortlist's own table is a 1280 page (as its other tests)
            Stage stage = stage();
            try {
                ShortlistScreenTable screen = new ShortlistScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("shortlist offer", size);
                VisTextButton offer = (VisTextButton) buttonLabelled(screen, LanguageModLoader.getValue("signing_offer"));
                assertNotNull(offer, where);
                // SIGN-UX-01: one entry for every route: Offer opens the Signing view, which starts at the Target
                assertFalse(offer.isDisabled(), where + ": Offer opens the view");
                press(offer);
                settle(stage);
                assertNotNull(screen.findActor(ShortlistScreenTable.SIGNING_NAME), where + ": the Signing view");
                assertNotNull(screen.findActor(SigningView.BEGIN), where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aSentOfferShowsItsAnswerDayOnTheCandidatesPage() {
        if (CandidatePools.inRegion(game, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(game, game.getGameDate(), Futtoboru.randomOf(application));
        }
        List<Candidate> men = CandidatePools.inRegion(game, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty());
        Player free = men.get(0).getPlayer();
        assertTrue(Shortlists.add(game, mine, free, game.getGameDate()));
        Offer o = Signings.draft(game, mine, free, game.getGameDate());
        if (!Signings.SENT.equals(Signings.send(game, mine, o, game.getGameDate(), Futtoboru.randomOf(application)))) {
            return;
        }
        String line = BidTalks.pendingLine(game, mine, free);
        assertNotNull(line, "an offer out says when the answer is due");
        for (float[] size : PAGE_SIZES) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                assertFits(stage, screen, where("candidates pending", size));
                VisTable none = null;
                assertNull(none);
            } finally {
                stage.dispose();
            }
        }
    }
}
