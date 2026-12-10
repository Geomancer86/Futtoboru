package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.Career1965;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.squad.PlayersListData;
import com.rndmodgames.futtoboru.tables.squad.PlayersListTable;
import com.rndmodgames.futtoboru.tables.squad.SquadScreenTable;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-02, headless: the Squad screen of the real career builders, a 1965 English start (Liverpool) and a 1965
 * Argentine start (Boca Juniors; the 1967 start shares its modern places), at 1920x1080, 2560x1440 and 3840x2160 with
 * 1280x720 as the smoke. The place filter offers the day's modern places (not the 1888 lines), the availability box is
 * there, the sort line counts the men, the primary action is shown and nothing clips.
 */
@Tag("slow")
class SquadUxpCareersTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    @AfterEach
    void endCareer() {
        Career1965.finish();
    }

    private void squadOf(Career1965 run, String who) {
        game = run.game;
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();
        for (int[] size : WINDOWS) {
            String where = who + " " + size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            open(GameScreenId.MAIN_SQUAD);
            frame();
            Club mine = game.getCurrentClub();
            int total = mine.getPlayers().size();
            assertTrue(total > 0, where + ": a squad");
            assertNotNull(find(SquadScreenTable.PICK_SIDE), where);
            assertTrue(find(SquadScreenTable.PICK_SIDE).isVisible(), where);
            Label line = find(PlayersListTable.SORT_LINE);
            assertNotNull(line, where);
            assertTrue(line.getText().toString().endsWith(LanguageModLoader.format("uxp_squad_showing", total, total)),
                    where + ": " + line.getText());
            VisSelectBox<String> avail = find("filter-squad_filter_avail");
            assertNotNull(avail, where + ": availability");
            assertEquals(PlayersListData.Avail.values().length, avail.getItems().size, where);
            // the day's modern places where the era has them (Argentina 1965), else the old lines (England on 1 April)
            VisSelectBox<String> place = find("filter-candidates_filter_place");
            VisSelectBox<String> lines = find("filter-candidates_filter_line");
            assertTrue(place != null || lines != null, where + ": a place or line filter");
            VisSelectBox<String> narrow = place != null ? place : lines;
            assertTrue(narrow.getItems().size > 2, where + ": " + narrow.getItems());
            narrow.setSelectedIndex(1);
            frame();
            line = find(PlayersListTable.SORT_LINE);
            assertNotNull(line, where);
            assertTrue(!line.getText().toString().endsWith(LanguageModLoader.format("uxp_squad_showing", total, total)),
                    where + ": one place narrows the list: " + line.getText());
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void liverpool1965() {
        squadOf(Career1965.start(), "1965 England");
    }

    @Test
    void boca1965() {
        squadOf(Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), false), "1965 Argentina");
    }
}
