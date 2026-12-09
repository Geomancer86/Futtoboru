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
import com.rndmodgames.futtoboru.tables.laws.LawsScreenTable;

/**
 * POL-06 (D46): the "Laws of this season" page on the autumn 1888 save at 1280x720 and 2560x1440: it opens from its
 * menu entry, lists the 1888 laws in words (three-player offside, no penalty kicks, no nets, umpires and a referee off
 * the pitch), a card for the League and one for friendlies, no raw key, nothing past the window's edge.
 */
@Tag("slow")
class LawsScreenLayoutTest extends SaveScreenHarness {

    @Test
    void theLawsPageOpensFromTheMenuAndFitsAtBothSizes() {
        assertTrue(MenuEntries.forProfession(true).stream().anyMatch(e -> e.screen() == GameScreenId.LAWS));
        assertTrue(MenuEntries.forProfession(false).stream().anyMatch(e -> e.screen() == GameScreenId.LAWS));
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.LAWS);
            String where = "laws " + size[0] + "x" + size[1];
            assertNotNull(find(LawsScreenTable.CARD_NAME + 0), where + ": the League's card");
            assertNotNull(find(LawsScreenTable.CARD_NAME + 1), where + ": the friendlies' card");
            String page = text(stage().getRoot());
            assertTrue(page.contains("Laws of this season"), page);
            assertTrue(page.contains("fewer than three opponents"), where + ": the three-player offside\n" + page);
            assertTrue(page.contains("No penalty kicks"), where + ": no penalty kicks in 1888\n" + page);
            assertTrue(page.contains("no nets"), where + "\n" + page);
            assertTrue(page.contains("umpire"), where + "\n" + page);
            assertTrue(page.contains("There are no cards"), where + "\n" + page);
            assertTrue(page.contains("Friendly matches"), where + "\n" + page);
            assertFalse(page.contains("season_laws_"), where + ": a raw key\n" + page);
            assertNull(find(LawsScreenTable.CHANGE_NAME + "0-0"), where + ": no change of law before June 1889");
            assertSound(where);
        }
    }

    /** LAWS-65: the 1888-89 page has a "New this season" block (the League's points system of November 1888) with its source. */
    @Test
    void theNewThisSeasonBlockListsTheSeasonsLawsWithTheirSource() {
        for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
            openScreen(size[0], size[1]);
            open(GameScreenId.LAWS);
            String where = "laws " + size[0] + "x" + size[1];
            assertNotNull(find(LawsScreenTable.NEW_NAME + "block"), where + ": the block");
            assertNotNull(find(LawsScreenTable.NEW_NAME + "0"), where + ": its first line");
            String page = text(stage().getRoot());
            assertTrue(page.contains("New this season"), page);
            assertTrue(page.contains("(source: "), where + "\n" + page);
            assertFalse(page.contains("http"), where + ": a raw source link\n" + page); // ENGREV-10
            assertFalse(page.contains("season_laws_"), where + ": a raw key\n" + page);
            assertSound(where);
        }
    }

    @Test
    void theLawsEntryHasAStableScreenNumber() {
        assertEquals(50003, GameScreenId.LAWS.id());
        assertEquals(GameScreenId.LAWS, GameScreenId.fromId(50003));
    }
}
