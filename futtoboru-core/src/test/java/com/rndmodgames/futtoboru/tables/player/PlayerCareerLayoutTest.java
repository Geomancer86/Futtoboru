package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * HIST-01, headless: the player page with a long career (twelve seasons at three clubs) fits 1280x720 and 2560x1440,
 * for our man and for an AI club's man, the live season marked.
 */
@Tag("slow")
class PlayerCareerLayoutTest extends ScreenHarness {

    @Test
    void aLongCareerFitsForOurManAndAnAiMan() {
        SaveGame game = NewGameFixture.newGame(application);
        Club preston = game.getCurrentClub();
        Club villa = null;
        Club wolves = null;
        for (Club c : game.getAllClubs()) {
            if ("aston-villa".equals(c.getDataId())) {
                villa = c;
            } else if ("wolverhampton-wanderers".equals(c.getDataId())) {
                wolves = c;
            }
        }
        assertTrue(villa != null && wolves != null);
        game.setGameDate(LocalDateTime.of(1888, 10, 1, 9, 0));
        Club[] path = { wolves, villa, preston };
        Player ours = preston.getPlayers().get(0);
        Player theirs = villa.getPlayers().get(0);
        for (int season = 1877; season <= 1888; season++) {
            Club at = season == 1888 ? preston : path[(season - 1877) % 3];
            Club atAi = season == 1888 ? villa : path[(season - 1876) % 3];
            for (int i = 0; i < 3; i++) {
                LocalDateTime when = LocalDateTime.of(season, 9, 8, 15, 0).plusDays(7L * i);
                PlayerCareerTest.play(at, ours, when, i % 2 == 0, 55 + 10 * i, i);
                PlayerCareerTest.play(atAi, theirs, when, i % 2 == 1, 50 + 15 * i, 0);
            }
        }

        for (Player man : new Player[] { ours, theirs }) {
            for (float[] size : SIZES) {
                Stage stage = stage();
                try {
                    PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                    screen.updateDynamicComponents(man);
                    place(stage, size, screen);
                    String where = where("player page " + man.getId(), size);
                    assertFits(stage, screen, where);
                    String text = text(screen);
                    assertTrue(text.contains(LanguageModLoader.getValue("player_career_title")), where + text);
                    assertTrue(text.contains("1877-78") && text.contains("1887-88"), where + ": every season listed");
                    assertTrue(text.contains(LanguageModLoader.format("player_career_now", "1888-89")),
                            where + ": the live season marked");
                    assertFalse(text.contains("player_career_"), where + ": no raw key");
                } finally {
                    stage.dispose();
                }
            }
        }
    }
}
