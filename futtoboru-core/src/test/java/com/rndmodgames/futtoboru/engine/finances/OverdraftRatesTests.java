package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-16: Bank Rate continued to 1971 and a country's own overdraft rate (Argentina's series; England Bank Rate plus a
 * margin; Scotland and Ireland follow the UK). The rate by date and country, the fallback, pre-1892 unchanged, and the
 * weekly interest of a club of each country.
 */
class OverdraftRatesTests extends BaseTest {

    private static final Map<String, BigDecimal> RULES = FinanceRules.defaults();

    private GameData data;
    private List<BankRate.Change> bank;
    private Map<String, List<OverdraftRates.Step>> own;

    @BeforeEach
    void data() {
        data = DatabaseLoader.getInstance().getGameData();
        bank = BankRate.series(data);
        own = OverdraftRates.series(data);
    }

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    private static Club club(String country, String books) {
        Country c = new Country();
        c.setDataId(country);
        Club club = new Club();
        club.setCountry(c);
        club.setBookCurrency(books);
        return club;
    }

    private BigDecimal rate(Club club, String day) {
        return OverdraftRates.annualRate(own, club, bank, RULES, LocalDate.parse(day));
    }

    // ------------------------------------------------------------------------------------- Bank Rate to 1971

    @Test
    void bankRateRunsOnToTheEndOfTheSixties() {
        assertEquals(LocalDate.of(1971, 9, 2), bank.get(bank.size() - 1).day());
        for (int i = 1; i < bank.size(); i++) {
            assertTrue(bank.get(i).day().isAfter(bank.get(i - 1).day()), "in order: " + bank.get(i).day());
        }
        assertEquals(0, d("10").compareTo(BankRate.on(bank, LocalDate.of(1914, 8, 1))), "the outbreak of the war");
        assertEquals(0, d("5").compareTo(BankRate.on(bank, LocalDate.of(1914, 8, 6))));
        assertEquals(0, d("2").compareTo(BankRate.on(bank, LocalDate.of(1935, 6, 1))), "cheap money");
        assertEquals(0, d("7").compareTo(BankRate.on(bank, LocalDate.of(1957, 9, 19))));
        assertEquals(0, d("8").compareTo(BankRate.on(bank, LocalDate.of(1968, 1, 1))));
        assertEquals(0, d("5").compareTo(BankRate.on(bank, LocalDate.of(1975, 1, 1))), "after it: its last");
    }

    @Test
    void theYearsBeforeEighteenNinetyTwoAreTheOldSeriesUnchanged() {
        List<BankRate.Change> old = BankRate.defaults();
        for (int i = 0; i < old.size(); i++) {
            assertEquals(old.get(i).day(), bank.get(i).day());
            assertEquals(0, old.get(i).rate().compareTo(bank.get(i).rate()), old.get(i).day().toString());
            assertEquals(old.get(i).reason(), bank.get(i).reason(), old.get(i).day().toString());
        }
        // every day of 1888-91 prices an English, a Scottish and an Argentine club as the old series did
        Club england = club("england", "gbp");
        Club argentina = club("argentina", "ars-mn");
        for (LocalDate day = LocalDate.of(1888, 1, 1); day.isBefore(LocalDate.of(1892, 1, 1)); day = day.plusDays(5)) {
            BigDecimal before = Overdraft.annualRate(old, RULES, day);
            assertEquals(0, before.compareTo(OverdraftRates.annualRate(own, england, bank, RULES, day)), day.toString());
            assertEquals(0, before.compareTo(OverdraftRates.annualRate(own, argentina, bank, RULES, day)), day.toString());
        }
    }

    // ------------------------------------------------------------------------------------- by country

    @Test
    void anEnglishOverdraftIsBankRatePlusTheMargin() {
        Club england = club("england", "gbp");
        assertEquals(0, d("11").compareTo(rate(england, "1914-08-02")), "10 + 1");
        assertEquals(0, d("6.5").compareTo(rate(england, "1960-07-01")), "5.5 + 1");
        assertEquals(0, d("3").compareTo(rate(england, "1934-01-01")), "2 + 1");
    }

