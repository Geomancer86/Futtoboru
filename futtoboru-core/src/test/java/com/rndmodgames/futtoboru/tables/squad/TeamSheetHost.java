package com.rndmodgames.futtoboru.tables.squad;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.rndmodgames.futtoboru.ui.UiScroll;

/**
 * Test host for a {@link TeamSheetEditor}, as SquadScreenTable hosts it: in a vertical scroll pane that fills the
 * window. The sheet is taller than a 720 px window (the board sits on top), so a box is checked inside the window
 * after the pane is scrolled to it.
 */
final class TeamSheetHost {

    private TeamSheetHost() {
    }

    /** puts the editor in a filling vertical scroll pane on the stage */
    static ScrollPane host(Stage stage, TeamSheetEditor editor) {
        ScrollPane pane = UiScroll.vertical(editor);
        pane.setFillParent(true);
        stage.addActor(pane);
        return pane;
    }

    /** scrolls the pane that holds {@code box} until the box is in view, then lays it out */
    static void reveal(Actor box) {
        ScrollPane pane = null;
        for (Actor at = box.getParent(); at != null && pane == null; at = at.getParent()) {
            pane = at instanceof ScrollPane ? (ScrollPane) at : null;
        }
        if (pane == null) {
            return;
        }
        pane.validate();
        Actor content = pane.getActor();
        Vector2 at = box.localToAscendantCoordinates(content, new Vector2(0, 0));
        pane.scrollTo(at.x, at.y, box.getWidth(), box.getHeight());
        pane.updateVisualScroll();
        pane.invalidate();
        pane.validate();
        pane.layout();
    }
}
