package com.rndmodgames.futtoboru.match.watch;

import java.util.List;
import java.util.function.Function;

import com.badlogic.gdx.Input;
import com.rndmodgames.futtoboru.data.SetPieceTakers;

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
            new Binding("F5", "keys_overlay_quicksave"),
            new Binding("Esc", "keys_overlay_menu"),
            new Binding("? F1", "keys_overlay_keys"));

    static final String TITLE_KEY = "keys_overlay_title";
    /** the bundle key of the Orders row's words; REV65-15 swaps them for the orders the sheet sets */
    static final String ORDERS_KEY = "keys_overlay_orders";
    /** REV65-15: the keys of the dead-ball orders line (the frame, then one piece per order) */
    static final String ORDERS_SET_KEY = "keys_overlay_orders_set", BEST_KEY = "keys_overlay_orders_best",
            CORNERS_KEY = "keys_overlay_orders_corners", FREE_KICKS_KEY = "keys_overlay_orders_freekicks",
            THROW_INS_KEY = "keys_overlay_orders_throwins", PENALTIES_KEY = "keys_overlay_orders_penalties";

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
        return lines(words, null);
    }

    /** the lines with the Orders row's words replaced by {@code ordersWords} (null: the bundle's fixed words) */
    static List<String> lines(Function<String, String> words, String ordersWords) {
        return BINDINGS.stream().map(b -> b.keys() + "  " + wordsOf(b, words, ordersWords)).toList();
    }

    /** the words shown for one row: the Orders row says the dead-ball orders when it was given them */
    static String wordsOf(Binding b, Function<String, String> words, String ordersWords) {
        return ORDERS_KEY.equals(b.wordsKey()) && ordersWords != null ? ordersWords : words.apply(b.wordsKey());
    }

    /**
     * REV65-15: the dead-ball orders the sheet really sets, in words: who takes the corners, the free kicks near goal
     * and the throw-ins, and the penalties where the era has them ({@code penalties}); a man not named is "the best
     * man for it".
     *
     * @param penaltyTakerId the sheet's penalty man (null: the best man)
     * @param name           a player id to his name (null result: the best man)
     */
    static String ordersWords(Function<String, String> words, SetPieceTakers takers, Long penaltyTakerId,
            boolean penalties, Function<Long, String> name) {
        SetPieceTakers t = takers == null ? new SetPieceTakers() : takers;
        List<String> parts = new java.util.ArrayList<>();
        parts.add(piece(words, CORNERS_KEY, t.getCornerTakerId(), name));
        parts.add(piece(words, FREE_KICKS_KEY, t.getFreeKickTakerId(), name));
        parts.add(piece(words, THROW_INS_KEY, t.getLongThrowTakerId(), name));
        if (penalties) {
            parts.add(piece(words, PENALTIES_KEY, penaltyTakerId, name));
        }
        return words.apply(ORDERS_SET_KEY).replace("{0}", String.join("; ", parts));
    }

    private static String piece(Function<String, String> words, String key, Long id, Function<Long, String> name) {
        String who = id == null ? null : name.apply(id);
        return words.apply(key).replace("{0}", who != null ? who : words.apply(BEST_KEY));
    }
}
