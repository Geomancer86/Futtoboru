package com.rndmodgames.futtoboru.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;

/**
 * BUG-03: Calendar -> a future fixture's preview -> its Team sheet -> Back returns to that fixture's preview, not to
 * "no upcoming match" (the history and the chosen match, as MainMenuManager drives them).
 */
class PreviewSelectionTests {

    @Test
    void backFromTheTeamSheetReturnsToTheClickedFixture() {
        NavigationHistory history = new NavigationHistory();
        PreviewSelection selection = new PreviewSelection();
        Match clicked = new Match();
        clicked.setId(42L);

        history.reset(GameScreenId.CALENDAR);
        selection.choose(clicked); // showMatchPreview(clicked)
        history.visit(GameScreenId.MATCH_PREVIEW);
        assertSame(clicked, selection.take(false));

        history.visit(GameScreenId.MAIN_SQUAD); // openTeamSheet from the preview: a step forward, not a new history

        assertEquals(GameScreenId.MATCH_PREVIEW, history.back());
        assertSame(clicked, selection.take(true), "Back shows the clicked fixture again");
        assertSame(clicked, selection.take(true), "and again after another round trip");
    }

    @Test
    void anyOtherWayInShowsTheNextPlayableMatch() {
        PreviewSelection selection = new PreviewSelection();
        Match clicked = new Match();
        selection.choose(clicked);
        assertSame(clicked, selection.take(false));
        assertNull(selection.take(false), "the top bar's Match Preview: the next playable match");
        assertNull(selection.take(true), "Back to that preview stays on the next playable match");
    }
}
