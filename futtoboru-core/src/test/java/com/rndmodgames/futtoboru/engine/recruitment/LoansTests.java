package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.recruitment.Loan;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.MidSeasonRelease;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-07 (D73): loans. As shipped (1888-89) no club may lend or borrow and the AI makes none; under a test allowance
 * of 2 a season (the Football League) a club takes in at most 2 and lends out at most 2 a season, the borrower books
 * the man's wage and plays him (his club does not), he goes back on the season's end, no loan is made after the
 * transfer deadline, and AI clubs short of men take young men in by the same rules, the same with the same seed.
 */
@Tag("slow")
class LoansTests extends BaseTest {

    private static final LocalDateTime OCTOBER = LocalDateTime.of(1888, 10, 15, 9, 0);

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    /** A new 1888 world with every club in a Football League formed by hand (as TransferDeadlineTests). */
    static SaveGame world(long seed) {
        application.setSeed(seed);
        SaveGame game = NewGameFixture.newGame(application);
        com.rndmodgames.futtoboru.data.League fl = new com.rndmodgames.futtoboru.data.League();
        fl.setId(game.getIdAllocator().nextId());
        fl.setName("Football League");
        fl.setDataId(Leagues.FOOTBALL_LEAGUE);
        fl.setLevel(1);
        fl.setLeagueClubs(new ArrayList<>());
        game.getMainAuthority().getLeagues().add(fl);
        if (game.getAllLeagues() == null) {
            game.setAllLeagues(new ArrayList<>());
        }
        Competition record = new Competition();
        record.setId(game.getIdAllocator().nextId());
        record.setName("Football League");
        record.setDataId(Leagues.FOOTBALL_LEAGUE);
        game.getAllLeagues().add(record);
        for (Club c : ContractManager.uniqueClubs(game)) {
            fl.getLeagueClubs().add(c);
        }
        game.setGameDate(OCTOBER);
        return game;
    }

