package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.menu.QuickSave;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.SaveJob;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import java.io.File;
import java.nio.file.Files;
import com.rndmodgames.futtoboru.ui.UiScale;

/** POL-13: F5 saves through the Save menu's path, with a toast line inside the window, refused with its why. */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class QuickSaveScreenTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final int[][] SIZES = { { 1280, 720 }, { 1920, 1080 }, { 2560, 1440 } };

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;
    private static File folder;

    @BeforeAll
    static void setUp() throws IOException {
        folder = Files.createTempDirectory("quicksave").toFile();
        SaveLoadSystem.setGameFolder(folder);
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();

        String text;
        try (InputStream raw = QuickSaveScreenTest.class.getClassLoader().getResourceAsStream(SAVE)) {
            assertNotNull(raw, SAVE + " is missing");
            try (InputStream in = new GZIPInputStream(raw)) {
                text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        game = result.getGame();
        NewGameFixture.bind(application, game);
        application.getSession().navigation().reset();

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
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        graphics.set(1280, 720);
    }

    @AfterAll
    static void tearDown() {
        SaveLoadSystem.setGameFolder(null);
        UiScale.setSetting(UiScale.AUTO);
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }

    private static void collect(Group group, List<Actor> out) {
        for (Actor child : group.getChildren()) {
            out.add(child);
            if (child instanceof Group g) {
                collect(g, out);
            }
        }
    }

    private static int saveFiles() {
        File[] files = SaveLoadSystem.getSavesFolder().listFiles((d, n) -> n.endsWith(".gz") || n.endsWith(".json"));
        return files == null ? 0 : files.length;
    }

    private static Label line(MainGameScreen screen, String prefix) {
        List<Actor> all = new ArrayList<>();
        collect(screen.stage().getRoot(), all);
        for (Actor a : all) {
            if (a instanceof Label l && l.isVisible() && l.getText().toString().startsWith(prefix)) {
                return l;
            }
        }
        return null;
    }

    private static void assertInside(MainGameScreen screen, Label l, int w, int h) {
        Vector2 lo = l.localToStageCoordinates(new Vector2(0, 0));
        Vector2 hi = l.localToStageCoordinates(new Vector2(l.getWidth(), l.getHeight()));
        float sw = screen.stage().getWidth(), sh = screen.stage().getHeight();
        assertTrue(lo.x >= 0 && lo.y >= 0 && hi.x <= sw && hi.y <= sh,
                "the line is inside the window " + w + "x" + h + ": " + lo + " " + hi + " of " + sw + "x" + sh);
    }

    @Test
    void refusalsNameTheirWhy() {
        assertNull(QuickSave.refusalKey(game, false, false, false, false));
        assertEquals("quicksave_why_match", QuickSave.refusalKey(game, true, true, true, true));
        assertEquals("quicksave_why_saving", QuickSave.refusalKey(game, false, true, true, true));
        assertEquals("quicksave_why_dialog", QuickSave.refusalKey(game, false, true, false, true));
        assertEquals("quicksave_why_busy", QuickSave.refusalKey(game, false, false, false, true));
        assertEquals("quicksave_why_nogame", QuickSave.refusalKey(null, false, false, false, false));
    }

    @Test
    void f5SavesOnceAndSaysSoInsideTheWindowOnTwoScreens() {
        GameScreenId[] pages = { GameScreenId.HOME, GameScreenId.MAIN_SQUAD };
        int[][] sizes = { { 960, 540 }, { 1280, 720 } };
        for (int i = 0; i < 2; i++) {
            int w = sizes[i][0], h = sizes[i][1];
            graphics.set(w, h);
            application.getSession().navigation().reset();
            MainGameScreen screen = new MainGameScreen(application);
            try {
                screen.resize(w, h);
                if (pages[i] == GameScreenId.HOME) {
                    screen.menuManager.openMenuEntry(GameScreenId.HOME);
                } else {
                    screen.menuManager.setActiveMainScreen(pages[i]);
                }
                frame(screen);
                int before = saveFiles();
                assertTrue(screen.stage().getRoot().getChildren().size > 0);
                screen.quickSave();
                assertTrue(SaveJob.awaitIdle(60_000), "the save finished");
                for (int f = 0; f < 5; f++) {
                    frame(screen);
                }
                Label done = line(screen, "Saved: ");
                assertNotNull(done, "the confirmation line shows");
                assertTrue(done.getText().toString().contains(game.getCurrentClub().getName()));
                assertInside(screen, done, w, h);
                assertTrue(saveFiles() <= before + 1, "one file written (the slot is reused on the second press)");
                assertTrue(saveFiles() >= 1);
            } finally {
                screen.dispose();
            }
        }
    }

    @Test
    void refusedWithItsWhyWhileAWindowIsOpen() {
        graphics.set(960, 540);
        application.getSession().navigation().reset();
        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(960, 540);
            frame(screen);
            UiDialogs.info(screen.stage(), "Title", "Body");
            int before = saveFiles();
            screen.quickSave();
            Label l = line(screen, "Cannot save now: ");
            assertNotNull(l, "the refusal shows");
            assertTrue(l.getText().toString().contains("window"));
            assertInside(screen, l, 960, 540);
            assertEquals(before, saveFiles(), "nothing was written");
        } finally {
            screen.dispose();
        }
    }
}
