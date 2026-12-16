package com.rndmodgames.futtoboru.engine.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.math.BigDecimal;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ECO-COVER (L4-01): the close-season cover is data now (the pack builders), so Java never raises a balance that comes
 * from data: Preston 1888's GBP 300 (its standing's row of the 1888-89 economy) is what the new game opens on.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CoverFromDataTests extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aBalanceFromDataIsNeverRaised() {
        SaveGame g = NewGameFixture.newGame(application);
        Club preston = g.getAllClubs().stream().filter(c -> c != null && "preston-north-end".equals(c.getDataId()))
                .findFirst().orElse(null);
        assertNotNull(preston);
        assertFalse(preston.isBalanceFromFallback(), "its standing's economy row is data");
        assertEquals(0, new BigDecimal("300").compareTo(preston.getClubBalance()), "Preston opens on " + preston.getClubBalance());
    }
}
