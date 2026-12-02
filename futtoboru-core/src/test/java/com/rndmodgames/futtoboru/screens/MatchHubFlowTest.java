package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.morale.DressingRoomWord;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;
import com.rndmodgames.futtoboru.tables.match.preview.MatchHub;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MD-01a (D46): the match hub on the real game screen, headless, on the v0.6.1 save moved to the morning of Preston's
 * next match. The preview shows the four steps; the team sheet opens from step 2 with a "Back to the match" bar,
 * which returns to the hub, any number of times; Back (the mouse's Back button) does the same; the steps still coming
 * are disabled with a tooltip and open nothing; with nothing touched, Play match is one press away. MD-01d: step 4
 * opens the word card in place, and a word chosen there marks the step done.
 */
@Tag("slow")
class MatchHubFlowTest {

    private static final String SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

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
        try (InputStream raw = MatchHubFlowTest.class.getClassLoader().getResourceAsStream(SAVE)) {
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
    void hubToEachStepAndBack() {
        Match match = nextMatch(game.getCurrentClub());
        assertNotNull(match, "Preston have a match to come");
        game.setGameDate(match.getMatchDateTime().toLocalDate().atTime(8, 0)); // match day: the preview can play
        application.getSession().navigation().reset();

        MainGameScreen screen = new MainGameScreen(application);
        try {
            screen.resize(1280, 720);
            frame(screen);
            MainMenuManager menu = screen.menuManager;
            menu.openMenuEntry(GameScreenId.HOME);
            menu.showMatchPreview(match);
            frame(screen);
            assertHub(screen, "first showing");

            // nothing touched: Play match is one press away
            assertNotNull(buttonWithText(screen.stage().getRoot(), LanguageModLoader.getValue("preview_play_match")),
                    "Play match on the hub");

            // the steps still coming: disabled with a tooltip, a press opens nothing
            for (MatchHub.Step step : MatchHub.Step.values()) {
                if (!step.coming()) {
                    continue;
                }
                Button b = stepButton(screen, step);
                assertTrue(b.isDisabled(), step + " is disabled");
                assertTrue(hasTooltip(b), step + " says why");
                press(b);
                frame(screen);
                assertEquals(GameScreenId.MATCH_PREVIEW, current(), step + " opened nothing");
            }

            // step 2: the team sheet and back, any number of times, by the bar
            for (int round = 1; round <= 3; round++) {
                press(stepButton(screen, MatchHub.Step.TEAM_SHEET));
                frame(screen);
                assertEquals(GameScreenId.MAIN_SQUAD, current(), "round " + round + ": the team sheet");
                Actor bar = screen.stage().getRoot().findActor(MainMenuManager.BACK_TO_MATCH_NAME);
                assertNotNull(bar, "round " + round + ": the Back to the match bar");
                assertTrue(bar.isVisible());
                press((Button) bar);
                frame(screen);
                assertHub(screen, "round " + round + " after the bar");
            }

            // and by Back (the mouse's Back button and Esc call goBack)
            press(stepButton(screen, MatchHub.Step.TEAM_SHEET));
            frame(screen);
            assertEquals(GameScreenId.MAIN_SQUAD, current());
            assertTrue(menu.goBack());
            frame(screen);
            assertHub(screen, "after Back");
            assertTrue(menu.goBack(), "and Back again to Home");
            frame(screen);
            assertEquals(GameScreenId.HOME, current());
            assertNull(screen.stage().getRoot().findActor(MainMenuManager.BACK_TO_MATCH_NAME), "no bar on Home");
        } finally {
            screen.dispose();
        }
    }

    /**
     * MD-01d: step 4 opens the word card in place with the four words, each with its line, and the honest line; a
     * press chooses the word for this match, closes the card and marks the step done with the word named.
     */
    @Test
    void aWordToTheMen() {
        Club preston = game.getCurrentClub();
        Match match = nextMatch(preston);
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
            assertNull(DressingRoomWord.wordOf(match, preston));
            assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.getValue("hub_word_none")),
                    "nothing said yet");
            assertNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CARD_NAME));

            Button step = stepButton(screen, MatchHub.Step.WORD_TO_MEN);
            assertFalse(step.isDisabled(), "step 4 is live");
            press(step);
            frame(screen);
            assertEquals(GameScreenId.MATCH_PREVIEW, current(), "opens in place");
            assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CARD_NAME), "the card");
            assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.getValue("word_card_honest")),
                    "the honest line: spirits, not the play");
            for (String kind : DressingRoomWord.KINDS) {
                assertNotNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME + kind),
                        kind);
                assertNotNull(labelStartingWith(screen.stage().getRoot(),
                        LanguageModLoader.getValue(DressingRoomWord.effectKey(kind))), kind + " says what it does");
            }

            press(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME
                    + DressingRoomWord.STEADY));
            frame(screen);
            assertEquals(DressingRoomWord.STEADY, DressingRoomWord.wordOf(match, preston), "kept on the match");
            assertNull(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CARD_NAME), "card closed");
            assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.getValue("hub_state_done")),
                    "step 4 done");
            assertNotNull(labelWithText(screen.stage().getRoot(), LanguageModLoader.format("hub_word_said",
                    LanguageModLoader.getValue("word_name_steady"))), "the word named on the hub");
            assertNotNull(buttonWithText(screen.stage().getRoot(), LanguageModLoader.getValue("preview_play_match")),
                    "Play match still one press away");

            // opened again: the chosen word is marked, and another can be chosen
            press(stepButton(screen, MatchHub.Step.WORD_TO_MEN));
            frame(screen);
            VisTextButton steady = screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME
                    + DressingRoomWord.STEADY);
            assertTrue(steady.getText().toString().endsWith(LanguageModLoader.getValue("word_chosen")));
            press(screen.stage().getRoot().findActor(MatchPreviewScreenTable.WORD_CHOICE_NAME
                    + DressingRoomWord.NOTHING));
            frame(screen);
            assertEquals(DressingRoomWord.NOTHING, DressingRoomWord.wordOf(match, preston));
        } finally {
            match.setHomeWord(null);
            match.setAwayWord(null);
            screen.dispose();
        }
    }

    private static Actor labelWithText(Group root, String text) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        for (Actor a : all) {
            if (a instanceof VisLabel && a.isVisible() && text.equals(((VisLabel) a).getText().toString())) {
                return a;
            }
        }
        return null;
    }

    private static Actor labelStartingWith(Group root, String text) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        for (Actor a : all) {
            if (a instanceof VisLabel && a.isVisible() && ((VisLabel) a).getText().toString().startsWith(text)) {
                return a;
            }
        }
        return null;
    }

    private static void assertHub(MainGameScreen screen, String when) {
        assertEquals(GameScreenId.MATCH_PREVIEW, current(), when + ": the hub");
        for (MatchHub.Step step : MatchHub.Step.values()) {
            assertNotNull(stepButton(screen, step), when + ": step " + step);
        }
        assertNull(screen.stage().getRoot().findActor(MainMenuManager.BACK_TO_MATCH_NAME),
                when + ": no back bar on the hub itself");
    }

    private static GameScreenId current() {
        return application.getSession().navigation().current();
    }

    private static Button stepButton(MainGameScreen screen, MatchHub.Step step) {
        return screen.stage().getRoot().findActor(MatchPreviewScreenTable.HUB_STEP_NAME + step.name());
    }

    /** a press as the player makes it: a disabled button does nothing */
    private static void press(Button button) {
        assertNotNull(button);
        if (button.isDisabled()) {
            return;
        }
        ChangeEvent event = new ChangeEvent();
        button.fire(event);
    }

    private static boolean hasTooltip(Actor actor) {
        for (EventListener listener : actor.getListeners()) {
            if (listener.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    private static VisTextButton buttonWithText(Group root, String text) {
        List<Actor> all = new ArrayList<>();
        collect(root, all);
        for (Actor a : all) {
            if (a instanceof VisTextButton && a.isVisible() && text.equals(((VisTextButton) a).getText().toString())) {
                return (VisTextButton) a;
            }
        }
        return null;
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
