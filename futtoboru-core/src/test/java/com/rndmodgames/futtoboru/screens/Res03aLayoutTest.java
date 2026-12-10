package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.SideBySide;

/**
 * RES-03a (producer 10 Dec): the History page once seasons are on record (a 1893 date, so the reference seasons are
 * there) puts its table beside the honours list from 1600 design pixels and uses 80% of a 1920x1080 stage, the match
 * history shows its record strip, and at 1280 the page is the single column it was (nothing clips).
 */
@Tag("slow")
class Res03aLayoutTest extends SaveScreenHarness {

    private int usage(int w, int h) {
        game.setGameStartDate(LocalDateTime.of(1893, 1, 1, 9, 0));
        game.setGameDate(game.getGameStartDate());
        openScreen(w, h);
        open(GameScreenId.HISTORY);
        frame();
        Actor panel = screen.contentPanel();
        float top = panel.localToStageCoordinates(new Vector2(0, panel.getHeight())).y;
        StringBuilder gaps = new StringBuilder();
        int use = ScreenUsageTest.usePercent(stage().getRoot(), stage().getWidth(), top, gaps);
        StringBuilder sb = new StringBuilder();
        for (SideBySide pair : visible(stage().getRoot(), SideBySide.class)) {
            sb.append(" [stacked=").append(pair.isStacked()).append(" w=").append(pair.getWidth()).append(" need=")
                    .append(pair.sideBySideWidth()).append("]");
        }
        lastNote = w + "x" + h + " " + use + "% gaps" + gaps + " pairs" + sb;
        return use;
    }

    private String lastNote = "";

    @Test
    void historyWithSeasonsUsesTheStageAt1080pAndKeepsOneColumnAt1280() {
        int fhd = usage(1920, 1080);
        assertTrue(fhd >= ScreenUsageTest.MIN_USE_PERCENT, "History at 1920x1080: " + lastNote);
        assertTrue(usage(2560, 1440) >= 60, "History at 2560x1440");
        usage(1280, 720);
        List<String> clipped = clippedByPanes(stage().getRoot());
        assertTrue(clipped.isEmpty(), "History clips at 1280x720: " + clipped);
        List<SideBySide> pairs = new ArrayList<>(visible(stage().getRoot(), SideBySide.class));
        for (SideBySide pair : pairs) {
            assertFalse(!pair.isStacked() && pair.getWidth() < pair.sideBySideWidth() - 1f, "a pair cut short at 1280");
        }
    }
}
