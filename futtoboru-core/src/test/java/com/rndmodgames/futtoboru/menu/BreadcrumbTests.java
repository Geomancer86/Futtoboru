package com.rndmodgames.futtoboru.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.rndmodgames.futtoboru.menu.Breadcrumb.Crumb;

/** UX-01: the breadcrumb's crumbs and the keys and buttons that go Back and Forward. */
class BreadcrumbTests {

    private static List<NavigationHistory.Entry> trail(int pages) {
        NavigationHistory history = new NavigationHistory();
        history.reset(GameScreenId.HOME);
        for (int i = 1; i < pages; i++) {
            history.visit(GameScreenId.PLAYER_DETAIL,
                    new NavigationHistory.Subject("Page " + i, new Object(), () -> { }));
        }
        return new ArrayList<>(history.entries());
    }

    private static String title(NavigationHistory.Entry e) {
        return e.subject() != null ? e.subject().label() : e.screen().name();
    }

    @Test
    void aShortTrailShowsEveryPageAndTheLastIsCurrent() {
        List<Crumb> crumbs = Breadcrumb.crumbs(trail(3), BreadcrumbTests::title, Breadcrumb.MAX_CRUMBS);
        assertEquals(List.of("HOME", "Page 1", "Page 2"), crumbs.stream().map(Crumb::label).toList());
        assertEquals(List.of(0, 1, 2), crumbs.stream().map(Crumb::index).toList());
        assertTrue(crumbs.get(2).current());
        assertFalse(crumbs.get(0).current());
    }

    @Test
    void aLongTrailFoldsTheOldPagesIntoOneStepBack() {
        List<Crumb> crumbs = Breadcrumb.crumbs(trail(7), BreadcrumbTests::title, 4);
        assertEquals(5, crumbs.size(), "the fold and the last four pages");
        assertTrue(crumbs.get(0).folded());
        assertEquals(2, crumbs.get(0).index(), "the fold goes to the page just before the window");
        assertEquals("Page 3", crumbs.get(1).label());
        assertEquals("Page 6", crumbs.get(4).label());
        assertTrue(crumbs.get(4).current());
    }

    @Test
    void anEmptyHistoryHasNoTrail() {
        assertTrue(Breadcrumb.crumbs(List.of(), BreadcrumbTests::title, 4).isEmpty());
    }

    @Test
    void everyScreenHasATitleKey() {
        for (GameScreenId screen : GameScreenId.values()) {
            assertNotNull(Breadcrumb.titleKey(screen), screen.name());
        }
        assertEquals("squad", Breadcrumb.titleKey(GameScreenId.MAIN_SQUAD));
        assertEquals("competitions", Breadcrumb.titleKey(GameScreenId.COMPETITIONS));
        assertEquals("crumb_player", Breadcrumb.titleKey(GameScreenId.PLAYER_DETAIL));
    }

    @Test
    void altArrowsAndThumbButtonsGoBackAndForward() {
        assertTrue(BackInput.keyGoesBack(Keys.LEFT, true, false, false));
        assertTrue(BackInput.keyGoesForward(Keys.RIGHT, true, false, false));
        assertFalse(BackInput.keyGoesBack(Keys.LEFT, false, false, false), "a bare arrow key is not Back");
        assertFalse(BackInput.keyGoesForward(Keys.RIGHT, false, false, false));
        assertFalse(BackInput.keyGoesBack(Keys.LEFT, true, true, false), "a dialog is open");
        assertFalse(BackInput.keyGoesForward(Keys.RIGHT, true, false, true), "typing in a field");
        assertFalse(BackInput.keyGoesForward(Keys.LEFT, true, false, false));
        assertTrue(BackInput.mouseGoesForward(Buttons.FORWARD, false));
        assertFalse(BackInput.mouseGoesForward(Buttons.FORWARD, true));
        assertFalse(BackInput.mouseGoesForward(Buttons.BACK, false));
    }

    /** QOL2-U6: a page and the one it opens with the same title are one crumb; the last crumb is the page shown */
    @Test
    void consecutiveCrumbsWithOneTitleAreOneCrumbAndTheLastIsTheCurrentPage() {
        NavigationHistory history = new NavigationHistory();
        history.reset(GameScreenId.COMPETITIONS);
        Object cup = new Object();
        history.visit(GameScreenId.CUP_DETAIL, new NavigationHistory.Subject("FA Cup", cup, () -> { }));
        history.visit(GameScreenId.CUP_PLAYOFFS, new NavigationHistory.Subject("FA Cup", cup, () -> { }));
        List<Crumb> crumbs = Breadcrumb.crumbs(new ArrayList<>(history.entries()), BreadcrumbTests::title, 4);
        assertEquals(List.of("COMPETITIONS", "FA Cup"), crumbs.stream().map(Crumb::label).toList());
        assertEquals(2, crumbs.get(1).index(), "the later page stands for both");
        assertTrue(crumbs.get(1).current());

        NavigationHistory jobs = new NavigationHistory();
        jobs.reset(GameScreenId.MY_APPLICATIONS);
        jobs.visit(GameScreenId.NEGOTIATION);
        List<Crumb> negotiation = Breadcrumb.crumbs(new ArrayList<>(jobs.entries()),
                e -> Breadcrumb.titleKey(e.screen()), 4);
        assertEquals(List.of("my_applications", "crumb_negotiation"), negotiation.stream().map(Crumb::label).toList());
        assertEquals("crumb_job_offers", Breadcrumb.titleKey(GameScreenId.JOB_OFFER));
        for (int i = 1; i < negotiation.size(); i++) {
            assertFalse(negotiation.get(i).label().equals(negotiation.get(i - 1).label()));
        }
    }
}
