package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.finances.FxRates;

/**
 * H-13b (D82) + FX-ARG: the Argentine 1891 and 1893 start packs' economy.json and contracts.json are the plain English
 * 1892-93 money again (engine pounds, pence and shillings); it reads in m$n through the dated exchange rows of
 * core/exchange_rates.json (5.04 gold pesos a pound x Williams 1920: 3.87 paper pesos per gold peso in 1891, 3.24 in
 * 1893). No club figure is sourced: every row stays a placeholder.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class Argentina1890sMoneyTests {

    private static final double GOLD_PER_POUND = 5.04;

    /** engine pounds to m$n on 1 Sep of {@code year}, through the dated exchange row */
    private static double mnPerPound(GameData data, String year) {
        return FxRates.table(data).rate("gbp", "ars-mn", LocalDate.parse(year + "-09-01")).doubleValue();
    }

    @Test
    void admissionIsAboutHalfAPesoNotEnglishPence() {
        GameData data = GameData.loadDefault();
        for (String[] y : new String[][] { { "1891", "3.87" }, { "1893", "3.24" } }) {
            DataRecord league = row(data, "economy", y[0], "league");
            assertEquals(6.0, league.decimal("leagueAdmissionPence").doubleValue(), 0.0, "plain English 6d");
            double pesos = league.decimal("leagueAdmissionPence").doubleValue() * mnPerPound(data, y[0]) / 240.0;
            // English 6d at the year's market rate: 6d / (240 / 5.04 d a gold peso) x paper pesos per gold peso
            double expected = 6.0 / (240.0 / GOLD_PER_POUND) * Double.parseDouble(y[1]);
            assertEquals(expected, pesos, 0.02, y[0] + " league admission in m$n: " + pesos);
            assertTrue(pesos > 0.3 && pesos < 0.6, y[0] + " " + pesos);
            assertEquals("placeholder", league.str("confidence"));
            assertTrue(league.str("notes").contains("FX-ARG"), y[0]);
        }
    }

    @Test
    void startingBalanceIsThousandsOfPesos() {
        GameData data = GameData.loadDefault();
        for (String y : new String[] { "1891", "1893" }) {
            double rate = mnPerPound(data, y);
            double pesos = row(data, "economy", y, "amateur").decimal("startingBalance").doubleValue() * rate;
            assertTrue(pesos > 200 && pesos < 2000, y + " amateur start balance m$n " + pesos);
            pesos = row(data, "economy", y, "league").decimal("startingBalance").doubleValue() * rate;
            assertTrue(pesos > 2000 && pesos < 20000, y + " league start balance m$n " + pesos);
        }
    }

    @Test
    void amateurClubsPayExpensesOnlyAndTheyReadInPesos() {
        GameData data = GameData.loadDefault();
        for (String y : new String[] { "1891", "1893" }) {
            double rate = mnPerPound(data, y);
            DataRecord amateur = row(data, "contract_band", y, "amateur");
            assertEquals(0, amateur.decimal("seasonWageMax").doubleValue(), 0.0, y + " strict amateur: no wage");
            double expenses = amateur.decimal("amateurExpenses").doubleValue() * rate / 20.0;
            assertTrue(expenses > 1.5 && expenses < 5.0, y + " expenses a week in m$n " + expenses);
            double max = row(data, "contract_band", y, "league").decimal("seasonWageMax").doubleValue() * rate / 20.0;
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
