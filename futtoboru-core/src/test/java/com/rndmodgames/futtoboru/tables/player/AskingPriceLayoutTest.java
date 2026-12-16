package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * GP-01a, headless: the player page of an AI club's man in the fee era shows his asking price line (or his club's
 * "will not sell") and still fits 1280x720 and 960x540.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class AskingPriceLayoutTest extends ScreenHarness {

    private static final float[][] PAGE_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    @Test
    void theAskingPriceLineShowsAndThePageFits() {
        SaveGame game = NewGameFixture.newGame(application);
        Club villa = null;
        for (Club c : game.getAllClubs()) {
            if ("aston-villa".equals(c.getDataId())) {
                villa = c;
            }
        }
        game.setGameDate(LocalDateTime.of(1894, 10, 1, 9, 0)); // retain and transfer: a fee is asked
        Player theirs = villa.getPlayers().get(villa.getPlayers().size() - 1);
        for (float[] size : PAGE_SIZES) {
            Stage stage = stage();
            try {
                PlayerDetailScreenTable screen = new PlayerDetailScreenTable(application);
                screen.updateDynamicComponents(theirs);
                place(stage, size, screen);
                Actor line = screen.findActor(PlayerDetailScreenTable.ASKING_PRICE_NAME);
                assertNotNull(line, where("asking price line", size));
                String text = ((Label) line).getText().toString();
                assertTrue(text.startsWith("Asking price: ") && !text.contains("gp01a_")
                        && (text.contains("value him at") || text.contains("will not sell")), text);
                assertFits(stage, screen, where("asking price page", size));
            } finally {
                stage.dispose();
            }
        }
    }
}
