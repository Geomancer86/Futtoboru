package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL-14, headless (a no-op GL and batch): the letter tray in the game's content panel at 1280x720 and 2560x1440 (UI
 * scale 1 and 2) with a search typed, a search with no hit, and the Filed view. Everything fits inside the panel and
 * every button listens; File away is disabled with its reason on a letter that wants an answer, files a plain letter
 * out of the tray, and Put back returns it.
 */
class InboxTrayLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Message asks;
    private Message plain;
    private Message ground;
    private Message filed;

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

    private Message letter(String title, String body, int day) {
        Message m = new Message();
        m.setId(world.game.getIdAllocator().nextId());
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setCategory(MessageCategory.SYSTEM);
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setMessageTime(LocalDateTime.of(1888, 9, day, 9, 0));
        world.game.getAllMessages().add(m);
        return m;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(1888, 9, 10, 12, 0));
        asks = ReplyMarks.mark(letter("A friendly at Halliwell", "Will your eleven play ours on Saturday week?", 8),
                LocalDate.of(1888, 9, 14));
        plain = letter("Subscriptions received", "Forty members have paid their subscriptions.", 7);
        ground = letter("The ground at Deepdale", "The pitch wants rolling before the season.", 6);
        filed = letter("An old circular", "Of no further use.", 2);
        filed.setIsRead(true);
        filed.setIsFiled(true);
    }

    private InboxScreenTable screen(Stage stage, float[] size) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        InboxScreenTable screen = new InboxScreenTable(application);
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        stage.addActor(root);
        settle(stage);
        return screen;
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
    }

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) {
            validate(stage.getRoot());
        }
    }

    @Test
    void theTrayWithASearchAndTheFiledViewFitAtBothSizes() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                InboxScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";

                // the tray: the search field over the list, the filed letter out of it, the Filed toggle with its count
                assertNotNull(screen.findActor("inbox-search"), where);
                assertNotNull(screen.findActor("inbox-filed"), where);
                assertEquals(List.of(asks, plain, ground), screen.shownLetters(), where);
                assertTrue(text(screen.findActor("inbox-filed")).contains("1"), where + ": the Filed count");
                assertFits(stage, screen, where + " tray");
                assertEveryButtonListens(screen, where);

                // a search typed: the list narrows as you type, the field keeps its text
                screen.setSearch("deepdale");
                settle(stage);
                assertEquals(List.of(ground), screen.shownLetters(), where);
                assertEquals("deepdale", ((VisTextField) screen.findActor("inbox-search")).getText());
                // QOL2-U3: the list title counts the shown letters (and their unread ones)
                assertTrue(text(screen).contains(InboxData.listTitle(screen.shownLetters())), where);
                assertFits(stage, screen, where + " search");
                screen.setSearch("sub paid");
                assertEquals(List.of(plain), screen.shownLetters(), where + ": subject and body words");

                // a search with no hit says so
                screen.setSearch("zeppelin");
                settle(stage);
                assertTrue(screen.shownLetters().isEmpty(), where);
                assertEquals(LanguageModLoader.format("inbox_search_none", "zeppelin"),
                        ((Label) screen.findActor("inbox-empty")).getText().toString(), where);
                assertFits(stage, screen, where + " no hit");
                screen.setSearch("");

                // the Filed view: the filed letter only, no Mark all read; a tab closes it
                press(screen.findActor("inbox-filed"));
                settle(stage);
                assertTrue(screen.isFiledView(), where);
                assertEquals(List.of(filed), screen.shownLetters(), where);
                assertTrue(text(screen).contains(LanguageModLoader.format("inbox_filed_title", 1)), where);
                assertFalse(text(screen).contains(LanguageModLoader.getValue("inbox_mark_all_read")), where);
                assertFits(stage, screen, where + " filed");
                assertEveryButtonListens(screen, where + " filed");
                screen.setSearch("circular");
                assertEquals(List.of(filed), screen.shownLetters(), where + ": the search works on the Filed view");
                screen.setSearch("deepdale");
                assertTrue(screen.shownLetters().isEmpty(), where);
                settle(stage);
                assertFits(stage, screen, where + " filed search");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void fileAwayIsBarredWhileAnAnswerIsWantedAndPutBackReturnsTheLetter() {
        Stage stage = stage();
        try {
            InboxScreenTable screen = screen(stage, SIZES[0]);

            // a letter wanting an answer: the button disabled, with the reason on hover, and a press does nothing
            screen.selectMessage(asks); // as "Continue" opens it: not read yet (a plain marked letter is answered once read)
            settle(stage);
            VisTextButton barred = screen.findActor("inbox-file-away");
            assertNotNull(barred);
            assertTrue(barred.isDisabled());
            assertTrue(hasTooltip(barred), "the reason as a tooltip");
            assertFalse(InboxData.canFile(world.game, asks, world.game.getGameDate().toLocalDate()));
            press(barred);
            assertFalse(InboxData.isFiled(asks));
            assertFits(stage, screen, "letter wanting an answer");

            // a plain letter: filed out of the tray, back to the list
            screen.openLetter(plain);
            settle(stage);
            VisTextButton file = screen.findActor("inbox-file-away");
            assertFalse(file.isDisabled());
            assertFalse(hasTooltip(file));
            press(file);
            settle(stage);
            assertTrue(InboxData.isFiled(plain));
            assertFalse(screen.isReading(), "back to the list");
            assertFalse(screen.shownLetters().contains(plain), "out of the tray");
            assertFits(stage, screen, "after filing");

            // in the Filed view it opens with Put back, which returns it to the tray
            screen.showFiled(true);
            assertTrue(screen.shownLetters().contains(plain));
            screen.openLetter(plain);
            settle(stage);
            assertNull(screen.findActor("inbox-file-away"));
            VisTextButton back = screen.findActor("inbox-unfile");
            assertNotNull(back);
            press(back);
            settle(stage);
            assertFalse(InboxData.isFiled(plain));
            assertFalse(screen.shownLetters().contains(plain), "gone from the Filed view");
            screen.showFiled(false);
            assertTrue(screen.shownLetters().contains(plain), "in the tray again");
        } finally {
            stage.dispose();
        }
    }

    /** what a click does: the button's change event (rows ignore programmatic toggles) */
    private static void press(Actor button) {
        button.fire(new ChangeListener.ChangeEvent());
    }

    private static boolean hasTooltip(Actor a) {
        for (EventListener l : a.getListeners()) {
            if (l.getClass().getName().contains("Tooltip")) {
                return true;
            }
        }
        return false;
    }

    // --------------------------------------------------------------------------------------------- checks

    private static void assertFits(Stage stage, InboxScreenTable screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[2] <= stage.getWidth() + EPS && panel[0] >= -EPS, where + ": the screen past the stage");
        assertTrue(panel[1] >= -EPS && panel[3] <= stage.getHeight() + EPS, where + ": the screen past the stage top");
        for (Actor a : collect(screen, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS,
                    where + ": " + describe(a) + " spans " + b[0] + ".." + b[2] + " outside " + panel[0] + ".." + panel[2]);
        }
        Actor search = screen.findActor("inbox-search");
        if (search != null && search.getStage() != null) {
            assertTrue(search.getWidth() > 0, where + ": the search field has a width");
        }
    }

    private static void assertEveryButtonListens(Group root, String where) {
        for (Button b : collect(root, Button.class)) {
            boolean listens = false;
            for (EventListener l : b.getListeners()) {
                listens |= l instanceof ChangeListener;
            }
            assertTrue(listens, where + ": a button with no listener: " + describe(b));
        }
    }

    private static String describe(Actor a) {
        if (a instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton) {
            return "button '" + ((com.badlogic.gdx.scenes.scene2d.ui.TextButton) a).getText() + "'";
        }
        if (a instanceof Label) {
            return "label '" + ((Label) a).getText() + "'";
        }
        return a.getClass().getSimpleName() + (a.getName() != null ? " " + a.getName() : "");
    }

    private static String text(Actor root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        return sb.toString();
    }

    private static <T> List<T> collect(Actor actor, Class<T> type) {
        List<T> out = new ArrayList<>();
        collect(actor, type, out);
        return out;
    }

    private static <T> void collect(Actor actor, Class<T> type, List<T> out) {
        if (type.isInstance(actor)) {
            out.add(type.cast(actor));
        }
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) {
                collect(child, type, out);
            }
        }
    }

    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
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
