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
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * ECO-08 (D73, ECONOMY_1965 §4.1, finding 2): the running-cost figures carry their base year and money (1888 pounds),
 * and the 1888-89 English season's costs are exactly what they were before, in every inflation mode.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class EconomyBaseYearTests extends BaseTest {

    /** dates through the 1888-89 playing season */
    static final LocalDateTime[] SEASON_1888_89 = { LocalDateTime.of(1888, 9, 10, 0, 0),
            LocalDateTime.of(1888, 10, 1, 0, 0), LocalDateTime.of(1888, 12, 24, 0, 0),
            LocalDateTime.of(1889, 2, 4, 0, 0), LocalDateTime.of(1889, 4, 15, 0, 0) };

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theShippedMoneyFiguresAre1888Pounds() {
        GameData data = GameData.loadDefault();
        int money = 0;
        for (DataRecord r : data.all(GameData.FINANCE_RULE)) {
            assertEquals(FinanceRules.DEFAULT_BASE, FinanceRules.base(data, r.id()), r.id());
            if (r.has("baseYear")) {
                money++;
                assertEquals("gbp", r.str("currency", null), r.id());
            }
        }
        assertEquals(20, money, "every pounds figure names its year and money");
        assertEquals(FinanceRules.DEFAULT_BASE, FinanceRules.base(data, "no-such-rule"));
        assertEquals(FinanceRules.DEFAULT_BASE, FinanceRules.base(null, FinanceRules.ADMIN_MIN));
    }

    @Test
    void the1888To89EnglishCostsAreUnchangedInEveryMode() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        SaveGame game = application.getCurrentGame();
        ExpenseCalculator calculator = new ExpenseCalculator(application);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");

        game.getWorld().remove(WorldOptions.INFLATION); // no mode: the factor is 1.0, the costs before ECO-08
        ClubExpenses[] before = new ClubExpenses[SEASON_1888_89.length];
        for (int i = 0; i < before.length; i++) {
            before[i] = calculator.calculateWeeklyExpenses(derby, SEASON_1888_89[i]);
        }
        for (String mode : Inflation.MODES) {
            game.getWorld().put(WorldOptions.INFLATION, mode);
            for (int i = 0; i < before.length; i++) {
                ClubExpenses now = calculator.calculateWeeklyExpenses(derby, SEASON_1888_89[i]);
                String at = mode + " " + SEASON_1888_89[i];
                assertSame(before[i].getTotalExpenses(), now.getTotalExpenses(), at + " total");
                assertSame(before[i].getStaffWages(), now.getStaffWages(), at + " staff");
                assertSame(before[i].getStadiumRent(), now.getStadiumRent(), at + " rent");
                assertSame(before[i].getAdministrativeExpenses(), now.getAdministrativeExpenses(), at + " admin");
                assertSame(before[i].getPlayerWages(), now.getPlayerWages(), at + " wages");
            }
        }
        assertTrue(before[1].getTotalExpenses().signum() > 0);

        // a later season does move with the index (1892: 101 on 1888 = 100)
        game.getWorld().put(WorldOptions.INFLATION, Inflation.HISTORICAL);
        LocalDateTime oct1892 = LocalDateTime.of(1892, 10, 3, 0, 0);
        BigDecimal historical = calculator.calculateWeeklyExpenses(derby, oct1892).getTotalExpenses();
        game.getWorld().put(WorldOptions.INFLATION, Inflation.OFF);
        BigDecimal off = calculator.calculateWeeklyExpenses(derby, oct1892).getTotalExpenses();
        assertTrue(historical.compareTo(off) > 0, historical + " vs " + off);
    }

    private static void assertSame(BigDecimal expected, BigDecimal actual, String what) {
        assertEquals(0, expected.compareTo(actual), what + ": " + expected + " vs " + actual);
    }
}
