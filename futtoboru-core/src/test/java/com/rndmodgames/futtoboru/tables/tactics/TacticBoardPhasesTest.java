package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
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

/** TB-07: the phases view shows the engine's own spots (Shape.Anchors), read only. */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class TacticBoardPhasesTest extends ScreenHarness {

    private static final LocalDate DAY = LocalDate.of(1965, 9, 4);

    private Club club() {
        SaveGame game = NewGameFixture.newGame(application);
        TeamSheets.standing(game.getCurrentClub());
        game.setGameDate(DAY.atTime(8, 0));
        return game.getCurrentClub();
    }

    @Test
    void phaseSpotsOfA424MatchTheAnchors() {
        Club club = club();
        TacticBoard.Model m = TacticBoardModel.of(new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null), null, club, DAY);
        Shape engine = Shape.FOUR_TWO_FOUR;
        assertTrue(m.hasPhases());
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            TacticBoard.PhaseSpot p = m.phases().get(i);
            Shape.Slot slot = engine.slot(i);
            assertEquals(engine.anchors().depth(i, slot, Shape.Phase.DEFEND), p.defendDepth(), 1e-9, "depth " + i);
            assertEquals(engine.anchors().lateral(i, slot, Shape.Phase.ATTACK), p.attackLateral(), 1e-9, "lat " + i);
        }
        // the wingers (slots 7 and 10) drop and the full backs (1, 4) tuck in without the ball
        assertTrue(m.phases().get(7).defendDepth() < m.slots().get(7).depth());
        assertTrue(Math.abs(m.phases().get(1).defendLateral()) < Math.abs(m.slots().get(1).lateral()));
    }

    @Test
    void shapesWithoutAnchorsHaveNoPhasesAndKeepTheirPlaces() {
        Club club = club();
        TacticBoard.Model m = TacticBoardModel.of(new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null), null, club, DAY);
        assertTrue(!m.hasPhases());
        TacticBoard board = new TacticBoard(m);
        board.setView(TacticBoard.View.DEFEND);
        assertEquals(TacticBoard.View.SHAPE, board.view());
    }

    @Test
    void theDefendingViewMovesTheDiscsAndStaysInsideTheBoard() {
        Club club = club();
        Stage stage = stage();
        try {
            TacticBoard board = new TacticBoard(TacticBoardModel.of(new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null),
                    TeamSheets.standing(club), club, DAY));
            VisTable screen = new VisTable();
            screen.top().left();
            screen.add(board).left().top();
            place(stage, new float[] { 1280, 720, 1 }, screen);
            Actor wing = board.disc(7);
            float shapeY = wing.getY();
            board.setView(TacticBoard.View.DEFEND);
            board.invalidateHierarchy();
            board.validate();
            assertNotNull(wing);
            assertTrue(wing.getY() < shapeY, "the winger drops without the ball");
            for (int i = 0; i < TeamShape.SLOTS; i++) {
                Actor d = board.disc(i);
                assertTrue(d.getX() >= -EPS && d.getY() >= -EPS && d.getRight() <= board.getWidth() + EPS
                        && d.getTop() <= board.getHeight() + EPS, "disc " + i + " outside the board");
            }
        } finally {
            stage.dispose();
        }
    }
}
