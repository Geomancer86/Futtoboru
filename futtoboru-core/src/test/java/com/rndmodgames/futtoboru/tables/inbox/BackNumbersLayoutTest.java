package com.rndmodgames.futtoboru.tables.inbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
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
import com.rndmodgames.futtoboru.engine.messages.BackNumbers;
import com.rndmodgames.futtoboru.engine.messages.Press;
import com.rndmodgames.futtoboru.engine.messages.WeeklyPaper;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NP-02 + NP-04, headless (a no-op GL and batch): the back-numbers page of the Newspaper tab at three sizes. It lists
 * the papers (the player's own place's first) and the numbers of the chosen one, opens a number under that paper's own
 * masthead drawn from its design tokens (palette ink, masthead scale, capital headings), nothing spills out of the
 * panel, and no button is dead.
 */
class BackNumbersLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };
    /** Mondays of the autumn of 1888 the papers were printed on */
    private static final int ISSUES = 9;

    private static boolean loadedVisUi;

    private EngineTestWorld world;
    private Press press;
    private Message ownIssue;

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

    /** One number of a paper: its masthead and date, the sections the paper has (long lines, to wrap). */
    private Message number(Press.Paper paper, LocalDate monday) {
        Message m = new Message();
        m.setId(world.game.getIdAllocator().nextId());
        m.setCategory(MessageCategory.LEAGUE);
        m.setMessageType(WeeklyPaper.MSG_TYPE);
        m.setActionData(paper.id());
        m.setTitle(paper.name() + " — Monday " + monday.getDayOfMonth() + " October 1888");
        StringBuilder body = new StringBuilder();
        for (String heading : List.of("The Week's Results", "The Football League Table", "Leading Goal-Getters",
                "Talking Points", "The Gates")) {
            body.append(WeeklyPaper.HEADING).append(heading).append('\n');
            for (int i = 0; i < 3; i++) {
                body.append("Preston North End 3, Burnley 1. Goals by Gordon (12'), Gordon (40'), Yates (88'), and "
                        + "so on at a length that must wrap inside its column and never spill past the page.\n");
            }
            body.append('\n');
        }
        m.setPlainTextMessage(body.toString().trim());
        m.setMessageTime(monday.atStartOfDay());
        m.setIsRead(true);
        m.setIsDeleted(false);
        m.setPriority(com.rndmodgames.futtoboru.data.MessagePriority.NORMAL);
        return m;
    }

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.club(0).setDataId("preston-north-end"); // the pool region lancashire: the Mill Towns Pioneer is his paper
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(world.club(0).getId());
        world.game.setOwner(owner);
        world.game.setGameDate(java.time.LocalDateTime.of(1888, 11, 5, 12, 0));
        press = DatabaseLoader.getInstance().getPress();
        Press.Paper own = WeeklyPaper.paperOf(world.game, press);
        assertEquals("mill-towns-pioneer", own.id(), "the paper of his club's place");
        for (Press.Paper p : press.all()) {
            for (int w = 0; w < ISSUES; w++) {
                Message m = number(p, LocalDate.of(1888, 9, 3).plusWeeks(w));
                if (p.id().equals(own.id())) {
                    ownIssue = m;
                } else {
                    m.setIsDeleted(true);
                    m.setPriority(com.rndmodgames.futtoboru.data.MessagePriority.LOW);
                }
                world.game.getAllMessages().add(m);
            }
        }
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

    /** what a click does: the button's change event */
    private static void press(Actor button) {
        button.fire(new ChangeListener.ChangeEvent());
    }

    @Test
    void theBackNumbersPageListsPapersAndNumbersAndOpensOneUnderItsOwnMastheadAtThreeSizes() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                InboxScreenTable screen = screen(stage, size);
                String where = (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";

                // the tray first: the toggle is there, the page is not
                Actor toggle = screen.findActor("inbox-back-numbers");
                assertNotNull(toggle, where);
                assertFalse(screen.isBackNumbersView(), where);

                press(toggle);
                settle(stage);
                assertTrue(screen.isBackNumbersView(), where);
                assertTrue(text(screen).contains(LanguageModLoader.getValue("paper_back_title")), where);
                assertFits(stage, screen, where + " page");
                assertEveryButtonListens(screen, where + " page");

                // every paper has its button, the player's own place's first and marked
                List<Press.Paper> papers = BackNumbers.papers(world.game, press);
                assertEquals("mill-towns-pioneer", papers.get(0).id(), where);
                for (Press.Paper p : papers) {
                    assertNotNull(screen.findActor("back-paper-" + p.id()), where + ": " + p.id());
                }
                assertTrue(text(screen).contains(LanguageModLoader.format("paper_back_name_yours", papers.get(0).name())),
                        where);

                // each paper in turn: its numbers listed (newest first), one opened under its own masthead
                for (Press.Paper p : papers) {
                    press(screen.findActor("back-paper-" + p.id()));
                    settle(stage);
                    assertTrue(text(screen).contains(LanguageModLoader.format("paper_back_numbers", p.name())),
                            where + ": " + p.id());
                    Actor newest = screen.findActor("back-number-" + LocalDate.of(1888, 9, 3).plusWeeks(ISSUES - 1));
                    assertNotNull(newest, where + ": the newest number of " + p.id());
                    assertNull(screen.findActor("paper-" + p.id()), where + ": nothing open yet");
                    assertFits(stage, screen, where + " " + p.id() + " numbers");
                    assertEveryButtonListens(screen, where + " " + p.id() + " numbers");

                    press(newest);
                    settle(stage);
                    Group page = screen.findActor("paper-" + p.id());
                    assertNotNull(page, where + ": " + p.id() + " opened");
                    assertFits(stage, screen, where + " " + p.id() + " open");
                    assertEveryButtonListens(screen, where + " " + p.id() + " open");
                    assertTokensApplied(page, p, where);
                    assertReliability(screen, page, p, where);
                }

                // a number closes; the Newspaper tab brings the tray back
                press(screen.findActor("back-close"));
                settle(stage);
                assertNull(screen.findActor("paper-" + papers.get(papers.size() - 1).id()), where);
                press(toggle);
                settle(stage);
                assertFalse(screen.isBackNumbersView(), where + ": the toggle closes the page");
                assertFits(stage, screen, where + " tray again");
            } finally {
                stage.dispose();
            }
        }
    }

    /** the paper is drawn from its tokens: its palette's ink and paper, masthead scale, capital headings, columns */
    private static void assertTokensApplied(Group page, Press.Paper p, String where) {
        Label masthead = (Label) find(page, "paper-masthead");
        assertNotNull(masthead, where);
        assertEquals(p.name(), masthead.getText().toString(), where);
        assertEquals(UiTheme.color("press." + p.palette() + ".ink"), masthead.getColor(), where + " " + p.id() + " ink");
        assertEquals(UiTheme.fontScale(p.mastheadScale()), masthead.getFontScaleX(), 0.001f, where + " " + p.id());
        boolean aligned = "left".equals(p.mastheadAlign());
        assertEquals(aligned, (masthead.getLabelAlign() & com.badlogic.gdx.utils.Align.left) != 0,
                where + " " + p.id() + " masthead side");
        boolean sawHeading = false;
        for (Label l : collect(page, Label.class)) {
            if (l.getText().toString().equalsIgnoreCase("The Week's Results")) {
                sawHeading = true;
                assertEquals("caps".equals(p.headings()), l.getText().toString().equals("THE WEEK'S RESULTS"),
                        where + " " + p.id() + " headings");
                assertEquals(UiTheme.color("press." + p.palette() + ".accent"), l.getColor(), where);
            }
        }
        assertTrue(sawHeading, where + " " + p.id());
    }

    /**
     * PRESS-FIN (D46): the paper's reliability word, the reader's stars and a why, under its masthead and under the
     * back-numbers head; the club keeps {@code ISSUES} numbers of each paper, so the stars are its narrowed judgement.
     */
    private void assertReliability(InboxScreenTable screen, Group page, Press.Paper p, String where) {
        com.rndmodgames.futtoboru.engine.messages.PaperReliability.Reading r =
                com.rndmodgames.futtoboru.engine.messages.PaperReliability.of(p);
        Group row = page.findActor("paper-reliability-" + p.id());
        assertNotNull(row, where + ": reliability under the masthead of " + p.id());
        Label word = row.findActor("paper-reliability-word");
        assertEquals(LanguageModLoader.getValue(r.wordKey()), word.getText().toString(), where + " " + p.id());
        Label why = row.findActor("paper-reliability-why");
        assertTrue(why.getText().toString().contains(LanguageModLoader.getValue(r.whyKeys().get(0))),
                where + " " + p.id() + ": " + why.getText());
        com.rndmodgames.futtoboru.tables.recruitment.StarRating stars = row.findActor("paper-reliability-stars");
        assertEquals(com.rndmodgames.futtoboru.engine.messages.PaperReliability.judged(p,
                com.rndmodgames.futtoboru.engine.messages.PaperReliability.numbersRead(world.game, press, p.id())),
                stars.rating(), where + " " + p.id() + ": the reader's own stars");
        // the back-numbers page names it too (two rows: the list head and the opened number)
        int rows = 0;
        for (Actor a : collect(screen, Actor.class)) {
            rows += ("paper-reliability-" + p.id()).equals(a.getName()) ? 1 : 0;
        }
        assertEquals(2, rows, where + " " + p.id());
        assertTrue(text(screen).contains(LanguageModLoader.getValue(r.wordKey())), where);
    }

    private static Actor find(Group root, String name) {
        return root.findActor(name);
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
