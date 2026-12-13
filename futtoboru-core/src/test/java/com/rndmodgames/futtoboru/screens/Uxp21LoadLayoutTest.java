package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.dialogs.LoadGameDialog;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-21, headless: the Load game list at 1920x1080, 2560x1440, 3840x2160 and 1280x720. With saves the newest is the
 * primary ("Continue at X, Sat 14 Sep 1965"), each row says when it was last played, the other saves say "Load", and
 * delete asks first; with none the list says what to do and offers a new career. No raw keys.
 */
@Tag("slow")
class Uxp21LoadLayoutTest extends BaseTest {

    private static final int[][] SIZES = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void headless() {
        GdxNativesLoader.load();
        previousGl = Gdx.gl;
        previousGraphics = Gdx.graphics;
        GL20 gl = HeadlessGl.fineGl();
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        Gdx.graphics = graphics;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    private static void put(String name, String club, String gameDate, long modified) throws Exception {
        File f = SaveLoadSystem.saveFileFor(name);
        SaveLoadSystem.writeSaveFile(f, "{\"saveVersion\":" + SaveCodec.SAVE_VERSION + ",\"summary\":{\"name\":\"" + name
                + "\",\"manager\":\"A B\",\"club\":\"" + club + "\",\"gameDate\":\"" + gameDate + "\"}}");
        assertTrue(f.setLastModified(modified));
    }

    @Test
    void theNewestSaveIsThePrimaryAndEachRowSaysWhenItWasPlayed(@TempDir Path folder) throws Exception {
        SaveLoadSystem.setGameFolder(folder.toFile());
        put("older", "Preston", "1888-10-13T15:00:00", 1_500_000_000_000L);
        put("newest", "Liverpool", "1965-09-14T09:00:00", 1_700_000_000_000L);
        for (int[] size : SIZES) {
            String where = size[0] + "x" + size[1];
            graphics.set(size[0], size[1]);
            Stage stage = new Stage(new ScreenViewport(), new SpriteBatch());
            stage.getViewport().update(size[0], size[1], true);
            try {
                LoadGameDialog dialog = new LoadGameDialog(application);
                dialog.show(stage);
                settle(stage);
                String page = text(dialog);
                assertFalse(page.contains("uxp21_"), where + ": a raw key\n" + page);
                TextButton primary = button(dialog, "Continue at Liverpool");
                assertNotNull(primary, where + ": the newest save is the primary: " + page);
                assertTrue(primary.getText().toString().contains("1965"), primary.getText().toString());
                assertFalse(primary.isDisabled(), where);
                assertNotNull(dialog.findActor("load-primary-why"), where + ": its why line");
                assertTrue(count(dialog, "saved-line") >= 2, where + ": every row says when it was last played");
                assertInside(stage, dialog, where);

                key(dialog, Keys.DOWN); // the older save: plain Load, no primary why line
                settle(stage);
                assertNotNull(button(dialog, LanguageModLoader.getValue("load")), where + ": the older save says Load");
                assertNull(dialog.findActor("load-primary-why"), where);
                assertNotNull(button(dialog, LanguageModLoader.getValue("load_delete")), where + ": delete is offered");
                assertInside(stage, dialog, where);
                dialog.remove();
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anEmptyListSaysWhatToDo(@TempDir Path folder) {
        SaveLoadSystem.setGameFolder(folder.toFile());
        for (int[] size : SIZES) {
            String where = size[0] + "x" + size[1];
            graphics.set(size[0], size[1]);
            Stage stage = new Stage(new ScreenViewport(), new SpriteBatch());
            stage.getViewport().update(size[0], size[1], true);
            try {
                LoadGameDialog dialog = new LoadGameDialog(application);
                dialog.show(stage);
                settle(stage);
                String page = text(dialog);
                assertTrue(page.contains(LanguageModLoader.getValue("load_empty")), where + ": " + page);
                assertTrue(page.contains(LanguageModLoader.getValue("uxp21_load_empty_why")), where);
                assertNotNull(dialog.findActor("load-new-career"), where + ": a way forward");
                assertFalse(page.contains("uxp21_"), where + ": a raw key");
                TextButton load = button(dialog, LanguageModLoader.getValue("load"));
                assertNotNull(load, where);
                assertTrue(load.isDisabled(), where + ": nothing to load");
                assertInside(stage, dialog, where);
                dialog.remove();
            } finally {
                stage.dispose();
            }
        }
        assertEquals(0, SaveLoadSystem.listSaves().size());
    }

    // ------------------------------------------------------------------ helpers

    private static void key(Actor target, int keycode) {
        InputEvent e = new InputEvent();
        e.setType(InputEvent.Type.keyDown);
        e.setKeyCode(keycode);
        target.fire(e);
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            stage.act(0f);
            validate(stage.getRoot());
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout layout) {
            layout.validate();
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                validate(child);
            }
        }
    }

    private static void assertInside(Stage stage, Actor dialog, String where) {
        Vector2 low = dialog.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = dialog.localToStageCoordinates(new Vector2(dialog.getWidth(), dialog.getHeight()));
        assertTrue(low.x >= -0.5f && low.y >= -0.5f, where + ": dialog past the stage's bottom left " + low);
        assertTrue(high.x <= stage.getWidth() + 0.5f && high.y <= stage.getHeight() + 0.5f,
                where + ": dialog past the stage's top right " + high);
    }

    private static int count(Actor actor, String name) {
        int n = actor.isVisible() && name.equals(actor.getName()) ? 1 : 0;
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                n += count(child, name);
            }
        }
        return n;
    }

    /** the first button whose text starts with {@code prefix} */
    private static TextButton button(Actor actor, String prefix) {
        if (actor instanceof TextButton b && b.getText().toString().startsWith(prefix)) {
            return b;
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                TextButton found = button(child, prefix);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static String text(Actor actor) {
        StringBuilder out = new StringBuilder();
        text(actor, out);
        return out.toString();
    }

    private static void text(Actor actor, StringBuilder out) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            out.append(label.getText()).append('\n');
        } else if (actor instanceof TextButton button) {
            out.append(button.getText()).append('\n');
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                text(child, out);
            }
        }
    }
}
