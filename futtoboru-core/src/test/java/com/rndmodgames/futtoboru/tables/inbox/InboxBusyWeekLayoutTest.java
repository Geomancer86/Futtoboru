package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.InboxBudget;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NP-03, headless (a no-op GL and batch): a busy week at 1280x720 and 2560x1440 (UI scale 1 and 2). Twelve notices and
 * a letter wanting an answer arrive; after the day's budget the tray shows the letter, the first notices up to the cap
 * and one "Also this week" digest; the digest opens and names every folded notice; the Filed view holds them. Everything
 * fits inside the panel and every button listens.
 */
class InboxBusyWeekLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    /** A Wednesday. */
    private static final LocalDate TODAY = LocalDate.of(1888, 10, 17);

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Message asks;
    private final List<Message> notices = new ArrayList<>();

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

    @BeforeEach
    void busyWeek() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(TODAY.atTime(12, 0));
        notices.clear();
        for (int i = 0; i < 12; i++) {
            Message m = new Message();
            m.setId(world.game.getIdAllocator().nextId());
            m.setTitle("Circular number " + (i + 1));
            m.setPlainTextMessage("The Association gives notice of a minor matter.");
            m.setCategory(MessageCategory.AUTHORITY);
            m.setMessageType("AUTHORITY_ANNOUNCEMENT");
            m.setIsRead(false);
            m.setIsDeleted(false);
            m.setMessageTime(LocalDateTime.of(1888, 10, 15 + i / 4, 8 + i % 4, 0));
            world.game.getAllMessages().add(m);
            notices.add(m);
        }
        asks = new Message();
        asks.setId(world.game.getIdAllocator().nextId());
        asks.setTitle("A friendly at Halliwell");
        asks.setPlainTextMessage("Will your eleven play ours on Saturday week?");
        asks.setCategory(MessageCategory.SYSTEM);
        asks.setIsRead(false);
        asks.setIsDeleted(false);
        asks.setMessageTime(LocalDateTime.of(1888, 10, 17, 10, 0));
        ReplyMarks.mark(asks, TODAY.plusDays(4));
        world.game.getAllMessages().add(asks);
        InboxBudget.daily(world.game, TODAY);
    }

    @Test
    void aBusyWeekShowsTheFewThatMatterAndOneDigestAtBothSizes() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                InboxScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";

                List<Message> shown = screen.shownLetters();
                assertEquals(InboxBudget.WEEKLY_CAP + 2, shown.size(), where + ": the letter, the cap, the digest");
                assertTrue(shown.contains(asks), where + ": the letter wanting an answer is in the tray");
                Message digest = null;
                for (Message m : shown) {
                    if (InboxBudget.MSG_DIGEST.equals(m.getMessageType())) {
                        digest = m;
                    }
                }
                assertNotNull(digest, where + ": one digest");
                for (Message n : notices.subList(0, InboxBudget.WEEKLY_CAP)) {
                    assertTrue(shown.contains(n), where + ": the first to arrive keep their place: " + n.getTitle());
                }
                assertTrue(text(screen).contains(LanguageModLoader.getValue("inbox_digest_title")), where);
                assertFits(stage, screen, where + " tray");
                assertEveryButtonListens(screen, where);

                // the digest opens and names every folded notice
                screen.openLetter(digest);
                settle(stage);
                String reading = text(screen);
                for (Message n : notices.subList(InboxBudget.WEEKLY_CAP, notices.size())) {
                    assertTrue(reading.contains(n.getTitle()), where + ": the digest names " + n.getTitle());
                }
                assertFits(stage, screen, where + " digest");
                assertEveryButtonListens(screen, where + " digest");
                screen.showList();
                settle(stage);

                // the folded notices sit in the Filed view, none dropped
                screen.showFiled(true);
                settle(stage);
                assertEquals(notices.size() - InboxBudget.WEEKLY_CAP, screen.shownLetters().size(), where);
                assertFalse(screen.shownLetters().contains(asks), where);
                assertFits(stage, screen, where + " filed");
                screen.showFiled(false);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theLetterActionButtonIsAClickNotARawTouch() {
        Message linking = new Message();
        linking.setId(world.game.getIdAllocator().nextId());
        linking.setTitle("The fixtures are out");
        linking.setPlainTextMessage("The League secretary sends the fixtures.");
        linking.setCategory(MessageCategory.SYSTEM);
        linking.setIsRead(false);
        linking.setIsDeleted(false);
        linking.setMessageTime(LocalDateTime.of(1888, 10, 17, 11, 0));
        linking.setActionScreen(com.rndmodgames.futtoboru.menu.GameScreenId.SCHEDULE);
        world.game.getAllMessages().add(linking);
        Stage stage = stage();
        try {
            InboxScreenTable screen = screen(stage, SIZES[0]);
            List<Message> opened = new ArrayList<>();
            screen.setActionHandler(opened::add);
            screen.openLetter(linking);
            settle(stage);
            Button action = screen.findActor("inbox-action");
            assertNotNull(action, "a linking letter has its action button");
            boolean change = false;
            for (EventListener l : action.getListeners()) {
                change |= l instanceof ChangeListener;
            }
            assertTrue(change, "the action button listens for a click (ChangeListener)");
            press(action);
            assertEquals(List.of(linking), opened, "the click opens the linked screen");

            // a disabled button does nothing when touched (a raw touch listener would still fire)
            action.setDisabled(true);
            Vector2 c = action.localToStageCoordinates(new Vector2(action.getWidth() / 2, action.getHeight() / 2));
            Vector2 sc = stage.stageToScreenCoordinates(c);
            stage.touchDown((int) sc.x, (int) sc.y, 0, 0);
            stage.touchUp((int) sc.x, (int) sc.y, 0, 0);
            assertEquals(1, opened.size(), "disabled: no action");
            action.setDisabled(false);
            stage.touchDown((int) sc.x, (int) sc.y, 0, 0);
            stage.touchUp((int) sc.x, (int) sc.y, 0, 0);
            assertEquals(2, opened.size(), "a real touch on the enabled button goes through the click");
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
