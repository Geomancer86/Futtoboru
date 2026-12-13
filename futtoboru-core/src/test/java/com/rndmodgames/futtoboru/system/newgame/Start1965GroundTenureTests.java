package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.grounds.GroundHistory;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ENGREV-13/21 (D31): in a 1965-66 start Liverpool owns Anfield (no rent, no landlord) and the ground is worth 1965
 * money, not the 1888 purchase; the 1888 record still reads rented at 100 a year.
 */
@Tag("slow")
class Start1965GroundTenureTests extends BaseTest {

    private static DatabaseLoader db;

    @BeforeAll
    static void start() {
        new Futtoboru(1965L).prepareNewGame(1965L, "1965-66");
        db = DatabaseLoader.getInstance();
    }

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void liverpoolOwnsAnfieldIn1965() {
        Club liverpool = db.getClubByDataId("liverpool");
        assertNotNull(liverpool);
        assertEquals("anfield", liverpool.getStadium().getDataId());
        assertTrue(liverpool.getStadium().isOwned(), "owned by 1965");
        assertEquals(0, liverpool.getStadium().getAnnualRent().signum(), "an owner pays no rent");
        assertTrue(liverpool.getStadium().getValue().intValue() > 6000, "worth more than the 1888 purchase");
    }

    @Test
    void the1888RecordIsStillRentedAt100() {
        var record = db.getGameData().get(GameData.GROUND, "anfield");
        assertEquals(100, record.decimal("annualRent").intValue());
        assertEquals(null, GroundHistory.tenureFor(record, 1888), "no step before 1965");
        assertTrue(GroundHistory.tenureFor(record, 1965).owned());
    }
}
