package com.rndmodgames.futtoboru.tables.schedule;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * QOL-13: sorting and filtering of the gate book. Pure: the card maps each line of the book to a {@link Row}, calls
 * {@link #apply} and draws the result; nothing here reads or changes the game. The sort state and its headings are
 * the shared {@code ListControls} (PT-C04s).
 */
public final class GateBookData {

    private GateBookData() {
    }

    /** The columns that sort. */
    public enum Column {
        DATE, GATE
    }

    /**
     * One line of the book.
     *
     * @param gatePence   what came in (played) or the middle of the expected gate (not yet played), in pence
     * @param competition the competition's name, or the words for a friendly
     */
    public record Row<T>(T ref, LocalDateTime date, long gatePence, String competition) {
    }

    /** The rows of {@code competition} (null = every one), in the sort order; a null column keeps the order given. */
    public static <T> List<Row<T>> apply(List<Row<T>> rows, Column column, boolean descending, String competition) {
        List<Row<T>> out = new ArrayList<>();
        for (Row<T> r : rows) {
            if (competition == null || competition.equals(r.competition())) {
                out.add(r);
            }
        }
        if (column != null) {
            Comparator<Row<T>> cmp = comparator(column);
            out.sort(descending ? cmp.reversed() : cmp);
        }
        return out;
    }

    /** The competitions the rows name, in the order first met. */
    public static <T> List<String> competitions(List<Row<T>> rows) {
        List<String> out = new ArrayList<>();
        for (Row<T> r : rows) {
            if (r.competition() != null && !out.contains(r.competition())) {
                out.add(r.competition());
            }
        }
        return out;
    }

    /** The first click's direction: the newest date and the biggest gate first. */
    public static boolean defaultDescending(Column column) {
        return true;
    }

    private static <T> Comparator<Row<T>> comparator(Column column) {
        Comparator<Row<T>> byDate = Comparator.comparing(Row::date, Comparator.nullsFirst(Comparator.naturalOrder()));
        return switch (column) {
            case DATE -> byDate;
            case GATE -> Comparator.<Row<T>>comparingLong(Row::gatePence).thenComparing(byDate);
        };
    }
}
