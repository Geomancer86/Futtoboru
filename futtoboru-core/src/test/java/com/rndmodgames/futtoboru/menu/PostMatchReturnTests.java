package com.rndmodgames.futtoboru.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** FIX-POSTMATCH-SND-KITS: after the match the player returns to where he came from, not to the Team Sheet. */
class PostMatchReturnTests {

    @Test
    void previewTeamSheetPreviewStillReturnsToTheOrigin() {
        ScreenNavigation nav = new ScreenNavigation();
        nav.show(GameScreenId.CALENDAR);
        nav.show(GameScreenId.MATCH_PREVIEW);
        nav.setBeforeMatch(nav.previous());
        nav.show(GameScreenId.MAIN_SQUAD); // the team sheet
        nav.show(GameScreenId.MATCH_PREVIEW); // Back
        nav.setBeforeMatch(nav.previous()); // previous is the Team Sheet now
        assertEquals(GameScreenId.CALENDAR, nav.beforeMatch());
    }

    @Test
    void withNoOriginItIsHome() {
        ScreenNavigation nav = new ScreenNavigation();
        nav.show(GameScreenId.MAIN_SQUAD);
        nav.show(GameScreenId.MATCH_PREVIEW);
        nav.setBeforeMatch(nav.previous());
        assertEquals(GameScreenId.HOME, nav.beforeMatch());
    }

    @Test
    void aMatchPlayedFromTheTeamSheetOrWatchedLeavesToHomeAndForgetsTheOrigin() {
        ScreenNavigation nav = new ScreenNavigation();
        nav.show(GameScreenId.FINANCES);
        nav.show(GameScreenId.MATCH_PREVIEW);
        nav.setBeforeMatch(nav.previous()); // an earlier match day began on Finances
        nav.show(GameScreenId.MATCH_RESULT);
        assertEquals(GameScreenId.FINANCES, nav.takeBeforeMatch());
        // the next match: played from the Team Sheet (the bar's button), no preview opened
        nav.show(GameScreenId.MAIN_SQUAD);
        nav.noteMatchStarted();
        nav.show(GameScreenId.MATCH_RESULT);
        assertEquals(GameScreenId.HOME, nav.takeBeforeMatch(), "never the Team Sheet, never the old origin");
        // a result opened with nothing recorded also lands on Home
        nav.show(GameScreenId.MATCH_RESULT);
        assertEquals(GameScreenId.HOME, nav.takeBeforeMatch());
    }
}
