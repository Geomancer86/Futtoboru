package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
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
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * STAR-PIXEL (D31), headless on the v0.6.1 save at 1280x720 (1x) and 2560x1440 (2x): on the squad list and the player
 * page every star rating keeps its old size (five 12 px stars, 2 px apart) in whole design pixels, so each art pixel
 * covers whole screen pixels at both scales, and the screens draw their stars without error.
 */
@Tag("slow")
class StarPixelLayoutTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    /** setting, width, height */
    private static final float[][] SIZES = { { 1f, 1280, 720 }, { 2f, 2560, 1440 } };
    /** the art pixels of the pixel star */
    private static final int ART = 12;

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
        try (InputStream raw = StarPixelLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        GameOptions.setShowFigures(false);
    }

    @AfterAll
    static void tearDown() {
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
    void starsArePixelExactAtOneAndTwoTimes() {
        Club mine = game.getCurrentClub();
        float oldSize = UiTheme.size("rating.star");
        float oldWidth = 5 * oldSize + 4 * UiTheme.space("xxs");
        List<String> findings = new ArrayList<>();
        for (float[] size : SIZES) {
            String config = (int) size[1] + "x" + (int) size[2] + " ";
            UiScale.setSetting(size[0]);
            UiScale.setSystemScale(1f);
            graphics.set((int) size[1], (int) size[2]);
            MainGameScreen screen = new MainGameScreen(application);
            try {
                screen.resize((int) size[1], (int) size[2]);
                screen.render(1 / 60f);
                float scale = UiScale.currentScale();
                if (scale != size[0]) {
                    findings.add(config + "UI scale " + scale + ", expected " + size[0]);
                }
                List<Actor> squad = open(screen, m -> m.openMenuEntry(GameScreenId.MAIN_SQUAD));
                check(findings, config + "squad", squad, scale, oldSize, oldWidth);
                List<Actor> detail = open(screen, m -> {
                    m.setSelectedPlayer(mine.getPlayers().get(0));
                    m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                });
                check(findings, config + "player detail", detail, scale, oldSize, oldWidth);
            } finally {
                screen.dispose();
            }
        }
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    private static void check(List<String> findings, String where, List<Actor> actors, float scale, float oldSize,
            float oldWidth) {
        List<StarRating> stars = new ArrayList<>();
        for (Actor a : actors) {
            if (a instanceof StarRating) {
                stars.add((StarRating) a);
            }
        }
        if (stars.size() < 2) {
            findings.add(where + ": " + stars.size() + " star ratings");
            return;
        }
        for (StarRating s : stars) {
            float w = s.getPrefWidth();
            float h = s.getPrefHeight();
            if (w != oldWidth || h != oldSize) {
                findings.add(where + ": stars " + w + "x" + h + ", the old layout was " + oldWidth + "x" + oldSize);
                return;
            }
            if ((h * scale) % ART != 0 || (h * scale / 2) % 1 != 0) {
                findings.add(where + ": a " + h + " px star at " + scale + "x is not a whole multiple of the "
                        + ART + " px art");
                return;
            }
        }
    }

    private List<Actor> open(MainGameScreen screen, Consumer<MainMenuManager> how) {
        how.accept(screen.menuManager);
        screen.render(1 / 60f);
        screen.render(1 / 60f);
        List<Actor> out = new ArrayList<>();
        collect(screen.stage().getRoot(), out);
        return out;
    }

    private static void collect(Actor a, List<Actor> out) {
        if (!a.isVisible()) {
            return;
        }
        out.add(a);
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, out);
            }
        }
    }
}
