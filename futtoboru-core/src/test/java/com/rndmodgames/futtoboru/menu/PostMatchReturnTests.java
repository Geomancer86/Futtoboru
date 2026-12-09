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
}