    @Test
    void scotlandAndIrelandFollowTheUk() {
        Club england = club("england", "gbp");
        for (String country : new String[] { "scotland", "ireland", "wales" }) {
            Club club = club(country, "gbp");
            assertNull(OverdraftRates.stepFor(own, club, LocalDate.of(1930, 1, 1)), country + " has no series of its own");
            for (String day : new String[] { "1895-03-01", "1914-08-01", "1960-07-01", "1971-10-01" }) {
                assertEquals(0, rate(england, day).compareTo(rate(club, day)), country + " " + day);
            }
        }
    }

    @Test
    void argentinaHasItsOwnSeriesInPesosBooks() {
        Club argentina = club("argentina", "ars-mn");
        assertEquals(0, d("9").compareTo(rate(argentina, "1895-11-01")));
        assertEquals(0, d("8").compareTo(rate(argentina, "1905-01-01")));
        assertEquals(0, d("10").compareTo(rate(argentina, "1914-09-01")), "the war");
        assertEquals(0, d("18").compareTo(rate(argentina, "1965-06-01")));
        assertEquals(0, d("20").compareTo(rate(argentina, "1971-01-01")));
        // not Bank Rate plus a margin: the Bank's moves leave it alone
        assertEquals(0, rate(argentina, "1964-12-01").compareTo(rate(argentina, "1964-10-01")));
        assertEquals(0, rate(club("argentina", "ars-ley"), "1971-01-01").compareTo(d("20")), "the peso ley, same series");
        OverdraftRates.Step step = OverdraftRates.stepFor(own, argentina, LocalDate.of(1965, 6, 1));
        assertNotNull(step);
        assertEquals(0, d("18").compareTo(step.rate()));
        assertNull(step.margin());
    }

    @Test
    void theFallbackIsBankRatePlusTheRuleMargin() {
        // a day before the country's series starts (1892) follows the UK: Bank Rate 4 + the rule's 1 point
        Club argentina = club("argentina", "ars-mn");
        assertNull(OverdraftRates.stepFor(own, argentina, LocalDate.of(1890, 6, 26)));
        assertEquals(0, d("5").compareTo(rate(argentina, "1890-06-26")));
    }

    @Test
    void anArgentineClubKeepingPoundBooksFollowsTheUk() {
        Club pounds = club("argentina", "gbp");
        assertNull(OverdraftRates.stepFor(own, pounds, LocalDate.of(1930, 1, 1)));
        assertEquals(0, rate(club("england", "gbp"), "1930-03-01").compareTo(rate(pounds, "1930-03-01")));
        assertNull(OverdraftRates.stepFor(own, null, LocalDate.of(1930, 1, 1)));
        assertNull(OverdraftRates.stepFor(own, new Club(), LocalDate.of(1930, 1, 1)));
        assertNull(OverdraftRates.stepFor(Map.of(), club("argentina", "ars-mn"), LocalDate.of(1930, 1, 1)), "no data");
    }

    // ------------------------------------------------------------------------------------- the books

    @Test
    void aWeeksInterestFollowsTheClubsCountryForPlayerAndAiClubsAlike() {
        application.setSeed(1895L);
        EngineTestWorld world = new EngineTestWorld(application, 2);
        BudgetManager budgets = new BudgetManager(() -> world.game, new MessageManager(application));
        budgets.setData(() -> RULES, () -> bank, () -> own);
        LocalDateTime day = LocalDateTime.of(1895, 11, 1, 4, 0);
        Club english = world.club(0);
        Club argentine = world.club(1);
        english.setCommittee(new ClubCommittee());
        argentine.setCommittee(new ClubCommittee());
        argentine.setCountry(club("argentina", null).getCountry());
        argentine.setBookCurrency("ars-mn");
        english.setClubBalance(d("-520.00"));
        argentine.setClubBalance(d("-520.00"));
        ClubExpenses a = new ClubExpenses();
        a.calculateTotal();
        budgets.beforeBooking(english, a, day);
        ClubExpenses b = new ClubExpenses();
        b.calculateTotal();
        budgets.beforeBooking(argentine, b, day);
        assertEquals(0, d("0.30").compareTo(a.getInterestExpenses()), "Bank Rate 2 + 1 on 520: " + a.getInterestExpenses());
        assertEquals(0, d("0.90").compareTo(b.getInterestExpenses()), "9 on 520: " + b.getInterestExpenses());
    }
}
