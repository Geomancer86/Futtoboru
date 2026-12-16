package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * ARG67-MONEY-A (D31): the Argentine 1967 start pack's economy.json and contracts.json carry the 1965 Argentine rows
 * held at the same m$n (placeholder), no longer the 1888 English ones (4 pence). Engine units stay pounds: BookMoney
 * turns them into m$n at the dated rate, 350 m$n per US$ from 13 Mar 1967 x 2.8 US$ per pound, so one pence is about
 * 4.08 m$n and the League ticket reads about 99 m$n upper bound, 59 charged, the 1965 anchor.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class Argentina1967MoneyTests {

    /** 350 m$n per US$ x 2.8 US$ per pound, 240 pence to the pound */
    private static final double M_N_PER_PENCE = 350.0 * 2.8 / 240.0;
    private static final double M_N_PER_SHILLING = 350.0 * 2.8 / 20.0;

    @Test
    void leagueGatePricesInPesosNotFourPence() {
        DataRecord league = row(GameData.loadDefault(), "economy", "league");
        double pence = league.decimal("leagueAdmissionPence").doubleValue();
        assertTrue(pence > 5, "the 1888 4d row leaked: " + pence);
        assertEquals(2779660.0 / 28000.0 * 0.59, pence * M_N_PER_PENCE, 1.0, "the 1965 anchor (gate over 1 y 57 capacity), in m$n");
        assertEquals(pence, league.decimal("cupAdmissionPence").doubleValue(), 1e-9);
        assertTrue(Double.parseDouble(league.strs("admissionSteps").get(0)) > 1, "the steps are on the m$n scale");
        assertEquals("placeholder", league.str("confidence"));
        assertTrue(league.str("notes").contains("ARG67-MONEY-A"));
        assertTrue(!league.str("notes").startsWith("START-89"), "no carried-over note");
    }

    @Test
    void wagesAreThePesoBandOfTheDatedRate() {
        DataRecord league = row(GameData.loadDefault(), "contract_band", "league");
        assertEquals(2600.0 * 12 / 52, league.decimal("seasonWageMin").doubleValue() * M_N_PER_SHILLING, 25.0);
        assertEquals(320000.0 * 12 / 52, league.decimal("seasonWageMax").doubleValue() * M_N_PER_SHILLING, 740.0);
    }

    private static DataRecord row(GameData data, String kind, String standing) {
        for (DataRecord r : data.records(kind, "1967")) {
            if (standing.equals(r.str("standing"))) {
                return r;
            }
        }
        throw new AssertionError("no " + kind + " row for " + standing);
    }
}
