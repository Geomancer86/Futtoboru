package com.rndmodgames.futtoboru.menu;

/**
 * RF-01: which in-game screen is shown (was MainMenuManager's static CURRENT_SCREEN, PREVIOUS_SCREEN and
 * BEFORE_MATCH_SCREEN). The game session owns it, so it outlives one MainGameScreen (back from Settings or the match
 * viewer opens the same screen); a new or loaded game {@link #reset()}s it to Home.
 */
public final class ScreenNavigation {

    private GameScreenId current = GameScreenId.HOME;
    private GameScreenId previous = GameScreenId.NONE;
    private GameScreenId beforeMatch = GameScreenId.NONE;

    /** A new or loaded game opens on Home. */
    public void reset() {
        current = GameScreenId.HOME;
        previous = GameScreenId.NONE;
        beforeMatch = GameScreenId.NONE;
    }

    /** @return the screen shown */
    public GameScreenId current() {
        return current;
    }

    /** @return the screen shown before the current one */
    public GameScreenId previous() {
        return previous;
    }

    /** @return the screen Continue goes back to from a match result */
    public GameScreenId beforeMatch() {
        return beforeMatch;
    }

    /** Shows {@code screen}: the current one becomes the previous one. */
    void show(GameScreenId screen) {
        previous = current;
        current = screen;
    }

    /**
     * Where the player came from before the match day's screens. The Team Sheet (Squad) and the preview itself are
     * stops on the way (preview, Team sheet, Back to the preview), never the place to return to: they keep the earlier
     * origin, or Home when there is none (FIX-POSTMATCH-SND-KITS).
     */
    void setBeforeMatch(GameScreenId screen) {
        boolean stop = screen == GameScreenId.MAIN_SQUAD || screen == GameScreenId.MATCH_PREVIEW
                || screen == GameScreenId.MATCH_RESULT || screen == GameScreenId.NONE;
        if (!stop) {
            beforeMatch = screen;
        } else if (beforeMatch == GameScreenId.NONE) {
            beforeMatch = GameScreenId.HOME;
        }
    }

    /**
     * FIX-SHEET1888-b: where the match day ends, once: the origin {@link #setBeforeMatch} kept (Home when none, or when
     * it was only a stop on the way), and forgotten so the next match starts from where the player is then.
     */
    public GameScreenId takeBeforeMatch() {
        GameScreenId back = beforeMatch;
        beforeMatch = GameScreenId.NONE;
        return back == GameScreenId.NONE || back == GameScreenId.MATCH_RESULT || back == GameScreenId.MAIN_SQUAD
                || back == GameScreenId.MATCH_PREVIEW ? GameScreenId.HOME : back;
    }

    /** the screen shown is where a match just played began (stops on the way are skipped by {@link #setBeforeMatch}) */
    public void noteMatchStarted() {
        if (current != GameScreenId.MATCH_RESULT) {
            setBeforeMatch(current);
        }
    }
}
