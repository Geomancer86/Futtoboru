package com.rndmodgames.futtoboru.tables.match.history;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * QOL-13: sorting and filtering of match history. Pure: the table maps each played match to a {@link Row}, calls
 * {@link #apply} and draws the result; nothing here reads or changes the game. The sort state and its headings are
 * the shared {@code ListControls} (PT-C04s).
 */
public final class MatchHistoryData {

    private MatchHistoryData() {
    }

    /** The columns that sort. */
    public enum Column {
        DATE, OPPONENT
    }

    /** Home or away, for the filter. */
    public enum Venue {
        HOME, AWAY
    }

    /** The club's result in the match. */
    public enum Result {
        WON, DRAWN, LOST
    }

    /**
     * One played match, seen from the club.
     *
     * @param date        null when unknown (sorted first)
     * @param competition the competition's name, or the words for a friendly
     */
    public record Row<T>(T ref, LocalDateTime date, String opponent, String competition, boolean home,
            Result result) {
    }

    /** The club's result from the goals of a match it played {@code home} or away. */
    public static Result resultOf(boolean home, int homeGoals, int awayGoals) {
        int mine = home ? homeGoals : awayGoals;
        int theirs = home ? awayGoals : homeGoals;
        return mine > theirs ? Result.WON : mine < theirs ? Result.LOST : Result.DRAWN;
    }

    /**
     * The rows of {@code competition}, {@code venue} and {@code result} (each null = any), in the sort order; a null
     * column keeps the order given.
     */
    public static <T> List<Row<T>> apply(List<Row<T>> rows, Column column, boolean descending, String competition,
            Venue venue, Result result) {
        List<Row<T>> out = new ArrayList<>();
        for (Row<T> r : rows) {
            if ((competition == null || competition.equals(r.competition()))
                    && (venue == null || (venue == Venue.HOME) == r.home())
                    && (result == null || result == r.result())) {
                out.add(r);
            }
        }
        if (column != null) {
            Comparator<Row<T>> cmp = comparator(column);
            out.sort(descending ? cmp.reversed() : cmp);
        }
        return out;
    }

    /**
     * UXP-22: the record of some rows: played, won, drawn, lost, goals for and against.
     */
    public record Tally(int played, int won, int drawn, int lost, int goalsFor, int goalsAgainst) {
    }

    /** UXP-22: the record of {@code rows}; {@code goalsFor} and {@code goalsAgainst} read the club's goals of a match. */
    public static <T> Tally tally(List<Row<T>> rows, java.util.function.ToIntFunction<Row<T>> goalsFor,
            java.util.function.ToIntFunction<Row<T>> goalsAgainst) {
        int[] n = new int[3];
        int forGoals = 0;
        int againstGoals = 0;
        for (Row<T> r : rows) {
            n[r.result().ordinal()]++;
            forGoals += goalsFor.applyAsInt(r);
            againstGoals += goalsAgainst.applyAsInt(r);
        }
        return new Tally(rows.size(), n[0], n[1], n[2], forGoals, againstGoals);
    }

    /** UXP-22: the rows of one competition, in order. */
    public static <T> List<Row<T>> ofCompetition(List<Row<T>> rows, String competition) {
        List<Row<T>> out = new ArrayList<>();
        for (Row<T> r : rows) {
            if (competition.equals(r.competition())) {
                out.add(r);
            }
        }
        return out;
    }

    /** UXP-22: the latest row by date (a row without a date counts as the oldest); null for none. */
    public static <T> Row<T> latest(List<Row<T>> rows) {
        Row<T> best = null;
        for (Row<T> r : rows) {
            if (best == null || (r.date() != null && (best.date() == null || r.date().isAfter(best.date())))) {
                best = r;
            }
        }
        return best;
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

    /** The first click's direction: the date newest first; the opponent A to Z. */
    public static boolean defaultDescending(Column column) {
        return column == Column.DATE;
    }

    private static <T> Comparator<Row<T>> comparator(Column column) {
        Comparator<Row<T>> byDate = Comparator.comparing(Row::date, Comparator.nullsFirst(Comparator.naturalOrder()));
        return switch (column) {
            case DATE -> byDate;
            case OPPONENT -> Comparator.<Row<T>, String>comparing(r -> r.opponent() == null ? "" : r.opponent(),
                    String.CASE_INSENSITIVE_ORDER).thenComparing(byDate);
        };
    }
}
