package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-03 (D73, ECONOMY_1965 §2.3): {@link GoldPremium} is a view on {@link FxRates}. The D71 series that lived in
 * the retired {@code finances/gold_premium.json} (copied below verbatim) gives byte-identical premiums, import factors
 * and accounts notes on the first and last day of every month 1891-1970, and the gold-premium market never enters an
 * official cross rate.
 */
class GoldPremiumFxIdentityTests extends BaseTest {

    /** The retired file's (date, premium) pairs for Argentina, as written there. */
    private static final String[][] OLD = { { "1890-01-01", "2.5" }, { "1891-01-01", "3.7" }, { "1892-01-01", "3.3" },
            { "1893-01-01", "3.2" }, { "1894-01-01", "3.6" }, { "1895-01-01", "3.4" }, { "1896-01-01", "3.0" },
            { "1897-01-01", "2.9" }, { "1898-01-01", "2.6" }, { "1899-11-01", "2.27" }, { "1917-01-01", "2.7" },
            { "1927-08-25", "2.27" } };

    private static List<GoldPremium.Change> oldSeries() {
        return java.util.Arrays.stream(OLD)
                .map(r -> new GoldPremium.Change("argentina", LocalDate.parse(r[0]), new BigDecimal(r[1]))).toList();
    }

    @Test
    void theSeriesIsTheOldFileRecordForRecord() {
        assertEquals(oldSeries(), GoldPremium.series().get("argentina"));
        assertNull(GoldPremium.series().get("england"));
    }

    @Test
    void premiumsFactorsAndNotesMatchTheOldFileMonthByMonth1891To1970() {
        Country argentina = DatabaseLoader.getInstance().getCountryByDataId("argentina");
        assertNotNull(argentina.getCurrency());
        List<GoldPremium.Change> old = oldSeries();
        int days = 0;
        for (LocalDate m = LocalDate.of(1891, 1, 1); m.getYear() <= 1970; m = m.plusMonths(1)) {
            for (LocalDate day : new LocalDate[] { m, m.withDayOfMonth(m.lengthOfMonth()) }) {
                BigDecimal was = GoldPremium.on(old, day);
                BigDecimal now = GoldPremium.on(argentina, day);
                assertEquals(was, now, day.toString()); // equals: value and scale, byte for byte
                assertEquals(GoldPremium.importFactor(argentina.getCurrency(), was),
                        GoldPremium.importFactor(argentina, day), day.toString());
                assertEquals(GoldPremium.note(was), GoldPremium.note(now), day.toString());
                days++;
            }
        }
        assertEquals(80 * 12 * 2, days);
    }

    @Test
    void theGoldPremiumMarketStaysOutOfOfficialRates() {
        GameData data = GameData.loadDefault();
        assertEquals("", data.getReport().errorsText());
        FxRates.Table fx = FxRates.table(data);
        assertEquals(12, fx.records("ars-mn", FxRates.GOLD_PREMIUM).size());
        assertTrue(fx.records("ars-mn").stream().noneMatch(r -> FxRates.GOLD_COIN.equals(r.pivot())));
        assertEquals(fx.records("ars-mn"), fx.records("ars-mn", FxRates.OFFICIAL));
        // before the first official m$n record the 1930 rate still holds (the premium is not a rate to the dollar)
        assertEquals(0, new BigDecimal("2.5").compareTo(fx.rate("usd", "ars-mn", LocalDate.of(1895, 1, 1))));
    }
}
