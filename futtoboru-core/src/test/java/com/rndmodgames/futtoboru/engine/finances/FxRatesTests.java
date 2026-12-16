package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-02 (D73, ECONOMY_1965 §2.3): {@code exchange_rates.json} loads; cross rates through the US$ and gold pivots,
 * the seam at a redenomination, the last-record rule, the pound's 1949 and 1967 devaluations.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FxRatesTests {

    private static GameData data;
    private static FxRates.Table fx;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        fx = FxRates.table(data);
    }

    private static LocalDate d(String s) {
        return LocalDate.parse(s);
    }

    private static void near(String expected, BigDecimal actual) {
        assertEquals(new BigDecimal(expected).setScale(4, RoundingMode.HALF_UP),
                actual.setScale(4, RoundingMode.HALF_UP));
    }

    @Test
    void theShippedFileLoadsClean() {
        assertEquals("", data.getReport().errorsText());
        assertFalse(fx.records("gbp").isEmpty());
        assertFalse(fx.records("ars-mn").isEmpty());
    }

    @Test
    void crossRatesMeetAtTheDollar() {
        LocalDate day = d("1965-08-21");
        near("2.80", fx.rate("gbp", "usd", day));
        near("0.3571", fx.rate("usd", "gbp", day));
        near("11.20", fx.rate("gbp", "dem", day));
        near("1750", fx.rate("gbp", "itl", day));
        near("0.0064", fx.rate("itl", "dem", day));
        near("168", fx.rate("gbp", "esp", day));
        near("481.6", fx.rate("gbp", "ars-mn", day));
        assertEquals(0, BigDecimal.ONE.compareTo(fx.rate("itl", "itl", day)));
    }

    @Test
    void goldEraAndMixedPivots() {
        near("4.8665", fx.rate("gbp", "usd", d("1900-01-01")));
        near("25.2215", fx.rate("gbp", "frf-old", d("1900-01-01")));
        // 1930: the pound still on its gold record, the m$n quoted in US$: they meet at gold through the dollar
        near("12.16625", fx.rate("gbp", "ars-mn", d("1930-06-01")));
        near("19.656", fx.rate("gbp", "ars-mn", d("1935-06-01")));
    }

    @Test
    void aRedenominationIsASeamNotAJump() {
        near("0.01", fx.rate("frf-old", "frf", d("1965-01-01")));
        // before 1960 the record is in old francs, after it in new francs: one value across the seam
        near("4.93706", fx.rate("usd", "frf", d("1959-12-31")));
        near("4.93706", fx.rate("usd", "frf", d("1960-01-01")));
        near("493.706", fx.rate("usd", "frf-old", d("1965-01-01")));
        near("350", fx.rate("usd", "ars-mn", d("1969-12-31")));
        near("3.50", fx.rate("usd", "ars-ley", d("1969-12-31")));
        near("400", fx.rate("usd", "ars-mn", d("1970-07-01")));
        near("2715", fx.rate("usd", "brl-cruzeiro", d("1967-03-01")));
    }

    @Test
    void aRateHoldsUntilTheNextRecord() {
        near("135", fx.rate("usd", "ars-mn", d("1963-07-01")));
        near("172", fx.rate("usd", "ars-mn", d("1965-12-31")));
        near("190", fx.rate("usd", "ars-mn", d("1966-01-01")));
        near("4.20", fx.rate("usd", "dem", d("1961-03-05")));
        near("4.00", fx.rate("usd", "dem", d("1961-03-06")));
        // before a money's first record its first record holds
        near("3.33", fx.rate("usd", "dem", d("1940-01-01")));
    }

    @Test
    void thePoundsDevaluations() {
        near("4.03", fx.rate("gbp", "usd", d("1949-09-17")));
        near("2.80", fx.rate("gbp", "usd", d("1949-09-18")));
        near("2.80", fx.rate("gbp", "usd", d("1967-11-17")));
        near("2.40", fx.rate("gbp", "usd", d("1967-11-18")));
        near("1500", fx.rate("gbp", "itl", d("1968-01-01")));
    }

    @Test
    void unknownMoneyOrDayHasNoRate() {
        assertNull(fx.rate("gbp", "nope", d("1965-01-01")));
        assertNull(fx.rate("gbp", "usd", null));
        assertNull(FxRates.table(null).rate("gbp", "usd", d("1965-01-01")));
        near("280", fx.convert(new BigDecimal("100"), "gbp", "usd", d("1965-01-01")));
    }
}
