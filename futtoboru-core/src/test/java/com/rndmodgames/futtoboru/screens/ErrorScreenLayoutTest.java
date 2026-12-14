package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** POL-12a, headless: the error screen with three choices fits the window at 960x540 and 1280x720. */
@Tag("slow")
class ErrorScreenLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 960, 540 }, { 1280, 720 } };

    private static Stage stageOf(ErrorScreen screen) throws ReflectiveOperationException {
        java.lang.reflect.Field field = ErrorScreen.class.getDeclaredField("stage");
        field.setAccessible(true);
        return (Stage) field.get(screen);
    }

    private void check(boolean withAutosave) throws Exception {
        File autosave = SaveLoadSystem.autosaveFile();
        autosave.delete();
        if (withAutosave) {
            SaveLoadSystem.writeSaveFile(autosave, SaveCodec.encode(game, "Autosave", LocalDateTime.now()));
        }
        try {
            for (int[] size : WINDOWS) {
                String where = size[0] + "x" + size[1] + (withAutosave ? " with" : " without") + " autosave";
                ErrorScreen screen = new ErrorScreen(new File("logs/crash-1.txt"), new File("logs"), application);
                try {
                    screen.show();
                    screen.resize(size[0], size[1]);
                    screen.render(1 / 60f);
                    Stage stage = stageOf(screen);
                    Actor menu = stage.getRoot().findActor("error-menu");
                    Actor load = stage.getRoot().findActor("error-autosave");
                    Actor quit = stage.getRoot().findActor("error-quit");
                    assertNotNull(menu, where);
                    assertNotNull(load, where);
                    assertNotNull(quit, where);
                    assertEquals(withAutosave, screen.choices().autosaveEnabled(), where);
                    assertEquals(!withAutosave, stage.getRoot().findActor("error-autosave-reason") != null, where);
                    assertNotNull(stage.getRoot().findActor("error-why"), where);
                    for (Actor a : new Actor[] { menu, load, quit }) {
                        Vector2 at = a.localToStageCoordinates(new Vector2(0, 0));
                        assertTrue(at.x >= -EPS && at.y >= -EPS && at.x + a.getWidth() <= stage.getWidth() + EPS
                                && at.y + a.getHeight() <= stage.getHeight() + EPS, where + ": " + a.getName() + " " + at);
                    }
                    assertFalse(text(stage.getRoot()).matches("(?s).*\\berror_[a-z_]+\\b.*"), where + ": a raw key");
                } finally {
                    screen.dispose();
                }
            }
        } finally {
            autosave.delete();
        }
    }

    @Test
    void threeChoicesFitWithAnAutosave() throws Exception {
        check(true);
    }

    @Test
    void theAutosaveButtonIsOffWithoutOne() throws Exception {
        check(false);
    }
}
