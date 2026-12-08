package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** FIX-START-TERMS-MN (D31): a pack's m$n wage bill is fitted in pounds once, so the opening terms need no 480x rescale. */
class FixStartTermsMnTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1965, 1, 15);

    @Test
    void anMnBillIsTurnedToPoundsSoTheOneConversionGivesTheBillBack() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club club = new Club();
        club.setCountry(db.getCountryByDataId("argentina"));
        BigDecimal bill = new BigDecimal("2600000");
        BigDecimal pounds = DatabaseLoader.billInPounds(db.getGameData(), club, "ars-mn", bill, DAY);
        assertTrue(pounds.compareTo(bill.divide(BigDecimal.TEN)) < 0, "far fewer pounds than pesos: " + pounds);
        BigDecimal rate = BookMoney.perPound("argentina", "ars-mn", db.getGameData(), DAY);
        assertEquals(bill.doubleValue(), pounds.multiply(rate).doubleValue(), bill.doubleValue() * 1e-4,
                "pounds x the one conversion = the pack's bill");
    }

    @Test
    void aPoundBillIsUntouched() {
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club club = new Club();
        club.setCountry(db.getCountryByDataId("england"));
        BigDecimal bill = new BigDecimal("520000");
        assertSame(bill, DatabaseLoader.billInPounds(db.getGameData(), club, "gbp", bill, DAY));
        assertSame(bill, DatabaseLoader.billInPounds(db.getGameData(), club, null, bill, DAY));
    }
}
