package com.rndmodgames.futtoboru.engine.country;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.finances.PriceIndex;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * DC-03b (D80): the default of the market, wage, admission and name rules is the country the data flags, not a name in
 * the code; a country with rows reads its own, a country without reads the default's.
 */
class DefaultCountryRowsTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1965, 9, 1);

    @Test
    void theDefaultIsTheFlaggedCountryOfTheData() {
        assertEquals("england", TransferMarkets.defaultCountry());
        assertEquals("england", CountryContext.economyDefault());
        assertEquals("england", PriceIndex.reference());
    }

    @Test
    void aCountryWithoutRowsReadsTheFlaggedDefault() {
        Map<String, List<TransferMarkets.Market>> markets = TransferMarkets.all();
        assertEquals("england", TransferMarkets.at(markets, "testland", DAY).country(), "no row: the default's");
        assertEquals("argentina", TransferMarkets.at(markets, "argentina", DAY).country(), "own row");
        assertEquals("scotland", TransferMarkets.at(markets, "scotland", DAY).country(), "own row");
        assertEquals("england", TransferMarkets.at(markets, "england", DAY).country());
        assertEquals("england", TransferMarkets.at(markets, null, DAY).country());
        // the flag moved to another country: that one is the default, England no longer is
        Map<String, List<TransferMarkets.Market>> moved = TransferMarkets.parse(
                "[{\"id\":\"m-a\",\"country\":\"aa\",\"from\":\"1900-01-01\",\"system\":\"FREE\",\"default\":true},"
                        + "{\"id\":\"m-b\",\"country\":\"bb\",\"from\":\"1900-01-01\",\"system\":\"FREE\"}]");
        assertEquals("aa", TransferMarkets.defaultCountry(moved));
        assertEquals("aa", TransferMarkets.at(moved, "cc", DAY).country());
        assertEquals("bb", TransferMarkets.at(moved, "bb", DAY).country());
        assertThrows(IllegalStateException.class, () -> TransferMarkets.at(Map.of(), "cc", DAY));
        assertNull(TransferMarkets.defaultCountry(Map.of()));
    }

    @Test
    void wageBandsResolveOwnThenDefault() {
        var data = DatabaseLoader.getInstance().getRecruitmentData();
        assertEquals("england", data.band("leading", DAY, "testland").getCountryId(), "no bands: the default's");
        assertEquals("england", data.band("leading", DAY).getCountryId());
        assertEquals("argentina", data.band("leading", DAY, "argentina").getCountryId(), "its own bands");
        assertEquals("england", data.band("leading", LocalDate.of(1893, 5, 1), "argentina").getCountryId(),
                "none in 1893: the default's");
        assertSame(data.band("leading", DAY, "england"), data.band("leading", DAY, "testland"));
    }
}
