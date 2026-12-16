package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * POL-07: a sum in another club's money beside ours, at the rate of the game's day: nothing in one money, pounds
 * against pesos at the dated rate, and the same worth either side of a redenomination.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ForeignMoneyTests {

    private static FxRates.Table fx;

    @BeforeAll
    static void load() {
        fx = FxRates.table(GameData.loadDefault());
    }

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    @Test
    void oneMoneyHasNoPair() {
        assertNull(ForeignMoney.convert(Amount.gbp(new BigDecimal("100")), Amount.GBP, d("1965-08-21"), fx));
        assertNull(ForeignMoney.of(Amount.gbp(BigDecimal.TEN), Amount.gbp(BigDecimal.ONE), d("1965-08-21")));
    }

    @Test
    void poundsAgainstPesosAtTheDatedRate() {
        // 481.6 m$n to the pound on 21 Aug 1965 (FxRatesTests): 48,160 m$n are 100 pounds
        LocalDate day = d("1965-08-21");
        ForeignMoney p = ForeignMoney.convert(Amount.of(new BigDecimal("48160"), "ars-mn"), Amount.GBP, day, fx);
        assertNotNull(p);
        assertEquals(Money.format(Amount.gbp(new BigDecimal("100.00")), day), p.ours());
        assertEquals(Money.format(Amount.of(new BigDecimal("48160"), "ars-mn"), day), p.theirs());
        assertTrue(p.theirs().contains("m$n"), p.theirs());
        // and the other way: a pound reads as 481.60 m$n for a peso club
        ForeignMoney q = ForeignMoney.convert(Amount.gbp(BigDecimal.ONE), "ars-mn", day, fx);
        assertNotNull(q);
        assertEquals(Money.format(Amount.of(new BigDecimal("481.60"), "ars-mn"), day), q.ours());
    }

    @Test
    void theSameWorthBeforeAndAfterARedenomination() {
        // the peso ley of 1 Jan 1970 is 100 m$n: 100,000 m$n the day before and 1,000 ley the day after are one sum
        ForeignMoney before = ForeignMoney.convert(Amount.of(new BigDecimal("100000"), "ars-mn"), Amount.GBP,
                d("1969-12-31"), fx);
        ForeignMoney after = ForeignMoney.convert(Amount.of(new BigDecimal("1000"), "ars-ley"), Amount.GBP,
                d("1970-01-01"), fx);
        assertNotNull(before);
        assertNotNull(after);
        assertEquals(before.ours(), after.ours());
        assertTrue(!before.theirs().equals(after.theirs()), "each in its own money: " + before.theirs());
    }

    @Test
    void noRateMeansNoPair() {
        assertNull(ForeignMoney.convert(Amount.of(BigDecimal.TEN, "no-such-money"), Amount.GBP, d("1965-08-21"), fx));
    }
}
