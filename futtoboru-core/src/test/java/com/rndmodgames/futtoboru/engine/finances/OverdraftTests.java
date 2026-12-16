package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.FinancialSnapshot;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIN-OD: a club below zero runs an overdraft at its bank. Interest each week at Bank Rate (a dated series with the
 * Baring spike of November 1890) plus a margin; a limit of an owned ground's share and the guarantors' names; a letter
 * when the limit is near and when the rate changes (the player's club); past the limit the guarantors are called at
 * once; AI clubs pay the same; the interest is its own line of the books.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class OverdraftTests extends BaseTest {

    private static final Map<String, BigDecimal> RULES = FinanceRules.defaults();
    private static final List<BankRate.Change> RATES = BankRate.defaults();
    private static final LocalDateTime OCTOBER = LocalDateTime.of(1888, 10, 13, 4, 0);

    private EngineTestWorld world;
    private BudgetManager budgets;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        // two men whose names secure 100 pounds: 50 each outside the League, 100 each (half generous) in it
        boolean league = ContractBand.LEAGUE.equals(ContractManager.standingOf(world.game, world.club(0), 1888));
        for (Club c : world.clubs) {
            committee(c, league ? 0.5 : 1.0, league ? 0.5 : 1.0);
        }
        budgets = new BudgetManager(() -> world.game, new MessageManager(application));
        budgets.setData(() -> RULES, () -> RATES);
    }

    private static void committee(Club c, double... generosity) {
        ClubCommittee committee = new ClubCommittee();
        for (double g : generosity) {
            CommitteeMember m = new CommitteeMember();
            m.setGenerosity(g);
            committee.getMembers().add(m);
        }
        c.setCommittee(committee);
    }

    private static ClubExpenses week() {
        ClubExpenses e = new ClubExpenses();
        e.setPlayerWages(new BigDecimal("2.00"));
        e.calculateTotal();
        return e;
    }

    /** one weekly count the way the engine books it */
    private ClubExpenses count(Club club, LocalDateTime now) {
        ClubExpenses e = week();
        budgets.beforeBooking(club, e, now);
        club.addExpense(e);
        club.setClubBalance(club.getClubBalance().subtract(e.getTotalExpenses()));
        club.setSeasonExpenditure(club.getSeasonExpenditure().add(e.getTotalExpenses()));
        budgets.afterBooking(club, e, now);
        FinancialSnapshots.weekly(club, e, now);
        return e;
    }

    private List<Message> letters(String type) {
        List<Message> out = new ArrayList<>();
        for (Message m : world.game.getAllMessages()) {
            if (type.equals(m.getMessageType())) {
                out.add(m);
            }
        }
        return out;
    }

    private static BigDecimal d(String s) {
        return new BigDecimal(s);
    }

    // ------------------------------------------------------------------------------------- rate by date

    @Test
    void bankRateFollowsTheDatedSeriesWithTheBaringSpike() {
        // ECO-16b re-pin: the sourced 1888-92 series (R-411, Palgrave Table 13): 5 per cent from 25 Sep 1890, 4 in Jan 1888
        assertEquals(0, d("5").compareTo(BankRate.on(RATES, LocalDate.of(1890, 11, 6))));
        assertEquals(0, d("6").compareTo(BankRate.on(RATES, LocalDate.of(1890, 11, 7))), "the Baring crisis");
        assertEquals(0, d("5").compareTo(BankRate.on(RATES, LocalDate.of(1890, 12, 4))));
        assertEquals(0, d("4").compareTo(BankRate.on(RATES, LocalDate.of(1887, 6, 1))), "before the series: its first");
        // ECO-16 re-pin: the series now runs to 1971 (1899 reads 4 per cent); after its end its last change holds
        assertEquals(0, d("4").compareTo(BankRate.on(RATES, LocalDate.of(1899, 1, 1))), "the continued series");
        assertEquals(0, d("5").compareTo(BankRate.on(RATES, LocalDate.of(1980, 1, 1))), "after it: its last");
        assertEquals(0, d("7").compareTo(Overdraft.annualRate(RATES, RULES, LocalDate.of(1890, 11, 20))),
                "Bank Rate plus one point");
        assertEquals("finances_bank_why_baring", Overdraft.whyKey(RATES, LocalDate.of(1890, 11, 20)));
        assertEquals("finances_bank_why_down", Overdraft.whyKey(RATES, LocalDate.of(1890, 12, 20)));
        assertEquals("finances_bank_why_stands", Overdraft.whyKey(RATES, LocalDate.of(1888, 1, 5)));
        assertEquals("finances_bank_why_down", Overdraft.whyKey(RATES, LocalDate.of(1888, 2, 1)), "3 from 19 Jan 1888");
        assertEquals("The Bank has raised its rate to 6 per cent after the Baring trouble.",
                LanguageModLoader.format("finances_bank_why_baring", Overdraft.percent(d("6"))).replace("percent",
                        "per cent"));
        assertEquals("2.5", Overdraft.percent(d("2.50")).replace(',', '.'));
    }

    @Test
    void theShippedDataIsTheCodeSeries() {
        List<BankRate.Change> loaded = BankRate.series(DatabaseLoader.getInstance().getGameData());
        assertEquals(RATES.size(), loaded.size());
        for (int i = 0; i < RATES.size(); i++) {
            assertEquals(RATES.get(i).day(), loaded.get(i).day());
            assertEquals(0, RATES.get(i).rate().compareTo(loaded.get(i).rate()), RATES.get(i).day().toString());
            assertEquals(RATES.get(i).reason(), loaded.get(i).reason());
        }
        Map<String, BigDecimal> rules = FinanceRules.rules(DatabaseLoader.getInstance().getGameData());
        for (String k : new String[] { FinanceRules.OVERDRAFT_MARGIN, FinanceRules.OVERDRAFT_GROUND_SHARE,
                FinanceRules.OVERDRAFT_GUARANTEE_LEAGUE, FinanceRules.OVERDRAFT_GUARANTEE_OTHER,
                FinanceRules.OVERDRAFT_NEAR_SHARE }) {
            assertEquals(0, RULES.get(k).compareTo(rules.get(k)), k);
        }
    }

    @Test
    void aWeeksInterestIsBankRatePlusTheMarginOnTheDebt() {
        Club club = world.club(0);
        club.setClubBalance(d("-520.00"));
        ClubExpenses before = week();
        budgets.beforeBooking(club, before, LocalDateTime.of(1890, 11, 1, 4, 0));
        // ECO-16b re-pin: sourced Bank Rate 5 per cent from 25 Sep 1890 (was a 4 per cent placeholder)
        assertEquals(0, d("0.60").compareTo(before.getInterestExpenses()), "5 + 1 = 6% a year: " + before);
        ClubExpenses baring = week();
        budgets.beforeBooking(club, baring, LocalDateTime.of(1890, 11, 8, 4, 0));
        assertEquals(0, d("0.70").compareTo(baring.getInterestExpenses()), "6 + 1 = 7% a year");
        assertEquals(0, d("2.70").compareTo(baring.getTotalExpenses()), "the interest is in the week's total");
        club.setClubBalance(d("10.00"));
        ClubExpenses inCredit = week();
        budgets.beforeBooking(club, inCredit, LocalDateTime.of(1890, 11, 15, 4, 0));
        assertEquals(0, BigDecimal.ZERO.compareTo(inCredit.getInterestExpenses()), "no debt, no interest");
        assertEquals(0, d("0.13").compareTo(Overdraft.weeklyInterest(d("100"), d("7"))));
    }

    // ---------------------------------------------------------------------------------------- the limit

    /** ECO65-WALK: the names' pounds and the default ground value are 1888 figures, carried to the price level */
    @Test
    void theLimitsFiguresOf1888FollowThePriceLevel() {
        Club club = world.club(0);
        committee(club, 0.5, 1.0);
        BigDecimal six = BigDecimal.valueOf(6);
        assertEquals(0, d("450.00").compareTo(Overdraft.limit(club, null, RULES, six)), "75 of names x 6");
        club.getStadium().setOwned(true);
        club.getStadium().setValue(d("4000"));
        assertEquals(0, d("850.00").compareTo(Overdraft.limit(club, null, RULES, six)),
                "a ground's own value stands (400) + the names x 6");
        club.getStadium().setValue(null);
        assertEquals(0, d("3450.00").compareTo(Overdraft.limit(club, null, RULES, six)),
                "the default ground value x 6 (3000) + names x 6");
        assertEquals(0, d("575.00").compareTo(Overdraft.limit(club, null, RULES)), "level 1: as it was");
    }

    @Test
    void theLimitIsAnOwnedGroundsShareAndTheGuarantorsNames() {
        Club club = world.club(0);
        committee(club, 0.5, 1.0);
        assertEquals(0, d("75.00").compareTo(Overdraft.limit(club, null, RULES)), "a tenant: the names only");
        assertEquals(0, d("150.00").compareTo(Overdraft.limit(club, ContractBand.LEAGUE, RULES)), "League names");
        Stadium owned = club.getStadium();
        owned.setOwned(true);
        owned.setValue(d("4000"));
        assertEquals(0, d("475.00").compareTo(Overdraft.limit(club, null, RULES)), "10% of the ground + the names");
        owned.setValue(null);
        assertEquals(0, d("575.00").compareTo(Overdraft.limit(club, null, RULES)), "the default ground value");
        club.setCommittee(null);
        assertEquals(0, d("500.00").compareTo(Overdraft.limit(club, null, RULES)), "no committee, no names");

        // the season's budget carries it
        Club other = world.club(1);
        other.setClubBalance(d("100.00"));
        count(other, OCTOBER);
        assertEquals(0, Overdraft.limit(other, ContractManager.standingOf(world.game, other, 1888), RULES)
                .compareTo(other.getBudget().getFacilityLimit()));
        assertTrue(other.getBudget().getFacilityLimit().signum() > 0);
    }

    // ---------------------------------------------------------------------------------------- the letters

    @Test
    void theBankWritesOnceWhenTheLimitIsNear() {
        Club club = world.club(0);
        club.setClubBalance(d("10.00"));
        count(club, OCTOBER);
        BigDecimal limit = club.getBudget().getFacilityLimit();
        assertEquals(0, d("100.00").compareTo(limit), "two guarantors' names: " + limit);

        club.setClubBalance(d("-60.00"));
        count(club, OCTOBER.plusWeeks(1));
        assertTrue(letters(BudgetManager.MESSAGE_LIMIT_NEAR).isEmpty(), "62 of 100 is not near");
        club.setClubBalance(d("-83.00"));
        count(club, OCTOBER.plusWeeks(2));
        assertEquals(1, letters(BudgetManager.MESSAGE_LIMIT_NEAR).size(), "85 of 100 is near");
        assertFalse(letters(BudgetManager.MESSAGE_LIMIT_NEAR).get(0).getPlainTextMessage().contains("{"));
        count(club, OCTOBER.plusWeeks(3));
        assertEquals(1, letters(BudgetManager.MESSAGE_LIMIT_NEAR).size(), "once until out of debt");
        club.setClubBalance(d("5.00"));
        count(club, OCTOBER.plusWeeks(4));
        club.setClubBalance(d("-85.00"));
        count(club, OCTOBER.plusWeeks(5));
        assertEquals(2, letters(BudgetManager.MESSAGE_LIMIT_NEAR).size(), "a new overdraft warns again");
    }

    @Test
    void theBankWritesWhenItsRateChangesWhileTheClubOwes() {
        Club club = world.club(0);
        club.setClubBalance(d("-20.00"));
        count(club, LocalDateTime.of(1890, 11, 1, 4, 0));
        assertTrue(letters(BudgetManager.MESSAGE_BANK_RATE).isEmpty(), "no change that week");
        count(club, LocalDateTime.of(1890, 11, 8, 4, 0));
        List<Message> rate = letters(BudgetManager.MESSAGE_BANK_RATE);
        assertEquals(1, rate.size());
        String body = rate.get(0).getPlainTextMessage();
        assertTrue(body.contains("Baring"), body);
        assertFalse(body.contains("{"), body);
        count(club, LocalDateTime.of(1890, 11, 15, 4, 0));
        assertEquals(1, letters(BudgetManager.MESSAGE_BANK_RATE).size(), "one letter a change");
        club.setClubBalance(d("50.00"));
        count(club, LocalDateTime.of(1890, 12, 6, 4, 0));
        assertEquals(1, letters(BudgetManager.MESSAGE_BANK_RATE).size(), "a club in credit hears nothing");
    }

    // --------------------------------------------------------------------- past the limit: the guarantors

    @Test
    void pastTheLimitTheGuarantorsAreCalledAtOnce() {
        Club club = world.club(0);
        club.setClubBalance(d("10.00"));
        count(club, OCTOBER);
        club.setClubBalance(d("-130.00"));
        count(club, OCTOBER.plusWeeks(1));
        assertTrue(club.getBudget().isGuarantorsCalled(), "past the limit of 100, in October");
        assertEquals(1, club.getExpensesHistory().stream().filter(e -> Guarantors.ONE_OFF.equals(e.getPeriodType()))
                .count());
        assertTrue(club.getClubBalance().compareTo(d("-132.00")) > 0, "they paid in: " + club.getClubBalance());
        assertEquals(1, letters(BudgetManager.MESSAGE_GUARANTORS).size());
        assertTrue(letters(BudgetManager.MESSAGE_GUARANTORS).get(0).getPlainTextMessage().contains("limit"));
        // once a season: no second call at the retained list
        club.setClubBalance(d("-130.00"));
        count(club, LocalDateTime.of(1889, 4, 20, 4, 0));
        assertEquals(1, club.getExpensesHistory().stream().filter(e -> Guarantors.ONE_OFF.equals(e.getPeriodType()))
                .count());
    }

    @Test
    void underTheLimitTheyWaitForTheSeasonsEnd() {
        Club club = world.club(0);
        club.setClubBalance(d("-40.00"));
        count(club, OCTOBER);
        assertFalse(club.getBudget().isGuarantorsCalled());
    }

    // -------------------------------------------------------------------------------------------- D31

    @Test
    void anAiClubPaysTheSameInterestAndGetsNoLetters() {
        Club mine = world.club(0);
        Club ai = world.club(1);
        mine.setClubBalance(d("-90.00"));
        ai.setClubBalance(d("-90.00"));
        ClubExpenses a = count(mine, LocalDateTime.of(1890, 11, 8, 4, 0));
        ClubExpenses b = count(ai, LocalDateTime.of(1890, 11, 8, 4, 0));
        assertTrue(a.getInterestExpenses().signum() > 0);
        assertEquals(0, a.getInterestExpenses().compareTo(b.getInterestExpenses()));
        assertEquals(0, mine.getBudget().getFacilityLimit().compareTo(ai.getBudget().getFacilityLimit()));
        assertTrue(ai.getBudget().isNearWarned(), "the AI's bank sees the limit near too");
        assertEquals(1, letters(BudgetManager.MESSAGE_LIMIT_NEAR).size(), "the player's club only");
        assertEquals(1, letters(BudgetManager.MESSAGE_BANK_RATE).size(), "the player's club only");
    }

    // ------------------------------------------------------------------------------------- the books total

    @Test
    void theInterestIsItsOwnLineOfTheBooks() {
        Club club = world.club(0);
        club.setCommittee(null); // no guarantors to call past a limit of nothing
        club.setClubBalance(d("-520.00"));
        club.setSeasonExpenditure(BigDecimal.ZERO);
        ClubExpenses e = count(club, LocalDateTime.of(1890, 11, 8, 4, 0));
        BigDecimal interest = e.getInterestExpenses();
        assertEquals(0, d("0.70").compareTo(interest));
        assertEquals(0, d("2.70").compareTo(e.getTotalExpenses()), "wages and interest");
        assertEquals(0, d("-522.70").compareTo(club.getClubBalance()));
        assertEquals(0, d("2.70").compareTo(club.getSeasonExpenditure()));
        assertEquals(0, interest.compareTo(club.getBudget().getActualInterest()), "the budget's interest line");
        assertEquals(0, d("2.70").compareTo(club.getBudget().actualSpend()), "the budget's spend has it once");
        assertEquals(0, BigDecimal.ZERO.compareTo(club.getBudget().getActualOther()), "not under other costs");
        FinancialSnapshot s = club.getFinancialHistory().get(club.getFinancialHistory().size() - 1);
        assertNotNull(s.getExpenditure());
        assertEquals(0, d("2.70").compareTo(s.getExpenditure()), "the week's snapshot");
    }
}
