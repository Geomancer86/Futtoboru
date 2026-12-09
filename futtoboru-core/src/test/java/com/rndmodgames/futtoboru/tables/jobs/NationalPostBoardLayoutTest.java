package com.rndmodgames.futtoboru.tables.jobs;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.engine.internationals.NationalOffers;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * NAT-14b, headless: the job board with a national post open (one the Association wrote to him about, one he may
 * apply to) draws the side's line, the why line and its button, and fits the content panel at 1280x720 and 2560x1440.
 */
@Tag("slow")
class NationalPostBoardLayoutTest extends ScreenHarness {

    @Test
    void theJobBoardShowsNationalPostsAndFitsThePanel() {
        application.setSeed(1966L);
        SaveGame game = NewGameFixture.newGame(application);
        LocalDate day = LocalDate.of(1966, 6, 1);
        game.setGameDate(LocalDateTime.of(1966, 6, 1, 4, 0));
        game.getOwner().setReputation(90);
        NationalOffers.open(game, "scotland", day, "dismissed");
        NationalOffers.daily(game, NationalData.of(GameData.loadDefault()), Map.of(), day, null);
        NationalOffers.open(game, "wales", day, "ended"); // opened after the letters went: he may apply
        assertTrue(NationalOffers.vacancy(game, "scotland").invited(), "the fixture's owner is written to");
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                JobBoardScreenTable screen = new JobBoardScreenTable(application);
                place(stage, size, screen);
                String where = where("job board with national posts", size);
                assertNotNull(screen.findActor("national-post"), where + ": the side's line");
                assertNotNull(screen.findActor("national-why"), where + ": the why line");
                assertNotNull(screen.findActor("national-accept"), where + ": Accept on the invitation");
                assertNotNull(screen.findActor("national-apply"), where + ": Apply on the open post");
                assertTrue(text(screen).contains("Why you"), where);
                assertFits(stage, screen, where);
                assertEveryButtonListens(screen, where);
            } finally {
                stage.dispose();
            }
        }
    }
}
