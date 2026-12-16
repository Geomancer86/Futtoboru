package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.GameFormat;

/**
 * ECO-04 (D73 Q1 A): {@link Amount} and {@link Money#format(Amount, LocalDate, Currencies.Table, Locale)} goldens:
 * £sd before Decimal Day byte for byte with the old formatter, decimal pounds after it, m$n, whole lire, DM.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class AmountFormatTests {

    private static final LocalDate Y1888 = LocalDate.of(1888, 9, 8);
    private static final LocalDate Y1965 = LocalDate.of(1965, 8, 21);
    private static Currencies.Table table;

    @BeforeAll
    static void load() {
        table = Currencies.table(GameData.loadDefault());
    }

    @AfterEach
    void reset() {
        GameOptions.reset();
        CareerCurrency.useGame(null);
    }

    private static String uk(String value, String currency, LocalDate day) {
        return Money.format(Amount.of(new BigDecimal(value), currency), day, table, Locale.UK);
    }

    @Test
    void poundsBeforeDecimalDayAreTheOldTextByteForByte() {
        for (String v : new String[] { "3.375", "0", "-12.05", "1234.5", "0.0375", "3.025" }) {
            BigDecimal sum = new BigDecimal(v);
            assertEquals(Money.format(sum), Money.format(Amount.gbp(sum), Y1888, table, Locale.UK), v);
            assertEquals(Money.format(sum), Money.format(Amount.gbp(sum), LocalDate.of(1971, 2, 14), table, Locale.UK), v);
        }
        assertEquals("£3 7s 6d", uk("3.375", "gbp", Y1965));
        GameOptions.setLsdStyle(GameOptions.LsdStyle.SHORT);
        assertEquals("£3/7/6", uk("3.375", "gbp", Y1965));
        GameOptions.setMoneyFormat(GameOptions.MoneyFormat.DECIMAL);
        assertEquals("£3.38", uk("3.375", "gbp", Y1965));
    }

    @Test
    void poundsFromDecimalDayAreDecimal() {
        assertEquals("£3.38", uk("3.375", "gbp", LocalDate.of(1971, 2, 15)));
        assertEquals("-£1,234.50", uk("-1234.5", "gbp", LocalDate.of(1975, 1, 1)));
        assertEquals("£0.00", uk("0", "gbp", LocalDate.of(1975, 1, 1)));
    }

    @Test
    void poundsWithoutDataFollowDecimalDayToo() {
        assertEquals("£3 7s 6d", Money.format(Amount.gbp(new BigDecimal("3.375")), Y1965, null, Locale.UK));
        assertEquals("£3.38", Money.format(Amount.gbp(new BigDecimal("3.375")), LocalDate.of(1972, 1, 1), null, Locale.UK));
    }

    @Test
    void pesosMonedaNacionalCarryTheirCode() {
        assertEquals("m$n 1,250.50", uk("1250.50", "ars-mn", Y1965));
        assertEquals("-m$n 12.05", uk("-12.05", "ars-mn", Y1965));
        assertEquals("m$n 1.250,50", Money.format(Amount.of(new BigDecimal("1250.5"), "ars-mn"), Y1965, table,
                GameFormat.localeOf("sp_LA")));
        assertEquals("$a 12.50", uk("12.5", "ars-ley", LocalDate.of(1971, 1, 1)));
    }

    @Test
    void liraIsWholeAndOtherMoneysUseTheirSymbol() {
        assertEquals("L. 1,250,000", uk("1250000", "itl", Y1965));
        assertEquals("L. 1,251", uk("1250.5", "itl", Y1965));
        assertEquals("DM 1,250.50", uk("1250.5", "dem", Y1965));
        assertEquals("-DM 3.00", uk("-3", "dem", Y1965));
        assertEquals("DM 1.250,50", Money.format(Amount.of(new BigDecimal("1250.5"), "dem"), Y1965, table,
                GameFormat.localeOf("sp_SP")));
        assertEquals("US$2.80", uk("2.8", "usd", Y1965));
        assertEquals("NF 13.72", uk("13.72", "frf", Y1965));
        assertEquals("Pts 168.00", uk("168", "esp", Y1965));
    }

    @Test
    void amountsOfTwoMoneysDoNotMixWithoutAConversion() {
        Amount a = Amount.gbp(new BigDecimal("2"));
        assertEquals(new BigDecimal("5"), a.plus(Amount.gbp(new BigDecimal("3"))).value());
        assertEquals(new BigDecimal("-1"), a.minus(Amount.gbp(new BigDecimal("3"))).value());
        assertEquals(-1, a.negate().signum());
        assertEquals(BigDecimal.ZERO, Amount.of(null, "itl").value());
        assertThrows(IllegalArgumentException.class, () -> a.plus(Amount.of(BigDecimal.ONE, "ars-mn")));
        assertThrows(NullPointerException.class, () -> Amount.of(BigDecimal.ONE, null));
    }

    @Test
    void theClubsMoneyFollowsItsCountryByDate() {
        Country argentina = new Country();
        argentina.setDataId("argentina");
        assertEquals("ars-mn", CareerCurrency.clubMoney(argentina, Y1965, table));
        assertEquals("ars-ley", CareerCurrency.clubMoney(argentina, LocalDate.of(1970, 1, 1), table));
        assertEquals("gbp", CareerCurrency.clubMoney(null, Y1965, table));
        assertEquals("gbp", CareerCurrency.referenceMoney());
        // no career: engine pounds stay pounds, and a sum already in the reference money has no line
        assertEquals(Amount.gbp(BigDecimal.TEN), CareerCurrency.clubAmount(BigDecimal.TEN));
        assertNull(CareerCurrency.referenceLine(Amount.gbp(BigDecimal.TEN), Y1965));
        assertNull(CareerCurrency.referenceLine(Amount.of(BigDecimal.TEN, "itl"), Y1965));
    }
}
