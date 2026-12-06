package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMoney;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-09, headless at 1280x720 and 960x540: an Argentine club's fee for one of our men reads in our pounds on the
 * approach, with the original in pesos and the day's rate on a line under it, inside the window; a fee from an English
 * club has no such line.
 */
@Tag("slow")
class FeeCurrencyLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final LocalDateTime OCT_1965 = LocalDateTime.of(1965, 10, 4, 12, 0);

    private SaveGame save;
    private Club mine;
    private Player own;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        for (Player p : mine.getPlayers()) {
            if (own == null && p != null && p.getId() != null && mine.getContractForPlayer(p.getId()) != null) {
                own = p;
            }
        }
        assertNotNull(own, "the club has a man under contract");
    }

    private Club argentine() {
        Club c = new Club();
        c.setId(save.getIdAllocator().nextId());
        c.setDataId("trf09-boca");
        c.setName("Boca Juniors");
        Country ar = new Country();
        ar.setDataId("argentina");
        ar.setCurrency(new Currency("$", "m$n", new BigDecimal("11.45"), new BigDecimal("5.04")));
        c.setCountry(ar);
        c.setBookCurrency("ars-mn");
        c.setClubBalance(new BigDecimal("1000000"));
        save.getAllClubs().add(c);
        return c;
    }

    private Approach approach(Club rival) {
        Approach a = new Approach(rival.getId(), mine.getId(), own.getId(), 40 * 12, OCT_1965, OCT_1965.plusDays(6));
        a.setId(save.getIdAllocator().nextId());
        a.setFeePence(20000 * 240);
        save.getApproaches().add(a);
        return a;
    }

    private static void inWindow(Stage stage, Label l, String where) {
        float[] b = bounds(l);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    @Test
    void aFeeFromAbroadReadsInOurMoneyWithTheOriginalUnderIt() {
        Club boca = argentine();
        Approach a = approach(boca);
        String ours = TransferMoney.sellerText(boca, mine, a.getFeePence(), OCT_1965.toLocalDate());
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                VisTable row = SigningForm.approachActions(save, a, OCT_1965, () -> { });
                place(stage, size, row);
                String where = where("fee from abroad 1965", size);
                Label fee = row.findActor("fee-line");
                assertNotNull(fee, where + ": the fee");
                assertTrue(fee.getText().toString().contains(ours), where + ": in our money: " + fee.getText());
                Label original = row.findActor(SigningForm.FEE_ORIGINAL);
                assertNotNull(original, where + ": the original line");
                String text = original.getText().toString();
                assertTrue(text.contains("m$n") && text.contains("Boca Juniors"), where + ": " + text);
                assertFalse(text.contains("trf09_"), where + ": no raw key");
                inWindow(stage, fee, where);
                inWindow(stage, original, where);
                assertTrue(text(row).contains(LanguageModLoader.getValue("fee_accept")), where);
                assertFits(stage, row, where);
                assertEveryButtonListens(row, where);
            } finally {
                stage.dispose();
            }
        }
        save.getApproaches().remove(a);
        save.getAllClubs().remove(boca);
    }

    @Test
    void aFeeFromHomeHasNoOriginalLine() {
        Club rival = save.getAllClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().get();
        Approach a = approach(rival);
        VisTable row = SigningForm.approachActions(save, a, OCT_1965, () -> { });
        assertNotNull(row.findActor("fee-line"));
        assertNull(row.findActor(SigningForm.FEE_ORIGINAL), "one money: nothing to convert");
        save.getApproaches().remove(a);
    }
}
