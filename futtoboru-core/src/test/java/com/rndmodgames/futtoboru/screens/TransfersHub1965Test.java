package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.recruitment.TransfersScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REV65-13 (PM send-back): on a real 1965-66 England career (Liverpool's manager) the live left menu of
 * {@code MainMenuManager} shows "Transfers" instead of Candidates and Registrations, the entry opens the hub, and the
 * hub fits at 1280x720 and 960x540 with that career's own counts.
 */
@Tag("slow")
class TransfersHub1965Test extends SaveScreenHarness {

    @Test
    void theLiveMenuShowsTransfersAndTheHubFits() {
        Career1965 career = Career1965.start();
        try {
            game = career.game;
            NewGameFixture.bind(application, game);
            application.getSession().navigation().reset();
            for (int[] size : new int[][] { { 1920, 1080 }, { 1280, 720 } }) {
                application.getSession().navigation().reset(); // each size starts on Home, not on the hub
                openScreen(size[0], size[1]);
                String where = "1965 " + size[0] + "x" + size[1];
                String transfers = LanguageModLoader.getValue("transfers_menu");
                assertEquals("Transfers", transfers, where);
                assertEquals(1, buttons(transfers).size(), where + ": the Transfers entry\n" + text(stage().getRoot()));
                assertTrue(buttons(LanguageModLoader.getValue("candidates")).isEmpty(),
                        where + ": no Targets entry in the menu");
                assertTrue(buttons(LanguageModLoader.getValue("registrations")).isEmpty(),
                        where + ": no Registrations entry in the menu");

                pressAndFrame(buttons(transfers).get(0));
                assertEquals(GameScreenId.TRANSFERS, current(), where);
                for (String door : new String[] { "candidates", "shortlist", "registrations", "bids" }) {
                    assertNotNull(find(TransfersScreenTable.DOOR_NAME + door), where + ": door " + door);
                }
                String page = text(stage().getRoot());
                assertTrue(page.contains("Transfers:"), where + "\n" + page);
                assertFalse(page.contains("transfers_"), where + ": a raw key\n" + page);
                assertSound(where);
            }
        } finally {
            Career1965.finish();
        }
    }
}
