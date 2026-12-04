package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.fail;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.club.TrainingScreenTable;

/**
 * FIX-TRAINUI (D31, headless): the Training page's content fits inside its content panel at 1280x720 and 2560x1440.
 *
 * <p>The page is held in a scroll pane whose sideways scrolling is off (it scrolls down only), so a body wider than
 * the panel cannot scroll: a centre-aligned grid wider than the panel spills its left columns OVER the left nav
 * (the producer's playtest bug). {@link SaveScreenHarness#assertFits} cannot see this because it skips everything
 * inside a scroll pane; this test walks the page's own table and asserts every actor sits inside that table's
 * (panel-width) span, left-anchored, at both sizes.
 */
@Tag("slow")
class TrainingFitLayoutTest extends SaveScreenHarness {

    private static final int[][] BOTH = { { 1280, 720 }, { 2560, 1440 } };
    private static final float EDGE = 1f;

    /** the widest the page gets: methods affordable (prices shown), a trainer market with men out of work */
    private void richState() {
        Club mine = game.getCurrentClub();
        mine.setClubBalance(new BigDecimal("9000"));
    }

    @Test
    void theTrainingPageFitsItsPanelLeftAnchoredAtBothSizes() {
        richState();
        for (int[] size : BOTH) {
            openScreen(size[0], size[1]);
            open(GameScreenId.TRAINING);
            TrainingScreenTable page = page();
            float[] area = stageSpan(page);
            List<String> offenders = new ArrayList<>();
            for (Actor a : visible(page, Actor.class)) {
                if (a == page || a.getWidth() <= 0 || a.getHeight() <= 0) {
                    continue;
                }
                float[] span = stageSpan(a);
                if (span[0] < area[0] - EDGE || span[1] > area[1] + EDGE) {
                    offenders.add(describe(a) + " spans " + Math.round(span[0]) + ".." + Math.round(span[1])
                            + " outside the panel " + Math.round(area[0]) + ".." + Math.round(area[1]));
                }
            }
            if (!offenders.isEmpty()) {
                fail(size[0] + "x" + size[1] + ": Training content spills past its panel:\n  "
                        + String.join("\n  ", offenders));
            }
        }
    }

    private TrainingScreenTable page() {
        List<TrainingScreenTable> pages = visible(stage().getRoot(), TrainingScreenTable.class);
        if (pages.isEmpty()) {
            fail("the Training page table is not on the stage");
        }
        return pages.get(0);
    }

    /** an actor's left and right edge in stage coordinates */
    private static float[] stageSpan(Actor a) {
        float left = a.localToStageCoordinates(new Vector2(0, 0)).x;
        float right = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
        return new float[] { left, right };
    }
}
