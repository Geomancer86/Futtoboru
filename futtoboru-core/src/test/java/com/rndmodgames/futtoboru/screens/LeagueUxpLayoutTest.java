package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.localization.LanguageModLoader;

/** UXP-06, the 1888-89 save: the League table pass (goal average, the next match, links, the side column). */
@Tag("slow") // D111: 14 s, over the 2 s of a per-merge test
class LeagueUxpLayoutTest extends LeagueUxpBase {

    @Test
    void the1888TableHasItsPrimaryActionLinksAndSideColumn() {
        for (int[] size : WINDOWS) {
            loadTheSave();
            League mine = Leagues.of(game, game.getCurrentClub());
            Seen seen = check(mine, "1888", size, true);
            String where = "1888 " + size[0] + "x" + size[1];
            assertTrue(seen.page().contains(LanguageModLoader.getValue("table_gavg")), where + ": goal average in 1888");
            wideLayoutHolds(seen, where, size);
        }
    }
}
