package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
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
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.EventListener;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.JobApplication;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.jobs.ClubStaffManager;
import com.rndmodgames.futtoboru.engine.jobs.JobManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.jobs.JobBoardScreenTable;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryScreenTable;
import com.rndmodgames.futtoboru.tables.schedule.ScheduleScreenTable;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL-13, headless (a no-op GL and batch): the job board, match history and the Schedule screen's gate book in the
 * game's content panel at 1280x720 and 2560x1440 (UI scale 1 and 2). Each list draws its filter row and sortable
 * headings, fits the panel, sorts on a heading click, and with a filter that leaves nothing shows a words line, not a
 * blank; the choices survive a redraw of the screen (the session).
 */
@Tag("slow")
class ListSortFilterLayoutTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 }, { 2560, 1440, 1 } };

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

    // ------------------------------------------------------------------------------------------ match history

    private EngineTestWorld historyWorld() {
        application.setSeed(1888L);
        EngineTestWorld world = new EngineTestWorld(application, 4);
        Club mine = world.club(0);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(mine.getId());
        world.game.setOwner(owner);
        played(world, mine, world.club(1), 3, 1, 9, 8); // won at home
        played(world, world.club(2), mine, 1, 1, 9, 15); // drawn away
        played(world, mine, world.club(3), 0, 2, 9, 22); // lost at home
        world.game.setGameDate(LocalDateTime.of(1888, 10, 1, 12, 0));
        return world;
    }

    private static Match played(EngineTestWorld world, Club home, Club away, int hg, int ag, int month, int day) {
        world.game.setGameDate(LocalDateTime.of(1888, month, day, 15, 0));
        Match m = world.leagueMatch(home, away);
        m.setCompetitionId(world.league.getId());
        EngineTestWorld.score(m, hg, ag);
        m.setMatchRevenue(new BigDecimal(10 * (hg + ag + 1)));
        home.getScheduledMatches().remove(m);
        away.getScheduledMatches().remove(m);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        return m;
    }

    @Test
    void matchHistorySortsFiltersAndSaysSoWhenNothingFits() {
        for (float[] size : SIZES) {
            EngineTestWorld world = historyWorld();
            Stage stage = stage();
            try {
                MatchHistoryScreenTable screen = new MatchHistoryScreenTable(application);
                screen.setCurrentClub(world.club(0));
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = "history " + where(size);
                assertFits(stage, screen, where);
                assertEquals(List.of("Club D", "Club C", "Club B"), texts(screen, "history-row"),
                        where + ": newest first");
                click(screen, "sort-opponent");
                settle(stage);
                assertEquals(List.of("Club B", "Club C", "Club D"), texts(screen, "history-row"),
                        where + ": by opponent");
                select(screen, "filter-history_filter_ground", 2); // away
                settle(stage);
                assertEquals(List.of("Club C"), texts(screen, "history-row"), where + ": away only");
                select(screen, "filter-history_filter_result", 1); // won
                settle(stage);
                assertTrue(texts(screen, "history-row").isEmpty(), where);
                assertEquals(LanguageModLoader.getValue("history_filter_none"), labelText(screen, "filter-none"),
                        where + ": a words line, not a blank");
                assertFits(stage, screen, where + " filtered");
                screen.updateDynamicComponents(); // the screen opened again: the choices stay
                settle(stage);
                assertNotNull(screen.findActor("filter-none"), where + ": the filter is remembered");
                assertEquals(2, ((VisSelectBox<?>) screen.findActor("filter-history_filter_ground")).getSelectedIndex());
            } finally {
                stage.dispose();
            }
        }
    }

    // ------------------------------------------------------------------------------------------ the gate book

    @Test
    void theGateBookSortsFiltersByCompetitionAndSaysSoWhenNothingFits() {
        for (float[] size : SIZES) {
            EngineTestWorld world = historyWorld();
            Club mine = world.club(0);
            EngineTestWorld.Cup cup = world.cup(world.clubs); // a cup the club plays, no gate of it yet
            assertNotNull(cup);
            world.game.setGameDate(LocalDateTime.of(1888, 10, 1, 12, 0));
            application.setCurrentGame(world.game);
            Stage stage = stage();
            try {
                ScheduleScreenTable screen = new ScheduleScreenTable(application);
                screen.setCurrentClub(mine);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = "gate book " + where(size);
                assertFits(stage, screen, where);
                List<String> lines = texts(screen, "gate-line");
                assertEquals(2, lines.size(), where + ": the two League gates taken at home " + lines);
                assertTrue(lines.get(0).contains("Club D"), where + ": newest first " + lines);
                click(screen, "sort-gate");
                settle(stage);
                assertTrue(texts(screen, "gate-line").get(0).contains("Club B"), where + ": the biggest gate first");
                VisSelectBox<?> box = screen.findActor("filter-list_filter_competition");
                int cupIndex = -1;
                for (int i = 0; i < box.getItems().size; i++) {
                    cupIndex = "Test Cup".equals(box.getItems().get(i)) ? i : cupIndex;
                }
                assertTrue(cupIndex > 0, where + ": the cup is a choice before its first gate");
                select(screen, "filter-list_filter_competition", cupIndex);
                settle(stage);
                assertTrue(texts(screen, "gate-line").isEmpty(), where);
                assertEquals(LanguageModLoader.getValue("gate_book_filter_none"), labelText(screen, "filter-none"),
                        where + ": a words line, not a blank");
                assertFits(stage, screen, where + " filtered");
                screen.updateDynamicComponents();
                settle(stage);
                assertNotNull(screen.findActor("filter-none"), where + ": the filter is remembered");
            } finally {
                stage.dispose();
            }
        }
    }

    // ------------------------------------------------------------------------------------------ the job board

    @Test
    void theJobBoardSortsFiltersAndSaysSoWhenNothingFits() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        JobManager jobs = application.getJobManager();
        ClubStaffManager staff = application.getClubStaffManager();
        Person owner = game.getOwner();
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        jobs.setStaffDeparturePerDay(0.0);
        Club preston = game.getCurrentClub();
        for (Club club : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (club != preston) {
                staff.leavePost(club, secretary);
            }
        }
        staff.vacatePostsOf(preston, owner);
        owner.setCurrentClubId(null);
        jobs.updateJobOpenings();
        List<JobOpening> open = jobs.getAvailableJobs();
        assertTrue(open.size() > 2, "posts on the board");
        // he has applied for every post: "only posts I can apply for" leaves nothing
        int step = 0;
        for (JobOpening job : open) {
            job.setSalary(new BigDecimal(10 + 5 * step++)); // a spread of wages, for the words
            JobApplication a = new JobApplication(owner, job);
            a.setId(game.getIdAllocator().nextId());
            game.getAllApplications().add(a);
        }
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                JobBoardScreenTable screen = new JobBoardScreenTable(application);
                place(stage, size, screen);
                String where = "job board " + where(size);
                assertFits(stage, screen, where);
                List<String> clubs = texts(screen, "job-row");
                assertEquals(open.size(), clubs.size(), where);
                click(screen, "sort-club");
                settle(stage);
                List<String> sorted = new ArrayList<>(clubs);
                sorted.sort(String.CASE_INSENSITIVE_ORDER);
                assertEquals(sorted, texts(screen, "job-row"), where + ": by club");
                String shown = text(screen);
                assertTrue(shown.contains(LanguageModLoader.getValue("jobs_wage_handsome"))
                        && shown.contains(LanguageModLoader.getValue("jobs_wage_modest")),
                        where + ": the wage in words, the board's dearest and cheapest");
                select(screen, "filter-jobs_filter_division", 1);
                settle(stage);
                assertFalse(texts(screen, "job-row").isEmpty(), where + ": the top division has posts");
                VisCheckBox canApply = screen.findActor("filter-jobs_filter_can_apply");
                canApply.setChecked(true); // fires the change, like a click
                settle(stage);
                assertTrue(texts(screen, "job-row").isEmpty(), where);
                assertEquals(LanguageModLoader.getValue("jobs_filter_none"), labelText(screen, "filter-none"),
                        where + ": a words line, not a blank");
                assertFits(stage, screen, where + " filtered");
                screen.updateDynamicComponents();
                settle(stage);
                assertNotNull(screen.findActor("filter-none"), where + ": the filter is remembered");
                // the next size starts from the screen as a new one
            } finally {
                stage.dispose();
            }
        }
    }

    // --------------------------------------------------------------------------------------------- helpers

    private static String where(float[] size) {
        return (int) size[0] + "x" + (int) size[1] + " at " + size[2] + "x";
    }

    private static void place(Stage stage, float[] size, Actor screen) {
        ScreenViewport viewport = (ScreenViewport) stage.getViewport();
        viewport.setUnitsPerPixel(1f / size[2]);
        viewport.update((int) size[0], (int) size[1], true);
        float gap = UiTheme.size("game.gap");
        Table root = new Table();
        root.setFillParent(true);
        root.add(screen).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
        stage.addActor(root);
        settle(stage);
    }

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> defaultOf(method.getReturnType()));
        return new Stage(new ScreenViewport(), batch);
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

    private static void settle(Stage stage) {
        for (int i = 0; i < 4; i++) { // wrapped labels ask for their height once they know their width
            validate(stage.getRoot());
        }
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

    /** What a click on a sortable heading does: its click listener runs. */
    private static void click(Group root, String name) {
        Actor a = root.findActor(name);
        assertNotNull(a, name);
        for (EventListener l : a.getListeners()) {
            if (l instanceof ClickListener) {
                ((ClickListener) l).clicked(null, 0, 0);
                return;
            }
        }
        throw new AssertionError(name + " has no click listener");
    }

    /** A pick in a filter box: the box fires its change, as the player's pick does. */
    private static void select(Group root, String name, int index) {
        VisSelectBox<?> box = root.findActor(name);
        assertNotNull(box, name);
        box.setSelectedIndex(index);
    }

    /** the screen and every visible actor in it lie inside the content panel and the stage */
    private static void assertFits(Stage stage, Group screen, String where) {
        float[] panel = bounds(screen);
        assertTrue(panel[2] <= stage.getWidth() + EPS && panel[0] >= -EPS, where + ": the screen past the stage");
        for (Actor a : collect(screen, Actor.class)) {
            if (!a.isVisible() || a.getWidth() <= 0 || insideScroll(a, screen)) {
                continue;
            }
            float[] b = bounds(a);
            assertTrue(b[0] >= panel[0] - EPS && b[2] <= panel[2] + EPS,
                    where + ": " + describe(a) + " spans " + b[0] + ".." + b[2] + " outside the panel " + panel[0]
                            + ".." + panel[2]);
        }
        // a scroll pane's content: never wider than the pane (no sideways scroll)
        for (com.badlogic.gdx.scenes.scene2d.ui.ScrollPane pane : collect(screen,
                com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.class)) {
            Actor content = pane.getActor();
            if (content instanceof Layout) {
                assertTrue(((Layout) content).getPrefWidth() <= pane.getWidth() + EPS, where + ": the list wants "
                        + ((Layout) content).getPrefWidth() + " of " + pane.getWidth());
            }
        }
    }

    /** an actor inside a scroll pane is checked by its pane's width, not by its scrolled position */
    private static boolean insideScroll(Actor a, Group screen) {
        for (Group p = a.getParent(); p != null && p != screen; p = p.getParent()) {
            if (p instanceof com.badlogic.gdx.scenes.scene2d.ui.ScrollPane) {
                return true;
            }
        }
        return false;
    }

    private static String describe(Actor a) {
        if (a instanceof Label) {
            return "label '" + ((Label) a).getText() + "'";
        }
        return a.getClass().getSimpleName() + (a.getName() != null ? " " + a.getName() : "");
    }

    private static String text(Group root) {
        StringBuilder sb = new StringBuilder();
        for (Label l : collect(root, Label.class)) {
            sb.append(l.getText()).append('\n');
        }
        return sb.toString();
    }

    private static List<String> texts(Group root, String name) {
        List<String> out = new ArrayList<>();
        for (Label l : collect(root, Label.class)) {
            if (name.equals(l.getName())) {
                out.add(l.getText().toString());
            }
        }
        return out;
    }

    private static String labelText(Group root, String name) {
        Actor a = root.findActor(name);
        assertNotNull(a, name);
        return ((Label) a).getText().toString();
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

    /** left, bottom, right, top in stage coordinates */
    private static float[] bounds(Actor actor) {
        Vector2 low = actor.localToStageCoordinates(new Vector2(0, 0));
        Vector2 high = actor.localToStageCoordinates(new Vector2(actor.getWidth(), actor.getHeight()));
        return new float[] { low.x, low.y, high.x, high.y };
    }
}
