package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.Language;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MOD-01 (D46): with a Catalan pack in the mods folder, picking it saves it, and the Settings Language tab builds
 * headless at 1280x720 and 2560x1440, lists it marked "(mod)", shows it selected and the folder line, and fits.
 */
@Tag("slow")
class SettingsLanguageTabLayoutTest extends BaseTest {

    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { 1f, 1f, 2560, 1440 } };

    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @TempDir
    Path mods;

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
        if (loadedVisUi) {
            VisUI.dispose();
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    @Test
    void aModLanguageIsListedPickedAndFits() throws IOException {
        Path dir = Files.createDirectories(mods.resolve("catalan"));
        Files.writeString(dir.resolve("language.json"),
                "{ \"id\": \"ca_ES\", \"name\": \"Catala\", \"base\": \"sp_SP\", \"locale\": \"ca-ES\" }");
        Files.writeString(dir.resolve("BaseBundle_ca_ES.properties"), "language=Llengua\n");
        try {
            LanguageModLoader.loadMods(mods.toFile());
            application.updateLanguage("ca_ES");
            assertEquals("ca_es", application.preferences.getSavedLocale().toString(), "the choice is saved");
            assertEquals("ca_ES", LanguageModLoader.getCurrentLanguage().getId());

            for (float[] size : SIZES) {
                UiScale.setSetting(size[0]);
                UiScale.setSystemScale(size[1]);
                int w = (int) size[2];
                int h = (int) size[3];
                graphics.set(w, h);
                SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
                try {
                    settings.resize(w, h);
                    int tab = settings.tabIndex(SettingsScreen.TAB_LANGUAGE);
                    assertTrue(tab >= 0, "a Language tab");
                    settings.showTabNow(tab);
                    settings.resize(w, h);
                    settings.render(1 / 60f);
                    String where = w + "x" + h;
                    Set<String> texts = new HashSet<>();
                    List<SelectBox<?>> boxes = new ArrayList<>();
                    check(settings.stage().getRoot(), where, texts, boxes);
                    assertTrue(texts.contains("Llengua"), where + ": the pack's own label");
                    assertTrue(texts.contains(LanguageModLoader.format("language_mods_folder", mods.toFile().getPath())),
                            where + ": the folder line");
                    SelectBox<?> box = boxes.stream().filter(b -> b.getItems().size > 0
                            && b.getItems().first() instanceof Language).findFirst().orElse(null);
                    assertNotNull(box, where + ": the language box");
                    assertEquals(5, box.getItems().size, where + ": four built-in + the pack");
                    Language selected = (Language) box.getSelected();
                    assertEquals("ca_ES", selected.getId(), where + ": the pack selected");
                    assertTrue(selected.toString().endsWith(LanguageModLoader.getValue("language_mod_marker")),
                            where + ": marked as a mod");
                } finally {
                    settings.dispose();
                }
            }
        } finally {
            LanguageModLoader.loadMods(null);
            application.updateLanguage(LanguageModLoader.ENGLISH_US.getId());
        }
    }

    private static void check(Actor actor, String where, Set<String> texts, List<SelectBox<?>> boxes) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            texts.add(label.getText().toString());
            assertFalse(label.getText().toString().matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"),
                    where + ": raw key " + label.getText());
        }
        if (actor instanceof SelectBox<?> box) {
            boxes.add(box);
        }
        if (actor instanceof ScrollPane pane && pane.getActor() != null) {
            assertEquals(0f, pane.getMaxX(), 1f, where + ": scrolls sideways");
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                check(child, where, texts, boxes);
            }
        }
    }
}
