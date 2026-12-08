package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * H-13b (D82): the Argentine 1891 and 1893 start packs' economy.json and contracts.json are the English 1892-93 money
 * read in m$n at the year's printed market rate (Williams 1920: 3.87 paper pesos per gold peso in 1891, 3.24 in 1893),
 * not at the engine's 1899 parity. Engine units stay pounds, pence and shillings; BookMoney turns them into m$n at
 * the era rate (countries.json currencyPerPound 11.45). No club figure is sourced: every row stays a placeholder.
 */
class Argentina1890sMoneyTests {

    /** engine pounds to m$n in 1891/1893 (BookMoney's era rate, no dated table before 1930) */
    private static final double M_N_PER_POUND = 11.45;
    private static final double GOLD_PER_POUND = 5.04;

    @Test
    void admissionIsAboutHalfAPesoNotEnglishPence() {
        GameData data = GameData.loadDefault();
        for (String[] y : new String[][] { { "1891", "3.87" }, { "1893", "3.24" } }) {
            DataRecord league = row(data, "economy", y[0], "league");
            double pesos = league.decimal("leagueAdmissionPence").doubleValue() * M_N_PER_POUND / 240.0;
            // English 6d at the year's market rate: 6d / (240 / 5.04 d a gold peso) x paper pesos per gold peso
            double expected = 6.0 / (240.0 / GOLD_PER_POUND) * Double.parseDouble(y[1]);
            assertEquals(expected, pesos, 0.02, y[0] + " league admission in m$n: " + pesos);
            assertTrue(pesos > 0.3 && pesos < 0.6, y[0] + " " + pesos);
            assertEquals("placeholder", league.str("confidence"));
            assertTrue(league.str("notes").contains("NO SOURCED CLUB FIGURE"), y[0]);
            assertTrue(league.str("notes").contains("PLACEHOLDER"), y[0]);
        }
    }

    @Test
    void startingBalanceIsThousandsOfPesos() {
        GameData data = GameData.loadDefault();
        for (String y : new String[] { "1891", "1893" }) {
            double pesos = row(data, "economy", y, "amateur").decimal("startingBalance").doubleValue() * M_N_PER_POUND;
            assertTrue(pesos > 200 && pesos < 2000, y + " amateur start balance m$n " + pesos);
            pesos = row(data, "economy", y, "league").decimal("startingBalance").doubleValue() * M_N_PER_POUND;
            assertTrue(pesos > 2000 && pesos < 20000, y + " league start balance m$n " + pesos);
        }
    }

    @Test
    void amateurClubsPayExpensesOnlyAndTheyReadInPesos() {
        GameData data = GameData.loadDefault();
        for (String y : new String[] { "1891", "1893" }) {
            DataRecord amateur = row(data, "contract_band", y, "amateur");
            assertEquals(0, amateur.decimal("seasonWageMax").doubleValue(), 0.0, y + " strict amateur: no wage");
            double expenses = amateur.decimal("amateurExpenses").doubleValue() * M_N_PER_POUND / 20.0;
            assertTrue(expenses > 1.5 && expenses < 5.0, y + " expenses a week in m$n " + expenses);
            assertTrue(amateur.str("notes").contains("expenses only"), y);
            double max = row(data, "contract_band", y, "league").decimal("seasonWageMax").doubleValue()
                    * M_N_PER_POUND / 20.0;
            assertTrue(max > 40 && max < 100, y + " top wage a week in m$n " + max);
        }
    }

    private static DataRecord row(GameData data, String kind, String season, String standing) {
        for (DataRecord r : data.records(kind, season)) {
            if (standing.equals(r.str("standing")) && r.str("country") == null) {
                return r;
            }
        }
        throw new AssertionError("no " + kind + " row for " + standing + " in " + season);
    }
}
