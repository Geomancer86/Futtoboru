package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * TAC66-13, headless: the modern tactics sheet (drop-downs with a why line and effect stars, a role per slot, named
 * takers) fits 1280x720 and 2560x1440 without clipping or overlap, hides the steps no engine plays, saves a choice to
 * the tactic and reads it back; the 1890 sheet is still the notched one.
 */
@Tag("slow") // D111: 16 s, over the 2 s of a per-merge test
class TacticSheetModernTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
    private static final float[][] SIZES = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };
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

    private static void noOverlaps(Group g, String where, List<String> out) {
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
                    out.add(where + ": " + kids.get(i).getClass().getSimpleName() + " " + kids.get(i).getName()
                            + " overlaps " + kids.get(j).getClass().getSimpleName() + " " + kids.get(j).getName());
                }
            }
        }
        for (Actor c : kids) {
            if (c instanceof Group cg) {
                noOverlaps(cg, where, out);
            }
        }
    }

    private static SaveGame game(java.time.LocalDate date) {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        if (date != null) {
            game.setGameDate(date.atTime(8, 0));
        }
        return game;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Actor> T find(Group root, String name) {
        T a = root.findActor(name);
        assertNotNull(a, name);
        return a;
    }

    /** picks the step of a modern sheet's drop-down by its label */
    @SuppressWarnings({ "unchecked", "rawtypes" })
    static void pick(Group sheet, String setting, String stepId) {
        VisSelectBox box = find(sheet, ModernInstructionsPanel.PICK + setting);
        String label = TacticWords.text(TacticCatalogue.loadDefault().step(setting, stepId).labelKey(), true);
        for (Object item : box.getItems()) {
            if (item.toString().equals(label)) {
                box.setSelected(item);
                return;
            }
        }
        throw new AssertionError(label + " not in " + box.getItems());
    }

    @Test
    void theModernSheetFitsBothSizesAndHidesWhatNoEnginePlays(@TempDir Path dir) {
        SaveGame game = game(java.time.LocalDate.of(1965, 9, 4));
        Club club = game.getCurrentClub();
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                String where = (int) size[0] + "x" + (int) size[1];
                TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
                sheet.setFilesDir(dir.toFile());
                sheet.show(game, club, null);
                float available = stage.getWidth() - UiTheme.size("game.nav.w") - 3 * UiTheme.size("game.gap");
                Table frame = new Table();
                frame.setFillParent(true);
                frame.top().left();
                frame.add(sheet).top().left().width(available)
                        .padLeft(UiTheme.size("game.nav.w") + 2 * UiTheme.size("game.gap"));
                stage.addActor(frame);
                validate(frame);
                validate(frame);
                assertEquals(1280, stage.getWidth(), EPS, where + ": the same logical size at both scales");
                assertTrue(sheet.getMinWidth() <= available + EPS, where + ": " + sheet.getMinWidth()
                        + " at its narrowest, " + available + " available");
                float right = sheet.localToStageCoordinates(new Vector2(available, 0)).x;
                List<Actor> all = new ArrayList<>();
                collect(sheet, all);
                List<String> outside = new ArrayList<>();
                for (Actor a : all) {
                    if ((a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label || a instanceof Button
                            || a instanceof VisSelectBox) && a.isVisible() && a.getWidth() > 0
                            && a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x > right + 1) {
                        outside.add(a.getClass().getSimpleName() + " " + a.getName());
                    }
                }
                assertTrue(outside.isEmpty(), where + ": past the panel's right edge: " + outside);
                List<String> overlaps = new ArrayList<>();
                noOverlaps(sheet, where, overlaps);
                assertTrue(overlaps.isEmpty(), String.join("\n", overlaps));

                // every setting with two or more playable steps has its drop-down and why line; none is a button row
                int groups = 0;
                for (TacticCatalogue.Setting s : TacticCatalogue.loadDefault().settings()) {
                    assertNull(sheet.findActor(TacticSheetScreenTable.STEP + s.id() + "-" + s.defaultId()), where);
                    VisSelectBox<?> pick = sheet.findActor(ModernInstructionsPanel.PICK + s.id());
                    if (pick != null) {
                        groups++;
                        assertNotNull(sheet.findActor(ModernInstructionsPanel.WHY + s.id()), s.id());
                        assertNotNull(sheet.findActor(ModernInstructionsPanel.EFFECT + s.id()), s.id());
                        for (Object item : pick.getItems()) {
                            for (TacticCatalogue.Step st : s.steps()) {
                                if (st.needsEngine() && item.toString().equals(TacticWords.text(st.labelKey(), true))) {
                                    throw new AssertionError(st.ref() + " needs an engine and is listed");
                                }
                            }
                        }
                    }
                }
                assertTrue(groups >= 8, where + ": " + groups + " instruction rows");
                // TAC66-13b: leadPlay is listed once an engine plays its steps (develop's TAC66-14 does), hidden before
                boolean leadPlayed = TacticCatalogue.loadDefault().setting("leadPlay").steps().stream()
                        .filter(st -> !st.needsEngine()).count() >= 2;
                assertEquals(leadPlayed, sheet.findActor(ModernInstructionsPanel.PICK + "leadPlay") != null,
                        "leadPlay is listed exactly when its steps are played");
                find(sheet, ModernInstructionsPanel.PICK + "tempo");
                // roles, takers
                find(sheet, SlotRolePanel.NAME);
                find(sheet, PlayLikePanel.NAME); // TAC66-30: the "Play like..." card, inside the no-clip checks above
                assertNotNull(sheet.findActor(PlayLikePanel.PICK) != null ? sheet.findActor(PlayLikePanel.PICK)
                        : sheet.findActor(PlayLikePanel.WHY), where + ": a choice or the reason there is none");
                find(sheet, SetPieceTakersPanel.CORNER);
                find(sheet, SetPieceTakersPanel.FREE_KICK);
                find(sheet, SetPieceTakersPanel.LONG_THROW);
                find(sheet, SetPieceTakersPanel.PENALTY);
                for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
                    find(sheet, TacticSheetScreenTable.PLACE + slot);
                }
            } finally {
                stage.dispose();
            }
        }
    }

    private static void collect(Actor a, List<Actor> out) {
        out.add(a);
        if (a instanceof Group g && !(a instanceof Button)) {
            for (Actor c : g.getChildren()) {
                collect(c, out);
            }
        }
    }

    /** TAC66-30: a side open on the date is listed with its why line and stars, and Apply puts its shape on the tactic */
    @Test
    @SuppressWarnings({ "unchecked", "rawtypes" })
    void aFamousSideIsListedAndApplyPutsItsShapeOnTheTactic(@TempDir Path dir) {
        SaveGame game = game(java.time.LocalDate.of(1967, 9, 2));
        Club club = game.getCurrentClub();
        for (float[] size : new float[][] { { 1280, 720, 1 }, { 1920, 1080, 1.5f } }) {
            Stage stage = stage(size);
            try {
                String where = (int) size[0] + "x" + (int) size[1];
                TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
                sheet.setFilesDir(dir.toFile());
                sheet.show(game, club, null);
                float available = stage.getWidth() - UiTheme.size("game.nav.w") - 3 * UiTheme.size("game.gap");
                Table frame = new Table();
                frame.setFillParent(true);
                frame.top().left();
                frame.add(sheet).top().left().width(available)
                        .padLeft(UiTheme.size("game.nav.w") + 2 * UiTheme.size("game.gap"));
                stage.addActor(frame);
                validate(frame);
                validate(frame);
                VisSelectBox pick = find(sheet, PlayLikePanel.PICK);
                Object everton = null;
                for (Object item : pick.getItems()) {
                    if (item.toString().startsWith("Everton")) {
                        everton = item;
                    }
                }
                assertNotNull(everton, where + ": Everton 1962-1970 is open in 1967: " + pick.getItems());
                pick.setSelected(everton); // the panel is rebuilt
                validate(frame);
                validate(frame);
                PlayLikePanel panel = find(sheet, PlayLikePanel.NAME);
                assertFalse(((com.badlogic.gdx.scenes.scene2d.ui.Label) find(panel, PlayLikePanel.WHY)).getText()
                        .toString().isBlank(), where);
                find(panel, PlayLikePanel.SUIT); // the word and stars
                List<String> overlaps = new ArrayList<>();
                noOverlaps(panel, where, overlaps);
                assertTrue(overlaps.isEmpty(), String.join("\n", overlaps));
                float right = sheet.localToStageCoordinates(new Vector2(available, 0)).x;
                List<Actor> all = new ArrayList<>();
                collect(panel, all);
                for (Actor a : all) {
                    if (a.isVisible() && a.getWidth() > 0 && (a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label
                            || a instanceof Button)) {
                        assertTrue(a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x <= right + 1,
                                where + ": clipped " + a.getName());
                    }
                }
                TeamShape before = sheet.editing().getShape();
                assertTrue(before != TeamShape.FOUR_FOUR_TWO, "the default shape is not the side's");
                ((VisTextButton) find(sheet, PlayLikePanel.APPLY)).toggle();
                assertEquals(TeamShape.FOUR_FOUR_TWO, sheet.editing().getShape(), where + ": the side's shape");
                find(sheet, TacticSheetScreenTable.STATUS);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void the1890SheetIsStillTheNotchedOne(@TempDir Path dir) {
        SaveGame game = game(java.time.LocalDate.of(1890, 9, 6));
        Club club = game.getCurrentClub();
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, club, null);
        for (TacticCatalogue.Setting s : TacticCatalogue.loadDefault().settings()) {
            assertNull(sheet.findActor(ModernInstructionsPanel.PICK + s.id()), s.id());
        }
        find(sheet, TacticSheetScreenTable.STEP + "passing-combination");
        assertNull(sheet.findActor(SlotRolePanel.NAME));
        assertNull(sheet.findActor(SetPieceTakersPanel.NAME));
        assertNull(sheet.findActor(PlayLikePanel.NAME), "1888 keeps its own book (TAC66-30)");
    }

    @Test
    void aChoiceARoleAndANamedManSaveAndReload(@TempDir Path dir) {
        SaveGame game = game(java.time.LocalDate.of(1965, 9, 4));
        Club club = game.getCurrentClub();
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, club, null);
        pick(sheet, "tempo", "patient");
        // the first slot whose place offers a role
        TeamShape shape = TacticLibrary.active(club).getShape();
        int slot = -1;
        for (int s = 1; s < TeamShape.SLOTS && slot < 0; s++) {
            Position p = shape.slot(s);
            if (!RoleCatalogue.loadDefault().offered(p, 1965, null).isEmpty()) {
                slot = s;
            }
        }
        assertTrue(slot > 0, "a slot offers a role in 1965");
        ((VisTextButton) find(sheet, TacticSheetScreenTable.PLACE + slot)).toggle();
        VisSelectBox<?> roles = find(sheet, SlotRolePanel.PICK);
        assertTrue(roles.getItems().size >= 2);
        roles.setSelectedIndex(1);
        assertNotNull(find(sheet, SlotRolePanel.LINE));
        VisSelectBox<?> corner = find(sheet, SetPieceTakersPanel.CORNER);
        corner.setSelectedIndex(1);
        ((VisTextButton) find(sheet, TacticSheetScreenTable.SAVE)).toggle();

        assertEquals("patient", TacticLibrary.active(club).getStep("tempo"));
        String role = TacticLibrary.active(club).getRole(slot);
        assertNotNull(role);
        assertNotNull(TeamSheets.standing(club).getSetPieceTakers().getCornerTakerId());

        TacticSheetScreenTable again = new TacticSheetScreenTable(null);
        again.setFilesDir(dir.toFile());
        again.show(game, club, null);
        VisSelectBox<?> tempo = find(again, ModernInstructionsPanel.PICK + "tempo");
        assertEquals(TacticWords.text("tac_step_tempo_patient", true), tempo.getSelected().toString());
        assertFalse(((VisTextButton) find(again, TacticSheetScreenTable.PLACE + slot)).getText().toString()
                .isBlank());
        VisSelectBox<?> cornerAgain = find(again, SetPieceTakersPanel.CORNER);
        assertEquals(1, cornerAgain.getSelectedIndex());
    }
}
