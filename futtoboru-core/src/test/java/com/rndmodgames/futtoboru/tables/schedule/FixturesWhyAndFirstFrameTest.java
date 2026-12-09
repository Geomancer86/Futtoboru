package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * REV65-14, headless at 1280x720 and 960x540: the Fixtures screen says in one line who drew the list (the clubs among
 * themselves in 1888, the League's committee later, from the dated era data), and fills the panel's width on its very
 * first frame (one layout pass, no click needed).
 */
@Tag("slow")
class FixturesWhyAndFirstFrameTest extends ScreenHarness {

    private static final float[][] WINDOWS = { { 1280, 720, 1 }, { 960, 540, 1 } };

    @Test
    void whyLineNamesWhoDrewTheList() {
        assertTrue(!EraRules.fixturesDrawn(LocalDateTime.of(1889, 3, 10, 9, 0).toLocalDate(), null));
        assertTrue(EraRules.fixturesDrawn(LocalDateTime.of(1965, 9, 4, 9, 0).toLocalDate(), null));
        assertEquals("fixtures_why_arranged", ScheduleScreenTable.whyKey(false));
        assertEquals("fixtures_why_drawn", ScheduleScreenTable.whyKey(true));
        SaveGame save = TransferDeadlineCalendarTest.leagueWorld(application);
        for (boolean drawn : new boolean[] { false, true }) {
            save.setGameDate(drawn ? LocalDateTime.of(1965, 9, 4, 9, 0) : LocalDateTime.of(1889, 3, 10, 9, 0));
            for (float[] size : WINDOWS) {
                Stage stage = stage();
                try {
                    ScheduleScreenTable screen = new ScheduleScreenTable(application);
                    screen.setCurrentClub(save.getCurrentClub());
                    screen.updateDynamicComponents();
                    place(stage, size, screen);
                    String where = where("fixtures why " + (drawn ? "drawn" : "arranged"), size);
                    Label why = screen.findActor(ScheduleScreenTable.WHY_LINE);
                    assertNotNull(why, where);
                    assertEquals(LanguageModLoader.getValue(ScheduleScreenTable.whyKey(drawn)), why.getText().toString(),
                            where);
                    if (!drawn) {
                        String text = why.getText().toString().toLowerCase();
                        assertTrue(!text.contains("computer") && !text.contains("schedule"), where + ": period words");
                    }
                    assertFits(stage, screen, where);
                } finally {
                    stage.dispose();
                }
            }
        }
    }

    @Test
    void theScreenFillsTheWidthOnTheFirstFrame() {
        SaveGame save = TransferDeadlineCalendarTest.leagueWorld(application);
        save.setGameDate(LocalDateTime.of(1889, 3, 10, 9, 0));
        for (float[] size : WINDOWS) {
            Stage stage = stage();
            try {
                ScheduleScreenTable screen = new ScheduleScreenTable(application);
                screen.setCurrentClub(save.getCurrentClub());
                screen.updateDynamicComponents();
                com.badlogic.gdx.utils.viewport.ScreenViewport viewport =
                        (com.badlogic.gdx.utils.viewport.ScreenViewport) stage.getViewport();
                viewport.update((int) size[0], (int) size[1], true);
                float gap = UiTheme.size("game.gap");
                Table root = new Table();
                root.setFillParent(true);
                root.add(screen).grow().pad(gap).padLeft(UiTheme.size("game.nav.w") + 3 * gap);
                stage.addActor(root);
                root.validate(); // ONE pass: the first frame
                String where = where("fixtures first frame", size);
                ScrollPane pane = collect(screen, ScrollPane.class).get(0);
                assertTrue(pane.getWidth() >= screen.getWidth() - EPS, where + ": pane " + pane.getWidth() + " of " + screen.getWidth());
                assertTrue(pane.isScrollY(), where + ": the bar's lane is reserved from the first frame");
                assertEquals(pane.getWidth() - pane.getScrollBarWidth(), pane.getActor().getWidth(), 4f,
                        where + ": the page fills the pane beside the bar");
            } finally {
                stage.dispose();
            }
        }
    }
}
