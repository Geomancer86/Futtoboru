package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * H-13 (D82 Q-6): the Argentine 1965 start pack's economy.json and contracts.json are on the m$n scale, not England's
 * 1888 pence. Engine units stay pounds (BookMoney turns them into m$n at about 482 m$n a pound in 1965, so one pence is
 * about 2 m$n): the anchor is the printed gate of Estudiantes 2-2 Boca (2 May 1965), $ 2.779.660, over the pack's
 * 61,500 capacity = about 45 m$n a head.
 */
class Argentina1965MoneyTests {

    /** 172 m$n per US$ x 2.8 US$ per pound, 240 pence to the pound */
    private static final double M_N_PER_PENCE = 172.0 * 2.8 / 240.0;
    private static final double M_N_PER_SHILLING = 172.0 * 2.8 / 20.0;

    @Test
    void leagueAdmissionReadsAbout45PesosNotPence() {
        GameData data = GameData.loadDefault();
        DataRecord league = row(data, "economy", "league");
        double pesos = league.decimal("leagueAdmissionPence").doubleValue() * M_N_PER_PENCE;
        assertEquals(2779660.0 / 61500.0, pesos, 1.0, "the anchor gate over the capacity, in m$n: " + pesos);
        assertEquals("placeholder", league.str("confidence"));
        assertTrue(league.str("notes").contains("2.779.660"), "the anchor is named in the note");
        assertTrue(league.str("notes").contains("PLACEHOLDER"));
    }

    @Test
    void wagesAreThousandsOfPesosAWeekNotAFewPounds() {
        GameData data = GameData.loadDefault();
        DataRecord league = row(data, "contract_band", "league");
        double minPesos = league.decimal("seasonWageMin").doubleValue() * M_N_PER_SHILLING;
        double maxPesos = league.decimal("seasonWageMax").doubleValue() * M_N_PER_SHILLING;
        assertTrue(minPesos > 5000 && minPesos < 15000, "min " + minPesos);
        assertTrue(maxPesos > 30000 && maxPesos < 60000, "max " + maxPesos);
        assertTrue(league.str("notes").contains("NO SOURCED ANCHOR"));
    }

    private static DataRecord row(GameData data, String kind, String standing) {
        for (DataRecord r : data.records(kind, "1965")) {
            if (standing.equals(r.str("standing"))) {
                return r;
            }
        }
        throw new AssertionError("no " + kind + " row for " + standing);
    }
}
