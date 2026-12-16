package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.squad.PlayersListData;
import com.rndmodgames.futtoboru.tables.squad.PlayersListTable;
import com.rndmodgames.futtoboru.tables.squad.SquadScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-02, headless on the real game screen (the 1888-89 save): the Squad pass at 1920x1080, 2560x1440 and 3840x2160 (1280x720 as the smoke). One main
 * action ("Pick the side") opens the team sheet; the sort line says what the list is sorted by and how many men show;
 * an availability filter narrows it to the injured or the unregistered and, empty, offers "Show everyone"; men's names
 * are EntityLinks; nothing clips. The 1965 and 1967 careers are in {@code SquadUxpCareersTest}.
 */
@Tag("slow") // D111: 17 s, over the 2 s of a per-merge test
class SquadUxpLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    private static final Availability.Reason INJURED = Availability.Reason.INJURED;
    private static final Availability.Reason UNREG = Availability.Reason.UNREGISTERED;

    private int count(Club club, Availability.Reason reason) {
        int n = 0;
        for (Player p : club.getPlayers()) {
            n += Availability.of(p, game.getGameDate()).getReason() == reason ? 1 : 0;
        }
        assertTrue(n >= 1, reason + ": at least the man the test set");
        return n;
    }

    private String sortLine() {
        Label line = find(PlayersListTable.SORT_LINE);
        assertNotNull(line, "the sort line");
        return line.getText().toString();
    }

    private void pickAvailability(PlayersListData.Avail a) {
        VisSelectBox<String> box = find("filter-squad_filter_avail");
        assertNotNull(box, "the availability box");
        box.setSelectedIndex(a.ordinal());
        frame();
    }

    @Test
    void theSquadHasOnePrimaryActionSortLineAvailabilityFilterAndLinkedNames() {
        for (int[] size : WINDOWS) {
            String where = size[0] + "x" + size[1];
            loadTheSave();
            openScreen(size[0], size[1]);
            Club mine = game.getCurrentClub();
            int total = mine.getPlayers().size();
            Player hurt = mine.getPlayers().get(0);
            hurt.setInjury(new PlayerInjury(InjuryKind.KNOCK, game.getGameDate().minusDays(1), 20, null));
            Player waiting = mine.getPlayers().get(1);
            waiting.setRegistrationDue(game.getGameDate().plusDays(5));
            open(GameScreenId.MAIN_SQUAD);
            frame();

            assertNotNull(find(SquadScreenTable.PICK_SIDE), where + ": Pick the side");
            assertTrue(find(SquadScreenTable.PICK_SIDE).isVisible(), where);
            assertEquals(LanguageModLoader.getValue("uxp_squad_sort_hint") + " "
                    + LanguageModLoader.format("uxp_squad_showing", total, total), sortLine(), where);
            assertTrue(visible(stage().getRoot(), EntityLink.class).size() >= total, where + ": a link for every name");
            assertFits(where + " squad");

            // a click on a heading sorts, and the line names it
            Actor wage = find("sort-wage");
            assertNotNull(wage, where);
            for (var l : wage.getListeners()) {
                if (l instanceof ClickListener c) {
                    c.clicked(null, 0, 0);
                    break;
                }
            }
            frame();
            assertTrue(sortLine().contains(LanguageModLoader.getValue("squad_col_wage")), where + ": " + sortLine());
            assertTrue(sortLine().contains(LanguageModLoader.getValue("uxp_squad_sort_high")), where);

            pickAvailability(PlayersListData.Avail.INJURED);
            assertTrue(sortLine().endsWith(LanguageModLoader.format("uxp_squad_showing", count(mine, INJURED), total)),
                    where + ": " + sortLine());
            assertFits(where + " injured");
            pickAvailability(PlayersListData.Avail.UNREGISTERED);
            assertTrue(sortLine().endsWith(LanguageModLoader.format("uxp_squad_showing", count(mine, UNREG), total)),
                    where + ": " + sortLine());
            // nobody is away with his country: the empty state offers a way out
            pickAvailability(PlayersListData.Avail.CALLED_UP);
            Label none = find(PlayersListTable.EMPTY_LINE);
            assertNotNull(none, where + ": the empty filter says so");
            assertEquals(LanguageModLoader.getValue("candidates_filter_none"), none.getText().toString());
            assertFits(where + " empty filter");
            press(find(PlayersListTable.SHOW_ALL));
            frame();
            assertTrue(sortLine().endsWith(LanguageModLoader.format("uxp_squad_showing", total, total)), where);

            // the primary action opens the team sheet and then gives way
            press(find(SquadScreenTable.PICK_SIDE));
            frame();
            assertFalse(find(SquadScreenTable.PICK_SIDE).isVisible(), where + ": on the sheet the button gives way");
            assertFits(where + " team sheet");
            noErrors(where);
        }
    }

    @Test
    void anEmptyOwnSquadSaysWhatToDo() {
        openScreen(1920, 1080);
        Club mine = game.getCurrentClub();
        List<Player> kept = new ArrayList<>(mine.getPlayers());
        try {
            mine.getPlayers().clear();
            open(GameScreenId.MAIN_SQUAD);
            frame();
            Label text = find(PlayersListTable.EMPTY_LINE);
            assertNotNull(text);
            assertEquals(LanguageModLoader.getValue("uxp_squad_empty"), text.getText().toString());
            assertNotNull(find(PlayersListTable.OPEN_CANDIDATES));
            assertFits("1920x1080 empty squad");
            press(find(PlayersListTable.OPEN_CANDIDATES));
            frame();
            assertEquals(GameScreenId.CANDIDATES, current());
        } finally {
            mine.getPlayers().addAll(kept);
        }
    }
}
