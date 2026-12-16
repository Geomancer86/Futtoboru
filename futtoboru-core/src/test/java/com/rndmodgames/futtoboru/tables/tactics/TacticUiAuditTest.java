package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.SquadRow;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/**
 * TAC-UI-AUDIT: every planned player-facing tactics feature has its actor on the tactics screen, visible, in the 1888
 * book and the 1965 sheet at 1920x1080, and a save made before the board (no library, no tactic on the sheet, no
 * role/offset maps) opens the graphical board.
 */
@Tag("slow") // D111: 21 s, over the 2 s of a per-merge test
class TacticUiAuditTest extends ScreenHarness {

    private static final float[] FULL_HD = { 1920, 1080, 1.5f };

    /** on both sheets: the board and its panels, the library bar, gauges, results, the captain's book */
    private static final String[] BOTH = { TacticBoardPanel.NAME, TacticBoard.NAME, TacticBoard.DISC + 0,
            TacticBoard.DISC + 10, TacticBoardPanel.SQUAD_LIST,
            TacticBoardPanel.INSPECTOR_AREA, TacticBoardPanel.INSPECT_PLACE, TacticBoardPanel.INSPECT_DUTIES,
            TacticBoardPanel.UNDO, TacticBoardPanel.SAVE, TacticBoardPanel.SKINS, TacticBoardPanel.OPP,
            TacticBoardPanel.PHASES, TacticBoardPanel.ORDER + "corner", TacticBoardPanel.ORDER + "freekick",
            TacticBoardPanel.ORDER + "penalty", TacticBoardPanel.STRIP_AREA, TacticInstructionsStrip.NAME,
            TacticGaugesBar.NAME, TacticGaugesBar.UNDERSTANDING, TacticSheetScreenTable.FAMILIARITY,
            TacticSheetScreenTable.FIT, TacticSheetScreenTable.COMPLEXITY, TacticSheetScreenTable.CAPTAIN,
            TacticResultsPanel.NAME, ShapeRecordsPanel.NAME, CaptainsBookPanel.NAME, TacticSheetScreenTable.BAR,
            TacticSheetScreenTable.LIBRARY, TacticSheetScreenTable.SET_ACTIVE, TacticSheetScreenTable.NEW,
            TacticSheetScreenTable.SAVE, TacticSheetScreenTable.SAVE_AS, TacticSheetScreenTable.DELETE,
            TacticSheetScreenTable.RENAME, TacticSheetScreenTable.PRESETS, TacticSheetScreenTable.PRESET_LOAD,
            TacticSheetScreenTable.EXPORT, TacticSheetScreenTable.IMPORT, TacticSheetScreenTable.IMPORT_LIST,
            TacticSheetScreenTable.LEDGER, TacticSheetScreenTable.SETTINGS, TacticSheetScreenTable.SIDE,
            TacticSheetScreenTable.DETAIL, TacticSheetScreenTable.PLACE + 0, "uxp10.card" };
    /** the 1888 book: the notched steps and the instruction chips */
    private static final String[] BOOK_1888 = { TacticSheetScreenTable.STEP + "shape-wm",
            TacticSheetScreenTable.STEP + "passing-dribbling", TacticInstructionsStrip.CHIP + "shape-wm",
            TacticInstructionsStrip.WHY + "shape", TacticBoardPanel.INSPECT_COMMITTEE };
    /** the 1965 sheet: drop-downs with why and effect, a role per slot, takers, "Play like", the era's shapes */
    private static final String[] SHEET_1965 = { ModernInstructionsPanel.PICK + "shape",
            ModernInstructionsPanel.PICK + "tempo", ModernInstructionsPanel.PICK + "transition",
            ModernInstructionsPanel.PICK + "leadPlay", ModernInstructionsPanel.PICK + "corners",
            ModernInstructionsPanel.WHY + "shape", ModernInstructionsPanel.EFFECT + "shape",
            TacticBoardPanel.INSPECT_ROLE, SlotRolePanel.NAME, SlotRolePanel.PICK, PlayLikePanel.NAME,
            PlayLikePanel.PICK, PlayLikePanel.APPLY, SetPieceTakersPanel.NAME, SetPieceTakersPanel.CORNER,
            SetPieceTakersPanel.FREE_KICK, SetPieceTakersPanel.LONG_THROW, SetPieceTakersPanel.PENALTY,
            TacticInstructionsStrip.CHIP + "shape-fourFourTwo" };

