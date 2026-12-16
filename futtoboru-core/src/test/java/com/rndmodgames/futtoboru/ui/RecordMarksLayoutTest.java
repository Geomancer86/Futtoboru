package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.club.ClubDetailScreenTable;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailScreenTable;

/**
 * QM-01, headless at 960x540 and 1280x720: a club's page carries "N of M men from the record" and a made-up man's
 * page the "generated" line, both inside the stage; with "Show record marks" off neither shows.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class RecordMarksLayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 960, 540, 1 }, { 1280, 720, 1 }, { 2560, 1440, 1 } };

    private static Actor named(Actor root, String name) {
        for (Actor a : collect(root, Actor.class)) {
            if (name.equals(a.getName())) {
                return a;
            }
        }
        return null;
    }

    @Test
    void theClubPageAndAMadeUpMansPageShowTheirMarksOnlyWithTheSwitchOn() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        Player man = club.getPlayers().get(0);
        man.getPerson().setDataId(null); // a man with no record of his own
        boolean before = GameOptions.recordMarks();
        try {
            for (boolean on : new boolean[] { true, false }) {
                GameOptions.setRecordMarks(on);
                for (float[] size : PAGE_SIZES) {
                    Stage stage = stage();
                    try {
                        ClubDetailScreenTable page = new ClubDetailScreenTable(application);
                        page.updateDynamicComponents(club);
                        place(stage, size, page);
                        String where = where("club page marks=" + on, size);
                        Actor line = named(page, RecordMarks.MEN_NAME);
                        if (on) {
                            assertNotNull(line, where + ": the men line");
                            assertTrue(bounds(line)[2] <= stage.getWidth() + EPS, where + ": past the stage");
                        } else {
                            assertNull(line, where + ": no men line");
                        }
                    } finally {
                        stage.dispose();
                    }
                    stage = stage();
                    try {
                        PlayerDetailScreenTable page = new PlayerDetailScreenTable(application);
                        page.updateDynamicComponents(man);
                        place(stage, size, page);
                        String where = where("man page marks=" + on, size);
                        Actor mark = named(page, RecordMarks.GENERATED_NAME);
                        if (on) {
                            assertNotNull(mark, where + ": the generated line");
                            assertTrue(bounds(mark)[2] <= stage.getWidth() + EPS, where + ": past the stage");
                        } else {
                            assertNull(mark, where + ": no generated line");
                        }
                        assertFalse(text(page).contains("record_generated"), where + ": no raw key");
                    } finally {
                        stage.dispose();
                    }
                }
            }
        } finally {
            GameOptions.setRecordMarks(before);
        }
    }
}
