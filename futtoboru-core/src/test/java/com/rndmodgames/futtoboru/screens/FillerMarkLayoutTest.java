package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.Provenance;
import com.rndmodgames.futtoboru.ui.FillerMark;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * FILLER-MARK (D57 Q-H3), headless on the v0.6.1 save at 1280x720 and 2560x1440: one Preston man is given a core
 * filler's record; the squad list marks him and only the made-up men, his player page marks him, a recorded man's
 * page has no mark, and both screens still fit the window with no error.
 */
@Tag("slow")
class FillerMarkLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };

    private List<Label> marks() {
        return visible(stage().getRoot(), Label.class).stream().filter(l -> FillerMark.NAME.equals(l.getName()))
                .toList();
    }

    private static String fillerId(GameData data) {
        for (DataRecord r : data.all(GameData.PERSON)) {
            if (Provenance.madeUp(data, r.id())) {
                return r.id();
            }
        }
        return null;
    }

    @Test
    void aMadeUpManIsMarkedOnTheSquadListAndHisPage() {
        GameData data = application.getSession().database().getGameData();
        String filler = fillerId(data);
        assertNotNull(filler, "core has fillers");
        Club mine = game.getCurrentClub();
        Player madeUp = mine.getPlayers().get(0);
        madeUp.getPerson().setDataId(filler);
        Player recorded = null;
        int expected = 0;
        for (Player p : mine.getPlayers()) {
            if (FillerMark.shows(data, p.getPerson())) {
                expected++;
            } else if (recorded == null) {
                recorded = p;
            }
        }
        assertNotNull(recorded, "Preston have a recorded man");
        for (int[] size : BOTH) {
            String where = size[0] + "x" + size[1];
            application.getSession().navigation().reset(); // a fresh shell, not the last size's player page
            openScreen(size[0], size[1]);
            open(GameScreenId.MAIN_SQUAD);
            assertEquals(expected, marks().size(), where + ": one mark per made-up man on the squad list");
            assertTrue(marks().get(0).getText().toString().equals(LanguageModLoader.getValue("filler_mark")));
            assertSound(where + " squad list");

            screen.menuManager.setSelectedPlayer(madeUp);
            screen.menuManager.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
            frame();
            assertEquals(1, marks().size(), where + ": the made-up man's page marks him once");
            assertSound(where + " made-up man's page");

            screen.menuManager.setSelectedPlayer(recorded);
            screen.menuManager.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
            frame();
            assertFalse(!marks().isEmpty(), where + ": a recorded man has no mark");
            assertSound(where + " recorded man's page");
        }
    }
}