    /** The AI clubs of the world, in its order. */
    private static List<Club> aiClubs(SaveGame game) {
        List<Club> out = new ArrayList<>();
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (!Shortlists.isHuman(game, c)) {
                out.add(c);
            }
        }
        return out;
    }

    /** A man of {@code lender} it may lend to {@code borrower} on {@code day}. */
    private static Player lendable(SaveGame game, Club lender, Club borrower, LocalDate day) {
        for (Player p : lender.getPlayers()) {
            if (Loans.whyNot(game, lender, borrower, p, day) == null) {
                return p;
            }
        }
        return null;
    }

    @Test
    void noLoansBeforeTheEvent() {
        SaveGame game = world(1888L);
        Club mine = game.getCurrentClub();
        Club other = aiClubs(game).get(0);
        LocalDate day = OCTOBER.toLocalDate();
        assertEquals(0, Loans.cap(game, mine, day), "no allowance in 1888 as shipped");
        assertEquals("trf07_why_no_loans", Loans.whyNot(game, other, mine, other.getPlayers().get(0), day));
        assertNull(Loans.lend(game, other, mine, other.getPlayers().get(0), OCTOBER));
        LocalDateTime monday = OCTOBER;
        while (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
            monday = monday.plusDays(1);
        }
        assertEquals(0, Loans.aiLoans(game, monday, application.random()));
        assertTrue(game.getLoans().isEmpty());
    }

    @Test
    void aClubTakesInAtMostTheCapASeason() {
        EraTestOverride.loans(2, "1888-09-09", null);
        SaveGame game = world(1888L);
        Club mine = game.getCurrentClub();
        LocalDate day = OCTOBER.toLocalDate();
        assertEquals(2, Loans.cap(game, mine, day));
        List<Club> ai = aiClubs(game);
        int made = 0;
        for (Club lender : ai) {
            Player p = lendable(game, lender, mine, day);
            if (made < 2 && p != null) {
                assertNotNull(Loans.lend(game, lender, mine, p, OCTOBER), "loan " + (made + 1));
                made++;
            }
        }
        assertEquals(2, made, "two lenders found");
        assertEquals(2, Loans.takenIn(game, mine, 1888));
        Club third = ai.get(ai.size() - 1);
        Player p = third.getPlayers().get(third.getPlayers().size() - 1);
        assertEquals("trf07_why_cap_in", Loans.whyNot(game, third, mine, p, day));
        String why = Loans.whyText(game, third, mine, p, day);
        assertTrue(why.contains("2"), why);
        assertFalse(why.startsWith("trf07"), "the key is in a bundle: " + why);
        // and out: two of ours lent, the third refused
        int out = 0;
        for (Club borrower : ai) {
            Player ours = lendable(game, mine, borrower, day);
            if (out < 2 && ours != null) {
                assertNotNull(Loans.lend(game, mine, borrower, ours, OCTOBER));
                out++;
            }
        }
        assertEquals(2, Loans.lentOut(game, mine, 1888));
        assertEquals("trf07_why_cap_out", Loans.whyNot(game, mine, ai.get(ai.size() - 1),
                mine.getPlayers().get(0), day));
        // next season the count starts again
        LocalDate next = LocalDate.of(1889, 10, 14);
        assertEquals(0, Loans.takenIn(game, mine, 1889));
        assertNull(Loans.whyNot(game, mine, ai.get(ai.size() - 1), lendable(game, mine, ai.get(ai.size() - 1), next),
                next));
    }

    @Test
    void theBorrowerBooksTheWageAndPlaysHim() {
        EraTestOverride.loans(2, "1888-09-09", null);
        SaveGame game = world(1888L);
        Club mine = game.getCurrentClub();
        LocalDate day = OCTOBER.toLocalDate();
        Club lender = aiClubs(game).get(0);
        Player p = lendable(game, lender, mine, day);
        assertNotNull(p, Loans.whyNot(game, lender, mine, lender.getPlayers().get(0), day));
        PlayerContract c = lender.getContractForPlayer(p.getId());
        c.setWeeklyWage(new BigDecimal("3.00"));
        BigDecimal pay = ContractTerms.weeklyPay(lender, c, day);
        assertTrue(pay.signum() > 0, "he is paid in October");
        BigDecimal ours = ContractTerms.wageBill(mine, false);
        BigDecimal theirs = ContractTerms.wageBill(lender, false);
        TeamSheets.standing(lender);
        Loan loan = Loans.lend(game, lender, mine, p, OCTOBER);
        assertNotNull(loan);
        BigDecimal more = ContractTerms.wageBill(mine, false).subtract(ours);
        BigDecimal less = theirs.subtract(ContractTerms.wageBill(lender, false));
        assertTrue(more.signum() > 0, "the borrower books his wage: " + more);
        assertEquals(0, more.compareTo(less), "his club no longer pays it: " + less);
        assertEquals(0, Loans.wageAdjustment(game, mine, day).signum(), "the borrower pays it all (share 1)");
        assertEquals(0, Loans.wageAdjustment(game, mine, day, 0.5).add(pay.multiply(new BigDecimal("0.5")))
                .compareTo(BigDecimal.ZERO), "at half, the borrower is credited half");
        assertEquals(0, Loans.wageAdjustment(game, lender, day, 0.5).subtract(pay.multiply(new BigDecimal("0.5")))
                .compareTo(BigDecimal.ZERO), "and his club pays half");
        assertTrue(TeamSheets.available(mine).contains(p), "he may play for the borrower");
        assertFalse(lender.getPlayers().contains(p), "not for his club");
        assertTrue(TeamSheets.standing(lender).slotOf(p.getId()) < 0, "his club's sheet forgot him");
        assertEquals(mine.getId(), p.getPerson().getCurrentClubId());
        assertTrue(Loans.onLoan(mine, p));
        assertEquals("trf07_release_on_loan", MidSeasonRelease.whyNot(mine, p), "not ours to release");
        assertFalse(LanguageModLoader.getValue("trf07_release_on_loan").startsWith("trf07"));
    }

    @Test
    void heGoesBackAtTheSeasonsEnd() {
        EraTestOverride.loans(2, "1888-09-09", null);
        SaveGame game = world(1888L);
        Club mine = game.getCurrentClub();
        Club lender = aiClubs(game).get(0);
        Player p = lendable(game, lender, mine, OCTOBER.toLocalDate());
        Loan loan = Loans.lend(game, lender, mine, p, OCTOBER);
        LocalDate back = loan.getReturnOn().toLocalDate();
        assertEquals(LocalDate.of(1889, 4, 16), back, "the day the retained lists open");
        Loans.daily(game, back.minusDays(1).atTime(9, 0), null);
        assertTrue(mine.getPlayers().contains(p), "still with us the day before");
        Loans.daily(game, back.atTime(9, 0), null);
        assertTrue(loan.isReturned());
        assertTrue(lender.getPlayers().contains(p), "back at his club");
        assertFalse(mine.getPlayers().contains(p));
        PlayerContract c = lender.getContractForPlayer(p.getId());
        assertNotNull(c, "his engagement came back with him");
        assertNull(c.getLoanFrom());
        assertEquals(lender.getId(), c.getClubId());
        assertNull(mine.getContractForPlayer(p.getId()));
        assertEquals(lender.getId(), p.getPerson().getCurrentClubId());
        assertTrue(Loans.running(game, mine).isEmpty());
        assertEquals("trf07_why_season", Loans.whyNot(game, lender, mine, p, back), "no new loan at the season's end");
    }

    @Test
    void noLoanAfterTheTransferDeadline() {
        EraTestOverride.loans(2, "1888-09-09", "03-17");
        SaveGame game = world(1888L);
        Club mine = game.getCurrentClub();
        Club lender = aiClubs(game).get(0);
        Player p = lendable(game, lender, mine, LocalDate.of(1889, 3, 17));
        assertNotNull(p, "on the deadline day itself a loan is open");
        assertEquals("trf07_why_deadline", Loans.whyNot(game, lender, mine, p, LocalDate.of(1889, 3, 18)));
        String why = Loans.whyText(game, lender, mine, p, LocalDate.of(1889, 3, 18));
        assertTrue(why.contains("1889"), why);
        assertEquals("trf07_why_season", Loans.whyNot(game, lender, mine, p, LocalDate.of(1889, 8, 1)),
                "nor in the close season");
    }

    /** Thins an AI club below the cover line, makes Mondays of loans; the loans made (player ids). */
    private static List<String> aiRun(long seed) {
        SaveGame game = world(seed);
        Club short1 = aiClubs(game).get(1);
        while (TeamSheets.available(short1).size() >= Loans.COVER_FIT_MEN) {
            Player gone = short1.getPlayers().get(short1.getPlayers().size() - 1);
            short1.getPlayerContracts().remove(short1.getContractForPlayer(gone.getId()));
            short1.getPlayers().remove(gone);
        }
        short1.setClubBalance(new BigDecimal("5000"));
        LocalDateTime monday = OCTOBER;
        while (monday.getDayOfWeek() != DayOfWeek.MONDAY) {
            monday = monday.plusDays(1);
        }
        for (int w = 0; w < 8; w++) {
            game.setGameDate(monday);
            Loans.daily(game, monday, application.random());
            monday = monday.plusWeeks(1);
        }
        List<String> out = new ArrayList<>();
        Long human = game.getCurrentClub().getId();
        for (Loan l : game.getLoans()) {
            assertFalse(human.equals(l.getLender()) || human.equals(l.getBorrower()), "the AI never moves our men");
            Club borrower = Loans.clubOf(game, l.getBorrower());
            Player p = null;
            for (Player q : borrower.getPlayers()) {
                if (q.getId().equals(l.getPlayer())) {
                    p = q;
                }
            }
            assertNotNull(p, "he is with the borrower");
            assertTrue(ContractTerms.age(p, l.getStart().toLocalDate()) <= Loans.YOUNG_AGE, "a young man");
            assertTrue(Loans.takenIn(game, borrower, l.getSeason()) <= 2, "the cap holds for the AI too");
            out.add(l.getLender() + ">" + l.getBorrower() + ":" + l.getPlayer());
        }
        assertTrue(out.stream().anyMatch(s -> s.contains(">" + short1.getId() + ":")),
                "the club short of men took one in: " + out);
        return out;
    }

    @Test
    void aiClubsLoanBySeed() {
        EraTestOverride.loans(2, "1888-09-09", null);
        List<String> first = aiRun(1888L);
        assertFalse(first.isEmpty());
        assertEquals(first, aiRun(1888L), "the same seed makes the same loans");
    }
}
