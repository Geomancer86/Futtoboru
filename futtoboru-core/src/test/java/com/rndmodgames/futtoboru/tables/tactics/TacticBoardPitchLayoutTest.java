package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.PitchGeometry;
import com.rndmodgames.futtoboru.ui.PitchTexture;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.TacticBoardSkins;

/**
 * TB-R1: the tactics screen at 1280x720, 1920x1080 and 2560x1440 shows the full pitch with the eleven places spread over
 * it, and saves the board (pitch texture plus the discs where the layout put them) to target/tb-r1/ for the producer
 * to compare with the mock. A headless run has no GL, so the picture is composed in software from the same render code.
 */
class TacticBoardPitchLayoutTest extends ScreenHarness {

    private static final float[][] SCREENS = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };

    @Test
    void theFullPitchFitsEverySizeAndTheShapeSpreadsOverIt(@TempDir Path dir) throws Exception {
        for (float[] size : SCREENS) {
            for (LocalDate day : new LocalDate[] { LocalDate.of(1888, 9, 8), LocalDate.of(1965, 9, 4) }) {
                SaveGame game = NewGameFixture.newGame(application);
                TeamSheets.standing(game.getCurrentClub());
                game.setGameDate(day.atTime(8, 0));
                Club club = game.getCurrentClub();
                Stage stage = stage();
                try {
                    TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
                    sheet.setFilesDir(dir.toFile());
                    sheet.show(game, club, null);
                    place(stage, size, sheet);
                    String where = where(day.toString(), size);
                    assertFits(stage, sheet, where);
                    TacticBoard board = sheet.findActor(TacticBoard.NAME);
                    assertNotNull(board, where);
                    String era = TacticBoardSkins.shipped().forEra(day).id();
                    assertEquals(era, board.skin().id(), where + ": the era's skin is the default");
                    PitchGeometry.Fit f = board.fit();
                    assertEquals(68f / 105f, f.pitchW() / f.pitchH(), 1e-3, where + ": real proportions");
                    assertTrue(f.pitchH() > 0.8f * board.getHeight() - 1, where + ": the pitch fills the board");
                    double lowest = 1e9, highest = -1e9;
                    for (TacticBoard.Slot s : board.model().slots()) {
                        Actor disc = board.findActor(TacticBoard.DISC + s.index());
                        float cy = disc.getY() + disc.getHeight() / 2f;
                        lowest = Math.min(lowest, cy);
                        highest = Math.max(highest, cy);
                        assertTrue(disc.getX() >= -EPS && disc.getRight() <= board.getWidth() + EPS
                                && disc.getY() >= -EPS && disc.getTop() <= board.getHeight() + EPS,
                                where + " disc " + s.index());
                    }
                    assertTrue(lowest < f.y(PitchGeometry.AREA_DEPTH + 6f), where + ": the keeper stands near his own box");
                    assertTrue(highest > f.y(52.5f), where + ": the front line is in the far half");
                    for (String skin : new String[] { "pitch", "chalkboard", "magnetic" }) {
                        board.setSkin(TacticBoardSkins.shipped().byId(skin));
                        save(board, size, day, skin);
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    private static void save(TacticBoard board, float[] size, LocalDate day, String skin) throws Exception {
        float k = size[2];
        int w = Math.round(board.getWidth() * k), h = Math.round(board.getHeight() * k);
        Pixmap pm = PitchTexture.render(board.skin(), w, h);
        try {
            Color rim = board.skin().discRim().color();
            Color fill = board.skin().discFill() != null ? board.skin().discFill().color()
                    : new Color(0.15f, 0.2f, 0.45f, 1f);
            for (TacticBoard.Slot s : board.model().slots()) {
                Actor d = board.findActor(TacticBoard.DISC + s.index());
                int cx = Math.round((d.getX() + d.getWidth() / 2f) * k);
                int cy = h - 1 - Math.round((d.getY() + d.getHeight() / 2f) * k);
                int r = Math.round(Math.min(d.getWidth(), d.getHeight()) * k / 2f);
                pm.setColor(rim);
                pm.fillCircle(cx, cy, r);
                pm.setColor(fill);
                pm.fillCircle(cx, cy, Math.max(1, r - Math.max(2, Math.round(k * 2))));
            }
            File out = new File("target/tb-r1/tactics-" + (int) size[0] + "x" + (int) size[1] + "-" + day.getYear()
                    + "-" + skin + ".png");
            out.getParentFile().mkdirs();
            PixmapIO.writePNG(Gdx.files.absolute(out.getAbsolutePath()), pm);
            assertTrue(out.length() > 500, out.getPath());
        } finally {
            pm.dispose();
        }
    }
}
