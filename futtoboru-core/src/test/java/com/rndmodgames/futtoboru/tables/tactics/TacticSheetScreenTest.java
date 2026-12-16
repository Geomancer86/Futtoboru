package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticFiles;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * TAC-04 / TAC-09, headless: the tactic sheet fits a 1280x720 window beside the game's left menu (and the same at 2x
 * on 2560x1440) with no overlapping widgets; a step press edits the copy and Save puts it on the team sheet; the
 * library's New / Save as / Rename / Delete / Put in force; a preset loads as a copy; a file exported and imported
 * comes back the same.
 */
@Tag("slow") // D111: 12 s, over the 2 s of a per-merge test
class TacticSheetScreenTest extends BaseTest {

    private static final float EPS = 0.5f;
    /** width, height, UI scale */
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

    /** siblings of every table must not overlap (buttons' own insides are not looked into) */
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
                    out.add(where + ": " + describe(kids.get(i)) + " overlaps " + describe(kids.get(j)));
                }
            }
        }
        for (Actor c : kids) {
            if (c instanceof Group cg) {
                noOverlaps(cg, where, out);
            }
        }
    }

    private static String describe(Actor a) {
        if (a instanceof Label l) {
            return "label \"" + l.getText() + "\"";
        }
        if (a instanceof VisTextButton b) {
            return "button \"" + b.getText() + "\"";
        }
        return a.getClass().getSimpleName() + (a.getName() != null ? " " + a.getName() : "");
    }

    private static SaveGame game() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheets.standing(club);
        return game;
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

    @Test
    void theSheetFitsTheWindowWithoutOverlaps(@TempDir Path dir) {
        SaveGame game = game();
        Club club = game.getCurrentClub();
        for (float[] size : SIZES) {
            Stage stage = stage(size);
            try {
                String where = (int) size[0] + "x" + (int) size[1];
                TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
                sheet.setFilesDir(dir.toFile());
                sheet.show(game, club, null);
                // the game's frame: the left menu, a gap, then the screen
                float available = stage.getWidth() - UiTheme.size("game.nav.w") - 3 * UiTheme.size("game.gap");
                Table frame = new Table();
                frame.setFillParent(true);
                frame.top().left();
                frame.add(sheet).top().left().padLeft(UiTheme.size("game.nav.w") + 2 * UiTheme.size("game.gap"));
                stage.addActor(frame);
                validate(frame);
                validate(frame);
                assertEquals(1280, stage.getWidth(), EPS, where + ": the same logical size at both scales");
                assertTrue(sheet.getPrefWidth() > available / 2, where + ": laid out (" + sheet.getPrefWidth() + ")");
                assertTrue(sheet.getPrefWidth() <= available, where + ": " + sheet.getPrefWidth() + " wide, "
                        + available + " available");
                List<String> overlaps = new ArrayList<>();
                noOverlaps(sheet, where, overlaps);
                assertTrue(overlaps.isEmpty(), String.join("\n", overlaps));
                for (TacticCatalogue.Setting s : TacticCatalogue.loadDefault().settings()) {
                    boolean settingShown = TacticWords.shown(s, 1888, false, false);
                    for (TacticCatalogue.Step st : s.steps()) {
                        String name = TacticSheetScreenTable.STEP + s.id() + "-" + st.id();
                        // TAC65-11: the 1958-70 steps and settings are not in the 1888 book
                        if (!settingShown || !TacticWords.shown(st, false, null, false, false)) {
                            assertNull(sheet.findActor(name), name + " is not in the 1888 book");
                            continue;
                        }
                        VisTextButton b = find(sheet, name);
                        assertTrue(b.getWidth() > 0, st.ref());
                    }
                }
                for (String n : new String[] { TacticSheetScreenTable.FIT, TacticSheetScreenTable.COMPLEXITY,
                        TacticSheetScreenTable.CAPTAIN, com.rndmodgames.futtoboru.tables.squad.FamiliarityLine.WORD_NAME }) {
                    Label l = find(sheet, n);
                    assertFalse(l.getText().toString().isBlank(), n);
                }
                find(sheet, TacticSheetScreenTable.FAMILIARITY); // TAC-06's familiarity line
                find(sheet, TacticSheetScreenTable.LEDGER); // TAC-10's record of the systems
                for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
                    find(sheet, TacticSheetScreenTable.PLACE + slot);
                }
                // an era-gated step is greyed in 1888
                TacticCatalogue.Step always = TacticCatalogue.loadDefault().step("rushKeeper", "always");
                if (!always.allowedIn(1888)) {
                    assertTrue(((VisTextButton) find(sheet, TacticSheetScreenTable.STEP + "rushKeeper-always"))
                            .isDisabled());
                }
            } finally {
                stage.dispose();
            }
        }
    }

    /** TAC65-11: the 1965 tactics book fits 1280x720 and 960x540, reads in 1965 words, and Overlap reaches the sheet */
    @Test
    void the1965BookFitsReadsInItsWordsAndTheFullBacksStepReachesTheSheet(@TempDir Path dir) {
        SaveGame game = game();
        Club club = game.getCurrentClub();
        game.setGameDate(java.time.LocalDate.of(1965, 9, 4).atTime(8, 0));
        String modernMidfield = com.rndmodgames.localization.LanguageModLoader.getValue("tac_set_winghalves_modern");
        String oldWingHalves = com.rndmodgames.localization.LanguageModLoader.getValue("tac_set_winghalves");
        float[][] sizes = { { 1280, 720, 1 }, { 960, 540, 1 } };
        for (float[] size : sizes) {
            Stage stage = stage(size);
            try {
                String where = "1965 " + (int) size[0] + "x" + (int) size[1];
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
                // the fit pane gives a screen exactly its width: the sheet's narrowest must fit (FIX-FITPANE)
                assertTrue(sheet.getMinWidth() <= available + EPS, where + ": " + sheet.getMinWidth()
                        + " at its narrowest, " + available + " available");
                float right = sheet.localToStageCoordinates(new Vector2(available, 0)).x;
                List<String> outside = new ArrayList<>();
                List<Actor> all = new ArrayList<>();
                actors(sheet, all);
                for (Actor a : all) {
                    if ((a instanceof Label || a instanceof Button) && a.isVisible() && a.getWidth() > 0
                            && a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x > right + 1) {
                        outside.add(describe(a));
                    }
                }
                assertTrue(outside.isEmpty(), where + ": past the panel's right edge: " + outside);
                List<String> overlaps = new ArrayList<>();
                noOverlaps(sheet, where, overlaps);
                assertTrue(overlaps.isEmpty(), String.join("\n", overlaps));

                // the full-backs' setting and the 1965 shapes are in the book; the 1891 step is not
                // TAC66-13: the modern sheet picks steps from drop-downs
                find(sheet, ModernInstructionsPanel.PICK + "fullBacks");
                find(sheet, ModernInstructionsPanel.PICK + "shape");
                assertNull(sheet.findActor(TacticSheetScreenTable.STEP + "shape-fourTwoFour"), where);
                com.kotcrab.vis.ui.widget.VisSelectBox<?> rush = find(sheet, ModernInstructionsPanel.PICK + "rushKeeper");
                for (Object item : rush.getItems()) {
                    assertFalse(item.toString().equals(com.rndmodgames.localization.LanguageModLoader.getValue(
                            TacticCatalogue.loadDefault().step("rushKeeper", "always").labelKey())), where);
                }

                // the words: the 1965 labels, no 1888-only word on any label or button
                List<String> texts = new ArrayList<>();
                texts(sheet, texts);
                assertTrue(texts.contains(modernMidfield), where + ": " + modernMidfield);
                assertFalse(texts.contains(oldWingHalves), where + ": no " + oldWingHalves);
                List<String> old = new ArrayList<>();
                for (String text : texts) {
                    for (java.util.regex.Pattern p : com.rndmodgames.futtoboru.ui.PeriodWordsGuardTest.OLD_ONLY) {
                        if (p.matcher(text).find()) {
                            old.add(text);
                        }
                    }
                }
                assertTrue(old.isEmpty(), where + ": 1888 words on the 1965 book: " + old);
            } finally {
                stage.dispose();
            }
        }
        // Overlap reaches the tactic on the team sheet
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, club, null);
        TacticSheetModernTest.pick(sheet, "fullBacks", "overlap");
        press(sheet, TacticSheetScreenTable.SAVE);
        assertEquals("overlap", TacticLibrary.active(club).getStep("fullBacks"));
        assertEquals("overlap", club.getTeamSheet().getTactic().getStep("fullBacks"));
    }

    private static void actors(Actor a, List<Actor> out) {
        out.add(a);
        if (a instanceof Group g && !(a instanceof Button)) {
            for (Actor c : g.getChildren()) {
                actors(c, out);
            }
        }
    }

    private static void texts(Actor a, List<String> out) {
        if (a instanceof Label l && a.isVisible()) {
            out.add(l.getText().toString());
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                texts(c, out);
            }
        }
    }

    @Test
    void editingSavingAndTheLibrary(@TempDir Path dir) throws Exception {
        SaveGame game = game();
        Club club = game.getCurrentClub();
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, club, null);
        assertEquals(club.getActiveTacticId(), sheet.selectedId());
        assertTrue(club.getTeamSheet().hasTactic(), "the standing sheet carries the tactic in force");

        // a step press edits the copy only; Save writes it and the sheet takes it
        press(sheet, TacticSheetScreenTable.STEP + "wings-toWings");
        assertTrue(sheet.dirty());
        assertNull(TacticLibrary.active(club).getStep("wings"), "not saved yet");
        press(sheet, TacticSheetScreenTable.SAVE);
        assertFalse(sheet.dirty());
        assertEquals("toWings", TacticLibrary.active(club).getStep("wings"));
        assertEquals("toWings", club.getTeamSheet().getTactic().getStep("wings"));

        // a place note: a press cycles the notes of that kind of place
        int rightWing = -1;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            if (club.getTeamSheet().getShape().slot(s) == Position.RIGHT_WING) {
                rightWing = s;
            }
        }
        press(sheet, TacticSheetScreenTable.PLACE + rightWing);
        assertEquals("middleEarly", sheet.editing().getNote(Position.RIGHT_WING));
        press(sheet, TacticSheetScreenTable.SAVE);

        // Save as, Rename, Put in force, Delete
        String first = sheet.selectedId();
        press(sheet, TacticSheetScreenTable.SAVE_AS);
        String copy = sheet.selectedId();
        assertNotEquals(first, copy);
        assertEquals(2, club.getTactics().size());
        com.kotcrab.vis.ui.widget.VisTextField name = find(sheet, TacticSheetScreenTable.NAME_FIELD);
        name.setText("Heavy ground");
        press(sheet, TacticSheetScreenTable.RENAME);
        assertEquals("Heavy ground", TacticLibrary.find(club, copy).getName());
        press(sheet, TacticSheetScreenTable.STEP + "passing-longRushes");
        press(sheet, TacticSheetScreenTable.SET_ACTIVE);
        assertEquals(copy, club.getActiveTacticId());
        assertEquals("longRushes", club.getTeamSheet().getTactic().getStep("passing"), "saved and in force");
        press(sheet, TacticSheetScreenTable.DELETE);
        assertEquals(1, club.getTactics().size());
        assertEquals(first, club.getActiveTacticId(), "the one in force passes to the one left");
        assertTrue(((VisTextButton) find(sheet, TacticSheetScreenTable.DELETE)).isDisabled(), "never the last");

        // New
        press(sheet, TacticSheetScreenTable.NEW);
        assertEquals(2, club.getTactics().size());
        assertTrue(TacticLibrary.find(club, sheet.selectedId()).isPlain());

        // a preset loads as a copy
        sheet.loadPreset("olympic-long-passing");
        Tactic olympic = TacticLibrary.find(club, sheet.selectedId());
        assertEquals("longRushes", olympic.getStep("passing"));
        assertEquals(3, club.getTactics().size());

        // export, then import: the same tactic comes back as a new library entry
        press(sheet, TacticSheetScreenTable.EXPORT);
        List<File> files = TacticFiles.list(dir.toFile());
        assertEquals(1, files.size(), sheet.status());
        sheet.importFrom(files.get(0));
        Tactic back = TacticLibrary.find(club, sheet.selectedId());
        assertEquals(4, club.getTactics().size());
        assertEquals(olympic.getSettings(), back.getSettings());
        assertEquals(olympic.getName(), back.getName());

        // a file naming an unknown step is refused, nothing added
        File bad = dir.resolve("bad.tactic.json").toFile();
        Files.writeString(bad.toPath(), "{\"format\":\"futtoboru-tactic\",\"version\":1,\"catalogue\":1,"
                + "\"name\":\"Bad\",\"shape\":\"twoThreeFive\",\"steps\":{\"passing\":\"tikiTaka\"}}",
                StandardCharsets.UTF_8);
        sheet.importFrom(bad);
        assertEquals(4, club.getTactics().size());
        assertTrue(sheet.status().contains("tikiTaka"), sheet.status());
    }
}
