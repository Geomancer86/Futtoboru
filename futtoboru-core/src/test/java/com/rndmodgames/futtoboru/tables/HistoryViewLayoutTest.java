package com.rndmodgames.futtoboru.tables;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.history.HistoryScreenTable;

/**
 * FIX-HISTORY, headless (D46): after View on a row the detail shows that row and sits inside the viewport of the
 * scroll pane, at 960x540 and 1280x720; the filters narrow the list.
 */
@Tag("slow")
class HistoryViewLayoutTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 960, 540, 1 }, { 1280, 720, 1 } };

    private SaveGame save;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        save = NewGameFixture.newGame(application);
        save.setGameStartDate(LocalDateTime.of(1893, 1, 1, 9, 0));
        save.setGameDate(save.getGameStartDate());
    }

    private static Button named(Group root, String name) {
        for (Button b : collect(root, Button.class)) {
            if (name.equals(b.getName())) {
                return b;
            }
        }
        return null;
    }

    private static Actor detail(Group root) {
        for (Actor a : collect(root, Actor.class)) {
            if (HistoryScreenTable.DETAIL.equals(a.getName())) {
                return a;
            }
        }
        return null;
    }

    @Test
    void viewShowsTheChosenRowInTheViewport() {
        var data = application.getSession().database().getGameData();
        List<HistoryEntry> winners = HistoryProvider.winners(HistoryProvider.forGame(save, data));
        assertTrue(winners.size() > 2, "reference seasons before 1893");
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                HistoryScreenTable screen = new HistoryScreenTable(application);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("history view", size);
                // the last row that has a detail: far down the list, so the scroll has to move
                int n = -1;
                for (int i = 0; i < winners.size(); i++) {
                    if (!winners.get(i).table.isEmpty() || !winners.get(i).ties.isEmpty()) {
                        n = i;
                    }
                }
                Button view = named(screen, HistoryScreenTable.VIEW_PREFIX + n);
                assertNotNull(view, where + ": the View button of row " + n);
                HistoryEntry row = winners.get(n);
                press(view);
                settle(stage);
                Actor detail = detail(screen);
                assertNotNull(detail, where + ": the detail");
                ScrollPane pane = collect(screen, ScrollPane.class).get(0);
                assertEquals(0f, pane.getScrollY(), EPS, where + ": the pane shows the top, where the detail is");
                Vector2 top = detail.localToStageCoordinates(new Vector2(0, detail.getHeight()));
                Vector2 paneTop = pane.localToStageCoordinates(new Vector2(0, pane.getHeight()));
                Vector2 paneBottom = pane.localToStageCoordinates(new Vector2(0, 0));
                assertTrue(top.y <= paneTop.y + EPS && top.y >= paneBottom.y,
                        where + ": the detail starts inside the viewport (" + top.y + " in " + paneBottom.y + ".."
                                + paneTop.y + ")");
                String shown = text(screen);
                assertTrue(shown.contains(row.season + " " + row.competition + " - "),
                        where + ": the detail is the chosen row " + row);
                assertTrue(named(screen, HistoryScreenTable.VIEW_PREFIX + n).isDisabled(), where + ": the chosen row's View is the one in force");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theCupFilterLeavesOnlyCups() {
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                HistoryScreenTable screen = new HistoryScreenTable(application);
                screen.updateDynamicComponents();
                place(stage, size, screen);
                String where = where("history cups", size);
                Button cups = named(screen, HistoryScreenTable.KIND_PREFIX + HistoryProvider.Kind.CUP.name());
                assertNotNull(cups, where + ": the cup filter");
                press(cups);
                settle(stage);
                assertTrue(named(screen, HistoryScreenTable.KIND_PREFIX + HistoryProvider.Kind.CUP.name()).isDisabled(), where + ": the filter in force");
                assertFalse(text(screen).contains("Football League"), where + ": no league row under the cup filter");
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }
}
