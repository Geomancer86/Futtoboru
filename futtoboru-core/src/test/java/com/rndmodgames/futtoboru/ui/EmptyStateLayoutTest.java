package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.tables.ScreenHarness;

/** QOL2-U6: the empty state sits top-left in its list, its line keeps a readable width, its button works. */
class EmptyStateLayoutTest extends ScreenHarness {

    private static final String WHY = "A club advertises a secretary's post when it falls vacant; each advert takes "
            + "applications until its deadline. Look again as the days pass.";

    @Test
    void sitsTopLeftAndFitsAtEverySize() {
        for (float[] size : SIZES) {
            Stage stage = stage();
            try {
                VisTable screen = new VisTable();
                VisTable list = new VisTable(true);
                EmptyState state = new EmptyState("No posts are open", WHY, "Job Board", () -> { });
                EmptyState.into(list, state);
                screen.add(list).grow();
                place(stage, size, screen);
                float x = state.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0)).x;
                float panelLeft = list.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0, 0)).x;
                assertTrue(x - panelLeft < 40f * Math.max(1f, size[2]) + 1f, where("left", size) + ": x " + x);
                float top = list.getTop() - (state.getY() + state.getHeight());
                assertTrue(top < 40f * Math.max(1f, size[2]) + 1f, where("top", size) + ": gap " + top);
                assertTrue(state.getWidth() >= 150f, where("width", size) + ": " + state.getWidth());
                assertTrue(state.getHeight() < size[1] / 2f, where("height", size) + ": " + state.getHeight());
                assertTrue(state.getRight() <= size[0] / size[2], where("right", size));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void theActionRunsAndIsOptional() {
        int[] picked = { 0 };
        EmptyState with = new EmptyState("Title", "Why", "Go", () -> picked[0]++);
        assertNotNull(with.findActor(EmptyState.ACTION_NAME));
        ((com.kotcrab.vis.ui.widget.VisTextButton) with.findActor(EmptyState.ACTION_NAME)).toggle();
        assertEquals(1, picked[0]);
        assertNull(new EmptyState("Title", "Why", null, null).findActor(EmptyState.ACTION_NAME));
    }
}
