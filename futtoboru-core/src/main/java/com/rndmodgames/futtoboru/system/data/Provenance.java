package com.rndmodgames.futtoboru.system.data;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.rndmodgames.localization.LanguageModLoader;

/**
 * FILLER-MARK (D57 Q-H3): what the game knows of where a figure or a man comes from, read from the data's own
 * {@code confidence} and {@code sources}, never invented. A man is made up when his record is {@code generated} or a
 * {@link #GUESS} grade with no source (the producer's short-squad fillers; a printed man with a placeholder birth is on record). A figure's tooltip ends with one line: "Source: ..." for a
 * sourced record, "An estimate" for an estimate (or a guess-grade record reasoned from sources), "A guess" for a
 * guess-grade record with none.
 */
public final class Provenance {

    /** The three kinds of line. */
    public enum Kind {
        SOURCE, ESTIMATE, GUESS
    }

    /** the data's confidence grade of a gameplay guess (D30) */
    public static final String GUESS = "placeholder";

    private Provenance() {
    }

    /** @return true when {@code personDataId} is a generated or guess-grade man of the data (false when unknown) */
    public static boolean madeUp(GameData data, String personDataId) {
        if (data == null || personDataId == null) {
            return false;
        }
        DataRecord r = data.get(GameData.PERSON, personDataId);
        // ARG67-INT-B (D31): a guess-grade man WITH a source is a real, printed man whose birth is a placeholder (the
        // builder grades a placeholder birth `placeholder`); only a generated man, or a guess with no source, is made up
        return r != null && (Boolean.TRUE.equals(r.bool("generated", false))
                || (GUESS.equals(r.str("confidence")) && r.strs("sources").isEmpty()));
    }

    /** @return the kind of line for a record of this confidence and these sources */
    public static Kind kind(String confidence, List<String> sources) {
        boolean sourced = sources != null && sources.stream().anyMatch(s -> s != null && !s.isBlank());
        if (GUESS.equals(confidence)) {
            return sourced ? Kind.ESTIMATE : Kind.GUESS;
        }
        if ("estimate".equals(confidence) || !sourced) {
            return Kind.ESTIMATE;
        }
        return Kind.SOURCE;
    }

    /** @return the one short line: "Source: Wikipedia, Shin guard", "An estimate" or "A guess" */
    public static String line(String confidence, List<String> sources) {
        switch (kind(confidence, sources)) {
            case SOURCE:
                return LanguageModLoader.format("provenance_source", shortRef(first(sources)));
            case ESTIMATE:
                return LanguageModLoader.getValue("provenance_estimate");
            default:
                return LanguageModLoader.getValue("provenance_guess");
        }
    }

    /** @return the line of a data record ({@code confidence}, {@code sources}); "A guess" for none */
    public static String line(DataRecord r) {
        return r == null ? line(GUESS, List.of()) : line(r.str("confidence"), r.strs("sources"));
    }

    /**
     * @return the line of the least known of several records that make one figure (Bank Rate and the overdraft
     *         margin): a guess beats an estimate beats a source; a missing record counts as a guess
     */
    public static String weakest(DataRecord... records) {
        DataRecord weakest = null;
        for (DataRecord r : records) {
            if (r == null) {
                return line(null);
            }
            if (weakest == null || kind(r.str("confidence"), r.strs("sources")).ordinal()
                    > kind(weakest.str("confidence"), weakest.strs("sources")).ordinal()) {
                weakest = r;
            }
        }
        return line(weakest);
    }

    /** @return the {@code bank_rate} record of the change made on {@code day} (ISO date), or null */
    public static DataRecord bankRate(GameData data, String day) {
        return bankRate(data, null, day);
    }

    /** ECO-16: the record of {@code country}'s own series dated {@code day} (null country: the Bank of England's) */
    public static DataRecord bankRate(GameData data, String country, String day) {
        if (data == null || day == null) {
            return null;
        }
        for (DataRecord r : data.records("bank_rate", null)) {
            String of = r.str("country", null);
            if (day.equals(r.str("date")) && java.util.Objects.equals(country, of == null || of.isBlank() ? null : of)) {
                return r;
            }
        }
        return null;
    }

    /** @return {@code text}, a line break and the source line ({@code text} empty: the line alone) */
    public static String append(String text, String confidence, List<String> sources) {
        String line = line(confidence, sources);
        return text == null || text.isBlank() ? line : text + "\n" + line;
    }

    /**
     * @return a short name for a source: "Wikipedia, Shin guard" for a Wikipedia page, the site for another address
     *         ("spartacus-educational.com"), the file's name for a research note ("GROUNDS_1888-89"), else the text
     */
    public static String shortRef(String source) {
        if (source == null) {
            return "";
        }
        String s = source.trim();
        int scheme = s.indexOf("://");
        if (scheme > 0) {
            String rest = s.substring(scheme + 3);
            int slash = rest.indexOf('/');
            String host = slash < 0 ? rest : rest.substring(0, slash);
            if (host.startsWith("www.")) {
                host = host.substring(4);
            }
            if (host.endsWith("wikipedia.org") && rest.contains("/wiki/")) {
                String title = rest.substring(rest.indexOf("/wiki/") + 6);
                int cut = indexOfAny(title, "#?");
                title = cut < 0 ? title : title.substring(0, cut);
                title = URLDecoder.decode(title, StandardCharsets.UTF_8).replace('_', ' ');
                return LanguageModLoader.format("provenance_wikipedia", title);
            }
            return host;
        }
        int colon = s.indexOf(": ");
        String path = colon > 0 ? s.substring(0, colon) : s;
        if (path.endsWith(".md") && !path.contains(" ")) {
            String name = path.substring(path.lastIndexOf('/') + 1);
            return name.substring(0, name.length() - 3);
        }
        return s;
    }

    private static String first(List<String> sources) {
        for (String s : sources) {
            if (s != null && !s.isBlank()) {
                return s;
            }
        }
        return "";
    }

    private static int indexOfAny(String s, String chars) {
        for (int i = 0; i < s.length(); i++) {
            if (chars.indexOf(s.charAt(i)) >= 0) {
                return i;
            }
        }
        return -1;
    }
}
