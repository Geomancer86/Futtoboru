package com.rndmodgames.futtoboru.engine.season;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.localization.LanguageModLoader;

/**
 * FIX-SQUADTARGET (D31, D46): the "why" line of the letter that tells the secretary his club has moved up or down: the
 * rule that did it and the table place, in period words ("finished twenty-first of twenty-two"), never a rule id.
 * Numbers are spelled from the language keys {@code move_num_*} and {@code move_ord_*} (up to ninety-nine).
 */
public final class MoveWhy {

    private MoveWhy() {
    }

    /** @return the number as a word ("twenty-two"); digits beyond ninety-nine */
    public static String cardinal(int n) {
        return words(n, "move_num_t", "move_num_", "move_num_join");
    }

    /** @return the place as a word ("twenty-first"); digits beyond ninety-nine */
    public static String ordinal(int n) {
        return words(n, "move_ord_t", "move_ord_", "move_ord_join");
    }

    private static String words(int n, String exactTens, String unitPrefix, String join) {
        if (n < 1 || n > 99) {
            return String.valueOf(n);
        }
        if (n < 20) {
            return LanguageModLoader.getValue(unitPrefix + n);
        }
        int tens = n / 10;
        int unit = n % 10;
        if (unit == 0) {
            return LanguageModLoader.getValue(exactTens + tens);
        }
        // the stem of a compound: cardinal tens in English ("twenty-first"), ordinal tens in Spanish: the language says
        String stem = exactTens.equals("move_ord_t") ? "move_ord_stem" + tens : "move_num_t" + tens;
        return LanguageModLoader.format(join, LanguageModLoader.getValue(stem),
                LanguageModLoader.getValue(unitPrefix + unit));
    }

    /**
     * The why line.
     *
     * @param rule  a {@code move_why_*} key; its arguments are the {@code names} first, then (when {@code count} is above
     *              nought) the number of clubs the rule moves, then the club's place and the number of clubs in the table
     */
    public static String line(String rule, int count, int place, int of, String... names) {
        List<Object> args = new ArrayList<>(List.of((Object[]) names));
        if (count > 0) {
            args.add(cardinal(count));
        }
        args.add(ordinal(place));
        args.add(cardinal(of));
        return LanguageModLoader.format(rule, args.toArray());
    }
}
