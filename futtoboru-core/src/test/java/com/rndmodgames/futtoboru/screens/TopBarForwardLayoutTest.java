package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;
import com.rndmodgames.futtoboru.tables.main.FindBox;

/**
 * FIX-TOPBAR (D31): at 960x540 the top bar asked for more than the window and squeezed Forward to nothing. Forward and
 * the primary action now keep their whole width and take a real click at 960x540, 1280x720 and 2560x1440; the Find box
 * gives way first (a search icon that opens the field), then the date takes its short form.
 */
@Tag("slow")
class TopBarForwardLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 960, 540 }, { 1280, 720 }, { 2560, 1440 } };

    @Test
    void forwardAndTheActionKeepTheirWidthAndTakeAClick() {
        for (int[] size : WINDOWS) {
            String where = size[0] + "x" + size[1];
            openScreen(size[0], size[1]);
            MainGameMenuTable bar = bar();
            bar.setForwardButtonVisible(true);
            frame();
            assertTrue(bar.getMinWidth() <= bar.getWidth() + 0.5f, where + ": the bar needs " + bar.getMinWidth()
                    + " of " + bar.getWidth());
            Actor forward = find("nav-forward");
            assertNotNull(forward, where + ": Forward");
            assertWhole(forward, where + " Forward");
            assertTakesAClick(forward, where + " Forward");
            Actor primary = button("continue_game");
            assertNotNull(primary, where + ": Continue");
            assertWhole(primary, where + " Continue");
            assertTakesAClick(primary, where + " Continue");
            noErrors(where);
        }
    }

    @Test
    void theFindIconOpensTheFieldWhenTheBarIsShort() {
        openScreen(960, 540);
        MainGameMenuTable bar = bar();
        bar.setForwardButtonVisible(true);
        frame();
        FindBox box = bar.findBox();
        assertTrue(box.isCompact(), "the Find box gave way to its icon at 960 (step " + bar.room() + ")");
        assertFalse(box.isFieldShown(), "the field waits for a click");
        Actor icon = find(FindBox.ICON);
        assertNotNull(icon, "the search icon is on the bar");
        assertWhole(icon, "search icon");
        click(icon);
        frame();
        assertTrue(box.isFieldShown(), "a click on the icon opens the field");
        Actor focus = stage().getKeyboardFocus();
        assertTrue(focus instanceof VisTextField, "the cursor is in the field: "
                + (focus == null ? null : focus.getClass().getName() + " in " + focus.getParent()));
        float right = focus.localToStageCoordinates(new Vector2(focus.getWidth(), 0)).x;
        assertTrue(right <= stage().getWidth() + EPS, "the field is inside the window: " + right);
        noErrors("find icon");
    }

    @Test
    void wideWindowsKeepTheFieldAndTheLongDate() {
        openScreen(2560, 1440);
        MainGameMenuTable bar = bar();
        frame();
        assertFalse(bar.findBox().isCompact(), "2560: the Find field stays in the bar");
        assertTrue(bar.findBox().isFieldShown(), "2560: the field shows");
        assertTrue(bar.room() == 0, "2560: nothing gives way (step " + bar.room() + ")");
    }

    private MainGameMenuTable bar() {
        return (MainGameMenuTable) screen.windowParts()[1];
    }

    private static void assertWhole(Actor a, String what) {
        assertTrue(a.isVisible(), what + " is shown");
        float pref = ((com.badlogic.gdx.scenes.scene2d.utils.Layout) a).getPrefWidth();
        assertTrue(a.getWidth() >= pref - 0.5f, what + " is squeezed: " + a.getWidth() + " of " + pref);
        float left = a.localToStageCoordinates(new Vector2(0, 0)).x;
        float right = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
        assertTrue(left >= -EPS && right <= a.getStage().getWidth() + EPS, what + " spans " + left + ".." + right);
        // and inside the window's height: the top bar used to sit above the top edge at 960x540 (the menu's height)
        float bottom = a.localToStageCoordinates(new Vector2(0, 0)).y;
        float top = a.localToStageCoordinates(new Vector2(0, a.getHeight())).y;
        assertTrue(bottom >= -EPS && top <= a.getStage().getHeight() + EPS, what + " rises " + bottom + ".." + top
                + " of " + a.getStage().getHeight());
    }

    /** the point at the actor's centre hits it (nothing lies over it) */
    private void assertTakesAClick(Actor a, String what) {
        Vector2 c = a.localToStageCoordinates(new Vector2(a.getWidth() / 2f, a.getHeight() / 2f));
        Actor hit = stage().hit(c.x, c.y, true);
        assertNotNull(hit, what + ": nothing under its centre");
        assertTrue(hit == a || hit.isDescendantOf(a), what + ": its centre hits " + hit);
    }

    /** a real press and release at the actor's centre, through the stage's input */
    private void click(Actor a) {
        assertTakesAClick(a, "click target");
        Stage stage = stage();
        Vector2 c = a.localToStageCoordinates(new Vector2(a.getWidth() / 2f, a.getHeight() / 2f));
        Vector2 screenAt = stage.stageToScreenCoordinates(new Vector2(c));
        assertTrue(stage.touchDown((int) screenAt.x, (int) screenAt.y, 0, 0), "the press lands in the window at "
                + screenAt);
        stage.touchUp((int) screenAt.x, (int) screenAt.y, 0, 0);
        assertSame(stage, a.getStage());
    }
}
