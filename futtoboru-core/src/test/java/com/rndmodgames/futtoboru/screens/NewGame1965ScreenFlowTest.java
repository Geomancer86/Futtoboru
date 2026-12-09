package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.era.SeasonLaws;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;

/**
 * START65-UNHIDE, headless (no window, no GL): New Game lists the 1965-66 England/Scotland start (and, since ARG65-09,
 * Argentina 1965: card, Boca, a career in m$n); its card carries the laws line in era words and fits at 1280x720
 * and 960x540; a click builds the 1965 world, the start step offers clubs of all six divisions (Liverpool among them), and the career built from the
 * screen's choices has the laws letter on its desk from day 1.
 */
@Tag("slow")
class NewGame1965ScreenFlowTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final String SEASON = "1965-66";
    private static final int[][] SIZES = { { 1280, 720 }, { 960, 540 } };
    private static final List<String> DIVISIONS = List.of("football-league-1965-66", "football-league-second-1965-66",
            "football-league-third-1965-66", "football-league-fourth-1965-66", "scottish-league-1965-66",
            "scottish-league-second-1965-66");

    private static boolean loadedVisUi;

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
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
        Gdx.gl = null;
        Gdx.gl20 = null;
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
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

    @Test
    void the1965CardStartsALiverpoolCareerWithTheLawsLetter() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            Set<String> listed = new HashSet<>();
            for (NewCareerBuilder.SeasonOption o : screen.seasonOptions()) {
                listed.add(o.season().getDataId());
            }
            assertTrue(listed.contains(SEASON), "New Game lists 1965-66: " + listed);
            assertTrue(listed.contains("1965"), "Argentina 1965 is listed since ARG65-09");

            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1];
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group row = screen.stage().getRoot().findActor("season:" + SEASON);
                assertNotNull(row, where + ": the 1965-66 row");
                row.fire(new ChangeListener.ChangeEvent());
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group card = screen.stage().getRoot().findActor("season-details"); // FIX-SEASON-YEARS
                Label laws = card.findActor("season-laws");
                assertNotNull(laws, where + ": the laws line");
                assertTrue(laws.getText().toString().startsWith("Laws of the day:"), where + ": " + laws.getText());
                assertTrue(laws.getPrefHeight() <= laws.getHeight() + EPS, where + ": the laws line is not clipped");
                Label league = card.findActor("season-league");
                assertNotNull(league, where + ": the League line");
                assertTrue(league.getText().toString().contains("6"), where + ": six divisions: " + league.getText());
            }

            Group card = screen.stage().getRoot().findActor("season:" + SEASON);
            card.fire(new ChangeListener.ChangeEvent());
            screen.finishLoading(); // FIX-LOADING: the rebuild runs behind an overlay
            assertEquals(SEASON, screen.choices().season().getDataId());
            assertEquals(SEASON, DatabaseLoader.getInstance().getStartSeason(), "the 1965 world is built");
            assertEquals("england", screen.choices().startingCountry().getDataId(), "starts in England");
            Set<String> ticked = new HashSet<>();
            for (Country c : screen.choices().countries()) {
                ticked.add(c.getDataId());
            }
            assertTrue(ticked.contains("england") && ticked.contains("scotland"), "both countries ticked: " + ticked);

            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1] + " start step";
                screen.buildStepNow(NewCareerScreen.START, false);
                fits(screen.stage(), size, where);
                assertNotNull(screen.stage().getRoot().findActor("club:liverpool"), where + ": Liverpool can be picked");
                assertNotNull(screen.stage().getRoot().findActor("club:doncaster-rovers"), where + ": a Fourth Division club");
            }
            Group liverpool = screen.stage().getRoot().findActor("club:liverpool");
            liverpool.fire(new ChangeListener.ChangeEvent());
            assertEquals("liverpool", screen.choices().club().getDataId());

            Person manager = new Person();
            manager.setName("Test");
            manager.setLastname("Manager");
            manager.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
            manager.setCountry(DatabaseLoader.getInstance().getCountryByDataId("england"));
            screen.choices().manager(manager);
            SaveGame game = new NewCareerBuilder(application).start(screen.choices());
            assertNotNull(game, "the career is built");
            assertEquals("liverpool", game.getCurrentClub().getDataId());
            assertEquals(1965, game.getGameDate().getYear(), "the career opens in 1965");

            Set<String> divisions = new HashSet<>();
            for (Competition c : game.getAllLeagues()) {
                for (CompetitionEdition e : c.getEditions()) {
                    if (e.getDataId() != null && DIVISIONS.contains(e.getDataId())
                            && !e.getParticipantClubsIds().isEmpty()) {
                        divisions.add(e.getDataId());
                    }
                }
            }
            assertEquals(new HashSet<>(DIVISIONS), divisions, "all six divisions are in the career");

            boolean lawsLetter = false;
            for (Message m : game.getAllMessages()) {
                if (m != null && SeasonLaws.MESSAGE_TYPE.equals(m.getMessageType())) {
                    lawsLetter = true;
                }
            }
            assertTrue(lawsLetter, "the Laws of 1965-66 letter is on the desk on day 1");
            Club mine = game.getCurrentClub();
            // FIX-START-HOLIDAY: the world plays the close season before the desk day, so a club may lose or sign a man in it
            assertTrue(mine.getPlayers() != null && mine.getPlayers().size() >= 18, "Liverpool has its squad");
        } finally {
            screen.dispose();
        }
    }

    /**
     * ARG65-09: the Argentine 1965 card is listed, fits, words its books in m$n and its laws line in the AFA's rules; a
     * click builds the Argentine world, the start step offers Boca Juniors, and the career keeps its books in m$n.
     */
    @Test
    void theArgentine1965CardStartsABocaCareerInPesos() {
        application.prepareNewGame();
        NewCareerScreen screen = new NewCareerScreen(application, stage());
        try {
            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1];
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group row = screen.stage().getRoot().findActor("season:1965");
                assertNotNull(row, where + ": the Argentina 1965 row");
                row.fire(new ChangeListener.ChangeEvent());
                screen.buildStepNow(NewCareerScreen.SEASON, false);
                fits(screen.stage(), size, where);
                Group card = screen.stage().getRoot().findActor("season-details"); // FIX-SEASON-YEARS
                Label about = card.findActor("season-description");
                assertNotNull(about, where + ": the card's description");
                assertTrue(about.getText().toString().contains("m$n"), where + ": the books line: " + about.getText());
                Label laws = card.findActor("season-laws");
                assertNotNull(laws, where + ": the AFA's laws line (the 1959 injured-keeper substitute)");
                assertTrue(laws.getPrefHeight() <= laws.getHeight() + EPS, where + ": the laws line is not clipped");
            }

            Group card = screen.stage().getRoot().findActor("season:1965");
            card.fire(new ChangeListener.ChangeEvent());
            screen.finishLoading(); // FIX-LOADING: the rebuild runs behind an overlay
            assertEquals("1965", screen.choices().season().getDataId());
            assertEquals("1965", DatabaseLoader.getInstance().getStartSeason(), "the Argentine 1965 world is built");
            assertEquals("argentina", screen.choices().startingCountry().getDataId(), "starts in Argentina");

            for (int[] size : SIZES) {
                String where = size[0] + "x" + size[1] + " start step";
                screen.buildStepNow(NewCareerScreen.START, false);
                fits(screen.stage(), size, where);
                assertNotNull(screen.stage().getRoot().findActor("club:boca-juniors"), where + ": Boca Juniors can be picked");
            }
            Group boca = screen.stage().getRoot().findActor("club:boca-juniors");
            boca.fire(new ChangeListener.ChangeEvent());
            assertEquals("boca-juniors", screen.choices().club().getDataId());

            Person manager = new Person();
            manager.setName("Test");
            manager.setLastname("Manager");
            manager.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
            manager.setCountry(DatabaseLoader.getInstance().getCountryByDataId("argentina"));
            screen.choices().manager(manager);
            SaveGame game = new NewCareerBuilder(application).start(screen.choices());
            assertNotNull(game, "the career is built");
            Club mine = game.getCurrentClub();
            assertEquals("boca-juniors", mine.getDataId());
            assertEquals(1965, game.getGameDate().getYear(), "the career opens in 1965");
            assertEquals("ars-mn", mine.getBookCurrency(), "the books are kept in m$n");
            String books = com.rndmodgames.futtoboru.engine.finances.BookMoney.text(mine, mine.getClubBalance());
            assertTrue(books.contains("m$n"), "the balance reads in m$n: " + books);
            assertTrue(mine.getPlayers() != null && mine.getPlayers().size() >= 20, "Boca has its squad");
        } finally {
            screen.dispose();
        }
    }

    /** lays the stage out at this size: nothing scrolls sideways and every card lies inside the step column */
    private static void fits(Stage stage, int[] size, String where) {
        stage.getViewport().update(size[0], size[1], true);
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
        Actor scroll = stage.getRoot().findActor("step-scroll");
        assertNotNull(scroll, where);
        // ARG67-09: a grouped start step has one grid per league ("card-grid:<league>"), the flat one is "card-grid"
        List<Group> grids = new ArrayList<>();
        grids(stage.getRoot(), grids);
        assertFalse(grids.isEmpty(), where);
        float columnLeft = left(scroll);
        float columnRight = columnLeft + scroll.getWidth();
        for (Group grid : grids) {
            for (Actor card : grid.getChildren()) {
                float cardLeft = left(card);
                assertTrue(card.getWidth() > 0f, where + ": card without width");
                assertTrue(cardLeft >= columnLeft - EPS && cardLeft + card.getWidth() <= columnRight + EPS,
                        where + ": card outside the step column");
            }
        }
    }

    private static void grids(Actor actor, List<Group> out) {
        if (actor instanceof Group) {
            if (actor.getName() != null && (actor.getName().equals("card-grid") || actor.getName().startsWith("card-grid:"))) {
                out.add((Group) actor);
            }
            for (Actor child : ((Group) actor).getChildren()) {
                grids(child, out);
            }
        }
    }

    private static float left(Actor actor) {
        return actor.localToStageCoordinates(new Vector2(0, 0)).x;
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
}
