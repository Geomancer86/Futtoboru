package com.rndmodgames.futtoboru.match.watch;

import java.util.List;
import java.util.function.Function;

import com.badlogic.gdx.Input;

/**
 * MATCH-UX-11: the keys overlay of the watch screen ("?" or F1; Esc or "?" closes it). {@link #BINDINGS} is the one
 * table of the keys the screen answers to outside menus: the overlay is built from it, so a key added to the table
 * shows up there. Add a row here when a key is bound in {@code MatchWatchView.keyDown}. Pure model; the view dresses it.
 */
final class KeysOverlay {

    /** one row: what to show for the key(s), and the bundle key of its words */
    record Binding(String keys, String wordsKey) {
    }

    static final List<Binding> BINDINGS = List.of(
            new Binding("Space", "keys_overlay_pause"),
            new Binding("1 2 4", "keys_overlay_speed"),
            new Binding("H", "keys_overlay_highlights"),
            new Binding("N", "keys_overlay_next"),
            new Binding("S", "keys_overlay_stats"),
            new Binding("M", "keys_overlay_men"),
            new Binding("T", "keys_overlay_sheets"),
            new Binding("O", "keys_overlay_orders"),
            new Binding("R", "keys_overlay_replay"),
            new Binding("L", "keys_overlay_labels"),
            new Binding("P", "keys_overlay_panels"),
            new Binding("Esc", "keys_overlay_menu"),
            new Binding("? F1", "keys_overlay_keys"));

    static final String TITLE_KEY = "keys_overlay_title";

    private KeysOverlay() {
    }

    /** whether a key press opens or closes the overlay (F1; "?" arrives as a typed char) */
    static boolean isToggleKey(int keycode) {
        return keycode == Input.Keys.F1;
    }

    static boolean isToggleChar(char c) {
        return c == '?';
    }

    /** the lines shown: keys then words for every binding, in table order */
    static List<String> lines(Function<String, String> words) {
        return BINDINGS.stream().map(b -> b.keys() + "  " + words.apply(b.wordsKey())).toList();
    }
}
