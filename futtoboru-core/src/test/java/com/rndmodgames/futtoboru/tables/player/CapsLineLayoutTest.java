package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.internationals.Caps;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** NAT-09, headless: the player page words a capped man's record and fits 1280x720 and 2560x1440. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class CapsLineLayoutTest extends ScreenHarness {

    @Test
    void theProfileSaysCapsGoalsAndTheFirstCap() {
        SaveGame game = NewGameFixture.newGame(application);
        Player man = game.getCurrentClub().getPlayers().get(0);
        Caps.award(List.of(man), List.of(man.getPerson().getId()), "scotland", "wales", "1965-02-06");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(man);
                place(stage, size, screen);
                String where = where("player page caps", size);
                assertFits(stage, screen, where);
                String text = text(screen);
                assertTrue(text.contains("1 cap, 1 goal for "), where + ": " + text);
                assertTrue(text.contains("(first 1965 v "), where + ": " + text);
                assertFalse(text.contains("nat09_"), where + ": no raw key");
            } finally {
                stage.dispose();
            }
        }
    }
}
