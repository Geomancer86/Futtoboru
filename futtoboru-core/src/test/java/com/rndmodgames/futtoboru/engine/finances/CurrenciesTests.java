package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-01 (D73, ECONOMY_1965 §2.2): {@code currencies.json} loads, a country's dated money is looked up by day, and
 * redenomination ratios follow the chain (old franc to new franc, réis to cruzeiro novo, m$n to peso ley); Decimal Day
 * switches the pound's display only.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class CurrenciesTests {

    private static GameData data;
    private static Currencies.Table table;

    @BeforeAll
    static void load() {
        data = GameData.loadDefault();
        table = Currencies.table(data);
    }

    @Test
    void theShippedFileLoadsClean() {
        assertEquals("", data.getReport().errorsText());
        for (String id : List.of("gbp", "usd", "ars-mn", "ars-ley", "frf-old", "frf", "brl-cruzeiro",
                "brl-cruzeiro-novo", "itl", "esp", "dem", "nlg", "pte", "bef")) {
            assertNotNull(table.get(id), id);
            assertTrue(data.get(GameData.CURRENCY, id).runtimeId() > 0, id);
        }
        Currencies.Money gbp = table.get("gbp");
        assertEquals("£", gbp.symbol());
        assertEquals(240, gbp.minorUnits());
        assertEquals(Currencies.SD, gbp.display());
        assertEquals(1, table.get("itl").minorUnits());
    }

    @Test
    void aCountrysMoneyIsDated() {
        assertEquals("gbp", table.countryCurrency("england", LocalDate.of(1888, 9, 8)));
        assertEquals("ars-mn", table.countryCurrency("argentina", LocalDate.of(1969, 12, 31)));
        assertEquals("ars-ley", table.countryCurrency("argentina", LocalDate.of(1970, 1, 1)));
        assertEquals("frf-old", table.countryCurrency("france", LocalDate.of(1959, 12, 31)));
        assertEquals("frf", table.countryCurrency("france", LocalDate.of(1965, 8, 21)));
        assertEquals("brl-cruzeiro", table.countryCurrency("brazil", LocalDate.of(1965, 8, 21)));
        assertEquals("brl-cruzeiro-novo", table.countryCurrency("brazil", LocalDate.of(1967, 2, 13)));
        assertEquals("dem", table.countryCurrency("germany", LocalDate.of(1965, 8, 21)));
        assertNull(table.countryCurrency("germany", LocalDate.of(1930, 1, 1)), "no Reichsmark staged yet");
        assertNull(table.countryCurrency("afghanistan", LocalDate.of(1965, 1, 1)), "no row: old data rules");
        assertTrue(table.periods("afghanistan").isEmpty());
    }

    @Test
    void theOldPerPoundFieldsStayOnArgentina() {
        assertNotNull(data.get(GameData.COUNTRY, "argentina").decimal("currencyPerPound"));
    }

    @Test
    void redenominationRatiosFollowTheChain() {
        assertEquals(0, new BigDecimal("100").compareTo(table.ratio("frf-old", "frf")));
        assertEquals(0, new BigDecimal("0.01").compareTo(table.ratio("frf", "frf-old")));
        assertEquals(0, new BigDecimal("100").compareTo(table.ratio("ars-mn", "ars-ley")));
        assertEquals(0, new BigDecimal("1000000").compareTo(table.ratio("brl-reis", "brl-cruzeiro-novo")));
        assertEquals(0, BigDecimal.ONE.compareTo(table.ratio("gbp", "gbp")));
        assertNull(table.ratio("gbp", "usd"), "two countries' moneys need an exchange rate (ECO-02)");
    }

    @Test
    void successorAndTheDayOfARedenomination() {
        assertEquals("frf-old", table.successor("frf-old", LocalDate.of(1959, 12, 31)));
        assertEquals("frf", table.successor("frf-old", LocalDate.of(1960, 1, 1)));
        assertEquals("brl-cruzeiro-novo", table.successor("brl-reis", LocalDate.of(1970, 1, 1)));
        Currencies.Redenomination nf = table.on("frf-old", LocalDate.of(1960, 1, 1));
        assertNotNull(nf);
        assertEquals("frf", nf.to());
        assertNull(table.on("frf-old", LocalDate.of(1960, 1, 2)));
    }

    @Test
    void aMalformedCurrencyIsRefused() {
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        GameData bad = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String text = base.read(path);
                if (path.equals("core/currencies.json")) {
                    return text.replace("\"to\": \"gbp\", \"ratio\": 1,", "\"to\": \"gbp\", \"ratio\": 2,")
                            .replace("\"to\": \"frf\", \"ratio\": 100,", "\"to\": \"frf\", \"ratio\": -1,")
                            .replace("\"minorUnits\": 1,", "\"minorUnits\": 0,");
                }
                if (path.equals("core/countries.json")) {
                    return text.replace("\"from\": \"1970-01-01\"", "\"from\": \"1969-06-01\"");
                }
                return text;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
        String errors = bad.getReport().errorsText();
        for (String expected : new String[] { "a display switch: ratio 1", "must be above 0", "must be at least 1",
                "overlaps the currency before it" }) {
            assertTrue(errors.contains(expected), expected + " missing in:\n" + errors);
        }
    }

    @Test
    void decimalDaySwitchesTheDisplayOnly() {
        LocalDate before = LocalDate.of(1971, 2, 14);
        LocalDate day = LocalDate.of(1971, 2, 15);
        assertEquals(Currencies.SD, table.display("gbp", before));
        assertEquals(240, table.minorUnits("gbp", before));
        assertEquals(Currencies.DECIMAL, table.display("gbp", day));
        assertEquals(100, table.minorUnits("gbp", day));
        assertEquals("gbp", table.successor("gbp", day), "same pound, nothing converted");
        assertTrue(table.on("gbp", day).displaySwitch("gbp"));
    }
}
