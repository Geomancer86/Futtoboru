package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.internationals.WorldCup1966;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.WorldCupScreenTable;

/** H-14c, headless at 1280x720 and 960x540: the World Cup screen before, in the middle of and after the tournament. */
@Tag("slow")
class WorldCupScreenLayoutTest extends SaveScreenHarness {

    private static final int[][] SIZES_H14C = { { 1280, 720 }, { 960, 540 } };

    private void day(int y, int m, int d) {
        game.setGameDate(LocalDateTime.of(y, m, d, 9, 0));
    }

    @Test
    void theScreenFitsBeforeDuringAndAfter() {
        assertNotNull(WorldCup1966.of(game.getSeed() == null ? 0L : game.getSeed()), "the tournament is in the data");
        int[][] days = { { 1966, 7, 1 }, { 1966, 7, 17 }, { 1966, 8, 5 } };
        for (int[] size : SIZES_H14C) {
            for (int[] d : days) {
                String at = " at " + size[0] + "x" + size[1] + " on " + d[2] + "/" + d[1];
                day(d[0], d[1], d[2]);
                openScreen(size[0], size[1]);
                open(GameScreenId.WORLD_CUP);
                assertNotNull(find(WorldCupScreenTable.GROUP_NAME + "1"), "group 1" + at);
                assertNotNull(find(WorldCupScreenTable.MEN_NAME), "your men" + at);
                if (d[1] == 8) {
                    assertNotNull(find(WorldCupScreenTable.CHAMPIONS_NAME), "the champions" + at);
                } else {
                    assertNull(find(WorldCupScreenTable.CHAMPIONS_NAME), "no champions yet" + at);
                }
                assertSound("World Cup" + at);
            }
        }
    }

    @Test
    void theCompetitionsListOffersItOnlyInTheTournamentYear() {
        day(1966, 3, 1);
        openScreen(1280, 720);
        open(GameScreenId.COMPETITIONS);
        assertNotNull(find(CompetitionsScreenTable.WORLD_CUP_LINK), "the link in 1965-66");
        day(1888, 9, 1);
        openScreen(1280, 720);
        open(GameScreenId.COMPETITIONS);
        assertNull(find(CompetitionsScreenTable.WORLD_CUP_LINK), "no link in 1888");
    }
}
