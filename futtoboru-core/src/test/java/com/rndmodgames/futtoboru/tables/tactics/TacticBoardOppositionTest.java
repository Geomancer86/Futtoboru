package com.rndmodgames.futtoboru.tables.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.matchday.ScoutOrder;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.ui.TacticBoard;

/** TB-09: the next opponent's eleven on the board: from the scout report, unseen men without exact stars, read only. */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class TacticBoardOppositionTest extends ScreenHarness {

    private SaveGame game;
    private Club club;
    private Match next;

    private void fixture(boolean withReport) {
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        TeamSheets.standing(club);
        Club opp = null;
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (c != club && c.getPlayers().size() >= 11) {
                opp = c;
                break;
            }
        }
        next = new Match();
        next.setId(game.getIdAllocator().nextId());
        next.setHomeClubId(club.getId());
        next.setAwayClubId(opp.getId());
        next.setMatchDateTime(game.getGameDate().toLocalDate().plusDays(5).atTime(15, 30));
        for (Club c : List.of(club, opp)) {
            if (c.getScheduledMatches() == null) {
                c.setScheduledMatches(new java.util.ArrayList<>());
            }
            c.getScheduledMatches().add(next);
        }
        assertNotNull(HomeDashboard.nextMatch(club, game.getGameDate()));
        if (withReport) {
            List<Long> ids = TeamSheets.peek(opp).selectedIds();
            ScoutOrder o = new ScoutOrder(club.getId(), ScoutOrder.OPPONENT, null, opp.getId(), next.getId(), "s",
                    "Scout", game.getGameDate(), null);
            o.file(new ScoutOrder.Report(game.getGameDate(), null, null, "", List.of(ids.get(0)), null));
            game.getScoutOrders().add(o);
        }
    }

    @Test
    void withoutAScoutReportTheOverlayIsAMutedLine() {
        fixture(false);
        TacticBoard.Opposition o = TacticBoardModel.opposition(game, club, RandomSource.seeded(1));
        assertFalse(o.available());
        assertNotNull(o.why());
    }

    @Test
    void theReportGivesTheEleven_unseenMenCarryNoExactStars_theDangerManIsMarked() {
        fixture(true);
        TacticBoard.Opposition o = TacticBoardModel.opposition(game, club, RandomSource.seeded(1));
        assertTrue(o.available(), o.why());
        assertTrue(o.men().size() >= 1 && o.men().size() <= TeamShape.SLOTS);
        for (TacticBoard.Foe f : o.men()) {
            assertTrue(f.stars().seen() || (!f.stars().exact() && f.stars().lo() == 0), "unseen = no figures");
        }
        assertTrue(o.men().stream().anyMatch(TacticBoard.Foe::danger));
        assertEquals(1, o.men().stream().filter(TacticBoard.Foe::danger).count());
    }

    @Test
    void theGhostsStayInsideTheBoardAndTakeNoTouch() {
        fixture(true);
        TacticBoard.Opposition o = TacticBoardModel.opposition(game, club, RandomSource.seeded(1));
        for (float[] size : new float[][] { { 1280, 720, 1 }, { 960, 540, 1 } }) {
            Stage stage = stage();
            try {
                TacticBoard board = new TacticBoard(TacticBoardModel.of(new Tactic("t", null, TeamShape.FOUR_TWO_FOUR,
                        null), TeamSheets.standing(club), club, null));
                VisTable screen = new VisTable();
                screen.top().left();
                screen.add(board).left().top();
                place(stage, size, screen);
                board.setOpposition(o);
                board.invalidateHierarchy();
                board.validate();
                for (TacticBoard.Foe f : o.men()) {
                    Actor g = board.foe(f.slot());
                    assertNotNull(g);
                    assertEquals(com.badlogic.gdx.scenes.scene2d.Touchable.disabled, g.getTouchable());
                    assertTrue(g.getX() >= -0.5f && g.getY() >= -0.5f && g.getRight() <= board.getWidth() + 0.5f
                            && g.getTop() <= board.getHeight() + 0.5f, "foe " + f.slot() + " outside the board");
                }
                board.setOpposition(null);
                assertNull(board.opposition());
                assertNull(board.foe(o.men().get(0).slot()));
            } finally {
                stage.dispose();
            }
        }
    }
}
