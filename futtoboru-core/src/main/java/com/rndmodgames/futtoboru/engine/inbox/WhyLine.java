package com.rndmodgames.futtoboru.engine.inbox;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEL-01a: a delegate's one-line reason ("He rates Smith a useful man (3 stars); drink is a serious matter.") stored on
 * the letter without words, so it reads in the language of the day (design §7 "Answered thread"). A spec is a bundle key
 * and its arguments joined by {@code |}; an argument is a literal (a man's name), {@code #key} (a bundle word) or
 * {@code ~key~lo~hi} (a bundle word with the delegate's stars after it, half stars {@code lo..hi}, via
 * {@link PerceptionStars#withText}).
 */
public final class WhyLine {

    private static final String SEP = "|";

    private WhyLine() {
    }

    /** @return a spec of a bundle key and its arguments */
    public static String of(String key, String... args) {
        StringBuilder b = new StringBuilder(key);
        for (String a : args) {
            b.append(SEP).append(a == null ? "" : a.replace(SEP, "/"));
        }
        return b.toString();
    }

    /** @return the argument of a bundle word */
    public static String word(String key) {
        return "#" + key;
    }

    /** @return the argument of a bundle word with the stars of {@code r} after it (the word alone when unseen) */
    public static String rated(String key, PerceptionStars.Rating r) {
        if (r == null || !r.seen()) {
            return word(key);
        }
        return "~" + key + "~" + r.lo() + "~" + r.hi();
    }

    /** @return the reason in words, or empty when there is none */
    public static String text(String spec) {
        if (spec == null || spec.isEmpty()) {
            return "";
        }
        String[] parts = spec.split("\\|", -1);
        List<Object> args = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            args.add(arg(parts[i]));
        }
        return args.isEmpty() ? LanguageModLoader.getValue(parts[0])
                : LanguageModLoader.format(parts[0], args.toArray());
    }

    private static String arg(String a) {
        if (a.startsWith("#")) {
            return LanguageModLoader.getValue(a.substring(1));
        }
        if (a.startsWith("~")) {
            String[] p = a.substring(1).split("~");
            if (p.length == 3) {
                try {
                    PerceptionStars.Rating r = new PerceptionStars.Rating(true, Integer.parseInt(p[1]),
                            Integer.parseInt(p[2]));
                    return PerceptionStars.withText(LanguageModLoader.getValue(p[0]), r);
                } catch (NumberFormatException e) {
                    return LanguageModLoader.getValue(p[0]);
                }
            }
        }
        return a;
    }
}
