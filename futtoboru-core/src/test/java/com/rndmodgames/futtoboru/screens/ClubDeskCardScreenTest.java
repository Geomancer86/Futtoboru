package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.club.ClubDetailScreenTable;
import com.rndmodgames.futtoboru.tables.club.RivalDeskCard;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * DEL-RIV (docs/design/INBOX_DELEGATION.md §10 item 9): headless on the v0.6.1 autumn save, at 1280x720 and
 * 2560x1440: a rival club's page carries the "Their desk" card (who answers its recruitment letters and friendlies, with
 * stars, and the "lately" line) and fits the window; the player's own club page links to the Desk instead of a copy.
 */
@Tag("slow")
class ClubDeskCardScreenTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    /** width, height */
    private static final int[][] SIZES = { { 1280, 720 }, { 2560, 1440 } };

    private static Futtoboru application;
    private static SaveGame game;
    private static RandomSource root;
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
        try (InputStream raw = ClubDeskCardScreenTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        root = application.random();
        StaffRoles.ensure(game, game.getGameDate(), root);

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
    void aRivalsPageShowsTheirDeskAndFitsAtBothSizes() {
        Club rival = rival();
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                ClubDetailScreenTable page = new ClubDetailScreenTable(application);
                page.setSize(stage.getWidth(), stage.getHeight());
                stage.addActor(page);
                page.updateDynamicComponents(rival);
                stage.act(0f);
                page.layout();
                Group card = (Group) deepFind(page, RivalDeskCard.NAME);
                assertNotNull(card, "the Their desk card");
                assertNotNull(deepFind(card, RivalDeskCard.ROW_NAME + "recruitment"), "who answers recruitment");
                assertNotNull(deepFind(card, RivalDeskCard.ROW_NAME + "friendly-invitation"), "and friendlies");
                Group recent = (Group) deepFind(card, RivalDeskCard.RECENT_NAME);
                assertNotNull(recent, "the lately lines");
                assertTrue(hasText(recent), "lately says something");
                assertNull(deepFind(card, RivalDeskCard.LINK_NAME), "no Desk link on a rival's page");
                assertTrue(card.getWidth() <= stage.getWidth() + 1, size[0] + "x" + size[1] + ": the card fits ("
                        + card.getWidth() + ")");
                assertTrue(page.getMinWidth() <= stage.getWidth() + 1, size[0] + "x" + size[1]
                        + ": the page fits the window (" + page.getMinWidth() + ")");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theOwnClubPageLinksToTheDeskAtBothSizes() {
        Club mine = game.getCurrentClub();
        for (int[] size : SIZES) {
            Stage stage = stageOf(size);
            try {
                ClubDetailScreenTable page = new ClubDetailScreenTable(application);
                page.setSize(stage.getWidth(), stage.getHeight());
                stage.addActor(page);
                page.updateDynamicComponents(mine);
                stage.act(0f);
                page.layout();
                Group card = (Group) deepFind(page, RivalDeskCard.NAME);
                assertNotNull(card);
                assertNotNull(deepFind(card, RivalDeskCard.LINK_NAME), "a link to the Desk");
                assertNull(deepFind(card, RivalDeskCard.ROW_NAME + "recruitment"), "not a copy of the Desk");
                assertTrue(page.getMinWidth() <= stage.getWidth() + 1, size[0] + "x" + size[1] + ": fits");
            } finally {
                stage.dispose();
            }
        }
    }

    private static Club rival() {
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c.getId() != null && !c.getId().equals(game.getCurrentClub().getId())
                    && StaffRoles.trainerOf(game, c) != null) {
                return c;
            }
        }
        throw new AssertionError("no rival with a trainer");
    }

    private static boolean hasText(Group g) {
        for (Actor a : g.getChildren()) {
            if (a instanceof Label l && l.getText().length() > 0 && !l.getText().toString().startsWith("club_desk")) {
                return true;
            }
        }
        return false;
    }

    private static Actor deepFind(Group g, String name) {
        if (g == null) {
            return null;
        }
        for (Actor a : g.getChildren()) {
            if (name.equals(a.getName())) {
                return a;
            }
            if (a instanceof Group) {
                Actor found = deepFind((Group) a, name);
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
