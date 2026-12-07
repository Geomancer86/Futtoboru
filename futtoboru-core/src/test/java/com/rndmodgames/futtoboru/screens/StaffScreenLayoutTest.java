package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.tables.club.StaffScreenTable;

/**
 * POL-10 (D46): the Staff page on the autumn 1888 save at 1280x720 and 2560x1440: it opens from its menu entry, lists
 * the top post (the Secretary) and the trainer with what each does, no coaching post exists in 1888, no raw key,
 * nothing past the window's edge.
 */
@Tag("slow")
class StaffScreenLayoutTest extends SaveScreenHarness {

    @Test
    void theStaffPageOpensFromTheMenuAndFitsAtBothSizes() {
        assertTrue(MenuEntries.forProfession(true).stream().anyMatch(e -> e.screen() == GameScreenId.STAFF));
        assertFalse(MenuEntries.forProfession(false).stream().anyMatch(e -> e.screen() == GameScreenId.STAFF));
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.STAFF);
            String where = "staff " + size[0] + "x" + size[1];
            assertNotNull(find(StaffScreenTable.CARD_NAME + 0), where + ": the top post's card");
            assertNotNull(find(StaffScreenTable.CARD_NAME + 1), where + ": the trainer's card");
            assertNull(find(StaffScreenTable.CARD_NAME + 2), where + ": no coaching post in 1888");
            String page = text(stage().getRoot());
            assertTrue(page.contains("Secretary"), where + "\n" + page);
            assertTrue(page.contains("The post decides") || page.contains("The committee decides"), where + "\n" + page);
            assertTrue(page.contains("Trains the men"), where + "\n" + page);
            assertFalse(page.contains("staff_overview_"), where + ": a raw key\n" + page);
            assertFalse(page.contains("who_power_"), where + ": a raw key\n" + page);
            assertSound(where);
        }
    }

    @Test
    void theStaffEntryHasAStableScreenNumber() {
        assertEquals(50004, GameScreenId.STAFF.id());
        assertEquals(GameScreenId.STAFF, GameScreenId.fromId(50004));
    }
}
