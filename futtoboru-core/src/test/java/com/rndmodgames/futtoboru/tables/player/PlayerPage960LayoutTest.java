package com.rndmodgames.futtoboru.tables.player;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * FIX-PLAYERPAGE-960 (D31), headless: the base player page (a sourced man with a career, a generated youngster, and an
 * AI club's man) fits 1280x720 and 960x540 and asks for no more than its scroll pane's width.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class PlayerPage960LayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    @Test
    void thePlayerPageFitsAtEverySize() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        Club villa = null;
        for (Club c : game.getAllClubs()) {
            if ("aston-villa".equals(c.getDataId())) {
                villa = c;
            }
        }
        game.setGameDate(LocalDateTime.of(1888, 10, 1, 9, 0));
        Player sourced = preston.getPlayers().get(0);
        for (int season = 1884; season <= 1888; season++) {
            for (int i = 0; i < 3; i++) {
                PlayerCareerTest.play(season == 1888 ? preston : villa, sourced,
                        LocalDateTime.of(season, 9, 8, 15, 0).plusDays(7L * i), i % 2 == 0, 55 + 10 * i, i);
            }
        }
        Player youngster = preston.getPlayers().get(preston.getPlayers().size() - 1);
        Player theirs = villa.getPlayers().get(0);
        for (Player man : new Player[] { sourced, youngster, theirs }) {
            for (float[] size : PAGE_SIZES) {
                Stage stage = stage();
                try {
                    PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                    screen.updateDynamicComponents(man);
                    place(stage, size, screen);
                    assertFits(stage, screen, where("player page " + man.getId(), size));
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
