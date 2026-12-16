package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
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
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class GoldPremiumFxIdentityTests extends BaseTest {

    /** ARG-PLAY-5: the sourced (date, premium) pairs (Williams 1920 yearly averages 1885-99, then the parities) for Argentina, as written there. */
    private static final String[][] OLD = { { "1885-01-01", "1.37" }, { "1886-01-01", "1.39" }, { "1887-01-01", "1.35" },
            { "1888-01-01", "1.48" }, { "1889-01-01", "1.91" }, { "1890-01-01", "2.51" }, { "1891-01-01", "3.87" },
            { "1892-01-01", "3.32" }, { "1893-01-01", "3.24" }, { "1894-01-01", "3.57" }, { "1895-01-01", "3.44" },
            { "1896-01-01", "2.96" }, { "1897-01-01", "2.91" }, { "1898-01-01", "2.58" }, { "1899-01-01", "2.25" },
            { "1899-11-01", "2.2727" }, { "1914-01-01", "2.7" }, { "1927-08-25", "2.2727" } };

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
        assertEquals(18, fx.records("ars-mn", FxRates.GOLD_PREMIUM).size());
        assertTrue(fx.records("ars-mn").stream().noneMatch(r -> FxRates.GOLD_COIN.equals(r.pivot())));
        assertEquals(fx.records("ars-mn"), fx.records("ars-mn", FxRates.OFFICIAL));
        // FX-ARG: the official m$n table starts in 1881: 1895 is 5.04 x 3.44 m$n a pound (the premium itself is no rate to the dollar)
        assertEquals(0, new BigDecimal("17.3376").compareTo(fx.rate("gbp", "ars-mn", LocalDate.of(1895, 1, 1)).setScale(4, RoundingMode.HALF_UP)));
    }
}
