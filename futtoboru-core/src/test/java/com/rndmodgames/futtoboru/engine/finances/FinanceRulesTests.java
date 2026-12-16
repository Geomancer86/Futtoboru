package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CAL-01e: the 1888 running-cost constants of {@link ExpenseCalculator} live in {@code finances/rules.json}; the
 * shipped values are the old constants (same game for the same seed) and a changed value is what the books charge.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class FinanceRulesTests extends BaseTest {

    static final LocalDateTime OCTOBER = LocalDateTime.of(1888, 10, 1, 0, 0);
    static final LocalDateTime JUNE = LocalDateTime.of(1888, 6, 4, 0, 0);

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void theShippedValuesAreTheOldConstants() {
        Map<String, BigDecimal> old = new HashMap<>();
        old.put(FinanceRules.GROUND_UPKEEP_SHARE, new BigDecimal("0.05"));
        old.put(FinanceRules.PITCH_UPKEEP_SHARE, new BigDecimal("0.02"));
        old.put(FinanceRules.DEFAULT_GROUND_VALUE, new BigDecimal("5000"));
        old.put(FinanceRules.DEFAULT_GROUND_CAPACITY, new BigDecimal("10000"));
        old.put(FinanceRules.KIT_MIN, new BigDecimal("0.025"));
        old.put(FinanceRules.KIT_MAX, new BigDecimal("0.060"));
        old.put(FinanceRules.TRAINER_MIN, new BigDecimal("1.00"));
        old.put(FinanceRules.TRAINER_MAX, new BigDecimal("2.00"));
        old.put(FinanceRules.GROUNDSMAN_MIN, new BigDecimal("0.50"));
        old.put(FinanceRules.GROUNDSMAN_MAX, new BigDecimal("1.00"));
        old.put(FinanceRules.CAPACITY_PER_GROUNDSMAN, new BigDecimal("5000"));
        old.put(FinanceRules.SECRETARY_WAGE, new BigDecimal("1.50"));
        old.put(FinanceRules.CLOSE_SEASON_ADMIN, new BigDecimal("0.5"));
        old.put(FinanceRules.ADMIN_MIN, new BigDecimal("0.50"));
        old.put(FinanceRules.ADMIN_MAX, new BigDecimal("2.00"));
        old.put(FinanceRules.MEDICAL_MIN, new BigDecimal("0.20"));
        old.put(FinanceRules.MEDICAL_MAX, new BigDecimal("0.50"));
        old.put(FinanceRules.INSURANCE_MIN, new BigDecimal("0.10"));
        old.put(FinanceRules.INSURANCE_MAX, new BigDecimal("0.30"));
        old.put(FinanceRules.TRAINING_MIN, new BigDecimal("0.30"));
        old.put(FinanceRules.TRAINING_MAX, new BigDecimal("0.80"));
        old.put(FinanceRules.ENTERTAINMENT_MIN, new BigDecimal("0.10"));
        old.put(FinanceRules.ENTERTAINMENT_MAX, new BigDecimal("0.30"));
        // FIN-OD: the overdraft's figures (new placeholders, the same in the data and the code)
        old.put(FinanceRules.OVERDRAFT_MARGIN, new BigDecimal("1"));
        old.put(FinanceRules.OVERDRAFT_GROUND_SHARE, new BigDecimal("0.1"));
        old.put(FinanceRules.OVERDRAFT_GUARANTEE_LEAGUE, new BigDecimal("100"));
        old.put(FinanceRules.OVERDRAFT_GUARANTEE_OTHER, new BigDecimal("50"));
        old.put(FinanceRules.OVERDRAFT_NEAR_SHARE, new BigDecimal("0.8"));

        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        GameData data = DatabaseLoader.getInstance().getGameData();
        assertNotNull(data);
        assertEquals(old.size(), data.all(GameData.FINANCE_RULE).size(), "every figure is a record of the pack");
        Map<String, BigDecimal> loaded = FinanceRules.rules(data);
        Map<String, BigDecimal> defaults = FinanceRules.defaults();
        assertEquals(old.size(), loaded.size());
        assertEquals(old.size(), defaults.size());
        for (Map.Entry<String, BigDecimal> e : old.entrySet()) {
            assertEquals(0, e.getValue().compareTo(loaded.get(e.getKey())), e.getKey() + " loaded");
            assertEquals(0, e.getValue().compareTo(defaults.get(e.getKey())), e.getKey() + " default");
        }
    }

    @Test
    void theLoadedRulesBookTheSameWeekAsTheCodeDefaults() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        for (LocalDateTime week : new LocalDateTime[] { OCTOBER, JUNE }) {
            ClubExpenses fromData = new ExpenseCalculator(application).calculateWeeklyExpenses(derby, week);
            ClubExpenses fromCode = new ExpenseCalculator(application, FinanceRules.defaults())
                    .calculateWeeklyExpenses(derby, week);
            assertEquals(0, fromCode.getTotalExpenses().compareTo(fromData.getTotalExpenses()), week.toString());
            assertEquals(0, fromCode.getStaffWages().compareTo(fromData.getStaffWages()));
            assertEquals(0, fromCode.getOtherExpenses().compareTo(fromData.getOtherExpenses()));
        }
    }

    @Test
    void aChangedValueIsWhatTheBooksCharge() {
        application.setSeed(1888L);
        NewGameFixture.newGame(application);
        Club derby = DatabaseLoader.getInstance().getClubByDataId("derby-county");
        ClubExpenses base = new ExpenseCalculator(application, FinanceRules.defaults())
                .calculateWeeklyExpenses(derby, OCTOBER);

        Map<String, BigDecimal> dearer = new HashMap<>(FinanceRules.defaults());
        dearer.put(FinanceRules.SECRETARY_WAGE, new BigDecimal("3.00"));
        dearer.put(FinanceRules.MEDICAL_MIN, new BigDecimal("5.00"));
        dearer.put(FinanceRules.MEDICAL_MAX, new BigDecimal("5.00"));
        ClubExpenses changed = new ExpenseCalculator(application, dearer).calculateWeeklyExpenses(derby, OCTOBER);

        // the secretary's salary doubles (both rounded to the penny from the same share)
        BigDecimal share = base.getSecretaryWage().divide(new BigDecimal("1.50"), 10, java.math.RoundingMode.HALF_UP);
        assertEquals(0, new BigDecimal("3.00").multiply(share).setScale(2, java.math.RoundingMode.HALF_UP)
                .compareTo(changed.getSecretaryWage()), base.getSecretaryWage() + " -> " + changed.getSecretaryWage());
        // a dearer doctor raises the other costs; the draws stay put, so every other line is the same
        assertEquals(1, changed.getOtherExpenses().compareTo(base.getOtherExpenses()));
        assertEquals(0, changed.getStaffWages().compareTo(base.getStaffWages()));
        assertEquals(0, changed.getStadiumMaintenance().compareTo(base.getStadiumMaintenance()));
        assertEquals(0, changed.getAdministrativeExpenses().compareTo(base.getAdministrativeExpenses()));
        assertEquals(0, changed.getMaterialsEquipment().compareTo(base.getMaterialsEquipment()));
    }
}
