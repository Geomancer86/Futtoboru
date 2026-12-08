package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.CareerCurrency;
import com.rndmodgames.futtoboru.engine.finances.ExpenseCalculator;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.finances.PackBooks;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * FIX-ARG-MONEY (D31, producer playtest of 2778c5b2): a 1965 River Plate career read weekly expenses of m$n 353 million
 * and a balance of m$n 4.5 to 7.2 billion. The books were right (the pack's m$n 12,938,000 balance, a m$n 37,737,000
 * wage bill, about m$n 778,000 a week with the running costs); the figures were ledger money (m$n) written with
 * {@link Money#format(BigDecimal)}, which reads engine pounds and turned them into m$n a second time (x the day's rate,
 * about 455). This pins the River Plate books inside the bands the H-13 anchor sets (a Primera gate of m$n 2,779,660,
 * 2 May 1965) and the text that shows them, and a £ club's line byte for byte as before.
 */
@Tag("slow")
class FixArgMoneyTests extends BaseTest {

    private static final long SEED = 1965L;
    /** H-13: gate receipts of Estudiantes 2-2 Boca Juniors, 2 May 1965, m$n */
    private static final BigDecimal GATE_ANCHOR = new BigDecimal("2779660");
    /** ARG65-WAGE: a paid man's band, m$n a month */
    private static final BigDecimal MONTH_MIN = new BigDecimal("2600");
    private static final BigDecimal MONTH_MAX = new BigDecimal("320000");

    static SaveGame game;
    static Club river;
    static PackBooks.Row pack;
    static BigDecimal balanceAtStart;
    static ClubExpenses week;
    static String line;
    static final List<String> swings = new ArrayList<>();

    @BeforeAll
    static void build() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("river-plate-buenos-aires")).seed(SEED));
        river = game.getCurrentClub();
        pack = db.getPackBooks().get("river-plate-buenos-aires");
        balanceAtStart = river.getClubBalance();
        week = new ExpenseCalculator(app).calculateWeeklyExpenses(river, game.getGameDate());
        line = FuttoboruGameEngine.expensesLine(river, week.getTotalExpenses());
        // ten days on the engine (a weekly expense run included): the balance never jumps by a fortune
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = game.getGameDate().toLocalDate().plusDays(10);
        BigDecimal last = balanceAtStart;
        for (int step = 0; step < 60 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
            for (Message m : game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            LocalDateTime before = game.getGameDate();
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            BigDecimal now = river.getClubBalance();
            if (now.subtract(last).abs().compareTo(GATE_ANCHOR.multiply(BigDecimal.valueOf(3))) > 0) {
                swings.add(before.toLocalDate() + ": " + last + " -> " + now);
            }
            last = now;
            if (!game.getGameDate().isAfter(before) && engine.getNextGameAction() != FuttoboruGameEngine.DRAW_ACTION) {
                break;
            }
        }
    }

    @AfterAll
    static void finish() {
        CareerCurrency.useGame(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theOpeningBalanceIsThePacksPesosInsideTheAnchorsBand() {
        assertNotNull(pack, "River Plate's 1965 books are in the pack");
        assertEquals("ars-mn", river.getBookCurrency());
        assertEquals(0, pack.balance().compareTo(balanceAtStart), "as written, not converted: " + balanceAtStart);
        assertTrue(balanceAtStart.compareTo(GATE_ANCHOR) > 0
                && balanceAtStart.compareTo(GATE_ANCHOR.multiply(BigDecimal.valueOf(50))) < 0,
                "a Primera balance is a few big gates, not billions: " + balanceAtStart);
    }

    @Test
    void theWeeklyWageBillAndExpensesFallInsideTheBands() {
        BigDecimal wages = ContractTerms.wageBill(river, false);
        BigDecimal low = MONTH_MIN.multiply(BigDecimal.valueOf(12 * 11)).divide(BigDecimal.valueOf(52), 2,
                java.math.RoundingMode.HALF_UP); // eleven paid men at the band's foot
        BigDecimal high = MONTH_MAX.multiply(BigDecimal.valueOf(12 * 30)).divide(BigDecimal.valueOf(52), 2,
                java.math.RoundingMode.HALF_UP); // thirty men at its head
        assertTrue(wages.compareTo(low) > 0 && wages.compareTo(high) < 0,
                "a week's wage bill inside the ARG65-WAGE band: " + wages + " not in " + low + ".." + high);
        BigDecimal total = week.getTotalExpenses();
        assertTrue(total.compareTo(GATE_ANCHOR) < 0 && total.compareTo(wages) >= 0,
                "a week's outgoings: the wages and running costs, under one big gate: " + total);
        assertTrue(swings.isEmpty(), "the balance jumped by a fortune: " + swings);
    }

    @Test
    void theExpenseLineReadsTheBooksOnce() {
        assertTrue(line.contains(BookMoney.text(river, week.getTotalExpenses())), line);
        assertTrue(line.contains("m$n"), line);
        assertFalse(line.contains(Money.format(week.getTotalExpenses())),
                "Money.format reads pounds and converts the m$n figure again: " + line);
    }

    @Test
    void aPoundClubsLineIsAsBefore() {
        SaveGame career = game;
        CareerCurrency.useGame(null); // a £ career (England, Scotland): no career money
        try {
            Club england = new Club();
            england.setName("Liverpool");
            england.setBookCurrency("gbp");
            england.setClubBalance(new BigDecimal("63300.00"));
            BigDecimal w = new BigDecimal("1821.15");
            assertEquals("Deducted weekly expenses: " + Money.format(w) + " from Liverpool (New balance: "
                    + Money.format(england.getClubBalance()) + ")", FuttoboruGameEngine.expensesLine(england, w));
        } finally {
            CareerCurrency.useGame(career);
        }
    }
}
