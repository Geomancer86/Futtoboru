package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/** TACUI-BLANK: every way the Tactics screen can open without a club, squad or readable sheet says why. */
@Tag("slow") // D111: 18 s, over the 2 s of a per-merge test
class TacticEmptyStateTest extends ScreenHarness {

    private static TacticSheetScreenTable sheet(Path dir) {
        TacticSheetScreenTable s = new TacticSheetScreenTable(null);
        s.setFilesDir(dir.toFile());
        return s;
    }

    private static String why(TacticSheetScreenTable s) {
        Label l = s.findActor(TacticEmptyState.WHY);
        assertNotNull(l, "a why line is shown");
        assertFalse(l.getText().toString().isBlank());
        return l.getText().toString();
    }

    @Test
    void noGameLoadedSaysSo(@TempDir Path dir) {
        TacticSheetScreenTable s = sheet(dir);
        s.show(null, null, null);
        assertEquals(LanguageModLoader.getValue("tacui_blank_nogame"), why(s));
        assertNotNull(s.findActor(TacticEmptyState.EXIT));
    }

    @Test
    void aManagerBetweenJobsIsPointedToTheJobBoard(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        TacticSheetScreenTable s = sheet(dir);
        s.show(game, null, null);
        assertEquals(LanguageModLoader.getValue("tacui_blank_unemployed"), why(s));
        assertEquals(TacticEmptyState.Reason.UNEMPLOYED, TacticEmptyState.reasonFor(game, null));
    }

    @Test
    void aSideWithoutASquadSaysSo(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        Club bare = new Club();
        bare.setPlayers(new ArrayList<>());
        assertEquals(TacticEmptyState.Reason.NO_SQUAD, TacticEmptyState.reasonFor(game, bare));
        TacticSheetScreenTable s = sheet(dir);
        s.show(game, bare, null);
        assertEquals(LanguageModLoader.getValue("tacui_blank_nosquad"), why(s));
        bare.setPlayers(null);
        s.show(game, bare, null);
        assertEquals(LanguageModLoader.getValue("tacui_blank_nosquad"), why(s));
    }

    @Test
    void aClubWithASquadHasNoEmptyState(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        assertNull(TacticEmptyState.reasonFor(game, game.getCurrentClub()));
    }

    @Test
    void aLoadedSaveWhoseLibraryLostItsTacticIsRebuiltNotBlank(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TacticSheetScreenTable s = sheet(dir);
        s.show(game, club, null);
        assertNull(s.findActor(TacticEmptyState.WHY));
        club.getTactics().clear();
        club.setActiveTacticId("gone"); // a loaded save naming a tactic the library lost: rebuilt, not blank
        s.updateDynamicComponents();
        assertNull(s.findActor(TacticEmptyState.WHY));
        assertTrue(s.getChildren().size > 0, "never a blank pane");
    }

    @Test
    void noNextMatchOrNoDateStillBuildsTheSheet(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(null);
        TacticSheetScreenTable s = sheet(dir);
        s.show(game, game.getCurrentClub(), null);
        assertTrue(s.getChildren().size > 0, "never a blank pane");
    }

    @Test
    void theEmptyStateFitsTheWindowAtEverySize(@TempDir Path dir) {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                TacticSheetScreenTable s = sheet(dir);
                s.show(null, null, null);
                place(stage, size, s);
                assertFits(stage, s, where("tactics empty state", size));
                Actor why = s.findActor(TacticEmptyState.WHY);
                assertTrue(why.getHeight() > 0 && why.getWidth() > 0, "the why line has room");
            } finally {
                stage.dispose();
            }
        }
    }
}
