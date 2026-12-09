package com.rndmodgames.futtoboru.match.watch;

import java.util.List;

import com.badlogic.gdx.Input;

/**
 * D-11: the small menu Esc opens on the watch screen (the match is paused behind it): Resume, Skip to result,
 * Settings (the last speed and the name labels, the match settings that can change while it runs). Pure model: the
 * rows with their key hints, the key each answers to, and where the panel sits; the screen builds the buttons.
 */
final class PauseMenu {

    enum Page { MAIN, SETTINGS }

    /** one button: its id, bundle key (null: the screen words it) and the key hint shown on it ("" for none) */
    record Row(String id, String labelKey, String hint, int keycode) {
    }

    static final String RESUME = "resume";
    static final String SKIP = "skip";
    static final String SETTINGS = "settings";
    static final String SPEED_1 = "speed1";
    static final String SPEED_2 = "speed2";
    static final String SPEED_4 = "speed4";
    static final String NAMES = "names";
    static final String BACK = "back";

    private static final List<Row> MAIN = List.of(
            new Row(RESUME, "watch_menu_resume", "Esc", Input.Keys.ESCAPE),
            new Row(SKIP, "watch_menu_skip", "Enter", Input.Keys.ENTER),
            new Row(SETTINGS, "watch_menu_settings", "T", Input.Keys.T));

    /** the names row carries its own key in its words ("Names: ball (L)") */
    private static final List<Row> SETTINGS_PAGE = List.of(
            new Row(SPEED_1, null, "1", Input.Keys.NUM_1),
            new Row(SPEED_2, null, "2", Input.Keys.NUM_2),
            new Row(SPEED_4, null, "4", Input.Keys.NUM_4),
            new Row(NAMES, null, "", Input.Keys.L),
            new Row(BACK, "watch_menu_back", "Esc", Input.Keys.ESCAPE));

    private PauseMenu() {
    }

    static List<Row> rows(Page page) {
        return page == Page.SETTINGS ? SETTINGS_PAGE : MAIN;
    }

    /** the text of a button: its words, then the key in brackets (none: the words alone) */
    static String buttonText(String words, String hint) {
        return hint == null || hint.isEmpty() ? words : words + "  [" + hint + "]";
    }

    /** the id of the button a key presses on a page, or null; Space also resumes (as it paused) */
    static String idForKey(Page page, int keycode) {
        if (page == Page.MAIN && keycode == Input.Keys.SPACE) {
            return RESUME;
        }
        for (Row row : rows(page)) {
            if (row.keycode() == keycode) {
                return row.id();
            }
        }
        return null;
    }

    /** the speed a settings id picks (1, 2 or 4), 0 for any other */
    static double speedOf(String id) {
        return switch (id == null ? "" : id) {
            case SPEED_1 -> 1;
            case SPEED_2 -> 2;
            case SPEED_4 -> 4;
            default -> 0;
        };
    }

    /**
     * Where the panel's bottom left sits so it is centred over the pitch (the window left of the ticker column), kept
     * inside the window.
     */
    static float[] position(float worldW, float worldH, float tickerW, float menuW, float menuH) {
        float pitchW = Math.max(0f, worldW - tickerW);
        float x = Math.max(0f, pitchW / 2f - menuW / 2f);
        float y = Math.max(0f, worldH / 2f - menuH / 2f);
        return new float[] { x, y };
    }
}
