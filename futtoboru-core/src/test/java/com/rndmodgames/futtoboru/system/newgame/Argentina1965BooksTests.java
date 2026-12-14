package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.math.RoundingMode;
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
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.DuesEntry;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.committee.ComisionElections;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.MemberClubs;
import com.rndmodgames.futtoboru.engine.finances.PackBooks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG65-08 (START_1965): a 1965 Argentine career keeps its books in m$n from day one. The pack's balance, wage bill
 * and socios are set as written (no pound conversion), the first month balances (income less outgoings is the change
 * in the balance, every day, every Argentine club alike), the socios' dues and the wages are posted, and the
 * comision directiva, headed by the pack's president, votes on its December day with a notice before it.
 */
@Tag("slow")
class Argentina1965BooksTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final BigDecimal CENTAVO = new BigDecimal("0.01");

    static SaveGame game;
    static Club boca;
    static PackBooks.Row pack;
    static String presidentName;
    static String chairAtStart;
    static BigDecimal balanceAtStart;
    static final List<Club> argentine = new ArrayList<>();
    static final List<String> unbalanced = new ArrayList<>();
    static BigDecimal incomeInMonth;
    static BigDecimal outgoingsInMonth;
    static LocalDate reached;

    @BeforeAll
    static void play() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season season = db.getSeasonByDataId("1965");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("boca-juniors")).seed(SEED));
        boca = game.getCurrentClub();
        pack = db.getPackBooks().get("boca-juniors");
        Person president = db.getPersonByDataId(pack.president());
        presidentName = president.getName() + " " + president.getLastname();
        CommitteeMember chair = CommitteeBodies.chair(boca.getCommittee().getMembers());
        chairAtStart = chair.getFullName();
        balanceAtStart = boca.getClubBalance();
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
        BigDecimal[] first = ledger(boca);
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDate stop = LocalDate.of(1965, 2, 3);
        for (int step = 0; step < 200 && game.getGameDate().toLocalDate().isBefore(stop); step++) {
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
            for (Club c : argentine) {
                BigDecimal[] now = ledger(c);
                BigDecimal[] was = last.put(c.getId(), now);
                BigDecimal moved = now[0].subtract(was[0]);
                BigDecimal booked = now[1].subtract(was[1]).subtract(now[2].subtract(was[2]));
                if (moved.subtract(booked).abs().compareTo(CENTAVO) > 0) {
                    unbalanced.add(before.toLocalDate() + " " + c.getName() + ": balance moved " + moved
                            + ", books say " + booked);
                }
            }
        }
        BigDecimal[] end = ledger(boca);
        incomeInMonth = end[1].subtract(first[1]);
        outgoingsInMonth = end[2].subtract(first[2]);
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
    void theOpeningBooksAreTheStatedPesos() {
        assertEquals("ars-mn", boca.getBookCurrency());
        assertEquals(0, pack.balance().compareTo(balanceAtStart), "balance as in the pack, not converted");
        assertTrue(BookMoney.text(boca, balanceAtStart).endsWith("m$n") || BookMoney.text(boca, balanceAtStart)
                .contains("m$n"), "the desk reads pesos: " + BookMoney.text(boca, balanceAtStart));
        for (Club c : argentine) {
            PackBooks.Row r = DatabaseLoader.getInstance().getPackBooks().get(c.getDataId());
            if (r != null) {
                assertEquals("ars-mn", c.getBookCurrency(), c.getName());
                assertEquals(0, r.balance().compareTo(c.getCommittee().getStartBalance()), c.getName()
                        + ": the committee opens on the pack's balance");
            }
        }
    }

    @Test
    void theWageBillIsThePacksAndTheSociosAreCounted() {
        BigDecimal week = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(boca, false);
        // ECO-ARG-MEANS (D85, D31): Boca's pack bill (33.97M) is a band's placeholder median (squads.json "wageBillFit":
        // "means", not a sourced bill), so the start cuts it down, never up, to what the ground (at the gate's own dated
        // price) and the socios' dues carry (PackBooks.fitToMeans, FIX-NAC67-I): 27.38M a year, 526524.65 a week, pinned
        // here (was the whole pack bill, 653211.54, before the means were reckoned at the real admission price)
        assertTrue(pack.fitToMeans(), "Boca's bill is the generated placeholder: only that kind is cut to the means");
        BigDecimal packWeek = pack.wageBill().divide(BigDecimal.valueOf(52), 2, RoundingMode.HALF_UP);
        assertTrue(week.compareTo(packWeek) < 0, "cut down only, never above the pack's bill: " + week + " vs " + packWeek);
        BigDecimal expected = new BigDecimal("526524.65");
        assertTrue(week.subtract(expected).abs().compareTo(expected.multiply(new BigDecimal("0.02"))) < 0,
                "a playing week's pay is the wage bill over 52 weeks: " + week + " vs " + expected);
        assertEquals(58200, pack.socios());
        assertTrue(boca.getMembership().getSocios() > 0);
    }

    @Test
    void theFirstMonthBalancesInPesos() {
        assertTrue(!reached.isBefore(LocalDate.of(1965, 2, 2)), "a month played: " + reached);
        assertTrue(argentine.size() >= 80, "every Argentine club, the player's and the AI's: " + argentine.size());
        assertTrue(unbalanced.isEmpty(), unbalanced.size() + " unbalanced days: "
                + unbalanced.subList(0, Math.min(8, unbalanced.size())));
        BigDecimal change = boca.getClubBalance().subtract(balanceAtStart);
        assertTrue(change.subtract(incomeInMonth.subtract(outgoingsInMonth)).abs().compareTo(CENTAVO) <= 0,
                "income less outgoings is the change in the balance: " + incomeInMonth + " - " + outgoingsInMonth
                        + " vs " + change);
        assertTrue(incomeInMonth.signum() > 0 && outgoingsInMonth.signum() > 0);
    }

    @Test
    void duesAndWagesArePosted() {
        DuesEntry dues = MemberClubs.lastDues(boca);
        assertNotNull(dues, "the 1st of February books the socios' dues");
        assertEquals(LocalDate.of(1965, 2, 1), dues.getDay().toLocalDate());
        int band = MemberClubs.duesBand(boca);
        BigDecimal expected = BigDecimal.valueOf(25 * MemberClubs.DUES_BAND_SHARES[band])
                .multiply(BigDecimal.valueOf(dues.getSocios())).setScale(2, RoundingMode.HALF_UP);
        assertEquals(0, expected.compareTo(dues.getAmount()), "socios x the band's due in m$n: " + dues.getAmount());
        BigDecimal paid = BigDecimal.ZERO;
        int weeks = 0;
        for (ClubExpenses e : boca.getExpensesHistory()) {
            if ("WEEKLY".equals(e.getPeriodType()) && e.getPlayerWages().signum() > 0) {
                paid = paid.add(e.getPlayerWages());
                weeks++;
            }
        }
        assertTrue(weeks >= 4, "wages posted every week of the month: " + weeks);
        // January is outside the calendar-year league, but a pack club pays the playing wage the year round (FIX-ARG-WAGES)
        boolean summer = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.isCloseSeason(boca,
                LocalDate.of(1965, 1, 15));
        BigDecimal weekly = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(boca, summer);
        assertTrue(weekly.signum() > 0);
        assertTrue(paid.divide(BigDecimal.valueOf(weeks), 2, RoundingMode.HALF_UP).subtract(weekly).abs()
                .compareTo(weekly.multiply(new BigDecimal("0.05"))) < 0, "a week's wages are the contracts': " + paid
                + " over " + weeks + " weeks vs " + weekly);
    }

    @Test
    void thePresidentHeadsTheComisionAndTheElectionLetterComesOnItsDay() {
        assertEquals(presidentName, chairAtStart, "the pack's president heads the comision");
        LocalDate day = ComisionElections.dateOf(boca, 1965);
        assertNotNull(day);
        assertEquals(12, day.getMonthValue(), "the asamblea falls in December (placeholder)");
        assertTrue(!day.isBefore(LocalDate.of(1965, 12, 5)) && !day.isAfter(LocalDate.of(1965, 12, 25)), "" + day);
        assertTrue(ComisionElections.votes(game, boca));
        RandomSource root = RandomSource.seeded(SEED);
        int notices = 0;
        int results = 0;
        LocalDate resultOn = null;
        LocalDate noticeOn = null;
        for (LocalDateTime d = day.minusDays(20).atTime(4, 0); !d.toLocalDate().isAfter(day.plusDays(2)); d = d.plusDays(1)) {
            game.setGameDate(d);
            int before = game.getAllMessages().size();
            ComisionElections.day(game, boca, boca.getCommittee(), d, root, null);
            for (Message m : game.getAllMessages().subList(before, game.getAllMessages().size())) {
                if (ComisionElections.MSG_NOTICE.equals(m.getMessageType())) {
                    notices++;
                    noticeOn = d.toLocalDate();
                } else if (ComisionElections.MSG_RESULT.equals(m.getMessageType())) {
                    results++;
                    resultOn = d.toLocalDate();
                }
            }
        }
        assertEquals(1, notices, "one notice");
        assertEquals(day.minusDays(ComisionElections.NOTICE_DAYS), noticeOn);
        assertEquals(1, results, "one result letter");
        assertEquals(day, resultOn, "on its date");
        assertFalse(boca.getCommittee().getElection() == null);
    }

    @Test
    void oldRowsAndEnglandAreUnchanged() {
        MemberClubs.Row ar93 = MemberClubs.row("argentina", LocalDate.of(1893, 1, 1));
        assertEquals(0, ar93.duesTop(), "1891/1893 dues stay in 1888 pence at the price level");
        assertEquals(24, ar93.duesPence());
        assertEquals(0, MemberClubs.row("argentina", LocalDate.of(1960, 1, 1)).duesTop());
        assertEquals(25, MemberClubs.row("argentina", LocalDate.of(1965, 1, 1)).duesTop());
        assertTrue(MemberClubs.row("england", LocalDate.of(1965, 8, 1)) == null, "England has no member row");
    }
}
