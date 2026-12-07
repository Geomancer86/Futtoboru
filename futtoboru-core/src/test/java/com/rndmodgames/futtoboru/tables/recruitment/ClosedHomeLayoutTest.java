package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * ER66-05, headless at 1280x720 and 960x540: the Abroad list says why nobody abroad is listed when our own country
 * (Italy, 1967) is shut to new foreign men, inside the window.
 */
@Tag("slow")
class ClosedHomeLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };
    private static final String WHY = "The Italian federation registers no new foreign players: nobody from abroad may be signed.";

    private SaveGame save;
    private Club mine;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        mine = save.getCurrentClub();
        Country it = new Country();
        it.setDataId("italy");
        it.setCommonName("Italy");
        mine.setCountry(it);
        save.setGameDate(LocalDateTime.of(1967, 10, 1, 9, 0));
        AbroadCard.reset();
    }

    @AfterEach
    void forget() {
        AbroadCard.reset();
    }

    @Test
    void theAbroadListSaysOurCountryIsShut() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                CandidatesScreenTable screen = new CandidatesScreenTable(application);
                screen.setCurrentClub(mine);
                screen.showAbroad(true);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("closed home", size);
                Label shut = screen.findActor(AbroadCard.CLOSED_HOME);
                assertNotNull(shut, where + ": the why line");
                assertEquals(WHY, shut.getText().toString(), where);
                assertFalse(text(screen).contains("er66_05"), where + ": no raw key");
                float[] b = bounds(shut);
                assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }
}
