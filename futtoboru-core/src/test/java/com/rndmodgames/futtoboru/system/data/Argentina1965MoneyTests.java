package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * H-13 (D82 Q-6): the Argentine 1965 start pack's economy.json and contracts.json are on the m$n scale, not England's
 * 1888 pence. Engine units stay pounds (BookMoney turns them into m$n at about 482 m$n a pound in 1965, so one pence is
 * about 2 m$n): the anchor is the printed gate of Estudiantes 2-2 Boca (2 May 1965), $ 2.779.660, over the capacity
 * of its 1 y 57 ground, 28,000 (RB3-CAP65, low) = about 99 m$n upper bound, 59 charged a head (ECON-ANCHOR65).
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class Argentina1965MoneyTests {

    /** 172 m$n per US$ x 2.8 US$ per pound, 240 pence to the pound */
    private static final double M_N_PER_PENCE = 172.0 * 2.8 / 240.0;
    private static final double M_N_PER_SHILLING = 172.0 * 2.8 / 20.0;

    @Test
    void leagueAdmissionReadsAbout99PesosNotPence() {
        GameData data = GameData.loadDefault();
        DataRecord league = row(data, "economy", "league");
        double pesos = league.decimal("leagueAdmissionPence").doubleValue() * M_N_PER_PENCE;
        assertEquals(2779660.0 / 28000.0 * 0.59, pesos, 1.0, "the anchor gate over the capacity, in m$n: " + pesos);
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
        // ARG65-WAGE: the floor is the standard agreement (2,600 m$n a month = 600 a week), the top the stars (over
        // 320,000 a month = 73,846 a week): Revista Panorama, Oct 1965 (RP-MON65, unverified)
        assertEquals(2600.0 * 12 / 52, minPesos, 25.0, "min " + minPesos);
        assertEquals(320000.0 * 12 / 52, maxPesos, 740.0, "max " + maxPesos);
        assertTrue(league.str("notes").contains("RP-MON65"));
        assertTrue(league.str("notes").contains("win bonus"), "the bonus and loans that have no field are named");
        assertTrue(league.str("notes").contains("Velez 5,192,374"));
    }

    @Test
    void noClubsBandPassesTheStarsPayOrWhatItsWageBillCanPay() {
        GameData data = GameData.loadDefault();
        DataRecord league = row(data, "contract_band", "league");
        double min = league.decimal("seasonWageMin").doubleValue() * M_N_PER_SHILLING;
        double max = league.decimal("seasonWageMax").doubleValue() * M_N_PER_SHILLING;
        double mid = (min + max) / 2; // PackBooks.bandScale: a club's scale = its pay per man / the band's middle
        double starsWeek = 320000.0 * 12 / 52;
        int checked = 0;
        for (DataRecord sq : data.records("squad", "1965")) {
            double perMan = sq.decimal("wageBill").doubleValue() / sq.strs("players").size() / 52;
            double scale = perMan / mid;
            assertTrue(max * scale <= starsWeek * 1.01, sq.str("club") + " top " + max * scale + " m$n a week");
            assertTrue(max * scale <= sq.decimal("wageBill").doubleValue() / 52,
                    sq.str("club") + " top is more than its whole weekly wage bill");
            checked++;
        }
        assertTrue(checked >= 80, "clubs checked: " + checked);
        // Boca (scale of about 1): floor and top at the anchors
        DataRecord boca = null;
        for (DataRecord sq : data.records("squad", "1965")) {
            if ("boca-juniors".equals(sq.str("club"))) {
                boca = sq;
            }
        }
        assertTrue(boca != null, "Boca is in the pack");
        double scale = boca.decimal("wageBill").doubleValue() / boca.strs("players").size() / 52 / mid;
        assertTrue(scale > 0.8 && scale <= 1.01, "Boca scale " + scale);
        assertTrue(max * scale > 55000 && max * scale <= starsWeek * 1.01, "Boca top " + max * scale);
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
