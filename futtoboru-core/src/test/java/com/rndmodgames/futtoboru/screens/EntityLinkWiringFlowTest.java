package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.club.ClubFrontPage;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.ui.UiScale;

/**
 * LINK-04 (D54): on the real game screen (the pattern of {@link MatchHubFlowTest}, the v0.6.1 autumn save), the plain
 * names that were only text now open their page. The opposition eleven on the match preview are player links; a club's
 * latest-results opponent on its front page is a club link. Both at 1280x720, and both clickable.
 */
@Tag("slow")
class EntityLinkWiringFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    private static Futtoboru application;
    private static SaveGame game;
    private static GL20 previousGl;
    private static Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();
    private static boolean loadedVisUi;

    @BeforeAll
    static void setUp() throws IOException {
        application = new Futtoboru(1888L);
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();

        String text;
        try (InputStream raw = EntityLinkWiringFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
        if (loadedVisUi) {
            VisUI.dispose();
        }
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl;
        Gdx.graphics = previousGraphics;
    }

    /** the club's next match with both sides known, not played */
    private static Match nextMatch(Club club) {
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null) {
                return m;
            }
        }
        return null;
    }

    @Test
    void oppositionNamesOnThePreviewAreClickablePlayerLinks() {
        Match match = nextMatch(game.getCurrentClub());
        assertNotNull(match, "Preston have a match to come");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0));
        application.getSession().navigation().reset();

        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.showMatchPreview(match);
            frame(screen);

            List<EntityLink> links = linksNamed(screen.stage().getRoot(), MatchPreviewScreenTable.PREVIEW_MAN_OPP);
            assertFalse(links.isEmpty(), "the opposition eleven's names are entity links");
            for (EntityLink link : links) {
                assertTrue(clickable(link), "an opposition name link with no click listener: " + link.getText());
            }
        } finally {
            screen.dispose();
        }
    }

    @Test
    void aClubsResultOpponentIsAClickableClubLink() {
        Club preston = game.getCurrentClub();
        assertNotNull(preston, "Preston (the player's club) in the save");
        application.getSession().navigation().reset();

        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.setSelectedClubForDetail(preston);
            menu.setActiveMainScreen(GameScreenId.CLUB_DETAIL);
            frame(screen);

            List<EntityLink> links = linksNamed(screen.stage().getRoot(), ClubFrontPage.RESULT_OPPONENT_NAME);
            assertFalse(links.isEmpty(), "a latest-results opponent name is a club link (Preston have played by autumn)");
            assertTrue(clickable(links.get(0)), "the opponent link is clickable");
        } finally {
            screen.dispose();
        }
    }

    private static boolean clickable(Actor a) {
        for (EventListener l : a.getListeners()) {
            if (l instanceof ClickListener) {
                return true;
            }
        }
        return false;
    }

    private static List<EntityLink> linksNamed(Group root, String name) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        List<EntityLink> out = new ArrayList<>();
        for (Actor a : all) {
            if (a instanceof EntityLink && name.equals(a.getName())) {
                out.add((EntityLink) a);
            }
        }
        return out;
    }

    private static void collect(Group group, List<Actor> out) {
        for (Actor child : group.getChildren()) {
            out.add(child);
            if (child instanceof Group) {
                collect((Group) child, out);
            }
        }
    }

    private static void frame(MainGameScreen screen) {
        screen.render(1 / 60f);
    }
}
