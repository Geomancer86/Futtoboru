package com.rndmodgames.futtoboru.menu;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The in-game screens visited since the last menu entry was picked (U-04b): what Back and Esc go back through.
 *
 * <p>Picking a menu entry starts a new history at that entry. Opening any other screen pushes it, unless the screen
 * is already in the history: then everything after it is dropped (so "Back to Competitions" from a league page and
 * the Back button agree, and no loop builds up). Screen ids are {@link MainMenuManager} constants. No UI code, so it
 * is tested headless.
 */
public final class NavigationHistory {

    /**
     * UX-01: what a page shows when it is about one thing (a player, a club, a league, a country...): the name for the
     * breadcrumb, the thing itself (two pages are the same page when their things are the same object) and how to
     * select it again when Back, Forward or a crumb returns to the page.
     */
    public record Subject(String label, Object ref, Runnable restore) {
    }

    /** One page of the history: the screen and, for an entity page, its subject (null otherwise). */
    public record Entry(GameScreenId screen, Subject subject) {
        boolean same(GameScreenId otherScreen, Subject otherSubject) {
            return screen == otherScreen && (subject == null ? otherSubject == null
                    : otherSubject != null && subject.ref() == otherSubject.ref());
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    /** pages Back left, the next one Forward shows last (UX-01) */
    private final List<Entry> forward = new ArrayList<>();

    /** Starts a new history at {@code root} (a menu entry was picked). */
    public void reset(GameScreenId root) {
        entries.clear();
        forward.clear();
        entries.add(new Entry(root, null));
    }

    /**
     * PT1-05: starts a new history at {@code root}, but keeps {@code keep} before it when the history held it (the
     * match-day preview stays one Back away from any menu entry until the match is played).
     */
    public void resetKeeping(GameScreenId root, GameScreenId keep) {
        boolean kept = keep != root && screens().contains(keep);
        reset(kept ? keep : root);
        if (kept) {
            entries.add(new Entry(root, null));
        }
    }

    /**
     * PT1-05: a step forward that keeps what is before it, even when {@code screen} was visited earlier (Squad, the
     * top bar's preview, its Team sheet: Back still returns to the preview, then to the Squad).
     */
    public void push(GameScreenId screen) {
        if (current() != screen) {
            entries.add(new Entry(screen, null));
            forward.clear();
        }
    }

    /** Records that {@code screen} is now shown. */
    public void visit(GameScreenId screen) {
        visit(screen, null);
    }

    /**
     * UX-01: records that {@code screen} is now shown about {@code subject} (null: a page with no subject). A page
     * already in the history (same screen, same subject) drops everything after it; any other is a new page after the
     * current one, so another player's page is a step of its own. A new page, or a drop, empties Forward.
     */
    public void visit(GameScreenId screen, Subject subject) {
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).same(screen, subject)) {
                if (i < entries.size() - 1) {
                    entries.subList(i + 1, entries.size()).clear();
                    forward.clear();
                }
                if (subject != null) {
                    entries.set(i, new Entry(screen, subject)); // refreshed label and restorer
                }
                return;
            }
        }
        entries.add(new Entry(screen, subject));
        forward.clear();
    }

    /** Forgets the current screen (it redirected elsewhere, or Back is leaving it). */
    public void dropCurrent() {
        if (!entries.isEmpty()) {
            entries.remove(entries.size() - 1);
        }
    }

    /** @return true if there is a screen to go back to */
    public boolean canGoBack() {
        return entries.size() > 1;
    }

    /** @return true if Back left a page that Forward can return to */
    public boolean canGoForward() {
        return !forward.isEmpty();
    }

    /**
     * Leaves the current screen.
     *
     * @return the screen to show now, or NONE if there is none to go back to (nothing changes then)
     */
    public GameScreenId back() {
        if (!canGoBack()) {
            return GameScreenId.NONE;
        }
        forward.add(entries.remove(entries.size() - 1));
        return current();
    }

    /**
     * UX-01: returns to the page Back left last.
     *
     * @return that page, now the current one, or null when there is none (nothing changes then)
     */
    public Entry forward() {
        if (forward.isEmpty()) {
            return null;
        }
        Entry next = forward.remove(forward.size() - 1);
        entries.add(next);
        return next;
    }

    /**
     * UX-01: goes back to the page at {@code index} (a breadcrumb click); the pages after it wait in Forward.
     *
     * @return that page, or null when the index is not a page before the current one (nothing changes then)
     */
    public Entry goTo(int index) {
        if (index < 0 || index >= entries.size() - 1) {
            return null;
        }
        while (entries.size() - 1 > index) {
            forward.add(entries.remove(entries.size() - 1));
        }
        return currentEntry();
    }

    /** @return the current screen, or NONE when empty */
    public GameScreenId current() {
        return entries.isEmpty() ? GameScreenId.NONE : entries.get(entries.size() - 1).screen();
    }

    /** @return the current page, or null when empty */
    public Entry currentEntry() {
        return entries.isEmpty() ? null : entries.get(entries.size() - 1);
    }

    /** @return the history, oldest first (read-only) */
    public List<GameScreenId> screens() {
        List<GameScreenId> out = new ArrayList<>(entries.size());
        for (Entry e : entries) {
            out.add(e.screen());
        }
        return Collections.unmodifiableList(out);
    }

    /** UX-01: the pages, oldest first (read-only): what the breadcrumb shows */
    public List<Entry> entries() {
        return Collections.unmodifiableList(entries);
    }
}
