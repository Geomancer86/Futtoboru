package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MenuEntries;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;

/**
 * TB-10: the producer could not find the board (it sat behind a button on the team sheet). It is now on top of the
 * player's team sheet and a menu entry of its own; another club's read-only sheet shows no board.
 */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class TeamSheetBoardTest extends BaseTest {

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
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static Stage stage(int w, int h) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(w, h, true);
        return stage;
    }

    private static void validate(Actor a) {
        if (a instanceof Layout) {
            ((Layout) a).validate();
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                validate(c);
            }
        }
    }

    private static TacticBoardPanel panelIn(Actor a) {
        if (a instanceof TacticBoardPanel p) {
            return p;
        }
        if (a instanceof Group g) {
            for (Actor c : g.getChildren()) {
                TacticBoardPanel p = panelIn(c);
                if (p != null) {
                    return p;
                }
            }
        }
        return null;
    }

    @Test
    void theNextOpponentToggleIsOpenWhenTheClubHasAScoutReport() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        Club opp = null;
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            if (c != club && c.getPlayers().size() >= 11) {
                opp = c;
                break;
            }
        }
        com.rndmodgames.futtoboru.data.Match m = new com.rndmodgames.futtoboru.data.Match();
        m.setId(game.getIdAllocator().nextId());
        m.setHomeClubId(club.getId());
        m.setAwayClubId(opp.getId());
        m.setMatchDateTime(game.getGameDate().toLocalDate().plusDays(5).atTime(15, 30));
        for (Club c : java.util.List.of(club, opp)) {
            if (c.getScheduledMatches() == null) {
                c.setScheduledMatches(new java.util.ArrayList<>());
            }
            c.getScheduledMatches().add(m);
        }
        com.rndmodgames.futtoboru.data.matchday.ScoutOrder o = new com.rndmodgames.futtoboru.data.matchday.ScoutOrder(
                club.getId(), com.rndmodgames.futtoboru.data.matchday.ScoutOrder.OPPONENT, null, opp.getId(), m.getId(),
                "s", "Scout", game.getGameDate(), null);
        o.file(new com.rndmodgames.futtoboru.data.matchday.ScoutOrder.Report(game.getGameDate(), null, null, "",
                java.util.List.of(), null));
        game.getScoutOrders().add(o);
        Stage stage = stage(1280, 720);
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            editor.setFillParent(true);
            stage.addActor(editor);
            editor.setLawsDate(LocalDate.of(1888, 9, 8));
            editor.setGame(game);
            editor.setRandom(com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(1));
            editor.show(club, sheet, true, null);
            validate(stage.getRoot());
            com.kotcrab.vis.ui.widget.VisTextButton b = stage.getRoot().findActor(TacticBoardPanel.OPP);
            assertNotNull(b, "the toggle");
            assertTrue(!b.isDisabled(), "open: the club has a scout report");
            assertNull(stage.getRoot().findActor(TacticBoardPanel.OPP_WHY), "no false reason line");
        } finally {
            stage.dispose();
        }
    }

    @Test
    void theBoardSitsOnTopOfThePlayersSheetAndFitsTheWindow() {
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        TeamSheet sheet = TeamSheets.standing(club);
        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Stage stage = stage(size[0], size[1]);
            try {
                TeamSheetEditor editor = new TeamSheetEditor();
                editor.setFillParent(true);
                stage.addActor(editor);
                editor.setLawsDate(LocalDate.of(1888, 9, 8));
                editor.setGame(game);
                editor.show(club, sheet, true, null);
                validate(stage.getRoot());
                validate(stage.getRoot());
                Actor board = stage.getRoot().findActor(TeamSheetEditor.BOARD_NAME);
                assertNotNull(board, size[0] + ": the board on the player's sheet");
                TacticBoardPanel panel = panelIn(board);
                assertNotNull(panel, "the shared board panel");
                Vector2 left = board.localToStageCoordinates(new Vector2(0, 0));
                assertTrue(left.x >= -0.5f && left.x + panel.getWidth() <= size[0] + 0.5f,
                        size[0] + "x" + size[1] + ": the board inside the width: " + left.x + "+" + panel.getWidth());
                // the board is the first thing on the sheet: nothing of the sheet sits above it
                float boardTop = left.y + board.getHeight();
                for (Actor c : editor.getChildren()) {
                    boolean primary = c.getName() != null && c.getName().startsWith("team-sheet-primary"); // UXP-22: the primary action and its why line head the sheet
                    if (c != board && !primary) {
                        Vector2 at = c.localToStageCoordinates(new Vector2(0, 0));
                        assertTrue(at.y + c.getHeight() <= boardTop - board.getHeight() + 0.5f,
                                "the board on top, " + c + " sits above it");
                    }
                }

                // another club's sheet (read-only) shows no board
                editor.show(club, sheet, false, null);
                validate(stage.getRoot());
                assertNull(stage.getRoot().findActor(TeamSheetEditor.BOARD_NAME), "no board on a read-only sheet");
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void tacticsIsAMenuEntryOfItsOwn() {
        assertTrue(MenuEntries.forProfession(true).stream().anyMatch(e -> e.screen() == GameScreenId.TACTICS));
        assertEquals(GameScreenId.TACTICS, MenuEntries.entryScreenFor(GameScreenId.TACTICS));
    }
}
