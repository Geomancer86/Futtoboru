package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.review.WireframeSvg;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;
import com.rndmodgames.futtoboru.ui.TacticOverlay;

/** TACUI-DRAW: the board of the 1965 tactics screen carries the overlay of the steps chosen and fits 960x540 and 1280x720. */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TacticBoardOverlayLayoutTest extends ScreenHarness {

    @Test
    void theBoardDrawsTheChosenStepsAndTheScreenFitsBothSizes(@TempDir Path dir) throws Exception {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        game.setGameDate(LocalDate.of(1965, 9, 4).atTime(8, 0));
        Club club = game.getCurrentClub();
        for (float[] size : new float[][] { { 960, 540, 1 }, { 1280, 720, 1 } }) {
            Stage stage = stage();
            try {
                TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
                sheet.setFilesDir(dir.toFile());
                sheet.show(game, club, null);
                sheet.editing().setStep("cornerDefence", "zonal");
                sheet.editing().setStep("closing", "pressHigh");
                sheet.editing().setStep("backs", "offsideTrap");
                sheet.editing().setStep("corners", "farPost");
                sheet.show(game, club, null);
                place(stage, size, sheet);
                String where = where("overlay", size);
                assertFits(stage, sheet, where);
                TacticBoard board = sheet.findActor(TacticBoard.NAME);
                assertNotNull(board, where);
                TacticOverlay o = board.model().overlay();
                assertTrue(o.legend().containsAll(java.util.List.of("tb_ov_zonal", "tb_ov_press", "tb_ov_line",
                        "tb_ov_corner_far")), where + ": " + o.legend());
                Actor legend = sheet.findActor(TacticBoardPanel.OVERLAY_LEGEND);
                assertNotNull(legend, where + ": the legend line names what is drawn");
                assertTrue(legend.getWidth() > 0 && legend.getHeight() > 0, where);
                assertEquals(board.getWidth() > 0, true);
                Path out = Path.of("target", "tacui-draw");
                Files.createDirectories(out);
                Files.writeString(out.resolve("screen_" + (int) size[0] + "x" + (int) size[1] + ".svg"),
                        WireframeSvg.of(stage, (int) size[0], (int) size[1], "#222"));
            } finally {
                stage.dispose();
            }
        }
    }
}
