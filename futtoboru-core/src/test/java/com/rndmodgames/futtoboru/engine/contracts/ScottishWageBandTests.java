package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * WAGE-NOCAP-SCO: the Scottish League never had a maximum wage (Chester Report 1968 para 185). A band row of
 * {@code contracts.json} may carry {@code country: "scotland"}: a club of a Scottish league reads it (no maximum: the
 * club's own wage band), every other club, English non-League ones included, keeps the band of its standing. No such
 * row before 1893 (professionalism legalised in Scotland that year).
 */
class ScottishWageBandTests extends BaseTest {

    private static ContractBand scottish(List<ContractBand> bands) {
        return bands.stream().filter(b -> "scotland".equals(b.getCountry())).findFirst().orElse(null);
    }

    @Test
    void the1965SeasonGivesScotlandABandWithNoMaximum() {
        List<ContractBand> bands = DatabaseLoader.getInstance().getContractBands(1965);
        ContractBand sco = scottish(bands);
        assertNotNull(sco, "a Scottish band in 1965");
        assertTrue(sco.isSeasonWageUncapped() && sco.isSummerWageUncapped());
        assertEquals(ContractBand.OTHER, sco.getStanding());
        // a Scottish League club reads it
        ContractBand club = ContractBand.forStanding(bands, "rangers", ContractBand.ALLIANCE, "scotland");
        assertSame(sco, club);
        // an English non-League club (no country) keeps `other` with its maximum
        ContractBand english = ContractBand.forStanding(bands, "some-southern-club", ContractBand.OTHER, null);
        assertEquals(ContractBand.OTHER, english.getStanding());
        assertNull(english.getCountry());
        assertFalse(english.isSeasonWageUncapped());
        assertEquals(200, ContractBand.shillings(english.getSeasonWageMax()), "the `other` max is kept");
        // and the three-argument lookup never hands out a country band
        assertNull(ContractBand.forStanding(bands, null, ContractBand.OTHER).getCountry());
        assertNull(ContractBand.forStanding(bands, null, ContractBand.ALLIANCE).getCountry());
    }

    @Test
    void aScottishClubOfAnAmateurListNeverReadsIt() {
        List<ContractBand> bands = DatabaseLoader.getInstance().getContractBands(1965);
        assertEquals(ContractBand.AMATEUR,
                ContractBand.forStanding(bands, "old-carthusians", ContractBand.OTHER, "scotland").getStanding());
    }

    @Test
    void anOldBandBeforeProfessionalismHasNoScottishRow() {
        for (int year : new int[] { 1888, 1890, 1892 }) {
            List<ContractBand> bands = DatabaseLoader.getInstance().getContractBands(year);
            assertNull(scottish(bands), year + ": the SFA still barred professionals");
            ContractBand b = ContractBand.forStanding(bands, "rangers", ContractBand.OTHER, "scotland");
            assertEquals(ContractBand.OTHER, b.getStanding(), year + ": a Scottish club keeps the `other` band");
            assertNull(b.getCountry());
        }
        List<ContractBand> y1893 = DatabaseLoader.getInstance().getContractBands(1893);
        ContractBand sco = scottish(y1893);
        assertNotNull(sco, "1893: professionalism legal, no maximum wage");
        assertTrue(sco.isSeasonWageUncapped());
        // resolved against the club's own wage band on the day: the 1893 leading band
        ContractBand resolved = UncappedWages.resolve(sco, "leading", LocalDate.of(1893, 9, 1), null);
        assertTrue(resolved.getSeasonWageMax().compareTo(resolved.getSeasonWageMin()) > 0);
        ContractBand small = UncappedWages.resolve(sco, "small", LocalDate.of(1893, 9, 1), null);
        assertTrue(resolved.getSeasonWageMax().compareTo(small.getSeasonWageMax()) > 0, "a rich club's top is higher");
    }
}
