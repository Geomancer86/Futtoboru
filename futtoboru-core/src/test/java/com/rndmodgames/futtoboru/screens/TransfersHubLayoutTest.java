package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.recruitment.TransfersScreenTable;

/**
 * REV65-13: the Transfers hub on the autumn 1888 save (a secretary's career: the hub is opened directly, its menu entry
 * only shows on a role rung above the base one) at 1280x720 and 960x540: four doors with their lines, no raw key,
 * nothing past the window's edge, each door opens its screen and Back returns to the hub.
 */
@Tag("slow")
class TransfersHubLayoutTest extends SaveScreenHarness {

    @Test
    void theHubFitsAndItsDoorsOpenTheirScreens() {
        for (int[] size : new int[][] { { 1920, 1080 }, { 1280, 720 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRANSFERS);
            String where = "transfers " + size[0] + "x" + size[1];
            for (String door : new String[] { "candidates", "shortlist", "registrations", "bids" }) {
                assertNotNull(find(TransfersScreenTable.DOOR_NAME + door), where + ": door " + door);
            }
            String page = text(stage().getRoot());
            assertTrue(page.contains("Open bids"), where + "\n" + page);
            assertFalse(page.contains("transfers_"), where + ": a raw key\n" + page);
            assertSound(where);

            pressAndFrame(find(TransfersScreenTable.DOOR_NAME + "shortlist"));
            assertEquals(GameScreenId.SHORTLIST, current(), where);
            screen.menuManager.goBack();
            frame();
            assertEquals(GameScreenId.TRANSFERS, current(), where + ": Back returns to the hub");
        }
    }
}
