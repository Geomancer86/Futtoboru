package com.rndmodgames.futtoboru.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** UX-01: Forward, the subject of an entity page, the breadcrumb's jumps. */
class NavigationHistoryUxTests {

    private static final GameScreenId HOME = GameScreenId.HOME;
    private static final GameScreenId COMPETITIONS = GameScreenId.COMPETITIONS;
    private static final GameScreenId CUP = GameScreenId.CUP_DETAIL;
    private static final GameScreenId PLAYOFFS = GameScreenId.CUP_PLAYOFFS;
    private static final GameScreenId SQUAD = GameScreenId.MAIN_SQUAD;
    private static final GameScreenId PLAYER = GameScreenId.PLAYER_DETAIL;

    private static NavigationHistory.Subject subject(String label, Object ref) {
        return new NavigationHistory.Subject(label, ref, () -> { });
    }

    @Test
    void forwardReturnsToThePageBackLeft() {
        NavigationHistory history = new NavigationHistory();
        history.reset(SQUAD);
        history.visit(PLAYER);
        assertFalse(history.canGoForward());
        assertEquals(SQUAD, history.back());
        assertTrue(history.canGoForward());
        assertEquals(PLAYER, history.forward().screen());
        assertEquals(List.of(SQUAD, PLAYER), history.screens());
        assertFalse(history.canGoForward());
        assertNull(history.forward(), "nothing left to go forward to");
    }

    @Test
    void backThenForwardTwiceWalksTheWholeTrail() {
        NavigationHistory history = new NavigationHistory();
        history.reset(COMPETITIONS);
        history.visit(CUP);
        history.visit(PLAYOFFS);
        history.back();
        history.back();
        assertEquals(CUP, history.forward().screen());
        assertEquals(PLAYOFFS, history.forward().screen());
    }

    @Test
    void aNewPageAfterGoingBackClearsForward() {
        NavigationHistory history = new NavigationHistory();
        history.reset(COMPETITIONS);
        history.visit(CUP);
        history.back();
        assertTrue(history.canGoForward());
        history.visit(GameScreenId.LEAGUE_DETAIL);
        assertFalse(history.canGoForward(), "a page opened after going back truncates Forward");
        assertEquals(List.of(COMPETITIONS, GameScreenId.LEAGUE_DETAIL), history.screens());
    }

    @Test
    void showingTheScreenBackLandedOnKeepsForward() {
        // MainMenuManager shows the page Back returned to with visit(): that must not forget Forward
        NavigationHistory history = new NavigationHistory();
        history.reset(SQUAD);
        history.visit(PLAYER);
        history.back();
        history.visit(SQUAD);
        assertTrue(history.canGoForward());
    }

    @Test
    void pickingAMenuEntryClearsForward() {
        NavigationHistory history = new NavigationHistory();
        history.reset(SQUAD);
        history.visit(PLAYER);
        history.back();
        history.reset(HOME);
        assertFalse(history.canGoForward());
    }

    @Test
    void aRedirectKeepsNoForwardPage() {
        NavigationHistory history = new NavigationHistory();
        history.reset(COMPETITIONS);
        history.visit(CUP);
        history.dropCurrent(); // redirected: not a page Back left
        assertFalse(history.canGoForward());
    }

    @Test
    void twoPlayersAreTwoPagesOfTheTrail() {
        NavigationHistory history = new NavigationHistory();
        Object goodall = new Object();
        Object ross = new Object();
        history.reset(SQUAD);
        history.visit(PLAYER, subject("J. Goodall", goodall));
        history.visit(GameScreenId.CLUB_DETAIL, subject("Preston North End", new Object()));
        history.visit(PLAYER, subject("D. Ross", ross));
        assertEquals(List.of(SQUAD, PLAYER, GameScreenId.CLUB_DETAIL, PLAYER), history.screens());
        history.visit(PLAYER, subject("D. Ross", ross)); // a refresh of the same page
        assertEquals(4, history.entries().size());
        history.visit(PLAYER, subject("J. Goodall", goodall)); // back to a page already in the trail: no loop
        assertEquals(List.of(SQUAD, PLAYER), history.screens());
        assertEquals("J. Goodall", history.currentEntry().subject().label());
    }

    @Test
    void goToJumpsBackAndKeepsTheRestInForwardInOrder() {
        NavigationHistory history = new NavigationHistory();
        history.reset(HOME);
        history.visit(SQUAD);
        history.visit(PLAYER, subject("J. Goodall", new Object()));
        history.visit(GameScreenId.CLUB_DETAIL, subject("Preston North End", new Object()));
        assertEquals(SQUAD, history.goTo(1).screen());
        assertEquals(List.of(HOME, SQUAD), history.screens());
        assertEquals(PLAYER, history.forward().screen());
        assertEquals(GameScreenId.CLUB_DETAIL, history.forward().screen());
        assertNull(history.goTo(3), "the current page is not a jump");
        assertNull(history.goTo(-1));
        assertNull(history.goTo(9));
    }
}
