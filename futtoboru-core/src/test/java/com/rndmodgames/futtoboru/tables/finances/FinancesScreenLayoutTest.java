package com.rndmodgames.futtoboru.tables.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIN-WORDS, headless (a no-op GL and batch): the Finances screen at 1280x720 and 1920x1080 opens with the head line
 * "Sound ★★★★☆ the gate covers the wages" and the wage bill under it; the stars show in words-and-stars, the figures
 * only in the figures mode; nothing runs past the side of the stage; money reads in the chosen £sd style.
 */
class FinancesScreenLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 1920, 1080, 1.5f } };

    private static boolean loadedVisUi;
    private EngineTestWorld world;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    @AfterEach
    void resetOptions() {
        GameOptions.reset();
        com.rndmodgames.futtoboru.engine.finances.CareerCurrency.useGame(null); // ARG-PLAY-4: no peso career leaks
    }

    /**
     * ARG-PLAY-4 (D71 Q3): an Argentine career's accounts read in pesos m$n with a faint "(about £X)" under the balance
     * and the wage bill and the day's gold premium as one line; an English career shows neither.
     */
    @Test
    void anArgentineCareerReadsInPesosWithTheSterlingLineAndTheGoldNote() {
        Stage stage = stage();
        try {
            FinancesScreenTable screen = screen(stage, SIZES[0]);
            assertTrue(screen.findActor("finance-pound-line") == null, "no £ line in a £ career");
            assertTrue(screen.findActor("finance-gold-line") == null, "no gold note in England");
        } finally {
            stage.dispose();
        }
        world.club(0).setCountry(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        world.club(0).setBookCurrency("ars-mn"); // ECO-06: its books (the figures set above) are pesos
        // the world's season stays 1888-89 (the chart spans the season): Oct 1888 is in the sourced 1888 premium (Williams 1920: 48 per cent)
        BigDecimal premium = com.rndmodgames.futtoboru.engine.finances.GoldPremium.on(world.club(0).getCountry(),
                world.game.getGameDate().toLocalDate());
        assertEquals(0, new BigDecimal("1.48").compareTo(premium));
        for (float[] size : SIZES) {
            stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                String all = text(screen);
                assertTrue(all.contains("m$n"), where + ": pesos");
                assertFalse(all.contains("£500"), where + ": no pounds as the main figure");
                Label pound = screen.findActor("finance-pound-line");
                assertNotNull(pound, where + ": the £ line under the balance");
                assertTrue(pound.getText().toString().contains("£"), where);
                assertNotNull(screen.findActor("finance-wage-pound-line"), where + ": the £ line under the wage bill");
                Label gold = screen.findActor("finance-gold-line");
                assertNotNull(gold, where + ": the gold note");
                assertEquals(com.rndmodgames.futtoboru.engine.finances.GoldPremium.note(premium),
                        gold.getText().toString(), where);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
        GameOptions.setPoundLine(false);
        stage = stage();
        try {
            FinancesScreenTable screen = screen(stage, SIZES[0]);
            assertTrue(screen.findActor("finance-pound-line") == null, "the setting hides the £ line");
        } finally {
            stage.dispose();
        }
    }

    /**
     * POL-07 (D46), at 1280x720 and 2560x1440: a fee that crossed moneys this season shows in the books with our side
     * in normal type and theirs after it in small type; a season without one has no such block.
     */
    @Test
    void aFeeAcrossMoneysShowsOursAndTheirsInTheBooks() {
        Club club = world.club(0);
        Stage stage = stage();
        try {
            assertTrue(screen(stage, SIZES[0]).findActor("finance-fees-head") == null, "no fee, no block");
        } finally {
            stage.dispose();
        }
        // we sold a man to a club keeping its books in pesos: 480,000 m$n at 480 to the pound, paid in 1888 sterling
        com.rndmodgames.futtoboru.data.recruitment.Approach a = new com.rndmodgames.futtoboru.data.recruitment.Approach(
                world.club(1).getId(), club.getId(), 1L, 0, LocalDateTime.of(1888, 9, 20, 12, 0),
                LocalDateTime.of(1888, 9, 26, 12, 0));
        a.setId(world.game.getIdAllocator().nextId());
        a.setFeeCurrency("ars-mn");
        a.setFeeOriginal(new BigDecimal("480000"));
        a.setFeeReceivedCurrency(com.rndmodgames.futtoboru.engine.finances.Amount.GBP);
        a.setFeeRate(new BigDecimal("0.0020833333"));
        a.setFeeAgreed(LocalDateTime.of(1888, 9, 20, 12, 0));
        world.game.getApproaches().add(a);
        for (float[] size : new float[][] { { 1280, 720, 1 }, { 2560, 1440, 2 } }) {
            stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                assertNotNull(screen.findActor("finance-fees-head"), where + ": the block");
                Label small = screen.findActor(com.rndmodgames.futtoboru.tables.ForeignMoneyCell.THEIRS);
                assertNotNull(small, where + ": theirs, small");
                assertTrue(small.getText().toString().contains("m$n"), where + ": " + small.getText());
                Label ours = screen.findActor(com.rndmodgames.futtoboru.tables.ForeignMoneyCell.OURS);
                assertNotNull(ours, where + ": ours");
                assertTrue(small.getStyle().font.getScaleY() <= ours.getStyle().font.getScaleY(), where + ": small type");
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
        world.game.getApproaches().remove(a);
    }

    /**
     * POL-09 (D46), at 1280x720 and 2560x1440: before the League's payment of the season the Finances screen says what
     * pools and television money to expect; none in 1888-89, and none once it is paid.
     */
    @Test
    void thePoolsAndTelevisionMoneyShowsUntilItIsPaid() {
        Club club = world.club(0);
        Stage stage = stage();
        try {
            assertTrue(screen(stage, SIZES[0]).findActor("finance-distribution-forecast") == null, "none in 1888");
        } finally {
            stage.dispose();
        }
        world.game.setGameStartDate(LocalDateTime.of(1964, 8, 1, 12, 0));
        world.game.setGameDate(LocalDateTime.of(1965, 2, 6, 12, 0));
        com.rndmodgames.futtoboru.data.League league = new com.rndmodgames.futtoboru.data.League();
        league.setDataId("football-league");
        league.setLeagueClubs(new ArrayList<>(List.of(club, world.club(1))));
        club.setCurrentLeague(league);
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receiveBooks(club, new BigDecimal("4200"),
                LocalDateTime.of(1964, 5, 1, 12, 0), com.rndmodgames.futtoboru.engine.finances.LeagueDistributions.TAG);
        for (float[] size : new float[][] { { 1280, 720, 1 }, { 2560, 1440, 2 } }) {
            stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Label line = screen.findActor("finance-distribution-forecast");
                assertNotNull(line, where + ": the forecast line");
                assertTrue(line.getText().toString().contains("Pools and television money"), where);
                assertTrue(line.getText().toString().contains("4,200") || line.getText().toString().contains("4200"),
                        where + ": last year's figure: " + line.getText());
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receiveBooks(club, new BigDecimal("4300"),
                LocalDateTime.of(1965, 1, 20, 12, 0), com.rndmodgames.futtoboru.engine.finances.LeagueDistributions.TAG);
        stage = stage();
        try {
            assertTrue(screen(stage, SIZES[0]).findActor("finance-distribution-forecast") == null, "paid: gone");
        } finally {
            stage.dispose();
        }
    }

    /**
     * MONEY-EVENTS-b, at 960x540 and 1280x720: a club with a grant and a loan (a fictional row, as Everton's after a
     * 1966 date would be) shows "Grants and one-off money", "Loan still owed" and "Loan repaid", and they fit.
     */
    @Test
    void aGrantAndALoanShowTheirLinesAndFit() {
        Club club = world.club(0);
        LocalDateTime day = LocalDateTime.of(1888, 10, 1, 0, 0);
        com.rndmodgames.futtoboru.finances.Budget budget = new com.rndmodgames.futtoboru.finances.Budget();
        budget.setSeason(1888);
        budget.setFacilityLimit(new BigDecimal("600"));
        club.setBudget(budget);
        club.getMoneyEvents().add(new com.rndmodgames.futtoboru.data.ClubMoneyEntry("t-grant", day, "grant",
                new BigDecimal("250"), "towards the works"));
        com.rndmodgames.futtoboru.data.ClubMoneyEntry loan = new com.rndmodgames.futtoboru.data.ClubMoneyEntry("t-loan",
                day, "loan", new BigDecimal("300"), "a loan for the stand");
        loan.setOwed(new BigDecimal("200"));
        loan.setPerSeason(new BigDecimal("100"));
        club.getMoneyEvents().add(loan);
        club.getMoneyEvents().add(new com.rndmodgames.futtoboru.data.ClubMoneyEntry("t-loan", day.plusDays(2),
                "repayment", new BigDecimal("-100"), "a loan for the stand"));
        for (float[] size : new float[][] { { 960, 540, 1 }, { 1280, 720, 1 } }) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                assertNotNull(screen.findActor(FinancesScreenTable.MONEY_EVENT_ROW), where + ": grants line");
                assertNotNull(screen.findActor(FinancesScreenTable.MONEY_EVENT_LOAN_ROW), where + ": loan owed line");
                assertNotNull(screen.findActor(FinancesScreenTable.MONEY_EVENT_REPAID_ROW), where + ": repaid line");
                String all = text(screen);
                assertTrue(all.contains("Grants and one-off money"), where);
                assertTrue(all.contains("Loan still owed"), where);
                assertTrue(all.contains("Loan repaid"), where);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    /** a club with 25 weeks of costs in hand and a season that pays its way: Sound, the gate covers the wages */
    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        Club club = world.club(0);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(club.getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(1888, 10, 6, 12, 0));
        club.setClubBalance(new BigDecimal("500.275"));
        club.setSeasonIncome(new BigDecimal("300"));
        club.setSeasonExpenditure(new BigDecimal("200"));
        for (int w = 0; w < 4; w++) {
            LocalDateTime at = LocalDateTime.of(1888, 9, 8, 12, 0).plusWeeks(w);
            ClubExpenses e = new ClubExpenses(club.getId(), at, at.plusWeeks(1), "WEEKLY");
            e.setPlayerWages(new BigDecimal("20"));
            club.getExpensesHistory().add(e);
        }
    }

    private FinancesScreenTable screen(Stage stage, float[] size) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        FinancesScreenTable screen = new FinancesScreenTable(application);
        screen.updateDynamicComponents();
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).growX().top().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        root.top();
        stage.addActor(root);
        settle(stage);
        return screen;
    }

    private static com.rndmodgames.futtoboru.data.MatchIncome income(long id, int type, LocalDateTime at, String pounds) {
        com.rndmodgames.futtoboru.data.MatchIncome i = new com.rndmodgames.futtoboru.data.MatchIncome();
        i.setMatchId(id);
        i.setMatchType(type);
        i.setMatchDate(at);
        i.setTicketRevenue(new BigDecimal(pounds));
        i.setAttendance(1000);
        return i;
    }

    /** GATE65-01: a season with levy and visitors' shares shows one gate-rules line; a plain 1888 gate shows none. */
    @Test
    void theGateRulesLineShowsOnlyWhenARuleRan() {
        Club club = world.club(0);
        Stage stage = stage();
        try {
            assertTrue(screen(stage, SIZES[0]).findActor("finance-gate-rules-line") == null, "no rule, no line");
        } finally {
            stage.dispose();
        }
        com.rndmodgames.futtoboru.data.MatchIncome home = income(11L, com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH,
                LocalDateTime.of(1888, 9, 8, 15, 0), "100");
        home.setLeagueLevy(new BigDecimal("4"));
        home.setVisitorsShare(new BigDecimal("-19.2"));
        club.getMatchIncomes().add(home);
        for (float[] size : SIZES) {
            stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Label line = screen.findActor("finance-gate-rules-line");
                assertNotNull(line, where + ": the gate-rules line");
                assertTrue(line.getText().toString().contains("Gate rules"), where + ": " + line.getText());
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** FIX-INCOME (playtest 4 Dec, bug 6): tickets sold ahead for the next home match get their own row; rows add up. */
    @Test
    void theMatchDayRowsAddUpToTheTotal() {
        Club club = world.club(0);
        club.getMatchIncomes().add(income(1L, com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH,
                LocalDateTime.of(1888, 9, 8, 15, 0), "125.32"));
        club.getMatchIncomes().add(income(2L, com.rndmodgames.futtoboru.data.Match.FRIENDLY_MATCH,
                LocalDateTime.of(1888, 9, 22, 15, 0), "10.13"));
        club.getMatchIncomes().add(income(3L, com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH,
                LocalDateTime.of(1888, 10, 13, 15, 0), "15.73")); // after the game date (6 Oct): sold ahead
        Stage stage = stage();
        try {
            FinancesScreenTable screen = screen(stage, SIZES[0]);
            BigDecimal[] rest = screen.aheadAndOther(club);
            assertEquals(0, new BigDecimal("15.73").compareTo(rest[0]), "sold ahead");
            assertEquals(0, BigDecimal.ZERO.compareTo(rest[1]), "nothing of another kind");
            assertTrue(text(screen).contains(LanguageModLoader.getValue("finances_tickets_ahead")), "the row shows");
            assertFalse(text(screen).contains(LanguageModLoader.getValue("finances_other_matches")),
                    "no empty other row");
        } finally {
            stage.dispose();
        }
    }

    /** CONT-14: a continental cup's gates have their own line, by the cup's name, out of the domestic cup row. */
    @Test
    void aContinentalCupHasItsOwnIncomeLineByName() {
        Club club = world.club(0);
        club.getMatchIncomes().add(income(1L, com.rndmodgames.futtoboru.data.Match.CUP_MATCH,
                LocalDateTime.of(1888, 9, 8, 15, 0), "40"));
        com.rndmodgames.futtoboru.data.MatchIncome ec = income(2L, com.rndmodgames.futtoboru.data.Match.CUP_MATCH,
                LocalDateTime.of(1888, 9, 22, 15, 0), "95");
        ec.setCompetitionName("European Champion Clubs' Cup");
        club.getMatchIncomes().add(ec);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                assertEquals(List.of("European Champion Clubs' Cup"), screen.continentalNames(club), where);
                assertTrue(text(screen).contains("European Champion Clubs' Cup"), where + ": the line names the cup");
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /**
     * FIX-INCOME (playtest 4 Dec, bug 8): an away cup tie counts in Matches ("0 + 1 away") with the note that the home
     * club keeps the gate; whatever the club booked and no line names shows as its own line, so each table adds up.
     */
    @Test
    void awayTiesCountAndEveryTableAddsUpToTheBookedSeason() {
        Club club = world.club(0);
        com.rndmodgames.futtoboru.data.Match tie = new com.rndmodgames.futtoboru.data.Match();
        tie.setMatchType(com.rndmodgames.futtoboru.data.Match.CUP_MATCH);
        tie.setHomeClubId(world.club(1).getId());
        tie.setAwayClubId(club.getId());
        tie.setMatchDateTime(LocalDateTime.of(1888, 10, 2, 15, 0));
        tie.setIsPlayed(true);
        club.getPlayedMatches().add(tie);
        Stage stage = stage();
        try {
            FinancesScreenTable screen = screen(stage, SIZES[0]);
            assertEquals(1, screen.awayPlayed(club, com.rndmodgames.futtoboru.data.Match.CUP_MATCH));
            String all = text(screen);
            assertTrue(all.contains(LanguageModLoader.format("finances_matches_away", "0", "1")), "0 + 1 away");
            assertNotNull(screen.findActor("finance-away-note"), "why an away tie brings no gate");
            // the world books 300 income and 200 expenditure with no records behind most of it: both show as lines
            assertTrue(all.contains(LanguageModLoader.getValue("finances_unitemised_receipts")), all);
            assertTrue(all.contains(LanguageModLoader.getValue("finances_unitemised_payments")), all);
            assertTrue(all.contains(LanguageModLoader.getValue("finances_expense_travel")));
            assertFalse(all.contains("Season Total"), "no side line: the table's own total is the season's");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theHeadLineReadsSoundWithStarsAndWhyAtTwoSizes() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Group readout = screen.findActor("finance-readout");
                assertNotNull(readout, where + ": the head line card");
                assertEquals(LanguageModLoader.getValue("finances_health_4"),
                        ((Label) screen.findActor("finance-health")).getText().toString(), where);
                assertEquals(LanguageModLoader.getValue("finances_health_why_covers"),
                        ((Label) screen.findActor("finance-health-why")).getText().toString(), where);
                assertNotNull(screen.findActor("finance-wagebill"), where + ": the wage bill line");
                List<StarRating> stars = collect(readout, StarRating.class);
                assertEquals(2, stars.size(), where);
                assertEquals(8, stars.get(0).rating().lo(), where + ": four stars, his own books");
                assertTrue(stars.get(0).getWidth() > 0, where + ": stars drawn in words-and-stars");
                assertFitsSideways(stage, screen, where);
                assertTrue(text(screen).contains("£500 5s 6d"), where + ": the ledger style by default");
                // PRESS-FIN: prices since the start season under the head line (a world with no option holds)
                Label prices = screen.findActor("finance-prices");
                assertNotNull(prices, where + ": the prices line");
                assertEquals(com.rndmodgames.futtoboru.engine.messages.PriceLine.since(world.game,
                        world.game.getGameDate().toLocalDate(), LanguageModLoader::getValue),
                        prices.getText().toString(), where);
                assertFalse(prices.getText().toString().contains("{"), where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void figuresShowOnlyInTheFiguresModeAndTheShortStyleIsUsed() {
        GameOptions.setFiguresMode(GameOptions.FiguresMode.FIGURES);
        GameOptions.setLsdStyle(GameOptions.LsdStyle.SHORT);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                String why = ((Label) screen.findActor("finance-health-why")).getText().toString();
                assertTrue(why.contains(LanguageModLoader.format("finances_health_figure", "25")), where + ": " + why);
                String wage = ((Label) screen.findActor("finance-wagebill-why")).getText().toString();
                assertTrue(wage.contains("27%"), where + ": " + wage);
                for (StarRating s : collect(screen, StarRating.class)) {
                    assertEquals(0f, s.getPrefWidth(), where + ": no stars beside figures");
                }
                assertFitsSideways(stage, screen, where);
                assertTrue(text(screen).contains("£500/5/6"), where + ": the short style");
            } finally {
                stage.dispose();
            }
        }
    }

    /** FIN-OD: an overdrawn club in the Baring weeks shows its overdraft, its limit, this week's interest and why */
    @Test
    void theOverdraftShowsItsLimitThisWeeksInterestAndWhyAtTwoSizes() {
        Club club = world.club(0);
        world.game.setGameDate(LocalDateTime.of(1890, 11, 20, 12, 0));
        club.setClubBalance(new BigDecimal("-520"));
        com.rndmodgames.futtoboru.finances.Budget b = new com.rndmodgames.futtoboru.finances.Budget();
        b.setSeason(1890);
        b.setFacilityLimit(new BigDecimal("600"));
        club.setBudget(b);
        float[][] sizes = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
        for (float[] size : sizes) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                assertEquals(com.rndmodgames.futtoboru.engine.finances.Money.format(new BigDecimal("520")),
                        ((Label) screen.findActor("finance-overdraft")).getText().toString(), where);
                assertEquals(com.rndmodgames.futtoboru.engine.finances.Money.format(new BigDecimal("600")),
                        ((Label) screen.findActor("finance-overdraft-limit")).getText().toString(), where);
                // Bank Rate 6 plus a point: 520 at 7% a year is 0.70 a week
                assertEquals(com.rndmodgames.futtoboru.engine.finances.Money.format(new BigDecimal("0.70")),
                        ((Label) screen.findActor("finance-overdraft-interest")).getText().toString(), where);
                String rate = ((Label) screen.findActor("finance-bank-rate")).getText().toString();
                assertTrue(rate.contains("6") && rate.contains("7"), where + ": " + rate);
                String why = ((Label) screen.findActor("finance-bank-why")).getText().toString();
                assertEquals(LanguageModLoader.format("finances_bank_why_baring", "6"), why, where);
                assertTrue(why.contains("Baring"), where + ": " + why);
                assertFalse(why.contains("{") || rate.contains("{"), where);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** ECO-16: an Argentine club's overdraft shows its own banks' rate (9 per cent in the 1890 crisis) and why */
    @Test
    void anArgentineOverdraftShowsItsOwnBanksRateAndWhy() {
        Club club = world.club(0);
        club.setCountry(com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId("argentina"));
        world.game.setGameDate(LocalDateTime.of(1890, 11, 20, 12, 0));
        club.setClubBalance(new BigDecimal("-520"));
        com.rndmodgames.futtoboru.finances.Budget b = new com.rndmodgames.futtoboru.finances.Budget();
        b.setSeason(1890);
        b.setFacilityLimit(new BigDecimal("600"));
        club.setBudget(b);
        BigDecimal yearly = com.rndmodgames.futtoboru.engine.finances.BudgetManager.annualRate(club,
                world.game.getGameDate().toLocalDate());
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                String rate = ((Label) screen.findActor("finance-bank-rate")).getText().toString();
                assertTrue(rate.contains("9") && rate.contains(
                        com.rndmodgames.futtoboru.engine.finances.Overdraft.percent(yearly)), where + ": " + rate);
                assertFalse(rate.startsWith("Bank Rate"), where + ": the bank of its own country: " + rate);
                String why = ((Label) screen.findActor("finance-bank-why")).getText().toString();
                assertEquals(LanguageModLoader.format("finances_bank_why_ar_crisis", "9"), why, where);
                assertFalse(why.contains("{") || rate.contains("{"), where);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** VH-4b: the doctor's bills, the fines collected and the wages still paid to men abed read in words, at two sizes */
    @Test
    void theDoctorsBillsAndFinesReadInWordsAtTwoSizes() {
        Club club = world.club(0);
        LocalDateTime at = LocalDateTime.of(1888, 10, 1, 12, 0);
        com.rndmodgames.futtoboru.engine.recruitment.Shortlists.receive(club, new BigDecimal("0.5"), at,
                com.rndmodgames.futtoboru.engine.vices.VicesForm.TAG_FINE);
        ClubExpenses bill = new ClubExpenses(club.getId(), at, at, com.rndmodgames.futtoboru.engine.recruitment.Shortlists.ONE_OFF);
        bill.setAdministrativeExpenses(new BigDecimal("1.25"));
        bill.setTag(com.rndmodgames.futtoboru.engine.vices.VicesForm.TAG_MEDICAL);
        bill.calculateTotal();
        club.getExpensesHistory().add(bill);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Label l = screen.findActor("finance-vices");
                assertNotNull(l, where + ": the line");
                String t = l.getText().toString();
                assertTrue(t.contains(com.rndmodgames.futtoboru.engine.finances.Money.format(new BigDecimal("1.25")))
                        && t.contains(com.rndmodgames.futtoboru.engine.finances.Money.format(new BigDecimal("0.5"))), where + ": " + t);
                assertFalse(t.contains("{"), where);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** FIN-CHART (playtest 4 Dec, bug 10): the weekly engraving sits under the head cards and fits at two sizes */
    @Test
    void theWeeklyChartCardFitsAtTwoSizes() {
        world.game.setGameStartDate(LocalDateTime.of(1888, 9, 3, 0, 0));
        world.game.setGameDate(LocalDateTime.of(1888, 10, 20, 12, 0)); // seven weeks in
        Club club = world.club(0);
        club.getMatchIncomes().add(income(1L, com.rndmodgames.futtoboru.data.Match.LEAGUE_MATCH,
                LocalDateTime.of(1888, 9, 8, 15, 0), "125.32"));
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Group card = screen.findActor(WeeklyChart.NAME);
                assertNotNull(card, where + ": the chart card");
                Actor image = card.findActor(WeeklyChart.IMAGE);
                assertNotNull(image, where + ": the engraving: " + text(card));
                assertTrue(image.getWidth() > 0 && image.getHeight() > 0, where);
                assertTrue(text(card).contains(LanguageModLoader.getValue("fin_chart_income")), where + ": legend");
                assertFalse(text(card).contains("{"), where);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    /** GP-11, at 960x540 and 1280x720: the season forecast lists its lines with their whys, the end balance and a warning */
    @Test
    void theSeasonForecastCardFitsAndWarnsBelowZero() {
        world.game.setGameStartDate(LocalDateTime.of(1888, 9, 3, 0, 0));
        Club club = world.club(0);
        club.setClubBalance(new BigDecimal("10"));
        for (int w = 0; w < 4; w++) { // running costs far above the money in hand
            LocalDateTime at = LocalDateTime.of(1888, 9, 8, 12, 0).plusWeeks(w);
            ClubExpenses e = new ClubExpenses(club.getId(), at, at.plusWeeks(1), "WEEKLY");
            e.setOtherExpenses(new BigDecimal("500"));
            club.getExpensesHistory().add(e);
        }
        for (float[] size : new float[][] { { 960, 540, 1 }, { 1280, 720, 1 } }) {
            Stage stage = stage();
            try {
                FinancesScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1];
                Group card = screen.findActor(FinancesScreenTable.SEASON_CARD);
                assertNotNull(card, where + ": the season forecast card");
                String all = text(card);
                assertTrue(all.contains(LanguageModLoader.getValue("finances_season_end")), where + ": " + all);
                assertNotNull(card.findActor("finance-season-running"), where + ": a running costs line");
                assertNotNull(card.findActor("finance-season-basis-running"), where + ": the quiet basis mark (MON-65a)");
                assertNotNull(card.findActor(FinancesScreenTable.SEASON_WARNING), where + ": the warning below zero");
                assertFalse(all.contains("{"), where + ": " + all);
                assertFitsSideways(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    // --------------------------------------------------------------------------------------------- helpers

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            validate(stage.getRoot());
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    /** the screen inside the stage sideways, and every visible actor inside the screen (it scrolls down, not across) */
    private static void assertFitsSideways(Stage stage, Actor screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[0] >= -EPS && panel[2] <= stage.getWidth() + EPS,
                where + ": the screen spans " + panel[0] + ".." + panel[2] + " on a stage " + stage.getWidth());
        for (Actor a : collect(screen, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS, where + ": " + describe(a) + " spans "
                    + b[0] + ".." + b[2] + " outside " + panel[0] + ".." + panel[2]);
        }
    }

    private static String describe(Actor a) {
        return a instanceof Label ? "label '" + ((Label) a).getText() + "'" : a.getClass().getSimpleName();
    }

    private static String text(Actor root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        return sb.toString();
    }

    private static <T> List<T> collect(Actor actor, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(actor, type, out);
        return out;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> out) {
        if (type.isInstance(actor)) {
            out.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, type, out);
            }
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }
}
