package com.rndmodgames.futtoboru.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input.Buttons;

/**
 * PT1-05: on match day the Match Preview stays reachable until the match is played (the history and the chosen match,
 * as MainMenuManager drives them). PT1-07: the mouse's back button is Back, never under a dialog.
 */
class MatchDayNavigationTests {

    @Test
    void backFromTheTeamSheetReturnsToTheMatchDayPreview() {
        NavigationHistory history = new NavigationHistory();
        PreviewSelection selection = new PreviewSelection();

        history.reset(GameScreenId.HOME);
        history.visit(GameScreenId.MATCH_PREVIEW); // the top bar's Match preview
        assertNull(selection.take(false), "the club's match of the day");
        history.push(GameScreenId.MAIN_SQUAD); // openTeamSheet from the preview
        history.visit(GameScreenId.MAIN_SQUAD);

        assertEquals(GameScreenId.MATCH_PREVIEW, history.back());
        assertNull(selection.take(true), "still the match of the day");
    }

    @Test
    void aMenuEntryOnMatchDayKeepsThePreviewOneBackAway() {
        NavigationHistory history = new NavigationHistory();
        history.reset(GameScreenId.HOME);
        history.visit(GameScreenId.MATCH_PREVIEW);

        // openMenuEntry(Squad) while the match is still to be played
        history.resetKeeping(GameScreenId.MAIN_SQUAD, GameScreenId.MATCH_PREVIEW);
        assertEquals(List.of(GameScreenId.MATCH_PREVIEW, GameScreenId.MAIN_SQUAD), history.screens());
        history.visit(GameScreenId.PLAYER_DETAIL);

        // then another menu entry (Inbox): the preview is still the one before it
        history.resetKeeping(GameScreenId.INBOX, GameScreenId.MATCH_PREVIEW);
        assertTrue(history.canGoBack());
        assertEquals(GameScreenId.MATCH_PREVIEW, history.back());
        assertFalse(history.canGoBack());
    }

    @Test
    void withoutAPreviewOpenedAMenuEntryStartsAFreshHistory() {
        NavigationHistory history = new NavigationHistory();
        history.reset(GameScreenId.HOME);
        history.resetKeeping(GameScreenId.MAIN_SQUAD, GameScreenId.MATCH_PREVIEW);
        assertEquals(List.of(GameScreenId.MAIN_SQUAD), history.screens());

        history.reset(GameScreenId.MATCH_PREVIEW);
        history.resetKeeping(GameScreenId.MATCH_PREVIEW, GameScreenId.MATCH_PREVIEW);
        assertEquals(List.of(GameScreenId.MATCH_PREVIEW), history.screens(), "no preview twice");
    }

    @Test
    void matchDaySquadThenTheTopBarPreviewAndBack() {
        NavigationHistory history = new NavigationHistory();
        PreviewSelection selection = new PreviewSelection();

        history.reset(GameScreenId.MAIN_SQUAD); // the Squad entry, preview never opened
        history.visit(GameScreenId.MATCH_PREVIEW); // the top bar's "Match preview"
        assertNull(selection.take(false), "the club's match of the day");
        history.push(GameScreenId.MAIN_SQUAD); // openTeamSheet from the preview
        history.visit(GameScreenId.MAIN_SQUAD);
        assertEquals(GameScreenId.MATCH_PREVIEW, history.back());
        assertEquals(GameScreenId.MAIN_SQUAD, history.back(), "and Back again to where the player was");
    }

    @Test
    void theMouseBackButtonGoesBackUnlessADialogIsOpen() {
        assertTrue(BackInput.mouseGoesBack(Buttons.BACK, false));
        assertFalse(BackInput.mouseGoesBack(Buttons.BACK, true), "a dialog is open");
        assertFalse(BackInput.mouseGoesBack(Buttons.LEFT, false));
        assertFalse(BackInput.mouseGoesBack(Buttons.FORWARD, false), "Forward does nothing");
    }
}
