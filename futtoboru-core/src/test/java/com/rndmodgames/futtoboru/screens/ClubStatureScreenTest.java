package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.club.ClubDetailScreenTable;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * D60 P6: headless on the v0.6.1 autumn save (an older save: no stature, derived on load), at 1280x720 and 2560x1440:
 * the club page carries a "Standing" row with the stature word and its stars (the figure only with "Show figures"),
 * for the player's club and a rival alike, and the page still fits the window.
 */
@Tag("slow")
class ClubStatureScreenTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru();
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
        String text;
        try (InputStream raw = ClubStatureScreenTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        ClubStature.ensureAll(game, DatabaseLoader.getInstance().getGameData()); // what startLoadedGame does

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
    static void tearDown() {
        GameOptions.reset();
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
    void anOlderSaveGetsAStatureOnLoad() {
        for (Club c : game.getAllClubs()) {
            assertNotNull(c.getStature(), c.getName());
        }
    }

    @Test
    void theClubPageShowsTheStatureWordAndFitsAtBothSizes() {
        Club mine = game.getCurrentClub();
        Club rival = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() != null && !c.getId().equals(mine.getId())) {
                rival = c;
                break;
            }
        }
        assertNotNull(rival);
        for (boolean figures : new boolean[] { false, true }) {
            GameOptions.setShowFigures(figures);
            for (Club club : new Club[] { mine, rival }) {
                String word = LanguageModLoader.getValue(ClubStature.wordKey(ClubStature.of(club)));
                for (int[] size : SIZES) {
                    Stage stage = stageOf(size);
                    try {
                        ClubDetailScreenTable page = new ClubDetailScreenTable(application);
                        page.setSize(stage.getWidth(), stage.getHeight());
                        stage.addActor(page);
                        page.updateDynamicComponents(club);
                        stage.act(0f);
                        page.layout();
                        String label = LanguageModLoader.getValue("club_stature");
                        assertNotNull(findLabel(page, label::equals), "the Standing row of " + club.getName());
                        String shown = figures ? LanguageModLoader.format("stars_word_figure", word,
                                com.rndmodgames.localization.GameFormat.integer(Math.round(ClubStature.points(club))))
                                : word;
                        assertNotNull(findLabel(page, shown::equals), "the word " + shown + " (figures " + figures + ")");
                        assertTrue(page.getMinWidth() <= stage.getWidth() + 1,
                                size[0] + "x" + size[1] + ": fits (" + page.getMinWidth() + ")");
                    } finally {
                        stage.dispose();
                    }
                }
            }
        }
    }

    private static Label findLabel(Group g, java.util.function.Predicate<String> text) {
        for (Actor a : g.getChildren()) {
            if (a instanceof Label l && text.test(l.getText().toString())) {
                return l;
            }
            if (a instanceof Group) {
                Label found = findLabel((Group) a, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Stage stageOf(int[] size) {
        UiScale.setSetting(size[0] <= 1280 ? UiScale.AUTO : 1f);
        UiScale.setSystemScale(1f);
        graphics.set(size[0], size[1]);
        Stage stage = new Stage(UiScale.newViewport());
        stage.getViewport().update(size[0], size[1], true);
        return stage;
    }
}
