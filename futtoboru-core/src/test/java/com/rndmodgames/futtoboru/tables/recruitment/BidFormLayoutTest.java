package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** GP-01b, headless: the bid form on another club's man (fee era) reads in words and fits 1280x720 and 960x540. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class BidFormLayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    @Test
    void theBidFormShowsItsOfferAndFits() {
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
        for (float[] size : PAGE_SIZES) {
            Stage stage = stage();
            try {
                VisTable form = BidForm.form(game, game.getCurrentClub(), theirs, day, () -> { });
                assertNotNull(form, where("bid form", size));
                place(stage, size, form);
                Label offer = (Label) form.findActor("bid-offer");
                assertNotNull(offer);
                String text = offer.getText().toString();
                assertTrue(text.startsWith("You offer a fee of ") && !text.contains("gp01b_"), text);
                assertNotNull(form.findActor(BidForm.SEND));
                assertFits(stage, form, where("bid form", size));
            } finally {
                stage.dispose();
            }
        }
    }
}
