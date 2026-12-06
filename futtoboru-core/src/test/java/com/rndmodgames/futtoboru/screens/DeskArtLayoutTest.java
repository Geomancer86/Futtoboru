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
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.competitions.LeagueDetailScreenTable;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.gfx.ClubCrest;
import com.rndmodgames.futtoboru.ui.gfx.GroundVignette;
import com.rndmodgames.futtoboru.ui.gfx.PixelPicture;
import com.rndmodgames.futtoboru.ui.gfx.PortraitArt;

/**
 * DESK-ART, headless on the v0.6.1 save at 1280x720 (1x) and 2560x1440 (2x): the club pages show the club's crest and
 * the ground vignette, the league table a crest on every row, the player page his portrait; every picture is a whole
 * multiple of its art (so each art pixel covers whole screen pixels at both scales), lies inside the screen's width,
 * and the screens draw without error.
 */
@Tag("slow")
class DeskArtLayoutTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    /** setting, width, height */
    private static final float[][] SIZES = { { 1f, 1280, 720 }, { 2f, 2560, 1440 } };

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
        try (InputStream raw = DeskArtLayoutTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void deskPicturesArePixelExactAtOneAndTwoTimes() {
        Club mine = game.getCurrentClub();
        Club other = game.getAllClubs().stream().filter(c -> c != mine && c.getStadium() != null).findFirst()
                .orElse(mine);
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues.topOf(game, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL);
        assertNotNull(league, "the save has the Football League");
        int clubs = league.getLeagueClubs().size();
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
                float worldWidth = screen.stage().getViewport().getWorldWidth();
                if (scale != size[0]) {
                    findings.add(config + "UI scale " + scale + ", expected " + size[0]);
                }
                List<Actor> info = open(screen, m -> m.openMenuEntry(GameScreenId.CLUB_INFO));
                expect(findings, config + "club info", info, ClubCrest.CREST_NAME, 1, ClubCrest.W, ClubCrest.H,
                        "crest.header.scale", scale, worldWidth);
                expect(findings, config + "club info", info, GroundVignette.VIGNETTE_NAME, 1, GroundVignette.W,
                        GroundVignette.H, "vignette.scale", scale, worldWidth);

                List<Actor> detail = open(screen, m -> {
                    m.setSelectedClubForDetail(other);
                    m.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
                });
                expect(findings, config + "club detail", detail, ClubCrest.CREST_NAME, 1, ClubCrest.W, ClubCrest.H,
                        "crest.header.scale", scale, worldWidth);
                expect(findings, config + "club detail", detail, GroundVignette.VIGNETTE_NAME, 1, GroundVignette.W,
                        GroundVignette.H, "vignette.scale", scale, worldWidth);

                List<Actor> table = open(screen, m -> {
                    m.setSelectedLeague(league);
                    m.setActiveMainScreen(GameScreenId.LEAGUE_DETAIL);
                });
                expect(findings, config + "league table", table, LeagueDetailScreenTable.CREST_ROW_NAME, clubs,
                        ClubCrest.W, ClubCrest.H, "crest.row.scale", scale, worldWidth);

                List<Actor> player = open(screen, m -> {
                    m.setSelectedPlayer(mine.getPlayers().get(0));
                    m.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                });
                int portraitScale = (int) UiTheme.size("portrait.detail.scale");
                boolean portrait = false;
                for (Actor a : player) {
                    if (a instanceof Image && ((Image) a).getDrawable() != null
                            && a.getWidth() == PortraitArt.W * portraitScale
                            && a.getHeight() == PortraitArt.H * portraitScale) {
                        portrait = true;
                    }
                }
                if (!portrait) {
                    findings.add(config + "player page: no " + PortraitArt.W * portraitScale + "x"
                            + PortraitArt.H * portraitScale + " portrait");
                }
            } finally {
                screen.dispose();
            }
        }
        if (!findings.isEmpty()) {
            fail(findings.size() + " finding(s):\n  " + String.join("\n  ", findings));
        }
    }

    private static void expect(List<String> findings, String where, List<Actor> actors, String name, int count,
            int artW, int artH, String scaleToken, float uiScale, float worldWidth) {
        int artScale = (int) UiTheme.size(scaleToken);
        List<PixelPicture> found = new ArrayList<>();
        for (Actor a : actors) {
            if (a instanceof PixelPicture && name.equals(a.getName())) {
                found.add((PixelPicture) a);
            }
        }
        if (found.size() < count) {
            findings.add(where + ": " + found.size() + " " + name + ", expected " + count);
            return;
        }
        for (PixelPicture p : found) {
            if (p.artWidth != artW || p.artHeight != artH || p.getPrefWidth() != artW * artScale
                    || p.getPrefHeight() != artH * artScale) {
                findings.add(where + ": " + name + " " + p.getPrefWidth() + "x" + p.getPrefHeight() + ", expected "
                        + artW * artScale + "x" + artH * artScale);
                return;
            }
            if ((artScale * uiScale) % 1 != 0) {
                findings.add(where + ": " + name + " art pixel is " + artScale * uiScale + " screen pixels");
                return;
            }
            if (p.getWidth() < p.getPrefWidth() || p.getHeight() < p.getPrefHeight()) {
                findings.add(where + ": " + name + " squeezed to " + p.getWidth() + "x" + p.getHeight());
                return;
            }
            Vector2 at = p.localToStageCoordinates(new Vector2(0, 0));
            if (at.x < -0.5f || at.x + p.getPrefWidth() > worldWidth + 0.5f) {
                findings.add(where + ": " + name + " at x " + at.x + " runs off the " + worldWidth + " wide screen");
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
