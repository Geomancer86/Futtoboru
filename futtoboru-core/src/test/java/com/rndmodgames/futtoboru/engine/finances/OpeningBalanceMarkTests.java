package com.rndmodgames.futtoboru.engine.finances;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.localization.LanguageModLoader;

/** SEEN-67 (D30): a club's opening balance the squad notes call a placeholder carries the "estimated" mark. */
class OpeningBalanceMarkTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.chooseStartSeason(null); // SEEN-M1: the start season chosen here must not leak to the next class
    }

    @Test
    void liverpool1965HasAGuessedBalance() {
        DatabaseLoader.chooseStartSeason("1965-66");
        assertTrue(FinanceEstimates.openingBalance(DatabaseLoader.getInstance().getGameData(), "liverpool"));
    }

    @Test
    void boca1967HasAGuessedBalance() {
        DatabaseLoader.chooseStartSeason("1967");
        assertTrue(FinanceEstimates.openingBalance(DatabaseLoader.getInstance().getGameData(), "boca-juniors"));
    }

    @Test
    void noClubAndNoDataAreNotMarked() {
        DatabaseLoader.chooseStartSeason("1965-66");
        assertFalse(FinanceEstimates.openingBalance(DatabaseLoader.getInstance().getGameData(), "no-such-club"));
        assertFalse(FinanceEstimates.openingBalance(null, "liverpool"));
        assertFalse(FinanceEstimates.openingBalance(DatabaseLoader.getInstance().getGameData(), null));
    }

    @Test
    void theWhyLineExists() {
        String text = LanguageModLoader.getValue("record_estimated_balance_tip");
        assertNotNull(text);
        assertFalse(text.equals("record_estimated_balance_tip"));
    }
}
