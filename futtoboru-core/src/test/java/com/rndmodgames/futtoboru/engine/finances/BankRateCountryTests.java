package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECO-16 (D73): the Bank Rate series runs 1888-1971 and a country may carry its own series. A club's overdraft follows
 * its own country's series (Argentina's banks), the Bank of England's elsewhere; AI clubs alike (D31). England's rate
 * from 1888 to 1893 is the staged R-411 table (ECO-16b, D68).
 */
class BankRateCountryTests extends BaseTest {

    private static final Map<String, BigDecimal> RULES = FinanceRules.defaults();

    private EngineTestWorld world;
    private BudgetManager budgets;
    private GameData data;

    @BeforeEach
    void world() {
        application.setSeed(1965L);
        world = new EngineTestWorld(application, 2);
        budgets = new BudgetManager(() -> world.game, null);
        budgets.setRules(() -> RULES);
        data = DatabaseLoader.getInstance().getGameData();
    }

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    private static void same(String expected, BigDecimal actual, String why) {
        assertEquals(0, d(expected).compareTo(actual), why + ": " + actual);
    }

    private void argentine(Club club) {
        club.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
    }

    @Test
    void theRateOnADateFollowsEachCountrysSeries() {
        List<BankRate.Change> england = BankRate.series(data, "england");
        List<BankRate.Change> argentina = BankRate.series(data, "argentina");
        same("6", BankRate.on(england, LocalDate.of(1965, 7, 1)), "England, 3 June 1965");
        same("8", BankRate.on(england, LocalDate.of(1967, 11, 20)), "the 1967 devaluation");
        same("2", BankRate.on(england, LocalDate.of(1945, 5, 8)), "cheap money 1932-51");
        same("5", BankRate.on(england, LocalDate.of(1971, 12, 31)), "the end of the series");
        same("18", BankRate.on(argentina, LocalDate.of(1965, 7, 1)), "Argentina, 1965");
        same("9", BankRate.on(argentina, LocalDate.of(1890, 11, 20)), "Argentina, the 1890 crisis");
        same("8", BankRate.on(argentina, LocalDate.of(1893, 3, 1)), "Argentina, the Banco de la Nacion");
        // a country with no series of its own borrows at the Bank of England's
        assertEquals(BankRate.series(data), BankRate.series(data, "scotland"));
        assertEquals(BankRate.series(data), england);
        assertTrue(BankRate.hasOwnSeries(data, "argentina"));
        assertFalse(BankRate.hasOwnSeries(data, "england"));
        assertFalse(BankRate.hasOwnSeries(data, null));
    }

    @Test
    void theShippedDataIsTheCodeSeriesForEveryCountry() {
        for (String country : new String[] { BankRate.BASE, "argentina" }) {
            List<BankRate.Change> code = BankRate.defaults(country);
            List<BankRate.Change> loaded = BankRate.series(data, country);
            assertEquals(code.size(), loaded.size(), country);
            for (int i = 0; i < code.size(); i++) {
                assertEquals(code.get(i).day(), loaded.get(i).day(), country);
                assertEquals(0, code.get(i).rate().compareTo(loaded.get(i).rate()), country + " " + code.get(i).day());
                assertEquals(code.get(i).reason(), loaded.get(i).reason(), country + " " + code.get(i).day());
            }
        }
        // without data the code series stands in, a country's own included
        same("18", BankRate.on(BankRate.series(null, "argentina"), LocalDate.of(1965, 7, 1)), "no data, Argentina");
        same("6", BankRate.on(BankRate.series(null, "wales"), LocalDate.of(1965, 7, 1)), "no data, Wales");
    }

