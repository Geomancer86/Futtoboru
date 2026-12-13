package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * ECO-06 (D73, ECONOMY_1965 §6): one headless Argentine season, Lomas Athletic's secretary from January 1893 into
 * January 1894, kept in pesos m$n end to end. Every Argentine club, the player's and the AI's (D31), keeps its books in
 * pesos: every day its balance moves by exactly its income less its expenditure (the books balance), its gates are the
 * match's takings at 11.45 pesos to the pound, its weekly costs are booked to the centavo, and the save writes and reads
 * the very same pesos.
 */
@Tag("slow")
class ArgentineBooksSeasonTests extends BaseTest {

    private static final long SEED = 1893L;
    private static final BigDecimal PESOS = new BigDecimal("11.45");
    /** a day's balance may differ from its booked income less expenditure by rounding only */
    private static final BigDecimal CENTAVO = new BigDecimal("0.01");

    static SaveGame game;
    static Club lomas;
    static final List<Club> argentine = new ArrayList<>();
    static final List<String> unbalanced = new ArrayList<>();
    static int days;
    static int resets;
    static LocalDate reached;

    @BeforeAll
    static void play() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if ("1893".equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, "1893 is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<Country> selected = builder.defaultCountries(season, builder.countries(season));
        NewCareerChoices choices = new NewCareerChoices().season(season).countries(selected);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(choices.startingCountry());
        game = builder.start(choices.manager(owner).profession(db.getProfessionByDataId(Profession.SECRETARY))
                .club(db.getClubByDataId("lomas-athletic")).seed(SEED));
        lomas = game.getCurrentClub();
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())
                    && !argentine.contains(c)) {
                argentine.add(c);
            }
        }
        Map<Long, BigDecimal[]> last = new HashMap<>();
        for (Club c : argentine) {
            last.put(c.getId(), ledger(c));
        }
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = LocalDate.of(1894, 1, 20);
        for (int step = 0; step < 1200 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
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
            if (!game.getGameDate().isAfter(before) && engine.getNextGameAction() != FuttoboruGameEngine.DRAW_ACTION) {
                break;
            }
            days++;
            for (Club c : argentine) {
                BigDecimal[] now = ledger(c);
                BigDecimal[] was = last.put(c.getId(), now);
                if (now[1].compareTo(was[1]) < 0 && now[2].compareTo(was[2]) < 0) {
                    resets++; // the season's totals start again (ContractManager): that day is not compared
                    continue;
                }
                BigDecimal moved = now[0].subtract(was[0]);
                BigDecimal booked = now[1].subtract(was[1]).subtract(now[2].subtract(was[2]));
                if (moved.subtract(booked).abs().compareTo(CENTAVO) > 0) {
                    unbalanced.add(before.toLocalDate() + " " + c.getName() + ": balance moved " + moved
                            + ", books say " + booked);
                }
            }
        }
        reached = game.getGameDate().toLocalDate();
    }

    /** [balance, season income, season expenditure] */
    private static BigDecimal[] ledger(Club c) {
        return new BigDecimal[] { nz(c.getClubBalance()), nz(c.getSeasonIncome()), nz(c.getSeasonExpenditure()) };
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theSeasonRunsAndEveryArgentineClubKeepsItsBooksInPesos() {
        assertTrue(!reached.isBefore(LocalDate.of(1894, 1, 1)), "a whole season played: " + reached);
        assertTrue(argentine.size() >= 5 && argentine.contains(lomas), "the player's and the AI's: " + argentine.size());
        for (Club c : argentine) {
            assertEquals("ars-mn", c.getBookCurrency(), c.getName());
            assertEquals(0, PESOS.compareTo(BookMoney.rate(c)), c.getName());
            assertEquals("ars-mn", BookMoney.ledgerMoney(c), c.getName());
        }
        assertTrue(BookMoney.text(lomas, lomas.getClubBalance()).startsWith("m$n"), "the desk reads pesos");
    }

    @Test
    void theBooksBalanceEveryDay() {
        assertTrue(days > 300, "days played: " + days);
        assertTrue(resets <= argentine.size() * 2, "season totals start again about once a club: " + resets);
        assertTrue(unbalanced.isEmpty(), unbalanced.size() + " unbalanced days: "
                + unbalanced.subList(0, Math.min(10, unbalanced.size())));
    }

    @Test
    void gatesAreTheTakingsInPesosAndCostsAreToTheCentavo() {
        int gates = 0;
        int weeks = 0;
        int incomes = 0;
        for (Club c : argentine) {
            for (MatchIncome income : c.getMatchIncomes()) {
                incomes += income.getTicketRevenue() != null && income.getTicketRevenue().signum() > 0 ? 1 : 0;
                Match m = match(c, income.getMatchId());
                if (m == null || m.getMatchRevenue() == null || m.getMatchRevenue().signum() <= 0
                        || !c.getId().equals(m.getHomeClubId()) || income.getTicketRevenue().signum() <= 0) {
                    continue;
                }
                // the home club books each day's takings at 11.45, to the centavo: within a centavo a day of sales
                BigDecimal expected = m.getMatchRevenue().multiply(PESOS);
                assertTrue(income.getTicketRevenue().subtract(expected).abs().compareTo(new BigDecimal("0.30")) <= 0,
                        c.getName() + " gate of match " + m.getId() + ": " + income.getTicketRevenue() + " for "
                                + m.getMatchRevenue() + " pounds of takings");
                gates++;
            }
            for (ClubExpenses e : c.getExpensesHistory()) {
                if ("WEEKLY".equals(e.getPeriodType())) {
                    assertTrue(e.getTotalExpenses().scale() <= 2, c.getName() + " week " + e.getPeriodStart() + ": "
                            + e.getTotalExpenses());
                    weeks++;
                }
            }
        }
        assertTrue(gates > 10, "home gates booked: " + gates + " of " + incomes + " gate entries");
        assertTrue(weeks > 40, "weekly books kept: " + weeks);
    }

    @Test
    void theSaveWritesAndReadsTheSamePesos() {
        String text = SaveCodec.encode(game, "ECO-06", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult back = SaveCodec.decode(text);
        assertTrue(back.isLoaded(), back.toString());
        for (Club c : argentine) {
            Club loaded = back.getGame().getClubById(c.getId());
            assertNotNull(loaded, c.getName());
            assertEquals(0, c.getClubBalance().compareTo(loaded.getClubBalance()), c.getName() + ": no conversion");
            assertEquals(0, c.getSeasonIncome().compareTo(loaded.getSeasonIncome()), c.getName());
            assertEquals(c.getMatchIncomes().size(), loaded.getMatchIncomes().size(), c.getName());
        }
    }

    private static Match match(Club c, Long id) {
        if (id == null) {
            return null;
        }
        for (List<Match> list : List.of(c.getPlayedMatches(), c.getScheduledMatches())) {
            for (Match m : list) {
                if (m != null && id.equals(m.getId())) {
                    return m;
                }
            }
        }
        return null;
    }
}
