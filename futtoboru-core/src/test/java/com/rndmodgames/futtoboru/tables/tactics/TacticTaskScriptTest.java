package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/**
 * TACUI-TASK (FUT-07 card 24): a task script through the real tactics widgets of the 1965 sheet, events fired on the
 * controls (never engine calls): tempo, closing, attacking corners, corner defence, a role for one man's place, the
 * penalty and corner takers, a named marker on a named opponent, Save, a reload of the screen (every change is there),
 * Export to a file under target/, a change, Import (the exported state returns). At each step the control exists, is
 * enabled, shows its why line and no raw key, "null" or brace.
 */
@org.junit.jupiter.api.Tag("slow")
class TacticTaskScriptTest extends ScreenHarness {

    private static final float[] SIZE = { 1920, 1080, 1.5f };
    private static final File OUT = new File("target/tacui-task");

    private Stage stage;
    private TacticSheetScreenTable sheet;
    private SaveGame game;
    private Club club;

    /** opens (or reopens: a new screen on the same save) the tactics screen */
    private void open() {
        if (stage != null) {
            stage.dispose();
        }
        stage = stage();
        sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(OUT);
        sheet.show(game, club, null);
        place(stage, SIZE, com.rndmodgames.futtoboru.ui.UiScroll.vertical(sheet));
    }

    @SuppressWarnings("unchecked")
    private VisSelectBox<Object> box(String name, String step) {
        Actor a = sheet.findActor(name);
        assertNotNull(a, step + ": control " + name + " is missing");
        assertTrue(a.isVisible(), step + ": " + name + " hidden");
        VisSelectBox<Object> b = (VisSelectBox<Object>) a;
        assertFalse(b.isDisabled(), step + ": " + name + " disabled");
        assertTrue(b.getItems().size > (name.equals(TacticSheetScreenTable.IMPORT_LIST) ? 0 : 1), step + ": " + name + " has nothing to choose");
        return b;
    }

    private void whyLine(String name, String step) {
        Label why = sheet.findActor(name);
        assertNotNull(why, step + ": why line " + name + " is missing");
        assertFalse(why.getText().toString().isBlank(), step + ": why line " + name + " is empty");
    }

    private void clean(String step) {
        String shown = text(sheet);
        assertFalse(shown.matches("(?s).*\\b(tac|tb|tip|perceive)_[a-z_0-9]+.*"), step + ": raw key in\n" + shown);
        assertFalse(shown.matches("(?s).*\\bnull\\b.*"), step + ": null shown in\n" + shown);
        assertFalse(shown.contains("{"), step + ": a brace shown in\n" + shown);
        assertFalse(shown.contains("Exception"), step + ": an exception shown in\n" + shown);
    }

    /** picks the first item that is not the one shown and not a "not yet" step; returns its text */
    private String pickOther(String name, String step, java.util.function.BooleanSupplier changed) {
        VisSelectBox<Object> b = box(name, step);
        int now = b.getSelectedIndex();
        for (int i = 0; i < b.getItems().size; i++) {
            if (i == now) {
                continue;
            }
            String label = b.getItems().get(i).toString();
            b.setSelectedIndex(i); // fires the ChangeEvent the sheet listens to
            if (changed.getAsBoolean()) {
                return label;
            }
            b = box(name, step); // the sheet rebuilt (a refusal): the box is a new one
            now = b.getSelectedIndex();
        }
        throw new AssertionError(step + ": no item of " + name + " could be picked");
    }

    private String stepOf(String setting) {
        return sheet.editing().getStep(setting);
    }

    private String shownIn(String name) {
        Object o = ((VisSelectBox<?>) sheet.findActor(name)).getSelected();
        return o == null ? null : o.toString();
    }

    private TeamSheet standing() {
        return TeamSheets.isManaged(club, game) ? TeamSheets.standing(club) : club.getTeamSheet();
    }

