package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/**
 * BUG-10: no weekly expense booked the secretary's salary. Now every club pays its secretary (the player at his own
 * club, an AI club's secretary) in the week's books, as its own row; nothing while the post is empty.
 */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class SecretarySalaryTests extends BaseTest {

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void everyClubPaysItsSecretaryEveryWeek() throws java.io.IOException {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        ExpenseCalculator calculator = new ExpenseCalculator(application);
        LocalDateTime week = game.getGameDate().plusDays(7);

        Club mine = game.getCurrentClub();
        game.getOwner().setPrimaryProfession(DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY));
        ClubExpenses ours = calculator.calculateWeeklyExpenses(mine, week);
        assertTrue(ours.getSecretaryWage().signum() > 0, "the player, his club's secretary, is paid");
        assertTrue(ours.getSecretaryWage().compareTo(ExpenseCalculator.SECRETARY_WAGE) <= 0);
        assertEquals(0, ours.calculateTotal().compareTo(ours.getTotalExpenses()), "in the week's total");

        Club bolton = DatabaseLoader.getInstance().getClubByDataId("bolton-wanderers");
        assertNotNull(StaffRoles.topPostOf(game, bolton));
        ClubExpenses theirs = calculator.calculateWeeklyExpenses(bolton, week);
        assertTrue(theirs.getSecretaryWage().signum() > 0, "an AI club's secretary is paid too (D31)");
        BigDecimal share = BigDecimal.valueOf(ClubEconomies.of(game, bolton, week.toLocalDate()).getOverheads());
        assertEquals(0, ExpenseCalculator.SECRETARY_WAGE.multiply(share).setScale(2, java.math.RoundingMode.HALF_UP)
                .compareTo(theirs.getSecretaryWage()), "the wage times the club's overhead share");

        // the post empty (the day after a dismissal): nobody to pay
        for (Long post : new java.util.ArrayList<>(bolton.getStaff().keySet())) {
            Profession p = DatabaseLoader.getInstance().getProfessionById(post);
            if (p != null && (p.is(Profession.SECRETARY) || p.is(Profession.MANAGER))) {
                bolton.setStaffId(post, null);
            }
        }
        assertEquals(0, calculator.calculateWeeklyExpenses(bolton, week).getSecretaryWage().signum());

        LanguageBundleKeysTest.assertKeyInAllBundles("finances_expense_secretary");
    }

    @Test
    void theRowIsSavedAndAnOlderWeekReadsNothing() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        ClubExpenses week = new ExpenseCalculator(application).calculateWeeklyExpenses(mine, game.getGameDate());
        mine.addExpense(week);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(game, "Secretary", LocalDateTime.of(2000, 1, 1, 0, 0)));
        ClubExpenses again = loaded.getGame().getClubById(mine.getId()).getExpensesHistory().get(0);
        assertEquals(0, week.getSecretaryWage().compareTo(again.getSecretaryWage()));
        assertEquals(0, new ClubExpenses().getSecretaryWage().signum(), "an older week: zero");
    }
}
