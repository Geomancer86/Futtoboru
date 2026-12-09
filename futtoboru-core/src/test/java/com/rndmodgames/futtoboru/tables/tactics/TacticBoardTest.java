package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.TacticBoard;

/** TB-01: the tactics board's slots come from the shape data, and it fits every size in 1888 and 1965. */
class TacticBoardTest extends ScreenHarness {

    private static final float[][] BOARD_SIZES = { { 1280, 720, 1 }, { 1920, 1080, 1.5f }, { 2560, 1440, 2 } };

    private static SaveGame game(LocalDate date) {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        game.setGameDate(date.atTime(8, 0));
        return game;
    }

    @Test
    void slotsComeFromTheShapeData() {
        SaveGame game = game(LocalDate.of(1888, 9, 8));
        Club club = game.getCurrentClub();
        for (TeamShape shape : TeamShape.values()) {
            Shape engine = TacticBoardModel.engineShape(shape);
            TacticBoard.Model model = TacticBoardModel.of(new Tactic("t", null, shape, null), null, club,
                    LocalDate.of(1888, 9, 8));
            assertEquals(TeamShape.SLOTS, model.slots().size(), shape.label());
            for (TacticBoard.Slot s : model.slots()) {
                assertEquals(engine.slot(s.index()).depth(), s.depth(), shape.label() + " depth " + s.index());
                assertEquals(engine.slot(s.index()).lateral(), s.lateral(), shape.label() + " lateral " + s.index());
                assertTrue(!s.place().isBlank(), shape.label() + " place word " + s.index());
            }
        }
    }

    @Test
    void placeWordsFollowTheEra() {
        Tactic old = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        Tactic modern = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        Club club = game(LocalDate.of(1888, 9, 8)).getCurrentClub();
        String half = TacticBoardModel.of(old, null, club, LocalDate.of(1888, 9, 8)).slots().get(3).place();
        String back = TacticBoardModel.of(modern, null, club, LocalDate.of(1965, 9, 4)).slots().get(1).place();
        assertTrue(half.toLowerCase().contains("half"), half);
        assertTrue(back.toLowerCase().contains("back"), back);
    }

    @Test
    void fitsEverySizeInTheTwoEras(@TempDir Path dir) {
        Object[][] cases = { { LocalDate.of(1888, 9, 8), TeamShape.TWO_THREE_FIVE },
                { LocalDate.of(1965, 9, 4), TeamShape.FOUR_TWO_FOUR } };
        for (Object[] c : cases) {
            LocalDate day = (LocalDate) c[0];
            TeamShape shape = (TeamShape) c[1];
            SaveGame game = game(day);
            Club club = game.getCurrentClub();
            for (float[] size : BOARD_SIZES) {
                Stage stage = stage();
                try {
                    Tactic t = new Tactic("t", null, shape, null);
                    TacticBoard board = new TacticBoard(TacticBoardModel.of(t, TeamSheets.standing(club), club, day));
                    VisTable screen = new VisTable();
                    screen.top().left();
                    screen.add(board).left().top();
                    place(stage, size, screen);
                    String where = where(day.getYear() + " " + shape.label(), size);
                    assertFits(stage, screen, where);
                    List<Actor> discs = new ArrayList<>();
                    for (int i = 0; i < TeamShape.SLOTS; i++) {
                        Actor disc = board.findActor(TacticBoard.DISC + i);
                        assertNotNull(disc, where + " disc " + i);
                        discs.add(disc);
                        assertTrue(disc.getX() >= -EPS && disc.getY() >= -EPS
                                && disc.getRight() <= board.getWidth() + EPS && disc.getTop() <= board.getHeight() + EPS,
                                where + ": disc " + i + " outside the board");
                        Label man = board.findActor(TacticBoard.MAN + i);
                        assertTrue(man.getWidth() > 10f, where + ": name of disc " + i + " has no room");
                    }
                    for (int i = 0; i < discs.size(); i++) {
                        for (int j = i + 1; j < discs.size(); j++) {
                            assertTrue(!overlap(discs.get(i), discs.get(j)), where + ": disc " + i + " overlaps " + j);
                        }
                    }
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    @Test
    void theTacticsScreenShowsTheBoardInThePickedShape(@TempDir Path dir) {
        SaveGame game = game(LocalDate.of(1888, 9, 8));
        TacticSheetScreenTable sheet = new TacticSheetScreenTable(null);
        sheet.setFilesDir(dir.toFile());
        sheet.show(game, game.getCurrentClub(), null);
        TacticBoard board = sheet.findActor(TacticBoard.NAME);
        assertNotNull(board);
        assertEquals("2-3-5", board.model().shape());
    }

    private static boolean overlap(Actor a, Actor b) {
        Vector2 pa = a.localToStageCoordinates(new Vector2(0, 0));
        Vector2 pb = b.localToStageCoordinates(new Vector2(0, 0));
        Rectangle ra = new Rectangle(pa.x, pa.y, a.getWidth(), a.getHeight());
        Rectangle rb = new Rectangle(pb.x, pb.y, b.getWidth(), b.getHeight());
        float w = Math.min(ra.x + ra.width, rb.x + rb.width) - Math.max(ra.x, rb.x);
        float h = Math.min(ra.y + ra.height, rb.y + rb.height) - Math.max(ra.y, rb.y);
        return w > 1 && h > 1;
    }
}
