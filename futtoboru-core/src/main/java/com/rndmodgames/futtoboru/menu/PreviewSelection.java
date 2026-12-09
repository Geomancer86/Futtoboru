package com.rndmodgames.futtoboru.menu;

import com.rndmodgames.futtoboru.data.Match;

/**
 * BUG-03: which match the Match Preview shows. A fixture clicked in the Calendar or Schedule is chosen for the next
 * showing; Back to the preview (from the Team sheet it opened) shows the same match again; any other way in (the top
 * bar's Match Preview, a menu entry) shows the club's next playable match (null here). No UI code, so it is tested
 * headless.
 */
public final class PreviewSelection {

    private Match pending;
    private Match shown;

    /** A fixture was clicked: the next showing is its preview. */
    public void choose(Match match) {
        pending = match;
    }

    /**
     * The preview is being shown.
     *
     * @param back true when Back led here
     * @return the match to show, or null for the club's next playable match
     */
    public Match take(boolean back) {
        Match match = pending != null ? pending : back ? shown : null;
        pending = null;
        shown = match;
        return match;
    }
}
