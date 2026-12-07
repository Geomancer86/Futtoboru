package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.engine.contracts.WageCap;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** TRF-02 (D73): the dated market rows per country, and England's values read through them unchanged. */
class TransferMarketsTests {

    private static final Map<String, List<TransferMarkets.Market>> SHIPPED = TransferMarkets.parse(read());

    private static String read() {
        try (var in = TransferMarketsTests.class.getClassLoader().getResourceAsStream(TransferMarkets.RESOURCE)) {
            return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static TransferMarkets.Market at(String country, int y, int m, int d) {
        return TransferMarkets.at(SHIPPED, country, LocalDate.of(y, m, d));
    }

    @Test
    void englandIsTheDefaultAndPointsAtTheEraParameters() {
        TransferMarkets.Market e = at("england", 1890, 1, 1);
        assertEquals("market-england-1888", e.id());
        assertEquals("football-league", e.eraCompetition());
        assertEquals(TransferFees.PARAM_RETAIN, e.retainParam());
        assertEquals(TransferFees.PARAM_CAP, e.feeCapParam());
        assertEquals(WageCap.PARAM, e.wageCapParam());
        assertEquals(TransferFees.FEE_WEEKS, e.feeWeeks());
        assertEquals(TransferFees.FEE_SPAN, e.feeSpan());
        assertEquals("OPEN", e.foreignImport());
        assertEquals("market-england-1931", at("england", 1931, 6, 1).id(), "1931: the residency row");
        assertEquals(2, at("england", 1965, 9, 1).foreignYears());
        assertEquals("market-england-1888", at("england", 1880, 1, 1).id(), "before the first row: the first row");
        assertEquals("market-england-1888", at("wales", 1900, 1, 1).id(), "no row: England's market");
        assertEquals("market-england-1888", at(null, 1900, 1, 1).id());
    }

    @Test
    void scotlandIsAmateurTo1893ThenFollowsTheLeagueDates() {
        TransferMarkets.Market amateur = at("scotland", 1893, 4, 30);
        assertEquals("STRICT", amateur.amateur());
        assertFalse(amateur.holdingSystem());
        TransferMarkets.Market pro = at("scotland", 1893, 5, 1);
        assertEquals("RETAIN_1893", pro.system());
        assertTrue(pro.holdingSystem());
        assertEquals(TransferFees.PARAM_RETAIN, pro.retainParam());
        assertNull(pro.wageCapParam(), "the English maximum wage bound League clubs only");
        assertFalse(TransferFees.holds(pro, LocalDate.of(1893, 8, 31)), "the League's 1 September 1893 date");
        assertTrue(TransferFees.holds(pro, LocalDate.of(1893, 9, 1)));
    }

    @Test
    void argentinaIsStrictlyAmateurTo1931ThenPase() {
        TransferMarkets.Market amateur = at("argentina", 1930, 12, 31);
        assertEquals("STRICT", amateur.amateur());
        assertEquals("FREE", amateur.system());
        assertFalse(TransferFees.holds(amateur, LocalDate.of(1930, 12, 31)), "members are free to leave");
        assertNull(TransferFees.capPence(amateur, LocalDate.of(1908, 6, 1)), "the English fee cap never reaches it");
        // TRF-13 re-pin: the pase comes with the professional league's first matchday (31 May 1931), not 1 January
        assertEquals("STRICT", at("argentina", 1931, 5, 30).amateur(), "amateur to the professional league");
        TransferMarkets.Market pro = at("argentina", 1931, 5, 31);
        assertEquals("PASE", pro.system());
        assertTrue(TransferFees.holds(pro, LocalDate.of(1931, 5, 31)), "the club owns the pase");
    }

    @Test
    void italyAndSpainCloseTheirDoors() {
        assertEquals("market-england-1931", at("italy", 1960, 1, 1).id(), "no Italian row before 1965");
        TransferMarkets.Market quota = at("italy", 1965, 9, 1);
        assertEquals("QUOTA", quota.foreignImport());
        assertEquals(2, quota.foreignQuota());
        assertTrue(at("italy", 1966, 7, 1).foreignClosed(), "summer 1966: no new foreigners");
        assertFalse(at("spain", 1962, 6, 30).foreignClosed());
        assertTrue(at("spain", 1965, 9, 1).foreignClosed(), "1962: no new foreigners");
        assertFalse(at("spain", 1965, 9, 1).foreignCounts().contains("oriundo"), "Q-ER66-4: local by registered nationality");
    }

    /** identity: every value TransferFees and WageCap give equals the old Football League read */
    @Test
    void englandReadsThroughTheMarketUnchanged() {
        EraProfile profile = EraRules.profile();
        for (int year = 1888; year <= 1970; year++) {
            for (int month : new int[] { 1, 5, 9 }) {
                LocalDate day = LocalDate.of(year, month, 1);
                EraProfile.Resolved old = profile.at(day, null, Leagues.FOOTBALL_LEAGUE);
                boolean retain = old.has(TransferFees.PARAM_RETAIN) && old.getBoolean(TransferFees.PARAM_RETAIN);
                assertEquals(retain, TransferFees.retainAndTransfer(day), day + ": retain and transfer");
                double cap = old.has(TransferFees.PARAM_CAP) ? old.getDouble(TransferFees.PARAM_CAP) : 0;
                assertEquals(cap > 0 ? Integer.valueOf((int) Math.round(cap * 240)) : null, TransferFees.capPence(day),
                        day + ": fee cap");
            }
            EraProfile.Resolved sep = profile.at(LocalDate.of(year, 9, 1), null, Leagues.FOOTBALL_LEAGUE);
            double pounds = sep.has(WageCap.PARAM) ? sep.getDouble(WageCap.PARAM) : 0;
            BigDecimal expected = pounds > 0 ? ContractBand.ofShillings((int) Math.round(pounds * 20)) : null;
            BigDecimal cap = WageCap.forSeason(year);
            assertEquals(expected == null, cap == null, year + ": wage cap");
            if (expected != null) {
                assertEquals(0, expected.compareTo(cap), year + ": wage cap");
            }
        }
    }
}
