package com.rndmodgames.futtoboru.tables.main;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * QOL-11: the Find box's data, pure. The table gathers what the secretary may look for (men the club knows of, clubs,
 * letters, his own pencil notes) as {@link Entry} items, and {@link #search} lists the ones with every typed word in
 * them, a word's start first. Nothing here reads or changes the game.
 */
public final class FindData {

    /** How many hits the box lists. */
    public static final int MAX_HITS = 12;

    private FindData() {
    }

    /** What a hit is; the order is the order of the list (men, people, clubs, competitions, letters, notes). */
    public enum Kind { MAN, PERSON, CLUB, COMPETITION, LETTER, NOTE }

    /**
     * One thing to find.
     *
     * @param kind   what it is
     * @param label  its name or title, shown first
     * @param detail the second line (a club, a date, the note), may be empty
     * @param text   every word to search in (the label, the note...)
     * @param ref    what the table opens
     */
    public record Entry<T>(Kind kind, String label, String detail, String text, T ref) {
    }

    /** A man for {@link #men}: only a man the club knows of is findable. */
    public record Man<T>(String name, String club, boolean known, String note, T ref) {
    }

    /**
     * LINK-05: a person for {@link #persons} (a real {@code Person}, not a player): the secretary, the trainer and
     * other staff, a candidate, an official. Only a person the player has come across ({@code known}) is findable, so
     * Find never leaks a man the club has not heard of.
     */
    public record Figure<T>(String name, String role, boolean known, T ref) {
    }

    /** The person entries: a person the player has not come across is left out (never leak an unknown man). */
    public static <T> List<Entry<T>> persons(List<Figure<T>> people) {
        List<Entry<T>> out = new ArrayList<>();
        for (Figure<T> p : people) {
            if (!p.known()) {
                continue;
            }
            out.add(new Entry<>(Kind.PERSON, p.name(), p.role() == null ? "" : p.role(), p.name(), p.ref()));
        }
        return out;
    }

    /** The man entries, and a note entry for each noted man; a man the club has not heard of is left out. */
    public static <T> List<Entry<T>> men(List<Man<T>> men) {
        List<Entry<T>> out = new ArrayList<>();
        for (Man<T> m : men) {
            if (!m.known() && (m.note() == null || m.note().isEmpty())) {
                continue;
            }
            if (m.known()) {
                out.add(new Entry<>(Kind.MAN, m.name(), m.club(), m.name(), m.ref()));
            }
            if (m.note() != null && !m.note().isEmpty()) {
                out.add(new Entry<>(Kind.NOTE, m.name(), m.note(), m.note(), m.ref()));
            }
        }
        return out;
    }

    /** @return lower case without accents and with single spaces, so "Cañizares" is found by "canizares" */
    public static String fold(String s) {
        if (s == null) {
            return "";
        }
        String d = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return d.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** The hits for {@code query}: every typed word is in the entry (start of a word first, then the middle). */
    public static <T> List<Entry<T>> search(List<Entry<T>> entries, String query) {
        String[] words = fold(query).isEmpty() ? new String[0] : fold(query).split(" ");
        List<Entry<T>> hits = new ArrayList<>();
        if (words.length == 0) {
            return hits;
        }
        List<int[]> ranks = new ArrayList<>();
        List<Entry<T>> found = new ArrayList<>();
        for (Entry<T> e : entries) {
            int rank = rank(fold(e.text()), words);
            if (rank >= 0) {
                found.add(e);
                ranks.add(new int[] { rank });
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < found.size(); i++) {
            order.add(i);
        }
        order.sort(Comparator.<Integer>comparingInt(i -> ranks.get(i)[0])
                .thenComparingInt(i -> found.get(i).kind().ordinal())
                .thenComparing(i -> fold(found.get(i).label())));
        for (int i : order) {
            hits.add(found.get(i));
            if (hits.size() == MAX_HITS) {
                break;
            }
        }
        return hits;
    }

    /** 0 when every word starts a word of the text, 1 when some only sit inside one, -1 when one is missing. */
    private static int rank(String text, String[] words) {
        int rank = 0;
        for (String w : words) {
            if (text.startsWith(w) || text.contains(" " + w)) {
                continue;
            }
            if (text.contains(w)) {
                rank = 1;
            } else {
                return -1;
            }
        }
        return rank;
    }
}
