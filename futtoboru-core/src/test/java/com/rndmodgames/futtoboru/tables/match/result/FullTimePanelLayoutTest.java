package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-27, headless at 1280x720 and 2560x1440: the full-time panel has one primary "Back to the desk" button under the
 * score card, inside the window and above the details; a match after extra time says "after extra time" and carries the
 * a.e.t. tag; a match in ninety minutes has neither.
 */
@Tag("slow")
class FullTimePanelLayoutTest extends ScreenHarness {

    private EngineTestWorld world;
    private Match match;

    @BeforeEach
    void world() {
        GameOptions.reset();
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
        Club home = world.club(0);
        Club away = world.club(1);
        home.setName("Preston North End");
        away.setName("Everton");
        match = world.leagueMatch(home, away);
        match.setMatchDateTime(LocalDateTime.of(1888, 12, 8, 15, 0));
        EngineTestWorld.score(match, 3, 2);
        home.getScheduledMatches().remove(match);
        away.getScheduledMatches().remove(match);
        home.getPlayedMatches().add(match);
        away.getPlayedMatches().add(match);
    }

    private MatchResultScreenTable result(Stage stage, float[] size) {
        MatchResultScreenTable screen = new MatchResultScreenTable(application);
        screen.setSelectedMatch(match);
        screen.updateDynamicComponents();
        place(stage, size, screen);
        return screen;
    }

    @Test
    void oneObviousPrimaryButtonUnderTheScoreCard() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = where("full time", size);
                MatchResultScreenTable screen = result(stage, size);
                VisTextButton next = screen.findActor(MatchResultScreenTable.NEXT_NAME);
                assertNotNull(next, where + ": the next button");
                assertEquals(LanguageModLoader.getValue("pol27_back_desk"), next.getText().toString(), where);
                assertSame(VisUI.getSkin().get(UiTheme.style("button.primary"), VisTextButton.VisTextButtonStyle.class),
                        next.getStyle(), where + ": the theme's primary style");
                assertFalse(next.isDisabled(), where);
                float[] b = bounds(next);
                assertTrue(b[0] >= -EPS && b[2] <= stage.getWidth() + EPS, where + ": inside the window width");
                float[] board = bounds(screen.findActor("result-scoreboard"));
                assertTrue(b[3] <= board[1] + EPS, where + ": under the score card, not over it");
                assertTrue(b[1] >= board[1] - stage.getHeight(), where);
                assertEveryButtonListens(screen, where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aMatchAfterExtraTimeSaysSoAndCarriesTheTag() {
        match.setExtraTime(true);
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                String where = where("full time a.e.t.", size);
                MatchResultScreenTable screen = result(stage, size);
                Label tag = screen.findActor(MatchResultScreenTable.AET_TAG_NAME);
                assertNotNull(tag, where + ": the a.e.t. tag");
                assertEquals("a.e.t.", tag.getText().toString(), where);
                assertTrue(text(screen).contains("Preston North End won after extra time"), where);
                assertFits(stage, screen, where);
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void aMatchInNinetyMinutesHasNoTag() {
        Stage stage = stage();
        try {
            MatchResultScreenTable screen = result(stage, SIZES[0]);
            assertNull(screen.findActor(MatchResultScreenTable.AET_TAG_NAME));
            assertTrue(text(screen).contains("Preston North End won"));
            assertFalse(text(screen).contains("after extra time"));
        } finally {
            stage.dispose();
        }
    }
}