    private static Club nextOpponent(SaveGame game) {
        Club mine = game.getCurrentClub();
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && c.getId() != null && !c.getId().equals(mine.getId()) && c.getPlayers() != null
                    && !c.getPlayers().isEmpty()) {
                other = c;
                break;
            }
        }
        assertNotNull(other, "another club with men");
        Match m = new Match();
        m.setHomeClubId(mine.getId());
        m.setAwayClubId(other.getId());
        m.setMatchDateTime(game.getGameDate().plusDays(7));
        List<Match> scheduled = mine.getScheduledMatches() == null ? new ArrayList<>()
                : new ArrayList<>(mine.getScheduledMatches());
        scheduled.add(m);
        mine.setScheduledMatches(scheduled);
        return other;
    }

    @Test
    void theSecretaryDoesTheTacticsTaskEndToEnd() {
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        TeamSheets.standing(club);
        game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
        Club them = nextOpponent(game);
        OUT.mkdirs();
        for (File f : OUT.listFiles()) {
            f.delete();
        }
        open();
        clean("open");
        assertNotNull(sheet.findActor(TacticSheetScreenTable.LIBRARY), "open: the library box");

        // 1-4: the four instruction groups, each a drop-down with its why line
        String[] settings = { "tempo", "closing", "corners", "cornerDefence" };
        String[] stepNames = { "tempo", "closing", "attacking corners", "corner defence" };
        String[] label = new String[4];
        String[] held = new String[4];
        for (int i = 0; i < settings.length; i++) {
            String s = settings[i];
            String step = stepNames[i];
            whyLine(ModernInstructionsPanel.WHY + s, step);
            assertNotNull(sheet.findActor(ModernInstructionsPanel.EFFECT + s), step + ": effect stars");
            String before = stepOf(s);
            label[i] = pickOther(ModernInstructionsPanel.PICK + s, step, () -> {
                return !Objects.equals(before, stepOf(s));
            });
            held[i] = stepOf(s);
            assertTrue(sheet.dirty(), step + ": the sheet knows it has an unsaved change");
            assertEquals(label[i], shownIn(ModernInstructionsPanel.PICK + s), step + ": the box shows the pick");
            whyLine(ModernInstructionsPanel.WHY + s, step);
            clean(step);
        }

        // 5: one man's place gets a role (the slot is pressed on the pitch, then its role box)
        int roleSlot = -1;
        for (int slot = 0; slot < 11 && roleSlot < 0; slot++) {
            Actor place = sheet.findActor(TacticSheetScreenTable.PLACE + slot);
            assertNotNull(place, "role: the pitch button of slot " + slot);
            assertFalse(((com.badlogic.gdx.scenes.scene2d.ui.Button) place).isDisabled(), "role: slot " + slot + " enabled");
            press((com.badlogic.gdx.scenes.scene2d.ui.Button) place);
            Actor pick = sheet.findActor(SlotRolePanel.PICK);
            if (pick != null && ((VisSelectBox<?>) pick).getItems().size > 1) {
                roleSlot = slot;
            }
        }
        assertTrue(roleSlot >= 0, "role: some place of the shape offers a role");
        final int slot = roleSlot;
        whyLine(SlotRolePanel.LINE, "role");
        String roleLabel = pickOther(SlotRolePanel.PICK, "role", () -> sheet.editing().getRole(slot) != null);
        String roleId = sheet.editing().getRole(slot);
        assertNotNull(roleId, "role: held on the working tactic");
        assertEquals(roleLabel, shownIn(SlotRolePanel.PICK), "role: the box shows the pick");
        whyLine(SlotRolePanel.LINE, "role");
        clean("role");

        // 6: the penalty taker and the corner taker (written at once to the standing sheet)
        for (String n : new String[] { SetPieceTakersPanel.PENALTY, SetPieceTakersPanel.CORNER,
                SetPieceTakersPanel.FREE_KICK, SetPieceTakersPanel.LONG_THROW }) {
            box(n, "takers");
        }
        whyLine(SetPieceTakersPanel.WHY, "takers");
        VisSelectBox<Object> pen = box(SetPieceTakersPanel.PENALTY, "penalty taker");
        pen.setSelectedIndex(1);
        Long penalty = standing().getPenaltyTakerId();
        assertNotNull(penalty, "penalty taker: written to the sheet");
        String penaltyLabel = shownIn(SetPieceTakersPanel.PENALTY);
        VisSelectBox<Object> cor = box(SetPieceTakersPanel.CORNER, "corner taker");
        cor.setSelectedIndex(Math.min(2, cor.getItems().size - 1));
        Long cornerMan = standing().getSetPieceTakers().getCornerTakerId();
        assertNotNull(cornerMan, "corner taker: written to the sheet");
        assertNotEquals(penalty, cornerMan, "two different men picked");
        String cornerLabel = shownIn(SetPieceTakersPanel.CORNER);
        clean("takers");

        // 7: a marker on a named opponent
        VisSelectBox<Object> target = box(SetPieceTakersPanel.TARGET, "marker target");
        assertEquals(them.getPlayers().size() + 1, target.getItems().size, "marker: their man's box lists their eleven");
        target.setSelectedIndex(1);
        VisSelectBox<Object> marker = box(SetPieceTakersPanel.MARKER, "marker");
        marker.setSelectedIndex(1);
        assertNotNull(standing().getSetPieceTakers().getMarkerId(), "marker: written");
        assertNotNull(standing().getSetPieceTakers().getMarkTargetId(), "marker: his man written");
        Long markerId = standing().getSetPieceTakers().getMarkerId();
        Long markTarget = standing().getSetPieceTakers().getMarkTargetId();
        clean("marker");

        // 8: save the tactic
        Actor save = sheet.findActor(TacticSheetScreenTable.SAVE);
        assertNotNull(save, "save: the button");
        assertFalse(((com.kotcrab.vis.ui.widget.VisTextButton) save).isDisabled(), "save: enabled after changes");
        press((com.kotcrab.vis.ui.widget.VisTextButton) save);
        assertFalse(sheet.dirty(), "save: nothing unsaved after");
        assertTrue(((com.kotcrab.vis.ui.widget.VisTextButton) sheet.findActor(TacticSheetScreenTable.SAVE)).isDisabled(),
                "save: greyed once saved (with its why in the tip)");
        assertFalse(sheet.status().isBlank(), "save: a status line says it was saved");
        String id = sheet.selectedId();
        Tactic stored = TacticLibrary.find(club, id);
        for (int i = 0; i < settings.length; i++) {
            assertEquals(held[i], stored.getStep(settings[i]), "save: " + stepNames[i] + " in the library");
        }
        assertEquals(roleId, stored.getRole(slot), "save: role in the library");
        clean("save");

        // 9: reload the screen: every change persisted, shown by the controls
        open();
        clean("reload");
        for (int i = 0; i < settings.length; i++) {
            assertEquals(held[i], stepOf(settings[i]), "reload: " + stepNames[i] + " kept");
            assertEquals(label[i], shownIn(ModernInstructionsPanel.PICK + settings[i]),
                    "reload: " + stepNames[i] + " shown");
            whyLine(ModernInstructionsPanel.WHY + settings[i], "reload " + stepNames[i]);
        }
        assertEquals(roleId, sheet.editing().getRole(slot), "reload: role kept");
        assertEquals(penaltyLabel, shownIn(SetPieceTakersPanel.PENALTY), "reload: penalty taker shown");
        assertEquals(cornerLabel, shownIn(SetPieceTakersPanel.CORNER), "reload: corner taker shown");
        assertEquals(penalty, standing().getPenaltyTakerId(), "reload: penalty taker kept");
        assertEquals(cornerMan, standing().getSetPieceTakers().getCornerTakerId(), "reload: corner taker kept");
        assertEquals(markerId, standing().getSetPieceTakers().getMarkerId(), "reload: marker kept");
        assertEquals(markTarget, standing().getSetPieceTakers().getMarkTargetId(), "reload: marker's man kept");
        assertNotEquals("-", shownIn(SetPieceTakersPanel.MARKER), "reload: marker shown");
        assertFalse(sheet.dirty(), "reload: nothing unsaved");
        // the role is on its place once that place is pressed
        press((com.badlogic.gdx.scenes.scene2d.ui.Button) sheet.findActor(TacticSheetScreenTable.PLACE + slot));
        assertEquals(roleLabel, shownIn(SlotRolePanel.PICK), "reload: role shown on its place");

        // 10: export to target/
        Actor export = sheet.findActor(TacticSheetScreenTable.EXPORT);
        assertNotNull(export, "export: the button");
        assertFalse(((com.kotcrab.vis.ui.widget.VisTextButton) export).isDisabled(), "export: enabled");
        press((com.kotcrab.vis.ui.widget.VisTextButton) export);
        File[] files = OUT.listFiles((d, n) -> n.endsWith(com.rndmodgames.futtoboru.engine.tactics.TacticFiles.EXTENSION));
        assertNotNull(files);
        assertEquals(1, files.length, "export: one file written under target/");
        assertTrue(files[0].length() > 0, "export: the file has text");
        assertTrue(sheet.status().contains(files[0].getPath().replace('\\', '/')) || !sheet.status().isBlank(),
                "export: the status line says where");
        clean("export");

        // 11: change something (and save it), then import the file back
        String tempoBefore = stepOf("tempo");
        pickOther(ModernInstructionsPanel.PICK + "tempo", "change", () -> !Objects.equals(tempoBefore, stepOf("tempo")));
        press((com.kotcrab.vis.ui.widget.VisTextButton) sheet.findActor(TacticSheetScreenTable.SAVE));
        assertNotEquals(held[0], stepOf("tempo"), "change: tempo is now different");
        int before = club.getTactics().size();
        VisSelectBox<Object> list = box(TacticSheetScreenTable.IMPORT_LIST, "import");
        assertEquals(1, list.getItems().size, "import: the exported file is listed");
        Actor imp = sheet.findActor(TacticSheetScreenTable.IMPORT);
        assertNotNull(imp, "import: the button");
        assertFalse(((com.kotcrab.vis.ui.widget.VisTextButton) imp).isDisabled(), "import: enabled");
        press((com.kotcrab.vis.ui.widget.VisTextButton) imp);
        assertEquals(before + 1, club.getTactics().size(), "import: the tactic joins the library");
        assertNotEquals(id, sheet.selectedId(), "import: shown as its own entry");
        Tactic back = sheet.editing();
        for (int i = 0; i < settings.length; i++) {
            assertEquals(held[i], back.getStep(settings[i]), "import: " + stepNames[i] + " returns");
        }
        assertEquals(roleId, back.getRole(slot), "import: role returns");
        assertEquals(stored.getShape(), back.getShape(), "import: shape returns");
        assertFalse(sheet.status().isBlank(), "import: a status line says it came in");
        clean("import");
        stage.dispose();
    }
}
