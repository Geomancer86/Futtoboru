package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalPool;
import com.rndmodgames.futtoboru.engine.internationals.NationalSideState;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.national.NationalPoolScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-15, headless at 1280x720 and 2560x1440 on the 1888-89 save: the squad pool of a Scotland manager (summary,
 * filters, the men with their words and stars), watching a man, naming him and putting him in the XI, a filter
 * narrowing the list, and the state kept for the next international.
 */
@Tag("slow")
class NationalPoolLayoutTest extends SaveScreenHarness {

    private static final int[][] SIZES_NAT = { { 1280, 720 }, { 2560, 1440 } };
    private static final LocalDate DAY = LocalDate.of(1889, 3, 4);

    private void ready() {
        game.setGameDate(DAY.atTime(9, 0));
        NationalJob.appoint(game, "scotland", DAY.minusDays(30), true, null);
    }

    @Test
    void thePoolFitsAndTheManagerNamesHisSquad() {
        ready();
        for (int[] size : SIZES_NAT) {
            String at = " at " + size[0] + "x" + size[1];
            NationalSideState.of(game, "scotland").watch().clear();
            NationalSideState.of(game, "scotland").squad().clear();
            NationalSideState.of(game, "scotland").xi().clear();
            openScreen(size[0], size[1]);
            open(GameScreenId.NATIONAL_POOL);
            for (String piece : new String[] { NationalPoolScreenTable.SUMMARY_NAME,
                    NationalPoolScreenTable.FILTERS_NAME, NationalPoolScreenTable.LIST_NAME,
                    NationalPoolScreenTable.BACK_NAME, NationalPoolScreenTable.FILTER_LINE,
                    NationalPoolScreenTable.FILTER_CLUB, NationalPoolScreenTable.FILTER_AGE,
                    NationalPoolScreenTable.FILTER_FORM, NationalPoolScreenTable.FILTER_WATCH }) {
                assertNotNull(find(piece), piece + at);
            }
            List<NationalPool.Row> rows = NationalPool.pool(game, "scotland", DAY, NationalPool.Filter.NONE);
            assertFalse(rows.isEmpty(), "Scotland has men" + at);
            Long first = rows.get(0).player().getId();
            assertNotNull(find(NationalPoolScreenTable.ROW_PREFIX + first), "the best man is listed" + at);
            assertSound("squad pool" + at);

            pressAndFrame(find(NationalPoolScreenTable.WATCH_PREFIX + first));
            assertTrue(NationalSideState.peek(game, "scotland").watch().contains(first), "watched" + at);
            pressAndFrame(find(NationalPoolScreenTable.NAME_PREFIX + first));
            assertTrue(NationalSideState.peek(game, "scotland").squad().contains(first), "named" + at);
            assertTrue(NationalSideState.peek(game, "scotland").xi().contains(first), "in the XI" + at);
            assertNotNull(find(NationalPoolScreenTable.XI_PREFIX + first), "the XI button of a named man" + at);
            pressAndFrame(find(NationalPoolScreenTable.XI_PREFIX + first));
            assertFalse(NationalSideState.peek(game, "scotland").xi().contains(first), "to the bench" + at);
            assertTrue(text(stage().getRoot()).contains(LanguageModLoader.format("nat_pool_count", 1,
                    NationalPool.squadSize("scotland", null, DAY), 0, NationalPool.XI)), "the count" + at);
            assertSound("squad pool after naming" + at);

            Actor watchOnly = find(NationalPoolScreenTable.FILTER_WATCH);
            pressAndFrame(watchOnly);
            assertNotNull(find(NationalPoolScreenTable.ROW_PREFIX + first), "the watched man stays" + at);
            assertEquals(null, stage().getRoot().findActor(NationalPoolScreenTable.ROW_PREFIX
                    + rows.get(1).player().getId()), "the others go" + at);
            assertSound("squad pool, watch list only" + at);
            pressAndFrame(find(NationalPoolScreenTable.FILTER_WATCH));
        }
    }

    @Test
    void withoutAPostThePoolSaysSo() {
        game.setGameDate(DAY.atTime(9, 0));
        openScreen(1280, 720);
        open(GameScreenId.NATIONAL_POOL);
        assertNotNull(find(NationalPoolScreenTable.NONE_NAME));
        assertSound("squad pool, no post");
    }
}
