package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.DatabaseLoader;

/**
 * ECO-SMALL (D31): books level, one test per cost line. A club of its own money runs its upkeep, kit, administration
 * and other costs no higher than 30% of its players' weekly bill, and the player's club with no agreed wage its
 * staff as an AI club's; a pound club and a club without a paid squad keep the base figures.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class EcoSmallBooksTests extends BaseTest {

    private static final LocalDateTime SEPT = LocalDateTime.of(1967, 9, 18, 12, 0);

    @AfterEach
    void reset() {
        BookMoney.useDay(null);
    }

    private static void pay(Club club, String weekly) {
        PlayerContract c = new PlayerContract();
        c.setIsActive(true);
        c.setWeeklyWage(new BigDecimal(weekly));
        c.setSummerWage(new BigDecimal(weekly));
        club.getPlayerContracts().add(c);
    }

    private EngineTestWorld world(Club[] out, boolean argentine) {
        EngineTestWorld world = new EngineTestWorld(application, 2);
        world.game.setGameDate(SEPT);
        BookMoney.useDay(SEPT.toLocalDate());
        Club c = world.club(1);
        if (argentine) {
            c.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
            c.setBookCurrency("ars-mn");
        }
        out[0] = c;
        return world;
    }

    private static BigDecimal running(ClubExpenses e) {
        return e.getStadiumMaintenance().add(e.getPitchMaintenance()).add(e.getMaterialsEquipment())
                .add(e.getAdministrativeExpenses()).add(e.getOtherExpenses());
    }

    @Test
    void aSmallOwnMoneyClubRunsItsNonWageLinesWithinAShareOfItsSquadBill() {
        Club[] c = new Club[1];
        EngineTestWorld w = world(c, true);
        pay(c[0], "100"); // a squad week of m$n 100: the base figures at the price level are far above it
        ClubExpenses e = new ExpenseCalculator(application).calculateWeeklyExpenses(c[0], SEPT);
        BigDecimal cap = new BigDecimal("30.5"); // 30% of 100, a cent of rounding in pounds
        assertTrue(running(e).compareTo(cap) <= 0, "upkeep, kit, admin and other: " + running(e));
        assertTrue(e.getAdministrativeExpenses().signum() >= 0 && e.getOtherExpenses().signum() >= 0);
    }

    @Test
    void theFactorHoldsEachLineInProportion() {
        Club[] c = new Club[1];
        world(c, true);
        pay(c[0], "1000");
        BigDecimal pounds = BookMoney.toPounds(c[0], new BigDecimal("3000")); // ten times the 300 allowed
        BigDecimal f = ExpenseCalculator.runningCostFactor(c[0], pounds);
        assertEquals(0, new BigDecimal("0.1").compareTo(f.setScale(1, java.math.RoundingMode.HALF_UP)), "factor " + f);
        assertEquals(0, BigDecimal.ONE.compareTo(
                ExpenseCalculator.runningCostFactor(c[0], BookMoney.toPounds(c[0], new BigDecimal("200")))),
                "a bill under the cap is untouched");
    }

    @Test
    void aPoundClubAndAClubWithNoSquadKeepTheBaseFigures() {
        Club[] c = new Club[1];
        world(c, false);
        pay(c[0], "1");
        assertEquals(0, BigDecimal.ONE.compareTo(ExpenseCalculator.runningCostFactor(c[0], new BigDecimal("500"))));
        Club[] a = new Club[1];
        world(a, true);
        assertEquals(0, BigDecimal.ONE.compareTo(ExpenseCalculator.runningCostFactor(a[0], new BigDecimal("500"))),
                "no paid squad");
    }

    @Test
    void thePlayersClubWithNoAgreedWageIsCappedAndWithOneIsFree() {
        Club[] c = new Club[1];
        EngineTestWorld w = world(c, true);
        pay(c[0], "2000");
        Person me = new Person();
        me.setCurrentClubId(c[0].getId());
        w.game.setOwner(me);
        BigDecimal base = new BigDecimal("5000");
        assertTrue(ExpenseCalculator.staffCap(w.game, c[0], base, false).compareTo(base) < 0, "base staff held");
        assertEquals(0, base.compareTo(ExpenseCalculator.staffCap(w.game, c[0], base, true)), "agreed wages stand");
    }
}
