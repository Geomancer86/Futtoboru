package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.finances.Budget;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;

/**
 * ECO-09 (D73): the redenominations divide every club's books in the old money by the ratio on the day and switch its
 * money, once; the pound's Decimal Day only switches the display from 15 Feb 1971.
 */
class RedenominationsTests extends BaseTest {

    private static final LocalDate PESO_LEY = LocalDate.of(1970, 1, 1);
    private static final LocalDate NEW_FRANC = LocalDate.of(1960, 1, 1);
    private static final LocalDate CRUZEIRO_NOVO = LocalDate.of(1967, 2, 13);

    private Currencies.Table table;

    @BeforeEach
    void setUp() {
        table = Currencies.table();
        CareerCurrency.useGame(null);
    }

    @AfterEach
    void noDay() {
        BookMoney.useDay(null);
        CareerCurrency.useGame(null);
    }

    private static Club argentine(String name, String balance) {
        Club club = new Club(name);
        Country c = new Country();
        c.setDataId("argentina");
        c.setCurrency(new Currency("$", "m$n", new BigDecimal("11.45"), null));
        club.setCountry(c);
        club.setBookCurrency("ars-mn");
        club.setClubBalance(new BigDecimal(balance));
        ClubCommittee committee = new ClubCommittee();
        committee.setStartBalance(new BigDecimal("50000"));
        committee.setWageBandPence(360000);
        club.setCommittee(committee);
        Budget budget = new Budget();
        budget.setExpectedGates(new BigDecimal("900000"));
        club.setBudget(budget);
        club.getFinancialHistory().add(new FinancialSnapshot(1L, LocalDateTime.of(1969, 12, 28, 0, 0),
                new BigDecimal("123456.78")));
        PlayerContract k = new PlayerContract();
        k.setWeeklyWage(new BigDecimal("25000"));
        club.getPlayerContracts().add(k);
        return club;
    }

    private static Club english(String balance) {
        Club club = new Club("Preston");
        club.setBookCurrency(Amount.GBP);
        club.setClubBalance(new BigDecimal(balance));
        return club;
    }

    @Test
    void thePesoLeyDayConvertsEveryArgentineClubOnce() {
        Club racing = argentine("Racing", "1234567.89");
        Club boca = argentine("Boca", "-20000");
        Club preston = english("1500.25");
        List<Club> clubs = new ArrayList<>(List.of(racing, boca, preston));
        BookMoney.useDay(PESO_LEY);

        assertTrue(Redenominations.apply(clubs, PESO_LEY.minusDays(1), table).isEmpty(), "nothing the day before");
        assertEquals("ars-mn", racing.getBookCurrency());

        Map<String, Redenominations.Change> changes = Redenominations.apply(clubs, PESO_LEY, table);
        assertEquals(1, changes.size());
        Redenominations.Change c = changes.get("ars-mn");
        assertEquals("ars-ley", c.to());
        assertEquals(2, c.clubs());
        assertEquals(0, new BigDecimal("100").compareTo(c.ratio()), "the ratio from currencies.json");

        assertEquals("ars-ley", racing.getBookCurrency());
        assertEquals(0, new BigDecimal("12345.6789").compareTo(racing.getClubBalance()));
        assertEquals(0, new BigDecimal("-200").compareTo(boca.getClubBalance()));
        assertEquals(0, new BigDecimal("500").compareTo(racing.getCommittee().getStartBalance()));
        assertEquals(3600, racing.getCommittee().getWageBandPence());
        assertEquals(0, new BigDecimal("9000").compareTo(racing.getBudget().getExpectedGates()));
        assertEquals(0, new BigDecimal("1234.5678").compareTo(racing.getFinancialHistory().get(0).getBalance()));
        assertEquals(0, new BigDecimal("250").compareTo(racing.getPlayerContracts().get(0).getWeeklyWage()));

        assertEquals(Amount.GBP, preston.getBookCurrency());
        assertEquals(new BigDecimal("1500.25"), preston.getClubBalance(), "a £ club is not touched");

        // idempotent: the same day again, and the next day, change nothing
        assertTrue(Redenominations.apply(clubs, PESO_LEY, table).isEmpty());
        assertTrue(Redenominations.apply(clubs, PESO_LEY.plusDays(1), table).isEmpty());
        assertEquals(0, new BigDecimal("12345.6789").compareTo(racing.getClubBalance()));
    }

