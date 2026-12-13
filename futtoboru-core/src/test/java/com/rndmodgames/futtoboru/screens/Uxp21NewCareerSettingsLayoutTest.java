package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.club.StartClubWords;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.newgame.StartDate;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-21, headless (no window, no GL): New career for each start the data offers (1888-89 England, 1965 England, 1965
 * and 1967 Argentina) and Settings, at 1920x1080, 2560x1440, 3840x2160 and the 1280x720 smoke. Each start's card has
 * its two-line pitch, each club card its standing / ground / money words and what the board expects, the summary the
 * why line of "Start the career", 1965 careers open at the opening Saturday by default, and no raw key shows.
 */
@Tag("slow")
class Uxp21NewCareerSettingsLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final int[][] SIZES = { { 1920, 1080 }, { 2560, 1440 }, { 3840, 2160 }, { 1280, 720 } };
    private static final String[] STARTS = { "1888-89", "1965-66", "1965", "1967" };

    private static boolean loadedVisUi;
    private static com.badlogic.gdx.Graphics previousGraphics;
    private static final HeadlessGl.SizedGraphics graphics = new HeadlessGl.SizedGraphics();

    @BeforeAll
    static void noOpGl() {
        GL20 gl = HeadlessGl.fineGl(); Object unused = Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        previousGraphics = Gdx.graphics;
        Gdx.graphics = graphics;
        graphics.set(1920, 1080);
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        UiScale.setSetting(UiScale.AUTO);
        UiScale.setSystemScale(1f);
        Gdx.gl = null;
        Gdx.gl20 = null;
        Gdx.graphics = previousGraphics;
    }

    private static Object defaultOf(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        if (type == double.class) {
            return 0d;
        }
        if (type == String.class) {
            return "";
        }
        return null;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static int indexOf(NewCareerScreen screen, String seasonId) {
        List<com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder.SeasonOption> options = screen.seasonOptions();
        for (int i = 0; i < options.size(); i++) {
            if (seasonId.equals(options.get(i).season().getDataId())) {
                return i;
            }
        }
        return -1;
    }

    @Test
    void everyStartHasItsPitchClubWordsAndWhyLine() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (String id : STARTS) {
                int at = indexOf(screen, id);
                assertTrue(at >= 0, id + " is offered");
                screen.pickSeasonAt(at);
                if (id.startsWith("1965")) {
                    assertEquals(StartDate.OPENING, screen.startOptions().get(0), id + ": the opening Saturday first (D82)");
                }
                for (int[] size : SIZES) {
                    String where = id + " " + size[0] + "x" + size[1];
                    screen.stage().getViewport().update(size[0], size[1], true);

                    screen.buildStepNow(NewCareerScreen.SEASON, false);
                    fits(screen.stage(), where + " season step");
                    Actor row = screen.stage().getRoot().findActor("season:" + id);
                    assertNotNull(row, where + ": the start's row");
                    Label pitch = ((Group) row).findActor("season-pitch");
                    assertNotNull(pitch, where + ": its pitch");
                    String pitchText = pitch.getText().toString();
                    assertTrue(pitchText.contains("\n"), where + ": two lines: " + pitchText);
                    assertFalse(pitchText.contains("uxp21_"), where + ": a raw key");
                    if (size[0] == 1920) {
                        assertUse(screen.stage(), 80, where + " season step");
                    }

                    screen.buildStepNow(NewCareerScreen.START, false);
                    fits(screen.stage(), where + " start step");
                    Actor club = firstClub(screen.stage().getRoot());
                    assertNotNull(club, where + ": a club to pick");
                    Label words = ((Group) club).findActor("club-words");
                    assertNotNull(words, where + ": the club's words");
                    String line = words.getText().toString();
                    assertTrue(line.contains("Standing") && line.contains("Ground") && line.contains("Money"), line);
                    assertTrue(line.contains("expects"), where + ": what the board expects: " + line);
                    assertFalse(line.contains("uxp21_"), where + ": a raw key");
                    club.fire(new ChangeListener.ChangeEvent());
                    assertNotNull(screen.choices().club(), where + ": picked");

                    Person manager = new Person();
                    manager.setName("Test");
                    manager.setLastname("Manager");
                    manager.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
                    manager.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
                    screen.choices().manager(manager);
                    screen.buildStepNow(NewCareerScreen.START, false);
                    fits(screen.stage(), where + " start step with a club");
                    Label why = screen.stage().getRoot().findActor("uxp21-start-why");
                    assertNotNull(why, where + ": the why line of the start");
                    String whyText = why.getText().toString();
                    assertTrue(whyText.contains(screen.choices().club().getName()), where + ": " + whyText);
                    assertTrue(whyText.contains("expects"), where + ": " + whyText);
                    assertFalse(whyText.contains("uxp21_"), where + ": a raw key");
                    TextButton primary = button(screen.stage().getRoot(),
                            LanguageModLoader.getValue("uxp21_start_career"));
                    assertNotNull(primary, where + ": the primary button, Start the career");
                    assertFalse(primary.isDisabled(), where);
                    assertFalse(text(screen.stage().getRoot()).contains("uxp21_"), where + ": a raw key on the page");
                    screen.choices().manager(null);
                    screen.choices().club(null);
                }
            }
        } finally {
            screen.dispose();
        }
    }

    @Test
    void clubWordsJudgeAgainstTheOtherClubsAndNeverShowNumbers() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.pickSeasonAt(indexOf(screen, "1888-89"));
            List<com.rndmodgames.futtoboru.data.Club> clubs = new ArrayList<>(
                    new com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder(application)
                            .clubsFor(screen.choices()));
            assertTrue(clubs.size() > 3);
            for (com.rndmodgames.futtoboru.data.Club club : clubs) {
                StartClubWords.Card card = StartClubWords.of(club, clubs);
                for (int band : new int[] { card.standing(), card.ground(), card.money(), card.expects() }) {
                    assertTrue(band >= 1 && band <= 5, club.getName() + " band " + band);
                }
                assertFalse(card.line().matches(".*\\d{3,}.*"), "no exact figure: " + card.line());
            }
        } finally {
            screen.dispose();
        }
    }

    /** FIX-ARG67R-C (ARG67R-08): the 1967 Argentine cards differ by ground and money, and say who is a Regional entrant */
    @Test
    void argentine1967CardsDifferAndSayWhoIsARegionalEntrant() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            screen.pickSeasonAt(indexOf(screen, "1967"));
            List<com.rndmodgames.futtoboru.data.Club> clubs = new ArrayList<>(
                    new com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder(application).clubsFor(screen.choices()));
            java.util.Set<String> grounds = new java.util.HashSet<>();
            java.util.Set<String> money = new java.util.HashSet<>();
            java.util.Set<String> standings = new java.util.HashSet<>();
            for (com.rndmodgames.futtoboru.data.Club c : clubs) {
                StartClubWords.Card card = StartClubWords.of(c, clubs);
                grounds.add("" + card.ground());
                money.add("" + card.money());
                standings.add("" + card.standing());
            }
            assertTrue(grounds.size() >= 4, "grounds read differently: " + grounds);
            assertTrue(money.size() >= 3, "money reads differently: " + money);
            assertTrue(standings.size() >= 3, "standing reads differently: " + standings);
            var builder = new com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder(application);
            String racing = null;
            String talleres = null;
            for (com.rndmodgames.futtoboru.data.Club c : clubs) {
                if ("racing-cordoba-1965".equals(c.getDataId())) {
                    racing = builder.entrantLine(c, 1967);
                } else if ("talleres-cordoba".equals(c.getDataId())) {
                    talleres = builder.entrantLine(c, 1967);
                } else if ("club-atletico-tigre".equals(c.getDataId())) {
                    assertEquals(null, builder.entrantLine(c, 1967), "a metropolitan club has another road");
                }
            }
            assertNotNull(racing);
            assertTrue(racing.contains("entrant"), racing);
            assertNotNull(talleres);
            assertTrue(talleres.contains("Racing") && talleres.contains("Instituto") && talleres.contains("is not among"),
                    talleres);
            screen.choices().startingCountry(clubs.get(0).getCountry());
            screen.buildStepNow(NewCareerScreen.START, false);
            Actor card = screen.stage().getRoot().findActor("club:talleres-cordoba");
            assertNotNull(card, "Talleres' card");
            Label entrant = ((Group) card).findActor("club-entrant");
            assertNotNull(entrant, "the card says whether the club is an entrant");
            assertTrue(entrant.getText().toString().contains("is not among"), entrant.getText().toString());
            fits(screen.stage(), "1967 start step with entrant lines");
        } finally {
            screen.dispose();
        }
    }

    @Test
    void settingsGroupsTellTheScaleWhy() {
        for (int[] size : SIZES) {
            UiScale.setSetting(UiScale.AUTO);
            UiScale.setSystemScale(size[0] >= 3840 ? 2f : 1f);
            graphics.set(size[0], size[1]);
            SettingsScreen settings = new SettingsScreen(application, Futtoboru.GAME_SCREEN);
            try {
                String where = "settings " + size[0] + "x" + size[1];
                settings.resize(size[0], size[1]);
                settings.showTabNow(settings.tabIndex(SettingsScreen.TAB_DISPLAY));
                settings.resize(size[0], size[1]);
                settings.render(1 / 60f);
                String page = text(settings.stage().getRoot());
                String autoWhy = LanguageModLoader.format("uxp21_scale_why",
                        UiScale.formatPercent(UiScale.currentAutoScale()));
                assertTrue(page.contains(autoWhy), where + ": the scale's why line\n" + page);
                assertFalse(page.contains("uxp21_"), where + ": a raw key");
                assertTrue(page.contains(LanguageModLoader.getValue("ui_scale")), where);
            } finally {
                settings.dispose();
                UiScale.setSystemScale(1f);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static void assertUse(Stage stage, int minPercent, String where) {
        Actor scroll = stage.getRoot().findActor("step-scroll");
        float top = stage.getHeight();
        int use = ScreenUsageTest.usePercent(stage.getRoot(), stage.getWidth(), top, null);
        assertTrue(use >= minPercent, where + ": uses " + use + "% of the width, want " + minPercent + " (" + scroll + ")");
    }

    private static void fits(Stage stage, String where) {
        for (int i = 0; i < 6; i++) {
            validate(stage.getRoot());
        }
        ScrollPane overflow = null;
        for (Actor child : stage.getRoot().getChildren()) {
            if (child instanceof ScrollPane) {
                overflow = (ScrollPane) child;
            }
        }
        assertNotNull(overflow, where);
        assertEquals(0f, overflow.getMaxX(), EPS, where + ": the screen scrolls sideways");
        Group root = (Group) overflow.getActor();
        assertTrue(root.getWidth() <= stage.getWidth() + EPS, where + ": root " + root.getWidth());
        Actor summary = root.findActor("summary");
        assertNotNull(summary, where);
        assertTrue(summary.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0)).x + summary.getWidth()
                <= stage.getWidth() + EPS, where + ": Your career is cut off");
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                validate(child);
            }
        }
    }

    private static Actor firstClub(Actor actor) {
        if (actor.getName() != null && actor.getName().startsWith("club:")) {
            return actor;
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                Actor found = firstClub(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static TextButton button(Actor actor, String label) {
        if (actor instanceof TextButton b && b.getText().toString().equals(label)) {
            return b;
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                TextButton found = button(child, label);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    static String text(Actor actor) {
        StringBuilder out = new StringBuilder();
        text(actor, out);
        return out.toString();
    }

    private static void text(Actor actor, StringBuilder out) {
        if (actor instanceof Label label) {
            out.append(label.getText()).append('\n');
        } else if (actor instanceof TextButton button) {
            out.append(button.getText()).append('\n');
        }
        if (actor instanceof Group group) {
            for (Actor child : group.getChildren()) {
                text(child, out);
            }
        }
    }
}
