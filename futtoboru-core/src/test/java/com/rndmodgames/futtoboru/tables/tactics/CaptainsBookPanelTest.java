package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.BookTrigger;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * TAC-05, headless: the captain's book panel fits beside the game's menu at 1280x720 and 2560x1440 with no overlapping
 * widgets, on its own and inside the tactic sheet; a line is added from the short lists and removed again; the
 * chasing plan is picked from the library; the captain's adherence is shown in words.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class CaptainsBookPanelTest extends BaseTest {

    private static final float EPS = 0.5f;
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static boolean loadedVisUi;

    private static Object dflt(Class<?> type) {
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
        return null;
    }

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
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
        clearLeftoverGl();
    }

    private static Stage stage(float[] size) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        ScreenViewport vp = (ScreenViewport) stage.getViewport();
        vp.setUnitsPerPixel(1f / size[2]);
        vp.update((int) size[0], (int) size[1], true);
        return stage;
    }

    private static void validate(Actor a) {
        if (a instanceof Layout l) {
            l.validate();
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                validate(c);
            }
        }
    }

    private static Rectangle box(Actor a) {
        Vector2 p = a.localToStageCoordinates(new Vector2(0, 0));
        return new Rectangle(p.x, p.y, a.getWidth(), a.getHeight());
    }

    private static void noOverlaps(Group g, List<String> out) {
        if (g instanceof Button) {
            return;
        }
        List<Actor> kids = new ArrayList<>();
        for (Actor c : g.getChildren()) {
            if (c.isVisible() && c.getWidth() > EPS && c.getHeight() > EPS) {
                kids.add(c);
            }
        }
        for (int i = 0; i < kids.size(); i++) {
            Rectangle a = box(kids.get(i));
            for (int j = i + 1; j < kids.size(); j++) {
                Rectangle b = box(kids.get(j));
                float w = Math.min(a.x + a.width, b.x + b.width) - Math.max(a.x, b.x);
                float h = Math.min(a.y + a.height, b.y + b.height) - Math.max(a.y, b.y);
                if (w > 1 && h > 1) {
                    out.add(kids.get(i) + " overlaps " + kids.get(j));
                }
            }
        }
        for (Actor c : kids) {
            if (c instanceof Group cg) {
                noOverlaps(cg, out);
            }
        }
    }

    private static <T extends Actor> T find(Group root, String name) {
        T a = root.findActor(name);
        assertNotNull(a, name);
        return a;
    }

    private static void press(Group root, String name) {
        VisTextButton b = find(root, name);
        assertFalse(b.isDisabled(), name + " is enabled");
        b.toggle();
    }

    /** selects the first item whose words contain {@code text} */
    private static void choose(Group root, String name, String text) {
        VisSelectBox<Object> box = find(root, name);
        for (Object item : box.getItems()) {
            if (item.toString().contains(text)) {
                box.setSelected(item);
                return;
            }
        }
        throw new AssertionError("no item with '" + text + "' in " + name + ": " + box.getItems());
    }

    private static SaveGame game() {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        return game;
    }

    @Test
    void thePanelFitsOnItsOwnAndInTheTacticSheet(@TempDir Path dir) {
        SaveGame game = game();
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        sheet.editCaptainsBook().add(BookTrigger.step(BookTrigger.When.BEHIND_BY_TWO_AFTER, 60, "passing",
                "longRushes"));
        sheet.editCaptainsBook().add(BookTrigger.plan(BookTrigger.When.AGAINST_WIND, 0, BookTrigger.Then.HOLDING));
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                float available = stage.getWidth() - UiTheme.size("game.nav.w") - 3 * UiTheme.size("game.gap");
                CaptainsBookPanel panel = new CaptainsBookPanel(club, () -> TeamSheets.standing(club),
                        game.getGameDate(), null);
                TacticSheetScreenTable tactics = new TacticSheetScreenTable(null);
                tactics.setFilesDir(dir.toFile());
                tactics.show(game, club, null);
                for (Table t : new Table[] { panel, tactics }) {
                    Table frame = new Table();
                    frame.setFillParent(true);
                    frame.top().left();
                    frame.add(t).top().left().padLeft(UiTheme.size("game.nav.w") + 2 * UiTheme.size("game.gap"));
                    stage.clear();
                    stage.addActor(frame);
                    validate(frame);
                    validate(frame);
                    assertTrue(t.getPrefWidth() <= available, t.getName() + ": " + t.getPrefWidth() + " of " + available);
                    List<String> overlaps = new ArrayList<>();
                    noOverlaps(t, overlaps);
                    assertTrue(overlaps.isEmpty(), String.join("\n", overlaps));
                    Group book = t == panel ? panel : find(t, CaptainsBookPanel.NAME);
                    for (String n : new String[] { CaptainsBookPanel.ADHERENCE, CaptainsBookPanel.LINE + 0,
                            CaptainsBookPanel.LINE + 1, CaptainsBookPanel.ERA }) {
                        Label l = find(book, n);
                        assertFalse(l.getText().toString().isBlank(), n);
                        assertFalse(l.getText().toString().contains("tac_book_"), n + ": " + l.getText());
                    }
                    find(book, CaptainsBookPanel.CHASING);
                    find(book, CaptainsBookPanel.ADD);
                }
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aLineIsAddedFromTheShortListsAndRemoved() {
        SaveGame game = game();
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        assertTrue(sheet.getCaptainsBook().isEmpty());
        CaptainsBookPanel panel = new CaptainsBookPanel(club, () -> TeamSheets.standing(club), game.getGameDate(),
                null);
        find(panel, CaptainsBookPanel.LINE + "none");

        choose(panel, CaptainsBookPanel.WHEN, "level at the change");
        choose(panel, CaptainsBookPanel.THEN, "keep it tight");
        press(panel, CaptainsBookPanel.ADD);
        assertEquals(List.of(BookTrigger.plan(BookTrigger.When.LEVEL_AT_HALF, 0, BookTrigger.Then.HOLDING)),
                sheet.getCaptainsBook().getTriggers());
        Label line = find(panel, CaptainsBookPanel.LINE + 0);
        assertTrue(line.getText().toString().contains("level at the change"), line.getText().toString());

        // the chasing plan from the library
        Tactic second = TacticLibrary.add(club, TacticLibrary.ensure(club, game.getGameDate()));
        second.setName("Chase it");
        panel = new CaptainsBookPanel(club, () -> TeamSheets.standing(club), game.getGameDate(), null);
        choose(panel, CaptainsBookPanel.CHASING, "Chase it");
        assertEquals(second.getId(), sheet.getCaptainsBook().getChasingId());
        choose(panel, CaptainsBookPanel.WHEN, "behind after 70");
        choose(panel, CaptainsBookPanel.THEN, "Chase it");
        press(panel, CaptainsBookPanel.ADD);
        assertEquals(2, sheet.getCaptainsBook().getTriggers().size());
        assertEquals(new BookTrigger(BookTrigger.When.BEHIND_AFTER, 70, BookTrigger.Then.CHASING),
                sheet.getCaptainsBook().getTriggers().get(1));

        press(panel, CaptainsBookPanel.REMOVE + 0);
        assertEquals(1, sheet.getCaptainsBook().getTriggers().size());
        assertEquals(BookTrigger.When.BEHIND_AFTER, sheet.getCaptainsBook().getTriggers().get(0).getWhen());
    }
}
