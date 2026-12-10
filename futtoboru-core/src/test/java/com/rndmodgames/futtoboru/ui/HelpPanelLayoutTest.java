package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.localization.LanguageModLoader;

/** HELP-CTX-01: the "?" opens the three-part panel, and it fits the window at 1280x720 and 960x540. */
class HelpPanelLayoutTest extends ScreenHarness {

    private static final float[][] HELP_SIZES = { { 1280, 720, 1 }, { 960, 540, 1 } };

    @Test
    void contentHasThreeParts() {
        VisTable content = HelpPanel.content(GameScreenId.INBOX);
        String text = text(content);
        for (String part : HelpPanel.PARTS) {
            assertTrue(text.contains(LanguageModLoader.getValue("help_part_" + part)), part);
            assertTrue(text.contains(LanguageModLoader.getValue(HelpPanel.key(GameScreenId.INBOX, part))), part);
        }
    }

    @Test
    void theButtonOpensThePanelAndItFitsTheWindow() {
        for (GameScreenId screen : new GameScreenId[] { GameScreenId.INBOX, GameScreenId.TACTICS, GameScreenId.CANDIDATES,
                GameScreenId.MATCH_PREVIEW }) {
            for (float[] size : HELP_SIZES) {
                Stage stage = stage();
                try {
                    VisTable root = new VisTable();
                    VisTextButton button = HelpPanel.button(screen);
                    assertNotNull(button);
                    root.add(button);
                    place(stage, size, root);
                    assertEquals(0, countDialogs(stage));
                    press(button);
                    assertEquals(1, countDialogs(stage), where(screen + " panel", size));
                    VisDialog dialog = (VisDialog) stage.getRoot().getChildren().peek();
                    settle(stage);
                    float w = stage.getWidth();
                    float h = stage.getHeight();
                    assertTrue(dialog.getWidth() <= w + EPS && dialog.getHeight() <= h + EPS,
                            where(screen + " panel " + dialog.getWidth() + "x" + dialog.getHeight(), size));
                    assertTrue(dialog.getX() >= -EPS && dialog.getY() >= -EPS && dialog.getRight() <= w + EPS
                            && dialog.getTop() <= h + EPS, where(screen + " panel inside", size));
                } finally {
                    UiDialogs.closeOpen();
                    stage.dispose();
                }
            }
        }
    }

    private static int countDialogs(Stage stage) {
        int n = 0;
        for (com.badlogic.gdx.scenes.scene2d.Actor a : stage.getRoot().getChildren()) {
            if (a instanceof VisDialog) {
                n++;
            }
        }
        return n;
    }
}
