package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.recruitment.WageRecord;
import com.rndmodgames.futtoboru.engine.contracts.UncappedWages;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** WAGE-NOCAP: the committee's wage vote with no maximum wage in the data follows the club's own wage band. */
class WageNoCapVoteTests extends BaseTest {

    private static final LocalDate SEP_1965 = LocalDate.of(1965, 9, 1);

    private static ContractBand noMax() {
        ContractBand b = ContractBand.defaults().get(0).cappedAt(BigDecimal.ZERO);
        b.setSeasonWageMin(ContractBand.ofShillings(100));
        b.setSeasonWageUncapped(true);
        b.setSummerWageUncapped(true);
        return b;
    }

    private static int vote(String tier) {
        WageRecord rec = DatabaseLoader.getInstance().getRecruitmentData().band(tier, SEP_1965, null);
        return CommitteeManager.wageBandPence(rec, UncappedWages.resolve(noMax(), tier, SEP_1965, null));
    }

    @Test
    void theVoteStartsAtTheClubsOwnBandNotAStandInCeiling() {
        assertEquals(24000, vote("leading"), "£100 a week for a leading club");
        assertEquals(10800, vote("middling"), "£45");
        assertEquals(6000, vote("small"), "£25");
        assertTrue(vote("small") < vote("middling") && vote("middling") < vote("leading"));
    }

    @Test
    void theBandItselfStillReadsAsNoMaximum() {
        ContractBand r = UncappedWages.resolve(noMax(), "small", SEP_1965, null);
        assertTrue(r.isSeasonWageUncapped(), "the flag, not a big number, says it");
        assertEquals(0, new BigDecimal("25.00").compareTo(r.getSeasonWageMax()));
    }
}
