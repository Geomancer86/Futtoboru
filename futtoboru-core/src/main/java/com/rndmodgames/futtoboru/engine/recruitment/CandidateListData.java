package com.rndmodgames.futtoboru.engine.recruitment;

import com.rndmodgames.futtoboru.data.Position;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * PT-C04s: sorting and filtering of the Candidates and Shortlist lists. Pure: the screens map each man to an
 * {@link Item}, call {@link #apply} and draw the result; nothing here reads or changes the game.
 */
public final class CandidateListData {

    private CandidateListData() {
    }

    /** The columns a list can be sorted by. */
    public enum Column {
        /** the committee's pick score, best first when descending */
        PICK, NAME, AGE, POSITION, TRAINER, COMMITTEE, TIP, CLUB, SINCE
    }

    /**
     * One man of a list.
     *
     * @param ref what the screen draws (the row, the entry...)
     * @param position null when unknown
     * @param trainerLevel 0 = not seen, else 1..5
     * @param committeeRank 0 amateur, 1 within the band, 2 over it
     * @param since the day he joined the list (epoch day), 0 when unknown
     * @param placeId POS-c: the id of the place he would play for the club today (Places), null when unknown
     */
    public record Item<T>(T ref, String name, int age, Position position, int trainerLevel, double score,
            int committeeRank, boolean tipped, String club, long since, boolean favoured, String placeId) {

        public Item(T ref, String name, int age, Position position, int trainerLevel, double score,
                int committeeRank, boolean tipped, String club, long since, boolean favoured) {
            this(ref, name, age, position, trainerLevel, score, committeeRank, tipped, club, since, favoured, null);
        }
    }

    /**
     * @param line null = every line; favouredOnly keeps only the man the committee favours
     * @param placeId POS-c: one modern place (its id: {@code cb}), null = no place filter
     */
    public record Filter(Position.Line line, boolean favouredOnly, Position place, String placeId) {
        public static final Filter NONE = new Filter(null, false);

        public Filter(Position.Line line, boolean favouredOnly) {
            this(line, favouredOnly, null, null);
        }

        public Filter(Position.Line line, boolean favouredOnly, Position place) {
            this(line, favouredOnly, place, null);
        }
    }

    /** The items that pass the filter, in the sort order; a null column keeps the order given. */
    public static <T> List<Item<T>> apply(List<Item<T>> items, Column column, boolean descending, Filter filter) {
        List<Item<T>> out = new ArrayList<>();
        Filter f = filter != null ? filter : Filter.NONE;
        for (Item<T> i : items) {
            if (f.line() != null && (i.position() == null || i.position().getLine() != f.line())) {
                continue;
            }
            // FIX-CB65: one place (centre-half...): a man placed there, or a back of the old sheets who plays it
            if (f.place() != null && (i.position() == null || !i.position().fits(f.place()))) {
                continue;
            }
            // POS-c: one place of the day's modern set (a centre back), as the club would play him
            if (f.placeId() != null && !f.placeId().equals(i.placeId())) {
                continue;
            }
            if (f.favouredOnly() && !i.favoured()) {
                continue;
            }
            out.add(i);
        }
        if (column != null) {
            Comparator<Item<T>> cmp = comparator(column);
            out.sort(descending ? cmp.reversed() : cmp);
        }
        return out;
    }

    /** The natural direction of a column: pick, trainer, committee and since best/latest first, the rest low to high. */
    public static boolean defaultDescending(Column column) {
        return column == Column.PICK || column == Column.TRAINER || column == Column.COMMITTEE
                || column == Column.SINCE;
    }

    private static <T> Comparator<Item<T>> comparator(Column column) {
        Comparator<Item<T>> byName = Comparator.comparing(i -> i.name() == null ? "" : i.name(),
                String.CASE_INSENSITIVE_ORDER);
        Comparator<Item<T>> main = switch (column) {
            case PICK -> Comparator.comparingDouble(Item::score);
            case NAME -> byName;
            case AGE -> Comparator.comparingInt(Item::age);
            case POSITION -> Comparator.comparingInt(i -> i.position() == null ? 99 : i.position().displayOrder());
            case TRAINER -> Comparator.comparingInt(Item::trainerLevel);
            // descending puts the man who costs least (amateur) first
            case COMMITTEE -> Comparator.comparingInt((Item<T> i) -> -i.committeeRank());
            case TIP -> Comparator.comparing(Item::tipped);
            case CLUB -> Comparator.comparing(i -> i.club() == null ? "" : i.club(), String.CASE_INSENSITIVE_ORDER);
            case SINCE -> Comparator.comparingLong(Item::since);
        };
        return column == Column.NAME ? main : main.thenComparing(byName);
    }
}