    private TacticSheetScreenTable open(Stage stage, SaveGame game, Path dir) {
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, game.getCurrentClub(), null);
        place(stage, FULL_HD, sheet);
        return sheet;
    }

    private static void assertReachable(TacticSheetScreenTable sheet, String where, String... names) {
        List<String> missing = new ArrayList<>();
        for (String n : names) {
            Actor a = sheet.findActor(n);
            if (a == null || !shown(a)) {
                missing.add(n);
            }
        }
        assertTrue(missing.isEmpty(), where + ": not on the screen: " + missing);
    }

    private static boolean shown(Actor a) {
        for (Actor p = a; p != null; p = p.getParent()) {
            if (!p.isVisible()) {
                return false;
            }
        }
        return true;
    }

    @Test
    void the1888BookReachesEveryFeature(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        Stage stage = stage();
        try {
            TacticSheetScreenTable sheet = open(stage, game, dir);
            assertReachable(sheet, "1888", BOTH);
            assertReachable(sheet, "1888", BOOK_1888);
            assertTrue(sheet.findActor(PlayLikePanel.NAME) == null, "1888 has no 'Play like' (it is the 1965 sheet's)");
            assertTrue(!collect(sheet, SquadRow.class).isEmpty(), "the squad list has its rows (name, stars, fit)");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void the1965SheetReachesEveryFeature(@TempDir Path dir) {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
        Stage stage = stage();
        try {
            TacticSheetScreenTable sheet = open(stage, game, dir);
            assertReachable(sheet, "1965", BOTH);
            assertReachable(sheet, "1965", SHEET_1965);
            assertTrue(!collect(sheet, SquadRow.class).isEmpty(), "the squad list has its rows (name, stars, fit)");
        } finally {
            stage.dispose();
        }
    }

    /** the producer's bug of 9 Dec: a save from before the board opens the graphical board, not a blank screen */
    @Test
    void aSaveFromBeforeTheBoardOpensTheBoard(@TempDir Path dir) throws Exception {
        for (boolean modern : new boolean[] { false, true }) {
            SaveGame game = NewGameFixture.newGame(application);
            Club club = game.getCurrentClub();
            if (modern) {
                game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
            }
            // what a pre-board save has: no library, no active tactic, no stored sheet; a loaded save has null maps
            club.getTactics().clear();
            club.setActiveTacticId(null);
            club.setTeamSheet(null);
            Stage stage = stage();
            try {
                TacticSheetScreenTable sheet = open(stage, game, dir);
                assertReachable(sheet, "old save modern=" + modern, TacticBoardPanel.NAME, TacticBoard.NAME,
                        TacticBoard.DISC + 0, TacticBoardPanel.SQUAD_LIST, TacticGaugesBar.NAME,
                        TacticSheetScreenTable.LIBRARY);
                // a tactic read from JSON by Gson without its constructor has null role/offset maps and no shape
                com.rndmodgames.futtoboru.data.Tactic t = club.getTactics().get(0);
                for (String f : new String[] { "roles", "offsets", "shape", "settings", "notes" }) {
                    java.lang.reflect.Field field = com.rndmodgames.futtoboru.data.Tactic.class.getDeclaredField(f);
                    field.setAccessible(true);
                    field.set(t, null);
                }
                sheet.show(game, club, null);
                place(stage, FULL_HD, sheet);
                assertReachable(sheet, "old save, null maps, modern=" + modern, TacticBoardPanel.NAME, TacticBoard.NAME,
                        TacticBoard.DISC + 10);
                assertNotNull(sheet.findActor(TacticBoardPanel.INSPECT_PLACE));
            } finally {
                stage.dispose();
            }
        }
    }

    /** the real thing: the v0.6.1 save (written before the board) decoded as the load does, then the tactics screen */
    @Test
    void theV061SaveFileOpensTheBoard(@TempDir Path dir) throws Exception {
        NewGameFixture.newGame(application); // the game data the loader binds to
        SaveGame game;
        try (java.io.InputStream raw = getClass().getResourceAsStream("/saves/v0.6.1_1888-89_autumn.json.gz");
                java.io.InputStream in = new java.util.zip.GZIPInputStream(raw)) {
            com.rndmodgames.futtoboru.system.save.LoadResult r = com.rndmodgames.futtoboru.system.save.SaveCodec
                    .decode(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
            assertTrue(r.isLoaded(), r.toString());
            game = r.getGame();
        }
        Stage stage = stage();
        try {
            TacticSheetScreenTable sheet = open(stage, game, dir);
            assertReachable(sheet, "v0.6.1 save", BOTH);
            assertReachable(sheet, "v0.6.1 save", BOOK_1888);
        } finally {
            stage.dispose();
        }
    }
}
