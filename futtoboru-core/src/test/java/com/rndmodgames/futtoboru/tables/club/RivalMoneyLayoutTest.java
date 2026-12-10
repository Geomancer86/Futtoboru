package com.rndmodgames.futtoboru.tables.club;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** RIVAL-MONEY, headless: another club's page shows its balance as a word and a band, never the exact figure; fits. */
@Tag("slow")
class RivalMoneyLayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1920, 1080, 1 }, { 1280, 720, 1 } };

    @Test
    void anotherClubsBalanceIsABandAndTheOwnIsExact() {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        Club mine = save.getCurrentClub();
        Club rival = null;
        for (Club c : save.getAllClubs()) {
            if (c != mine) {
                rival = c;
                break;
            }
        }
        assertNotNull(rival);
        rival.setClubBalance(new BigDecimal("1234"));
        for (float[] size : PAGE_SIZES) {
            Stage stage = stage();
            try {
                ClubDetailScreenTable page = new ClubDetailScreenTable(application);
                page.updateDynamicComponents(rival);
                place(stage, size, page);
                String where = where("club detail, another club", size);
                assertFits(stage, page, where);
                String shown = text(page);
                assertTrue(shown.contains(" to "), where + ": a band shows: " + shown);
                assertFalse(shown.contains("1,234"), where + ": not the exact figure");
                assertFalse(shown.contains("money_"), where + ": no raw key");
            } finally {
                stage.dispose();
            }
        }
        Stage stage = stage();
        try {
            ClubDetailScreenTable page = new ClubDetailScreenTable(application);
            page.updateDynamicComponents(mine);
            place(stage, PAGE_SIZES[0], page);
            assertTrue(text(page).contains(com.rndmodgames.futtoboru.engine.finances.BookMoney.text(mine,
                    mine.getClubBalance())), "own club: exact");
        } finally {
            stage.dispose();
        }
    }
}