    @Test
    void aClubThatMissedTheDayIsConvertedTheNextDay() {
        Club late = argentine("Huracan", "5000");
        Redenominations.apply(List.of(late), LocalDate.of(1970, 3, 1), table);
        assertEquals("ars-ley", late.getBookCurrency());
        assertEquals(0, new BigDecimal("50").compareTo(late.getClubBalance()));
    }

    @Test
    void theNewDayRateReadsTheConvertedBooksAtTheSameValue() {
        Club racing = argentine("Racing", "350000");
        BookMoney.useDay(PESO_LEY.minusDays(1));
        BigDecimal before = BookMoney.balancePounds(racing);
        BookMoney.useDay(PESO_LEY);
        Redenominations.apply(List.of(racing), PESO_LEY, table);
        BigDecimal after = BookMoney.balancePounds(racing);
        assertEquals(0, before.setScale(0, java.math.RoundingMode.HALF_UP)
                .compareTo(after.setScale(0, java.math.RoundingMode.HALF_UP)), before + " vs " + after);
    }

    @Test
    void aClubWithPoundBooksOnlyChangesItsMoney() {
        Club paris = new Club("Racing Paris");
        paris.setBookCurrency("frf-old");
        paris.setClubBalance(new BigDecimal("1000"));
        Club santos = new Club("Santos");
        santos.setBookCurrency("brl-cruzeiro");
        santos.setClubBalance(new BigDecimal("700"));
        Redenominations.apply(List.of(paris, santos), NEW_FRANC, table);
        assertEquals("frf", paris.getBookCurrency());
        assertEquals("brl-cruzeiro", santos.getBookCurrency(), "the cruzeiro novo is 1967");
        assertEquals(new BigDecimal("1000"), paris.getClubBalance(), "no era rate: the books were pounds");
        Redenominations.apply(List.of(santos), CRUZEIRO_NOVO, table);
        assertEquals("brl-cruzeiro-novo", santos.getBookCurrency());
    }

    @Test
    void theDayStepSendsOneNewsLine() {
        SaveGame game = new SaveGame();
        game.getAllClubs().add(argentine("Racing", "100"));
        game.getAllClubs().add(argentine("Boca", "100"));
        List<Message> news = new ArrayList<>();
        Redenominations.daily(game, PESO_LEY, news::add);
        assertEquals(1, news.size());
        assertEquals(Redenominations.MSG, news.get(0).getMessageType());
        assertTrue(news.get(0).getTitle().contains("Peso ley"), news.get(0).getTitle());
        assertTrue(news.get(0).getPlainTextMessage().contains("100"), news.get(0).getPlainTextMessage());
        news.clear();
        Redenominations.daily(game, PESO_LEY.plusDays(1), news::add);
        assertTrue(news.isEmpty(), "never twice");

        Redenominations.daily(new SaveGame(), LocalDate.of(1971, 2, 15), news::add);
        assertEquals(1, news.size());
        assertEquals(Redenominations.MSG_DECIMAL, news.get(0).getMessageType());
    }

    @Test
    void thePoundIsDecimalFromDecimalDayOnly() {
        GameOptions.MoneyFormat format = GameOptions.moneyFormat();
        GameOptions.LsdStyle style = GameOptions.lsdStyle();
        try {
            GameOptions.setMoneyFormat(GameOptions.MoneyFormat.SD);
            GameOptions.setLsdStyle(GameOptions.LsdStyle.LEDGER);
            BigDecimal amount = new BigDecimal("3.375");
            BookMoney.useDay(LocalDate.of(1888, 9, 8));
            assertEquals("£3 7s 6d", GameFormat.money(amount), "English money unchanged before");
            BookMoney.useDay(LocalDate.of(1971, 2, 14));
            assertEquals("£3 7s 6d", GameFormat.money(amount), "the day before Decimal Day");
            assertFalse(Money.decimalPounds(LocalDate.of(1971, 2, 14)));
            BookMoney.useDay(LocalDate.of(1971, 2, 15));
            assertTrue(Money.decimalPounds(LocalDate.of(1971, 2, 15)));
            assertEquals("£3.38", GameFormat.money(amount), "decimal from 15 Feb 1971");
            assertEquals("£3.38", Money.format(Amount.of(amount, Amount.GBP), LocalDate.of(1972, 1, 1)));
            assertEquals(new BigDecimal("3.375"), amount, "display only");
        } finally {
            GameOptions.setMoneyFormat(format);
            GameOptions.setLsdStyle(style);
        }
    }
}
