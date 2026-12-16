package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.rndmodgames.futtoboru.menu.topmenu.MainGameMenuTable;

/**
 * QOL2-U1: the top bar on the longest state (match day, negative balance) at 1280x720 and 2560x1440: the balance and the
 * next-fixture line are never cut short (the club name gives way first), the actions overflow into a "..." menu when
 * short of room, and no two blocks of the bar overlap.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class TopBarOverflowLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };

    @Test
    void theBalanceAndTheDateNeverTruncateOnTheLongestState() {
        for (int[] size : WINDOWS) {
            openScreen(size[0], size[1]);
            game.getCurrentClub().setClubBalance(new BigDecimal("-12345.675"));
            toTheMatchDay();
            MainGameMenuTable bar = (MainGameMenuTable) screen.windowParts()[1];
            String where = "match day " + size[0];
            assertWhole(bar.balanceLine(), where + " balance");
            assertWhole(bar.fixtureLine(), where + " fixture");
            assertTrue(bar.getMinWidth() <= bar.getWidth() + 0.5f, where + ": the bar needs " + bar.getMinWidth()
                    + " of " + bar.getWidth());
            assertNoOverlap(bar, where);
            assertFits(where);
            // the primary action is always there; the other one is there or in the "..." menu
            assertNotNull(button("play_match_and_continue"), where + ": the primary action shows");
            boolean both = button("match_preview") != null;
            assertTrue(both || button("topbar_more") != null, where + ": Match Preview is on the bar or in the overflow");
            noErrors(where);
        }
    }

    @Test
    void continueStateKeepsTheFactsWhole() {
        for (int[] size : WINDOWS) {
            openScreen(size[0], size[1]);
            game.getCurrentClub().setClubBalance(new BigDecimal("-99999.995"));
            ((MainGameMenuTable) screen.windowParts()[1]).setMainContainerButton();
            for (int k = 0; k < 5; k++) {
                screen.render(0.1f);
            }
            MainGameMenuTable bar = (MainGameMenuTable) screen.windowParts()[1];
            assertWhole(bar.balanceLine(), "continue " + size[0] + " balance");
            assertWhole(bar.fixtureLine(), "continue " + size[0] + " fixture");
            assertNoOverlap(bar, "continue " + size[0]);
            assertNotNull(button("continue_game"), "Continue shows");
            // QOL2 after-tour: the tour showed "PREST..." at 1280; the date shortens below 1600 so the name reads whole
            Label name = labelWithText(bar, game.getCurrentClub().getName());
            assertNotNull(name, "the club name is on the bar");
            // below 1600 stage units (1280, and 2560 at 2x) most of it ("Preston Nort..."), wider all of it
            float share = bar.getStage().getWidth() < 1600 ? 0.75f : 1f;
            assertTrue(name.getWidth() >= name.getPrefWidth() * share - 0.5f, "continue " + size[0] + " club name: "
                    + name.getWidth() + " of " + name.getPrefWidth());
        }
    }

    private static Label labelWithText(Group group, String text) {
        for (Actor child : group.getChildren()) {
            if (child instanceof Label && text.contentEquals(((Label) child).getText())) {
                return (Label) child;
            }
            if (child instanceof Group) {
                Label found = labelWithText((Group) child, text);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /** a label drawn at (at least) the width of its whole text: no "..." */
    private static void assertWhole(Label label, String what) {
        assertTrue(label.isVisible(), what + " is shown");
        assertFalse(label.getText().length() == 0, what + " has text");
        assertTrue(label.getWidth() >= label.getPrefWidth() - 0.5f, what + " is cut short: " + label.getWidth() + " of "
                + label.getPrefWidth() + " (" + label.getText() + ")");
    }

    /** the bar's blocks (left, right; and the right block's cells) sit side by side, never over one another */
    private static void assertNoOverlap(Group bar, String where) {
        assertDisjoint(bar, where);
        for (Actor child : bar.getChildren()) {
            if (child instanceof Group && child.isVisible()) {
                assertDisjoint((Group) child, where + " > " + child.getClass().getSimpleName());
            }
        }
    }

    private static void assertDisjoint(Group parent, String where) {
        Actor previous = null;
        float previousRight = -1e9f;
        for (Actor a : parent.getChildren()) {
            if (!a.isVisible() || a.getWidth() <= 0 || a.getHeight() <= 0) {
                continue;
            }
            float left = a.localToStageCoordinates(new Vector2(0, 0)).x;
            float right = a.localToStageCoordinates(new Vector2(a.getWidth(), 0)).x;
            if (previous != null) {
                assertTrue(left >= previousRight - 0.5f, where + ": " + describe(a) + " starts at " + left
                        + ", over " + describe(previous) + " ending at " + previousRight);
            }
            previous = a;
            previousRight = right;
        }
    }

    private void toTheMatchDay() {
        for (int i = 0; i < 60 && engine().getNextGameAction() != 2; i++) {
            engine().continueGame();
        }
        MainGameMenuTable bar = (MainGameMenuTable) screen.windowParts()[1];
        bar.setMainContainerButton();
        screen.menuManager.updateDynamicComponents();
        for (int k = 0; k < 30; k++) {
            screen.render(0.1f);
        }
        frame();
    }
}
