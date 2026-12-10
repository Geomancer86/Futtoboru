package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.recruitment.AskingPrice;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * SIGN-UX-02, headless at 1280x720 and 960x540: the bid form and the terms form each carry "Make a fair offer" and the
 * likely-answer band (words, stars, a why line), and the click fills in the engine's own price.
 */
@Tag("slow")
class FairOfferLayoutTest extends ScreenHarness {

    private static final float[][] SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    @Test
    void theBidFormOffersAFairOfferAndItsBand() {
        SaveGame game = NewGameFixture.newGame(application);
        Club villa = null;
        for (Club c : game.getAllClubs()) {
            if ("aston-villa".equals(c.getDataId())) {
                villa = c;
            }
        }
        LocalDateTime day = LocalDateTime.of(1894, 10, 1, 9, 0);
        game.setGameDate(day);
        Player theirs = villa.getPlayers().get(villa.getPlayers().size() - 1);
        BidForm.reset();
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable[] form = new VisTable[1];
                Runnable[] rebuild = new Runnable[1];
                rebuild[0] = () -> {
                    form[0] = BidForm.form(game, game.getCurrentClub(), theirs, day, rebuild[0]);
                };
                rebuild[0].run();
                String where = where("bid form", size);
                place(stage, size, form[0]);
                assertNotNull(form[0].findActor(FairOfferView.BUTTON), where);
                assertNotNull(form[0].findActor(FairOfferView.ODDS), where);
                Label why = form[0].findActor(FairOfferView.WHY);
                assertNotNull(why, where);
                assertFalse(why.getText().toString().contains("signux02_"), why.getText().toString());
                assertFits(stage, form[0], where);
                // one click: the offer is the seller's own asking price, and the band says they take it
                press(buttonLabelled(form[0], "Make a fair offer"));
                rebuild[0].run();
                place(stage, size, form[0]);
                Label offer = form[0].findActor("bid-offer");
                AskingPrice.Ask ask = AskingPrice.of(game, villa, theirs, day.toLocalDate());
                assertTrue(offer.getText().toString().contains(
                        com.rndmodgames.futtoboru.engine.recruitment.TransferMoney.sellerText(game.getCurrentClub(), villa,
                                ask.pence(), day.toLocalDate())), offer.getText().toString());
                assertTrue(((Label) form[0].findActor(FairOfferView.WHY)).getText().toString().contains("will take this fee"));
                assertFits(stage, form[0], where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theBandAgreesWithARealBid() {
        SaveGame game = NewGameFixture.newGame(application);
        Club villa = null;
        for (Club c : game.getAllClubs()) {
            if ("aston-villa".equals(c.getDataId())) {
                villa = c;
            }
        }
        LocalDateTime now = LocalDateTime.of(1894, 10, 1, 9, 0);
        game.setGameDate(now);
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new java.math.BigDecimal("900000"));
        int checked = 0;
        java.util.Set<com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Odds> seen = new java.util.HashSet<>();
        for (int share : new int[] { 100, 90, 80, 70, 60, 45, 100, 85, 75, 65 }) {
            Player target = villa.getPlayers().get(Math.min(villa.getPlayers().size() - 1, 4 + checked % 6));
            AskingPrice.Ask ask = AskingPrice.of(game, villa, target, now.toLocalDate());
            if (!ask.willSell() || villa.getContractForPlayer(target.getId()) == null) {
                continue;
            }
            int offer = (int) Math.max(240, Math.round(ask.pence() * share / 100.0 / 240) * 240);
            var read = com.rndmodgames.futtoboru.engine.recruitment.FairOffer.feeRead(game, mine, villa, target, offer,
                    now.toLocalDate());
            var real = com.rndmodgames.futtoboru.engine.recruitment.OpenBid.bid(game, mine, villa, target, offer, null, now);
            switch (real.outcome()) {
                case ACCEPTED:
                    assertEquals(com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Odds.SURE, read.odds(), share + "%");
                    break;
                case COUNTER:
                    assertEquals(com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Odds.CLOSE, read.odds(), share + "%");
                    break;
                case REFUSED:
                    assertEquals(com.rndmodgames.futtoboru.engine.recruitment.FairOffer.Odds.REFUSE, read.odds(), share + "%");
                    break;
                default:
                    continue; // the buyer's own purse: an answer the seller's band does not speak for
            }
            seen.add(read.odds());
            checked++;
        }
        assertTrue(checked >= 3 && seen.size() >= 2, "real bids compared: " + checked + " " + seen);
    }

    @Test
    void theTermsFormOffersAFairOfferAndItsBand() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        if (CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId()).isEmpty()) {
            CandidatePools.afterDay(save, save.getGameDate(), Futtoboru.randomOf(application));
        }
        List<Candidate> men = CandidatePools.inRegion(save, CandidatePools.regionOf(mine).dataId());
        assertFalse(men.isEmpty());
        Player man = men.get(0).getPlayer();
        LocalDateTime day = save.getGameDate();
        Offer draft = Signings.draft(save, mine, man, day);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable f = SigningForm.form(save, mine, man, draft, null, day, Futtoboru.randomOf(application),
                        r -> { }, () -> { }, () -> { });
                String where = where("terms form", size);
                place(stage, size, f);
                assertNotNull(f.findActor(FairOfferView.BUTTON), where);
                assertNotNull(f.findActor(FairOfferView.ODDS), where);
                assertNotNull(f.findActor(FairOfferView.WHY), where);
                assertFalse(((Label) f.findActor(FairOfferView.WHY)).getText().toString().contains("signux02_"));
                assertFits(stage, f, where);
            } finally {
                stage.dispose();
            }
        }
        // the click fills in the engine's fair wage
        Signings.setKind(draft, true);
        draft.setWeeklyPence(12);
        VisTable f = SigningForm.form(save, mine, man, draft, null, day, Futtoboru.randomOf(application), r -> { },
                () -> { }, () -> { });
        press(buttonLabelled(f, "Make a fair offer"));
        assertEquals(com.rndmodgames.futtoboru.engine.recruitment.FairOffer.fairShillings(save, mine, man,
                day.toLocalDate()) * 12, draft.getWeeklyPence());
    }
}
