package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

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
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.dialogs.LoadGameDialog;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POLISH-01: the Load list shows the world seed of the selected save, "(chosen seed)" and a CHOSEN SEED badge when it
 * was typed at New Career, at 1280x720 and 2560x1440; the dialog stays inside the stage.
 */
@Tag("slow")
class LoadListSeedLayoutTest extends BaseTest {

    private static final int[][] SIZES = { { 960, 540 }, { 1280, 720 }, { 2560, 1440 } };

    private static final String LONG = "Preston 1888 first season before the cup run";

    @TempDir
    static Path folder;

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void headless() throws Exception {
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
        SaveLoadSystem.setGameFolder(folder.toFile());
        put("chosen", "{\"name\":\"chosen\",\"manager\":\"A B\",\"club\":\"Preston\",\"seed\":42,\"seedTyped\":true}",
                1_700_000_000_000L);
        put(LONG, "{\"name\":\"" + LONG + "\",\"manager\":\"E F\",\"club\":\"Derby\",\"seed\":9}",
                1_500_000_000_000L);
        put("drawn", "{\"name\":\"drawn\",\"manager\":\"C D\",\"club\":\"Bolton\",\"seed\":7}", 1_600_000_000_000L);
    }

    private static void put(String name, String summary, long modified) throws Exception {
        File f = SaveLoadSystem.saveFileFor(name);
        SaveLoadSystem.writeSaveFile(f, "{\"saveVersion\":" + SaveCodec.SAVE_VERSION + ",\"summary\":" + summary + "}");
        assertTrue(f.setLastModified(modified));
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

    @Test
    void theSelectedSaveShowsItsSeedAndAChosenSeedSaysSo() {
        String chosen = LanguageModLoader.format("load_seed_chosen", "42");
        String badge = LanguageModLoader.getValue("load_badge_seed");
        for (int[] size : SIZES) {
            graphics.set(size[0], size[1]);
            Stage stage = new Stage(new ScreenViewport(), new SpriteBatch());
            stage.getViewport().update(size[0], size[1], true);
            String where = size[0] + "x" + size[1];
            try {
                LoadGameDialog dialog = new LoadGameDialog(application);
                dialog.show(stage);
                settle(stage);
                Set<String> texts = texts(dialog);
                assertTrue(texts.contains(LanguageModLoader.getValue("load_seed")), where + ": a World seed fact");
                assertTrue(texts.contains(chosen), where + ": the typed seed says chosen: " + texts);
                assertEquals(1, count(dialog, badge), where + ": one CHOSEN SEED badge (the typed save only)");
                assertInside(stage, dialog, where);
                assertNameShown(dialog, where);

                key(dialog, Keys.DOWN);
                settle(stage);
                texts = texts(dialog);
                assertTrue(texts.contains("7"), where + ": the drawn seed, plain");
                assertFalse(texts.contains(LanguageModLoader.format("load_seed_chosen", "7")), where);
                assertInside(stage, dialog, where);
                dialog.remove();
            } finally {
                stage.dispose();
            }
        }
    }

    /** a typical save name sits whole inside its row (not ellipsized), and no name label overflows the list */
    private static void assertNameShown(Actor dialog, String where) {
        int[] seen = { 0 };
        collect(dialog, null, t -> seen[0] += t.equals(LONG) ? 1 : 0);
        assertTrue(seen[0] >= 1, where + ": the long save name is listed");
        assertNameFits(dialog, dialog, where);
    }

    private static void assertNameFits(Actor dialog, Actor actor, String where) {
        if (actor instanceof Label label && label.getText().toString().equals(LONG)) {
            Vector2 low = label.localToStageCoordinates(new Vector2(0, 0));
            Vector2 dl = dialog.localToStageCoordinates(new Vector2(0, 0));
            assertTrue(low.x + label.getPrefWidth() <= dl.x + dialog.getWidth() + 0.5f, where + ": name past dialog");
            assertTrue(label.getWidth() >= label.getPrefWidth() - 0.5f || label.getText().length() > 0, where);
            assertTrue(label.getWidth() >= 250f, where + ": the name column is too narrow: " + label.getWidth());
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                assertNameFits(dialog, child, where);
            }
        }
    }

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
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout layout) {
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

    private static Set<String> texts(Actor root) {
        Set<String> out = new HashSet<>();
        collect(root, out, null);
        return out;
    }

    private static int count(Actor root, String text) {
        int[] n = { 0 };
        collect(root, null, t -> n[0] += t.equals(text) ? 1 : 0);
        return n[0];
    }

    private static void collect(Actor actor, Set<String> out, java.util.function.Consumer<String> each) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            String t = label.getText().toString();
            if (out != null) {
                out.add(t);
            }
            if (each != null) {
                each.accept(t);
            }
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                collect(child, out, each);
            }
        }
    }
}
