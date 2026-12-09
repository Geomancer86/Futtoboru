package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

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
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.engine.regen.RegenArchiveExport;
import com.rndmodgames.futtoboru.engine.regen.RegenArchives;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RG-12 (D46): the World tab's "Export this world's archive" row at 1280x720 and 960x540: off with "no one has retired"
 * on a fresh career; with retirees it counts them, and the press writes an archive the loader reads back and the line
 * says where it went. No raw keys, nothing scrolls sideways.
 */
@Tag("slow")
class SettingsArchiveExportLayoutTest extends BaseTest {

    private static final float[][] SIZES = { { UiScale.AUTO, 1f, 1280, 720 }, { UiScale.AUTO, 1f, 960, 540 } };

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

    private static RegenProfile retiree(String key, String label) {
        RegenProfile r = new RegenProfile();
        r.setId(RegenProfile.CAREER + ":" + key);
        r.setSource(RegenProfile.CAREER);
        r.setLabel(label);
        r.setEra(1893);
        r.setCountry("england");
        r.setPeakR(0.66);
        r.setPeakAge(26);
        r.setFame(55);
        TreeMap<String, Double> shape = new TreeMap<>();
        shape.put("speed", 2.0);
        shape.put("passing", -1.0);
        shape.put("heading", 0.5);
        r.setShape(shape);
        return r;
    }

    @Test
    void theRowCountsTheRetiredAndThePressWritesTheArchive() {
        SaveGame before = application.getCurrentGame();
        File modsBefore = GameData.getModsFolder();
        try {
            GameData.setModsFolder(mods.toFile());
            SaveGame game = new SaveGame();
            game.setGameStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
            Season season = new Season();
            season.setStartDate(LocalDateTime.of(1888, 4, 1, 0, 0));
            WorldOptions.record(game, season, "ecs");
            game.setSeed(11L);
            game.setGameDate(LocalDateTime.of(1895, 6, 1, 0, 0));
            game.setRegenProfiles(new ArrayList<>());
            application.setCurrentGame(game);

            // a fresh career: the button is off and says why
            onTab(texts -> assertTrue(texts.contains(LanguageModLoader.getValue("rg12_none")), "nobody yet"), s -> {
                VisTextButton export = s.stage().getRoot().findActor("rg12-export");
                assertNotNull(export, "the export button");
                assertTrue(export.isDisabled());
            }, false);

            game.getRegenProfiles().add(retiree("p1", "Fred Dewhurst"));
            game.getRegenProfiles().add(retiree("p2", "Jack Gordon"));
            String count = LanguageModLoader.format("rg12_count", "2");
            onTab(texts -> {
                assertTrue(texts.contains(LanguageModLoader.getValue("rg12_export")), "the button text");
                assertTrue(texts.contains(count), "the count");
            }, null, false);
            onTab(null, s -> {
                VisTextButton export = s.stage().getRoot().findActor("rg12-export");
                assertFalse(export.isDisabled());
                export.fire(new ChangeListener.ChangeEvent());
                Label line = s.stage().getRoot().findActor("rg12-export-line");
                String id = RegenArchiveExport.archiveId(game);
                assertEquals(LanguageModLoader.format("rg12_done", id, "2"), line.getText().toString());
            }, true);

            List<RegenArchives.Archive> installed = RegenArchives.load(mods.toFile());
            assertEquals(1, installed.size());
            assertEquals(2, installed.get(0).profiles().size());
            assertTrue(installed.get(0).problems().isEmpty(), installed.get(0).problems().toString());
        } finally {
            GameData.setModsFolder(modsBefore);
            application.setCurrentGame(before);
        }
    }

    /** builds the World tab at both sizes, checks it fits, then hands the texts and/or the screen to the checks */
    private void onTab(Consumer<Set<String>> textsCheck, Consumer<SettingsScreen> screenCheck, boolean once) {
        for (float[] size : SIZES) {
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(size[1]);
            int w = (int) size[2];
            int h = (int) size[3];
            graphics.set(w, h);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                settings.resize(w, h);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_WORLD));
                settings.resize(w, h);
                settings.render(1 / 60f);
                Set<String> texts = new HashSet<>();
                check(settings.stage().getRoot(), w + "x" + h, texts);
                if (textsCheck != null) {
                    textsCheck.accept(texts);
                }
                if (screenCheck != null) {
                    screenCheck.accept(settings);
                    if (once) {
                        settings.render(1 / 60f);
                        check(settings.stage().getRoot(), w + "x" + h + " after the press", new HashSet<>());
                        return;
                    }
                }
            } finally {
                settings.dispose();
            }
        }
    }

    private static void check(Actor actor, String where, Set<String> texts) {
        if (!actor.isVisible()) {
            return;
        }
        if (actor instanceof Label label) {
            texts.add(label.getText().toString());
            assertFalse(label.getText().toString().matches("[a-z][a-z0-9]*(_[a-z0-9]+)+"),
                    where + ": raw key " + label.getText());
        }
        if (actor instanceof ScrollPane pane && pane.getActor() != null && pane.getParent() != pane.getStage().getRoot()) {
            assertEquals(0f, pane.getMaxX(), 1f, where + ": scrolls sideways");
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                check(child, where, texts);
            }
        }
    }
}
