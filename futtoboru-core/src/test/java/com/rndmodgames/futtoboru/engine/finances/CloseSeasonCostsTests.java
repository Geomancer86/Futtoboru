package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * FIX-ECO: every running cost was charged at the playing season's rate all summer, so a League club lost about £20 a
 * week from May to September before a match was played (Derby +£61 in May, -£280 by September) and the debt drove
 * repeat dismissals. In the close season a club now pays only what it paid without football.
 */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class CloseSeasonCostsTests extends BaseTest {

    static final LocalDateTime JUNE = LocalDateTime.of(1888, 6, 4, 0, 0);
    static final LocalDateTime OCTOBER = LocalDateTime.of(1888, 10, 1, 0, 0);

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aTenantPaysNoGroundTrainerKitOrMatchCostsInTheCloseSeason() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        ExpenseCalculator calculator = new ExpenseCalculator(application);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        Stadium ground = derby.getStadium();
        assertTrue(!ground.isOwned() && ground.getAnnualRent().signum() > 0, "Derby rent the cricket ground");

        ClubExpenses october = calculator.calculateWeeklyExpenses(derby, OCTOBER);
        ClubExpenses june = calculator.calculateWeeklyExpenses(derby, JUNE);

        // the playing season: the year's rent over its 35 weeks, upkeep, staff, kit and match costs
        assertEquals(0, ground.getAnnualRent().divide(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS), 2,
                java.math.RoundingMode.HALF_UP).compareTo(october.getStadiumRent()));
        assertTrue(october.getStadiumMaintenance().signum() > 0 && october.getStaffWages().signum() > 0
                && october.getMaterialsEquipment().signum() > 0);

        // the close season: the ground is the cricket club's, no trainer or kit; the secretary and the office remain
        assertEquals(0, june.getStadiumRent().signum());
        assertEquals(0, june.getStadiumMaintenance().signum());
        assertEquals(0, june.getPitchMaintenance().signum());
        assertEquals(0, june.getStaffWages().signum());
        assertEquals(0, june.getMaterialsEquipment().signum());
        assertTrue(june.getSecretaryWage().signum() > 0 && june.getAdministrativeExpenses().signum() > 0);
        assertTrue(june.getOtherExpenses().compareTo(october.getOtherExpenses()) < 0, "only the insurance runs on");

        // the running costs besides the men's pay: a summer week costs well under a third of a playing week
        BigDecimal summer = june.getTotalExpenses().subtract(june.getPlayerWages());
        BigDecimal playing = october.getTotalExpenses().subtract(october.getPlayerWages());
        assertTrue(summer.multiply(BigDecimal.valueOf(3)).compareTo(playing) < 0, summer + " vs " + playing);
    }

    @Test
    void aGroundWithNoValueInTheDataStillCostsUpkeep() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        ExpenseCalculator calculator = new ExpenseCalculator(application);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        derby.getStadium().setValue(BigDecimal.ZERO);
        ClubExpenses october = calculator.calculateWeeklyExpenses(derby, OCTOBER);
        assertTrue(october.getStadiumMaintenance().signum() > 0 && october.getPitchMaintenance().signum() > 0,
                "default ground value stands in: " + october.getStadiumMaintenance());
    }

    @Test
    void aBudgetPlannedInTheCloseSeasonPricesItsPlayingWeeksAtThePlayingRate() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        ExpenseCalculator calculator = new ExpenseCalculator(application);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        derby.setBudget(null);
        derby.setClubBalance(new BigDecimal("100.00"));
        ClubExpenses june = calculator.calculateWeeklyExpenses(derby, JUNE);
        application.getGameEngine().getBudgetManager().beforeBooking(derby, june, JUNE);
        com.rndmodgames.futtoboru.finances.Budget b = derby.getBudget();
        assertEquals(35, b.getPlayingWeeksPlanned());
        // every playing week's rent is in the plan, though the June week booked none
        BigDecimal rent = calculator.calculateWeeklyExpenses(derby, OCTOBER).getStadiumRent();
        assertTrue(b.getExpectedGround().compareTo(rent.multiply(BigDecimal.valueOf(35))) >= 0,
                b.getExpectedGround() + " vs " + rent);
    }

    @Test
    void anOwnerKeepsHisGroundAndOneGroundsmanAllSummer() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        ExpenseCalculator calculator = new ExpenseCalculator(application);
        Club preston = DatabaseLoader.getInstance().getClubByDataId("preston-north-end");
        assertTrue(preston.getStadium().isOwned(), "Preston hold Deepdale");

        ClubExpenses june = calculator.calculateWeeklyExpenses(preston, JUNE);
        ClubExpenses october = calculator.calculateWeeklyExpenses(preston, OCTOBER);
        assertTrue(june.getStadiumMaintenance().signum() > 0 && june.getPitchMaintenance().signum() > 0);
        assertTrue(june.getStaffWages().signum() > 0, "one groundsman");
        assertTrue(june.getStaffWages().compareTo(october.getStaffWages()) < 0, "no trainer, not every groundsman");
        assertEquals(0, june.getMaterialsEquipment().signum());
    }
}
