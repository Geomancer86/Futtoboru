package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * WAGE-NOCAP: a band whose data says "none" (no maximum wage) reads the top of the club's own wage band
 * ({@code recruitment/wages.json}), so a rich and a poor club differ and no stand-in number clamps either; a capped
 * band (every band before 1961, the 1888 one) is untouched.
 */
class UncappedWagesTests extends BaseTest {

    private static final LocalDate SEP_1965 = LocalDate.of(1965, 9, 1);

    private static ContractBand noMax() {
        ContractBand b = ContractBand.defaults().get(0).cappedAt(BigDecimal.ZERO);
        b.setSeasonWageMin(ContractBand.ofShillings(100));
        b.setSummerWageMin(ContractBand.ofShillings(100));
        b.setSeasonWageUncapped(true);
        b.setSummerWageUncapped(true);
        return b;
    }

    private static int midShillings(ContractBand b) {
        return (ContractBand.shillings(b.getSeasonWageMin()) + ContractBand.shillings(b.getSeasonWageMax())) / 2;
    }

    @Test
    void aRichAndAPoorClubsOfferMidpointsDiffer() {
        ContractBand rich = UncappedWages.resolve(noMax(), "leading", SEP_1965, null);
        ContractBand mid = UncappedWages.resolve(noMax(), "middling", SEP_1965, null);
        ContractBand poor = UncappedWages.resolve(noMax(), "small", SEP_1965, null);
        assertEquals(0, new BigDecimal("100.00").compareTo(rich.getSeasonWageMax()), "leading: the £100 band");
        assertEquals(0, new BigDecimal("45.00").compareTo(mid.getSeasonWageMax()), "middling: £45");
        assertEquals(0, new BigDecimal("25.00").compareTo(poor.getSeasonWageMax()), "small: £25");
        assertTrue(midShillings(rich) > midShillings(mid) && midShillings(mid) > midShillings(poor),
                "offer midpoint " + midShillings(rich) + " > " + midShillings(mid) + " > " + midShillings(poor));
        assertEquals(1050, midShillings(rich), "(100s + 2000s) / 2: the old stand-in number is not what clamps a poor club");
        assertEquals(300, midShillings(poor));
        assertEquals(rich.getSeasonWageMax(), rich.getSummerWageMax(), "no close-season maximum either");
        assertTrue(rich.isSeasonWageUncapped() && rich.isSummerWageUncapped(), "still a band with no maximum");
    }

    @Test
    void theBandItselfIsNeverChanged() {
        ContractBand data = noMax();
        UncappedWages.resolve(data, "leading", SEP_1965, null);
        assertEquals(0, data.getSeasonWageMax().signum(), "static data: no number written into it");
    }

    @Test
    void aCappedBandIsReturnedAsItIs() {
        ContractBand league1888 = DatabaseLoader.getInstance().getContractBands(1888).stream()
                .filter(b -> ContractBand.LEAGUE.equals(b.getStanding())).findFirst().orElseThrow();
        assertFalse(league1888.isSeasonWageUncapped());
        assertSame(league1888, UncappedWages.resolve(league1888, "leading", SEP_1965, null));
        assertEquals(50, ContractBand.shillings(league1888.getSeasonWageMax()), "1888-89 keeps its 50s maximum");
        assertEquals(20, ContractBand.shillings(league1888.getSeasonWageMin()));
    }

    @Test
    void theFlagsSurviveTheCopiesAndAmateursDropThem() {
        ContractBand r = UncappedWages.resolve(noMax(), "leading", SEP_1965, null);
        assertTrue(r.cappedAt(ContractBand.ofShillings(5000)).isSeasonWageUncapped());
        assertTrue(r.inMoney(new BigDecimal("11.45")).isSummerWageUncapped());
        ContractBand a = r.amateurOnly();
        assertFalse(a.isSeasonWageUncapped() || a.isSummerWageUncapped());
        assertEquals(0, a.getSeasonWageMax().signum());
    }

    @Test
    void noWageBandForTheDayLeavesTheFloorNotAnInventedCeiling() {
        ContractBand r = UncappedWages.resolve(noMax(), "leading", LocalDate.of(1850, 1, 1), null);
        assertEquals(0, r.getSeasonWageMin().compareTo(r.getSeasonWageMax()));
    }
}
