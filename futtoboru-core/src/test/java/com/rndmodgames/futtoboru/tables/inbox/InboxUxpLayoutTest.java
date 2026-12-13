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
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-01, headless (a no-op GL and batch): the Inbox pass at 1280x720 and 960x540 with the game date in 1965 and in 1888.
 * A letter that asks something lists first with a "Reply wanted" tag and opens with the answers one press away; a digest
 * opens with its "open" button above the letter; the kind filter narrows the list and says so when nothing is left; the
 * empty tabs say what to do; a very long letter scrolls and nothing clips.
 */
class InboxUxpLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720 }, { 960, 540 } };
    private static final int[] YEARS = { 1965, 1888 };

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

    private EngineTestWorld world;

    private Message letter(int year, String title, String body, int day, MessageCategory category, boolean read) {
        Message m = new Message();
        m.setId(world.game.getIdAllocator().nextId());
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setCategory(category);
        m.setIsRead(read);
        m.setIsDeleted(false);
        m.setMessageTime(LocalDateTime.of(year, 9, day, 9, 0));
        world.game.getAllMessages().add(m);
        return m;
    }

    private void career(int year) {
        application.setSeed(year);
        world = new EngineTestWorld(application, 2);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(LocalDateTime.of(year, 9, 10, 12, 0));
    }

    private InboxScreenTable screen(Stage stage, float[] size) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f);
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
    void anAskingLetterListsFirstTheKindFilterNarrowsAndEmptyStatesSayWhatToDo() {
        for (int year : YEARS) {
            for (float[] size : SIZES) {
                career(year);
                String where = year + " at " + (int) size[0] + "x" + (int) size[1];
                Message news = letter(year, "Draw made", "The draw is made.", 9, MessageCategory.LEAGUE, false);
                Message plain = letter(year, "Subscriptions", "Forty members have paid.", 8, MessageCategory.SYSTEM, false);
                Message asks = ReplyMarks.mark(letter(year, "A friendly offered", "Will you play us?", 3,
                        MessageCategory.SYSTEM, false), LocalDate.of(year, 9, 14));
                Message wire = letter(year, "Result wire", "Won two goals to one.", 7, MessageCategory.MATCH, true);
                Stage stage = stage();
                try {
                    InboxScreenTable screen = screen(stage, size);
                    // the asking letter is first although it is read and the oldest
                    assertEquals(asks, screen.shownLetters().get(0), where + ": the asking letter first");
                    assertTrue(text(screen).contains(LanguageModLoader.getValue("inbox_row_answer")), where + ": its tag");
                    assertFits(stage, screen, where + " list");
                    // the kind filter
                    assertNotNull(screen.findActor("inbox-kind"), where);
                    screen.setKind(InboxData.Kind.TELEGRAM);
                    settle(stage);
                    assertEquals(List.of(wire), screen.shownLetters(), where);
                    screen.setKind(InboxData.Kind.NEWSPAPER);
                    settle(stage);
                    assertTrue(screen.shownLetters().isEmpty(), where);
                    assertEquals(LanguageModLoader.getValue("inbox_kind_none"),
                            ((Label) screen.findActor("inbox-empty")).getText().toString(), where);
                    assertFits(stage, screen, where + " no kind");
                    screen.setKind(null);
                    assertEquals(4, screen.shownLetters().size(), where);
                    assertTrue(screen.shownLetters().contains(news) && screen.shownLetters().contains(plain), where);
                    // every message filed: the empty tray says what to do
                    for (Message m : new ArrayList<>(screen.shownLetters())) {
                        m.setIsDeleted(true);
                    }
                    screen.showFiled(true);
                    screen.showFiled(false);
                    settle(stage);
                    assertEquals(LanguageModLoader.getValue("inbox_empty_tray"),
                            ((Label) screen.findActor("inbox-empty")).getText().toString(), where);
                    assertFits(stage, screen, where + " empty");
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    @Test
    void anAskingLetterOpensWithItsAnswersOneJumpAwayAndALongLetterScrolls() {
        for (int year : YEARS) {
            for (float[] size : SIZES) {
                career(year);
                String where = year + " at " + (int) size[0] + "x" + (int) size[1];
                StringBuilder body = new StringBuilder();
                for (int i = 0; i < 60; i++) {
                    body.append("Line ").append(i).append(" of a long letter that goes on about the ground, the gate and the ")
                            .append("subscriptions of the members, and wants a plain answer in the end. ");
                }
                Message asks = letter(year, "A friendly offered", body.toString(), 8, MessageCategory.SYSTEM, false);
                asks.setMessageType(FriendlyArranger.MESSAGE_INVITATION);
                asks.setActionData(1L);
                ReplyMarks.mark(asks, LocalDate.of(year, 9, 14));
                Message digest = letter(year, "The draw", "The draw is made.", 9, MessageCategory.LEAGUE, false);
                digest.setActionScreen(GameScreenId.COMPETITIONS);
                digest.setMessageType("LEAGUE_DRAW");
                Stage stage = stage();
                try {
                    InboxScreenTable screen = screen(stage, size);
                    screen.openLetter(asks);
                    settle(stage);
                    assertNotNull(screen.findActor("inbox-jump"), where + ": the jump to the answers");
                    assertTrue(text(screen).contains(LanguageModLoader.getValue("inbox_answer_wanted")), where);
                    assertNotNull(screen.findActor("inbox-file-away"), where);
                    assertFits(stage, screen, where + " long letter");
                    VisScrollPane pane = firstScroll(screen, "letter");
                    assertTrue(pane != null && pane.getMaxY() > 0, where + ": the long letter scrolls");
                    Actor jump = screen.findActor("inbox-jump");
                    jump.fire(new ChangeListener.ChangeEvent());
                    settle(stage);
                    assertTrue(pane.getScrollY() > 0, where + ": the jump scrolled to the answers");
                    assertFits(stage, screen, where + " after the jump");

                    // a digest: its "open" button is above the letter, one primary action
                    screen.showList();
                    screen.openLetter(digest);
                    settle(stage);
                    Actor action = screen.findActor("inbox-action");
                    assertNotNull(action, where + ": the open button");
                    assertEquals(null, screen.findActor("inbox-jump"), where);
                    Label bodyLabel = null;
                    for (Label l : collect(screen, Label.class)) {
                        if (l.getText().toString().contains("The draw is made.")) {
                            bodyLabel = l;
                        }
                    }
                    assertNotNull(bodyLabel, where);
                    assertTrue(bounds(action)[1] >= bounds(bodyLabel)[3] - EPS, where + ": the button sits above the letter");
                    assertFits(stage, screen, where + " digest");
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    @Test
    void ordersOnTheDataSide() {
        career(1965);
        Message a = letter(1965, "a", "x", 5, MessageCategory.SYSTEM, false);
        Message b = ReplyMarks.mark(letter(1965, "b", "x", 1, MessageCategory.SYSTEM, false), LocalDate.of(1965, 9, 20));
        Message c = letter(1965, "c", "x", 6, MessageCategory.SYSTEM, true);
        a.setPriority(MessagePriority.NORMAL);
        List<Message> shown = InboxData.filter(world.game.getAllMessages(), InboxData.Tab.ALL);
        List<Message> out = InboxData.answersFirst(world.game, shown, LocalDate.of(1965, 9, 10));
        assertEquals(b, out.get(0));
        assertEquals(List.of(a, c), out.subList(1, 3), "the others keep their order");
        assertFalse(InboxData.ofKind(out, InboxData.Kind.LETTER).isEmpty());
        assertEquals(out, InboxData.ofKind(out, null));
    }

    // --------------------------------------------------------------------------------------------- checks

    private static VisScrollPane firstScroll(Group root, String unused) {
        VisScrollPane found = null;
        for (VisScrollPane p : collect(root, VisScrollPane.class)) {
            if (p.getActor() != null) {
                found = p; // the last one is the letter's (the list is not on screen while reading)
            }
        }
        return found;
    }

    private static void assertFits(Stage stage, InboxScreenTable screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[2] <= stage.getWidth() + EPS && panel[0] >= -EPS, where + ": the screen past the stage");
        for (Actor a : collect(screen, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0) {
                continue;
            }
            Actor scroll = a;
            boolean inScroll = false;
            while (scroll != null && scroll != screen) {
                if (scroll instanceof VisScrollPane && scroll != a) {
                    inScroll = true;
                }
                scroll = scroll.getParent();
            }
            if (inScroll) {
                continue; // inside a scroll pane: the pane clips and scrolls
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS,
                    where + ": " + a.getClass().getSimpleName() + " " + a.getName() + " spans " + b[0] + ".." + b[2]
                            + " outside " + panel[0] + ".." + panel[2]);
        }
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
