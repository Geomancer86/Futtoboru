package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.recruitment.WageRecord;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.RecruitmentData;

/**
 * ECO-11 (D73, ECONOMY_1965 §6): the League's maximum wage is gone from its own day, 18 January 1961 (the rest of
 * 1960-61 is free too); {@code wages.json} gives England's bands by date to 1966, Argentina's in pesos m$n, and the
 * Bundesliga's cap as a country rule; a band in a club's own money is the pound band times its rate.
 */
class Eco11WageBandsTests extends BaseTest {

    private static final BigDecimal TWENTY = ContractBand.ofShillings(400);

    private static RecruitmentData data() {
        return DatabaseLoader.getInstance().getRecruitmentData();
    }

    @Test
    void theCapIsOffFromTheEighteenthOfJanuary1961() {
        assertEquals(0, TWENTY.compareTo(WageCap.onDay(LocalDate.of(1961, 1, 17))), "the day before: £20");
        assertNull(WageCap.onDay(LocalDate.of(1961, 1, 18)), "abolished on 18 January 1961");
        assertNull(WageCap.onDay(LocalDate.of(1965, 9, 1)));
        assertEquals(0, TWENTY.compareTo(WageCap.forSeason(1960, LocalDate.of(1960, 12, 1))), "1960-61 before it");
        assertNull(WageCap.forSeason(1960, LocalDate.of(1961, 2, 1)), "the rest of 1960-61 is free");
        assertEquals(0, TWENTY.compareTo(WageCap.forSeason(1960)), "the season's own cap (1 September) is unchanged");
        assertNull(WageCap.forSeason(1961, LocalDate.of(1961, 9, 1)));
        assertEquals(0, TWENTY.compareTo(WageCap.forSeason(1960, LocalDate.of(1965, 1, 1))),
                "a day outside the season reads the season's cap");
        assertEquals(0, ContractBand.ofShillings(80).compareTo(WageCap.onDay(LocalDate.of(1905, 1, 1))), "£4 in 1905");
    }

    @Test
    void englandsBandsFollowTheDateTo1966() {
        assertEquals("band-leading-1885", data().band("leading", LocalDate.of(1888, 9, 1)).getDataId());
        assertEquals("band-capped-1901", data().band("leading", LocalDate.of(1930, 9, 1)).getDataId());
        assertEquals("band-capped-1946", data().band("middling", LocalDate.of(1950, 9, 1)).getDataId());
        assertEquals("band-capped-1958", data().band("small", LocalDate.of(1960, 9, 1)).getDataId());
        WageRecord top = data().band("leading", LocalDate.of(1961, 1, 18));
        assertEquals("band-leading-1961", top.getDataId());
        assertEquals(0, BigDecimal.valueOf(100).compareTo(top.weeklyMax()), "Haynes's £100 a week");
        assertEquals("band-small-1961", data().band("small", LocalDate.of(1965, 9, 1)).getDataId());
        assertEquals("gbp", top.getCurrency());
        // ARG65-WAGE part 2: the Division 1 top of 1965-66 stays the Haynes £100 (no staged anchor is higher; Banks's
        // £60 at Leicester, RP-31e, is inside it), the middling and small tops £45 and £25
        WageRecord d1 = data().band("leading", LocalDate.of(1965, 9, 1));
        assertEquals(0, BigDecimal.valueOf(100).compareTo(d1.weeklyMax()));
        assertTrue(d1.weeklyMax().compareTo(BigDecimal.valueOf(60)) > 0);
        assertEquals(0, BigDecimal.valueOf(45).compareTo(data().band("middling", LocalDate.of(1965, 9, 1)).weeklyMax()));
        assertEquals(0, BigDecimal.valueOf(25).compareTo(data().band("small", LocalDate.of(1965, 9, 1)).weeklyMax()));
    }

    @Test
    void argentinaHasItsOwnBandsInPesosAndFallsBackToEnglandsBefore() {
        WageRecord ar = data().band("leading", LocalDate.of(1950, 3, 1), "argentina");
        assertEquals("band-argentina-leading-1946", ar.getDataId());
        assertEquals("ars-mn", ar.getCurrency());
        assertEquals(0, BigDecimal.valueOf(460).compareTo(ar.weeklyMax()));
        assertEquals("band-argentina-small-1956",
                data().band("small", LocalDate.of(1965, 3, 1), "argentina").getDataId());
        assertEquals("band-leading-1893", data().band("leading", LocalDate.of(1893, 5, 1), "argentina").getDataId(),
                "no Argentine band in 1893: England's (pounds), turned into pesos by the committee");
        assertEquals("band-capped-1946", data().band("leading", LocalDate.of(1950, 3, 1), "scotland").getDataId(),
                "a country without its own bands reads England's");
    }

    @Test
    void theBundesligaCapIsACountryRuleInMarks() {
        WageRecord cap = WageCap.countryCap("germany", LocalDate.of(1965, 9, 1));
        assertNotNull(cap);
        assertEquals("cap-bundesliga-1963", cap.getDataId());
        assertEquals("dem", cap.getCurrency());
        assertEquals(0, BigDecimal.valueOf(1200).compareTo(cap.getMaxMonthly()));
        assertEquals(0, new BigDecimal("276.92").compareTo(cap.weeklyMax()), "DM 1,200 a month as a week");
        assertNull(WageCap.countryCap("germany", LocalDate.of(1963, 8, 1)), "before the first Bundesliga season");
        assertNull(WageCap.countryCap("germany", LocalDate.of(1973, 1, 1)), "given up in 1972");
        assertNull(WageCap.countryCap("england", LocalDate.of(1965, 9, 1)));
        assertEquals("band-leading-1961", data().band("leading", LocalDate.of(1965, 9, 1), "germany").getDataId(),
                "a cap is never read as a band: Germany has no bands of its own yet");
    }

    @Test
    void aBandInAClubsOwnMoneyIsThePoundBandTimesItsRate() {
        ContractBand pounds = ContractBand.forClub(ContractBand.defaults(), null, true);
        BigDecimal rate = new BigDecimal("11.45");
        ContractBand pesos = pounds.inMoney(rate);
        assertEquals(0, pounds.getSeasonWageMax().multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP).compareTo(pesos.getSeasonWageMax()));
        assertEquals(0, pounds.getSeasonWageMin().multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP).compareTo(pesos.getSeasonWageMin()));
        assertEquals(0, pounds.getAmateurExpenses().multiply(rate).setScale(2, java.math.RoundingMode.HALF_UP)
                .compareTo(pesos.getAmateurExpenses()));
        assertEquals(pounds.getSquadSize(), pesos.getSquadSize());
        assertSame(pounds, pounds.inMoney(null), "no rate: the same band");
        assertSame(pounds, pounds.inMoney(BigDecimal.ONE));
    }
}