    @Test
    void englandBeforeTheContinuedSeriesIsTheSourcedTable() {
        // ECO-16b re-pin: the 1888 - April 1892 placeholders gave way to the staged R-411 table (Palgrave, Table 13)
        String[][] r411 = { { "1888-01-01", "4" }, { "1888-01-12", "3.5" }, { "1888-01-19", "3" }, { "1888-02-16", "2.5" },
                { "1888-03-15", "2" }, { "1888-05-10", "3" }, { "1888-06-07", "2.5" }, { "1888-08-09", "3" },
                { "1888-09-13", "4" }, { "1888-10-04", "5" }, { "1889-01-10", "4" }, { "1889-01-24", "3.5" },
                { "1889-01-31", "3" }, { "1889-04-18", "2.5" }, { "1889-08-08", "3" }, { "1889-08-29", "4" },
                { "1889-09-26", "5" }, { "1889-12-30", "6" }, { "1890-02-20", "5" }, { "1890-03-06", "4.5" },
                { "1890-03-13", "4" }, { "1890-04-10", "3.5" }, { "1890-04-17", "3" }, { "1890-06-26", "4" },
                { "1890-07-31", "5" }, { "1890-08-21", "4" }, { "1890-09-25", "5" }, { "1890-11-07", "6" },
                { "1890-12-04", "5" }, { "1891-01-08", "4" }, { "1891-01-22", "3.5" }, { "1891-01-29", "3" },
                { "1891-04-16", "3.5" }, { "1891-05-07", "4" }, { "1891-05-14", "5" }, { "1891-06-04", "4" },
                { "1891-06-18", "3" }, { "1891-07-02", "2.5" }, { "1891-09-24", "3" }, { "1891-10-29", "4" },
                { "1891-12-10", "3.5" }, { "1892-01-21", "3" }, { "1892-04-07", "2.5" }, { "1892-04-28", "2" } };
        List<BankRate.Change> england = BankRate.series(data);
        for (int i = 0; i < r411.length; i++) {
            assertEquals(LocalDate.parse(r411[i][0]), england.get(i).day());
            same(r411[i][1], england.get(i).rate(), r411[i][0]);
        }
        assertEquals(LocalDate.of(1892, 10, 20), england.get(r411.length).day(), "the first continued change");
        same("2", BankRate.on(england, LocalDate.of(1892, 10, 19)), "the day before it");
        assertEquals("baring", BankRate.changeOn(england, LocalDate.of(1890, 11, 20)).reason());
    }

    @Test
    void anOverdraftsInterestUsesTheClubsCountryAiClubsAlike() {
        Club english = world.club(0);
        Club porteno = world.club(1); // no owner in this world: both are AI clubs
        argentine(porteno);
        english.setClubBalance(d("-520.00"));
        porteno.setClubBalance(d("-520.00"));
        LocalDateTime july = LocalDateTime.of(1965, 7, 3, 4, 0);
        BigDecimal margin = RULES.get(FinanceRules.OVERDRAFT_MARGIN);
        ClubExpenses e = new ClubExpenses();
        budgets.beforeBooking(english, e, july);
        ClubExpenses a = new ClubExpenses();
        budgets.beforeBooking(porteno, a, july);
        assertEquals(0, Overdraft.weeklyInterest(d("520"), d("6").add(margin)).compareTo(e.getInterestExpenses()),
                "England: Bank Rate 6 plus the margin");
        assertEquals(0, Overdraft.weeklyInterest(d("520"), d("18").add(margin)).compareTo(a.getInterestExpenses()),
                "Argentina: its banks' 18 plus the margin");
        assertNotEquals(0, e.getInterestExpenses().compareTo(a.getInterestExpenses()));
        // the screen's helpers read the same
        same(d("18").add(margin).toPlainString(), BudgetManager.annualRate(porteno, july.toLocalDate()), "screen rate");
        assertEquals(0, a.getInterestExpenses().compareTo(BudgetManager.weeklyInterest(porteno, july.toLocalDate())));
    }

    @Test
    void theWhyLineNamesTheClubsOwnBank() {
        Club english = world.club(0);
        Club porteno = world.club(1);
        argentine(porteno);
        assertNull(BankRate.ownSeriesOf(english));
        assertEquals("argentina", BankRate.ownSeriesOf(porteno));
        LocalDate day = LocalDate.of(1965, 7, 1);
        assertEquals(LanguageModLoader.format("finances_bank_why_ar_inflation", "18"),
                BudgetManager.bankRateWhy(porteno, day));
        assertEquals("finances_bank_why_devaluation",
                Overdraft.whyKey(BankRate.series(data), LocalDate.of(1967, 11, 20), null));
        assertEquals("finances_bank_why_argentina_down",
                Overdraft.whyKey(BankRate.series(data, "argentina"), LocalDate.of(1968, 1, 1), "argentina"));
        String line = BudgetManager.bankRateLine(porteno, day);
        assertTrue(line.contains("18") && !line.contains("{"), line);
        assertFalse(line.startsWith("Bank Rate"), "Argentina's line is its own bank's: " + line);
        assertTrue(BudgetManager.bankRateLine(english, day).startsWith("Bank Rate"));
    }

    @Test
    void everyReasonInTheDataHasAWhyLine() {
        for (String country : new String[] { BankRate.BASE, "argentina" }) {
            String own = BankRate.BASE.equals(country) ? null : country;
            List<BankRate.Change> series = BankRate.series(data, country);
            for (BankRate.Change c : series) {
                String key = Overdraft.whyKey(series, c.day(), own);
                String text = LanguageModLoader.format(key, Overdraft.percent(c.rate()));
                assertFalse(text.isBlank() || text.equals(key) || text.contains("{"), country + " " + c.day() + ": " + key);
            }
        }
        String line = LanguageModLoader.format(Overdraft.rateLineKey("argentina"), "8", "9");
        assertFalse(line.contains("{") || line.equals(Overdraft.rateLineKey("argentina")), line);
    }
}
