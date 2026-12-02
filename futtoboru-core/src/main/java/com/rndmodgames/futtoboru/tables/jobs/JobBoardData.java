package com.rndmodgames.futtoboru.tables.jobs;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * QOL-13: sorting and filtering of the job board. Pure: the table maps each opening to a {@link Row}, calls
 * {@link #apply} and draws the result; nothing here reads or changes the game. The sort state and its headings are
 * the shared {@code ListControls} (PT-C04s); the filter row is built with its {@code choice}/{@code check} widgets.
 */
public final class JobBoardData {

    /** The wage words, low to high (bundle keys). */
    public static final String[] WAGE_KEYS = { "jobs_wage_modest", "jobs_wage_fair", "jobs_wage_handsome" };

    /**
     * STARS-02 (D46): the cuts of an application's fit to the post (its match 0-100, the committee's reading of his
     * standing against what it wants; an offer is possible from 70): five words, the stars on the same cuts
     * (placeholder, D30).
     */
    public static final double[] FIT_CUTS = { 40, 55, 70, 90 };

    private JobBoardData() {
    }

    /** @return the bundle key of an application's fit ({@code jobs_fit_1} far short .. {@code _5} just the man) */
    public static String fitKey(int matchPercent) {
        return "jobs_fit_" + com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(matchPercent, FIT_CUTS);
    }

    /** @return an application's fit as exact stars: the committee tells him plainly where he stands */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating fitStars(int matchPercent) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(matchPercent, FIT_CUTS);
    }

    /** The columns that sort. */
    public enum Column {
        CLUB, DIVISION, WAGE
    }

    /**
     * One opening of the board.
     *
     * @param division      the division's name, or the words for a club in no league
     * @param divisionLevel the division's level (1 = top); {@link Integer#MAX_VALUE} for a club in no league
     * @param salaryPence   the salary a month, in pence: the figure behind the wage word
     * @param canApply      true when the secretary may still apply (no application of his on the post)
     */
    public record Row<T>(T ref, String club, String division, int divisionLevel, long salaryPence, boolean canApply) {
    }

    /**
     * The rows of {@code division} (null = every division), only the posts he can apply for when asked, in the sort
     * order; a null column keeps the order given.
     */
    public static <T> List<Row<T>> apply(List<Row<T>> rows, Column column, boolean descending, String division,
            boolean canApplyOnly) {
        List<Row<T>> out = new ArrayList<>();
        for (Row<T> r : rows) {
            if ((division == null || division.equals(r.division())) && (!canApplyOnly || r.canApply())) {
                out.add(r);
            }
        }
        if (column != null) {
            Comparator<Row<T>> cmp = comparator(column);
            out.sort(descending ? cmp.reversed() : cmp);
        }
        return out;
    }

    /** The divisions the rows name, top division first (then by name); a club in no league last. */
    public static <T> List<String> divisions(List<Row<T>> rows) {
        List<Row<T>> sorted = new ArrayList<>(rows);
        sorted.sort(Comparator.<Row<T>>comparingInt(Row::divisionLevel).thenComparing(r -> nameOf(r.division())));
        List<String> out = new ArrayList<>();
        for (Row<T> r : sorted) {
            if (r.division() != null && !out.contains(r.division())) {
                out.add(r.division());
            }
        }
        return out;
    }

    /** The first click's direction: the wage high first; club and division low to high. */
    public static boolean defaultDescending(Column column) {
        return column == Column.WAGE;
    }

    /**
     * The wage word of a salary, against the others on the board (placeholder bands, D30): 0 modest (the lower third
     * of the board), 1 fair, 2 handsome (the upper third). Equal salaries share a word; a board of one is fair.
     *
     * @return an index into {@link #WAGE_KEYS}
     */
    public static int wageBand(long pence, List<Long> board) {
        int n = board == null ? 0 : board.size();
        if (n <= 1) {
            return 1;
        }
        int lower = 0;
        int higher = 0;
        for (Long other : board) {
            long o = other == null ? 0 : other;
            if (o < pence) {
                lower++;
            } else if (o > pence) {
                higher++;
            }
        }
        if (lower + higher == 0) {
            return 1; // every post pays the same
        }
        double midRank = (lower + (n - higher - 1)) / 2.0 / (n - 1);
        return midRank < 1.0 / 3 ? 0 : midRank > 2.0 / 3 ? 2 : 1;
    }

    private static <T> Comparator<Row<T>> comparator(Column column) {
        Comparator<Row<T>> byClub = Comparator.comparing(r -> nameOf(r.club()), String.CASE_INSENSITIVE_ORDER);
        Comparator<Row<T>> main = switch (column) {
            case CLUB -> byClub;
            case DIVISION -> Comparator.<Row<T>>comparingInt(Row::divisionLevel)
                    .thenComparing(r -> nameOf(r.division()), String.CASE_INSENSITIVE_ORDER);
            case WAGE -> Comparator.comparingLong(Row::salaryPence);
        };
        return main.thenComparing(byClub);
    }

    private static String nameOf(String s) {
        return s == null ? "" : s;
    }
}
