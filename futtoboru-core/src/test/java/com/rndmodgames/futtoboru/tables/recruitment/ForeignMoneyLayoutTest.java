package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import com.rndmodgames.futtoboru.engine.recruitment.MarketVerdict;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMoney;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ForeignMoneyCell;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * POL-07, headless at 1280x720 and 2560x1440: a fee in another club's money reads in ours in normal type with theirs
 * after it in small type, on the transfer market and on the offer; a fee in one money has no small part; nothing runs
 * past the window or a narrow column.
 */
@Tag("slow")
class ForeignMoneyLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 2560, 1440, 1 } };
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
        assertNotNull(own);
    }

    private Club argentine() {
        Club c = new Club();
        c.setId(save.getIdAllocator().nextId());
        c.setDataId("pol07-boca");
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

    private static MarketVerdict.Verdict verdict() {
        return new MarketVerdict.Verdict(MarketVerdict.Eligibility.MAY_COME, null, 0.6, 3, null);
    }

    private static void inWindow(Stage stage, Label l, String where) {
        float[] b = bounds(l);
        assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window " + b[0] + ".." + b[2]);
    }

    @Test
    void theMarketFeeReadsInOursWithTheirsSmallAfterIt() {
        Club boca = argentine();
        LocalDate day = OCT_1965.toLocalDate();
        int fee = 20000 * 240;
        String theirs = AbroadCard.feeTheirs(mine, boca, fee, day);
        assertNotNull(theirs);
        assertTrue(theirs.contains("m$n"), theirs);
        assertNull(AbroadCard.feeTheirs(mine, mine, fee, day), "one money: nothing small");
        assertNull(AbroadCard.feeTheirs(mine, boca, null, day), "no fee");
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                VisTable line = MarketWords.line(verdict(), 0.5, AbroadCard.feeText(mine, boca, fee, day), "tip", theirs);
                place(stage, size, line);
                String where = where("market fee", size);
                Label ours = line.findActor(MarketWords.FEE);
                Label small = line.findActor(ForeignMoneyCell.THEIRS);
                assertNotNull(ours, where);
                assertNotNull(small, where + ": the small part");
                assertTrue(small.getText().toString().contains(theirs), where + ": " + small.getText());
                assertTrue(small.getStyle().font.getScaleY() <= ours.getStyle().font.getScaleY() && small.getStyle() != ours.getStyle(), where + ": small type");
                
                inWindow(stage, ours, where);
                inWindow(stage, small, where);
                assertFits(stage, line, where);
            } finally {
                stage.dispose();
            }
        }
        save.getAllClubs().remove(boca);
    }

    @Test
    void aNarrowColumnStacksTheSmallPartInsteadOfClipping() {
        Stage stage = stage();
        try {
            Label fee = new com.rndmodgames.futtoboru.ui.WrapLabel("Fee £20,000 0s 0d");
            var cell = ForeignMoneyCell.of(fee, "$9,600,000.00 m$n", 60f);
            VisTable box = new VisTable();
            box.add(cell).left();
            place(stage, WINDOWS[0], box);
            Label small = box.findActor(ForeignMoneyCell.THEIRS);
            assertNotNull(small);
            assertTrue(bounds(small)[3] <= bounds(fee)[1] + EPS, "under ours, not beside it");
            inWindow(stage, small, "narrow");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theOfferShowsTheirsSmallAndAHomeOfferShowsNone() {
        Club boca = argentine();
        Approach a = new Approach(boca.getId(), mine.getId(), own.getId(), 40 * 12, OCT_1965, OCT_1965.plusDays(6));
        a.setId(save.getIdAllocator().nextId());
        a.setFeePence(20000 * 240);
        save.getApproaches().add(a);
        String theirs = TransferMoney.sellerPair(boca, mine, a.getFeePence(), OCT_1965.toLocalDate()).theirs();
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                VisTable row = SigningForm.approachActions(save, a, OCT_1965, () -> { });
                place(stage, size, row);
                String where = where("offer", size);
                Label small = row.findActor(ForeignMoneyCell.THEIRS);
                assertNotNull(small, where + ": theirs, small");
                assertTrue(small.getText().toString().contains(theirs), where + ": " + small.getText());
                assertTrue(small.getText().toString().contains("m$n"), where);
                assertTrue(small.getStyle().font != null, where);
                assertNotNull(row.findActor("fee-line"), where);
                inWindow(stage, small, where);
                assertFits(stage, row, where);
            } finally {
                stage.dispose();
            }
        }
        save.getApproaches().remove(a);
        save.getAllClubs().remove(boca);

        Club rival = save.getAllClubs().stream().filter(c -> !c.getId().equals(mine.getId())).findFirst().get();
        Approach home = new Approach(rival.getId(), mine.getId(), own.getId(), 40 * 12, OCT_1965, OCT_1965.plusDays(6));
        home.setId(save.getIdAllocator().nextId());
        home.setFeePence(20000 * 240);
        save.getApproaches().add(home);
        VisTable row = SigningForm.approachActions(save, home, OCT_1965, () -> { });
        assertNull(row.findActor(ForeignMoneyCell.THEIRS), "one money: nothing small");
        save.getApproaches().remove(home);
    }
}
