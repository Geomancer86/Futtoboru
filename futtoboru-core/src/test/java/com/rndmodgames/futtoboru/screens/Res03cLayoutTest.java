package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.FirstSeasonCards;
import com.rndmodgames.futtoboru.ui.SideBySide;

/**
 * RES-03c: the History page in a club's first season shows its own record, founding, ground, results and honours and
 * uses 80% of a 1920x1080 stage; the plain match result has the line-ups beside the report from 1600 design pixels;
 * both are one column that does not clip at 1280.
 */
@Tag("slow")
class Res03cLayoutTest extends SaveScreenHarness {

    private int historyUse(int w, int h) {
        openScreen(w, h);
        open(GameScreenId.HISTORY);
        frame();
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        return ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, null);
    }

    @Test
    void firstSeasonHistoryHasItsCardsAndUsesTheStage() {
        int fhd = historyUse(1920, 1080);
        for (String name : List.of(FirstSeasonCards.RECORD, FirstSeasonCards.FACTS, FirstSeasonCards.RESULTS,
                FirstSeasonCards.HONOURS)) {
            assertNotNull(stage().getRoot().findActor(name), name + " is on the page");
        }
        assertTrue(fhd >= ScreenUsageTest.MIN_USE_PERCENT, "History (first season) uses " + fhd + "% at 1920x1080");
        historyUse(1280, 720);
        List<String> clipped = clippedByPanes(stage().getRoot());
        assertTrue(clipped.isEmpty(), "History clips at 1280x720: " + clipped);
    }

    @Test
    void plainResultHasTheLineupsBesideTheReportAtOneDotNinePanelsAndStacksAt1280() {
        openScreen(1920, 1080);
        screen.menuManager.showLatestMatchResult();
        frame();
        frame();
        Actor lineups = stage().getRoot().findActor("result-lineups");
        assertNotNull(lineups, "the line-ups card is on the plain result at 1920x1080");
        boolean beside = false;
        for (SideBySide pair : visible(stage().getRoot(), SideBySide.class)) {
            beside |= !pair.isStacked() && lineups.isDescendantOf(pair);
        }
        assertTrue(beside, "the line-ups sit beside the report");
        openScreen(1280, 720);
        screen.menuManager.showLatestMatchResult();
        frame();
        frame();
        assertEquals(List.of(), clippedByPanes(stage().getRoot()), "the plain result clips at 1280x720");
        assertFalse(stage().getRoot().findActor("result-lineups") != null
                && visible(stage().getRoot(), SideBySide.class).stream()
                        .anyMatch(p -> !p.isStacked() && stage().getRoot().findActor("result-lineups").isDescendantOf(p)),
                "no side-by-side line-ups at 1280");
    }
}
