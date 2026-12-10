package com.rndmodgames.futtoboru.tables.squad;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.injuries.Availability;

/**
 * QOL-04: sorting and filtering of the squad list. Pure: the table maps each man to a {@link Row}, calls
 * {@link #apply} and draws the result; nothing here reads or changes the game. The sort and filter state and their
 * widgets are the shared {@code ListControls} (PT-C04s).
 */
public final class PlayersListData {

    private PlayersListData() {
    }

    /** Every column of the list sorts. */
    public enum Column {
        NAME, AGE, COUNTRY, POSITION, WAGE, CONTRACT, CONDITION, INJURY, FAN, SPIRITS,
        ACCELERATION, SPEED, STRENGTH, STAMINA, JUMPING, PASSING, LONG_SHOTS, HEADING, TACKLING, MARKING,
        DETERMINATION, POSITIONING, TEAMWORK;

        /** @return true for an attribute column (value from {@link Row#attributes}) */
        public boolean isAttribute() {
            return ordinal() >= ACCELERATION.ordinal();
        }
    }

    /**
     * One man of the squad.
     *
     * @param ref         what the table draws
     * @param position    null when unknown
     * @param weeklyPence his wage a week, 0 for an amateur (expenses only)
     * @param contractEnd the epoch day his engagement ends, {@link Long#MAX_VALUE} when it has no end date
     * @param condition   0..100 (G-09)
     * @param injuryDays  days he is still out, 0 when fit
     * @param attributes  the attribute columns' values (a missing one counts as 0)
     * @param spirits     0..100 (MOR-01b), sorted by the figure behind the word
     */
    public record Row<T>(T ref, String name, int age, String country, Position position, int weeklyPence,
            long contractEnd, double condition, int injuryDays, int fan, Map<Column, Float> attributes, double spirits,
            Availability.Reason reason, String placeId) {

        /** UXP-02: a row that is out for an injury when it has days left, else available; no modern place. */
        public Row(T ref, String name, int age, String country, Position position, int weeklyPence,
                long contractEnd, double condition, int injuryDays, int fan, Map<Column, Float> attributes,
                double spirits) {
            this(ref, name, age, country, position, weeklyPence, contractEnd, condition, injuryDays, fan, attributes,
                    spirits, injuryDays > 0 ? Availability.Reason.INJURED : Availability.Reason.AVAILABLE, null);
        }

        /** A row without spirits (level, 50). */
        public Row(T ref, String name, int age, String country, Position position, int weeklyPence,
                long contractEnd, double condition, int injuryDays, int fan, Map<Column, Float> attributes) {
            this(ref, name, age, country, position, weeklyPence, contractEnd, condition, injuryDays, fan, attributes,
                    50);
        }

        float attribute(Column c) {
            Float v = attributes != null ? attributes.get(c) : null;
            return v != null ? v : 0f;
        }
    }

    /** An empty attribute map for a row. */
    public static Map<Column, Float> attributes() {
        return new EnumMap<>(Column.class);
    }

    /** UXP-02: the availability choices of the list's filter, in the order of the box. */
    public enum Avail {
        ALL("squad_avail_all"), FIT("squad_avail_fit"), INJURED("squad_avail_injured"),
        CALLED_UP("squad_avail_called_up"), UNREGISTERED("squad_avail_unregistered"), OTHER("squad_avail_other");

        private final String key;

        Avail(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }

        /** @return true when a man with this availability reason is shown under this choice */
        public boolean shows(Availability.Reason reason) {
            Availability.Reason r = reason == null ? Availability.Reason.AVAILABLE : reason;
            return switch (this) {
                case ALL -> true;
                case FIT -> r == Availability.Reason.AVAILABLE;
                case INJURED -> r == Availability.Reason.INJURED;
                case CALLED_UP -> r == Availability.Reason.CALLED_UP;
                case UNREGISTERED -> r == Availability.Reason.UNREGISTERED;
                case OTHER -> r != Availability.Reason.AVAILABLE && r != Availability.Reason.INJURED
                        && r != Availability.Reason.CALLED_UP && r != Availability.Reason.UNREGISTERED;
            };
        }
    }

    /** The rows of {@code line} (null = every line), in the sort order; a null column keeps the order given. */
    public static <T> List<Row<T>> apply(List<Row<T>> rows, Column column, boolean descending, Position.Line line) {
        return apply(rows, column, descending, line, null, Avail.ALL);
    }

    /**
     * UXP-02: as above, also of one modern place ({@code placeId}, null = every place) and one availability choice.
     */
    public static <T> List<Row<T>> apply(List<Row<T>> rows, Column column, boolean descending, Position.Line line,
            String placeId, Avail avail) {
        Avail choice = avail == null ? Avail.ALL : avail;
        List<Row<T>> out = new ArrayList<>();
        for (Row<T> r : rows) {
            if ((line == null || (r.position() != null && r.position().getLine() == line))
                    && (placeId == null || placeId.equals(r.placeId())) && choice.shows(r.reason())) {
                out.add(r);
            }
        }
        if (column != null) {
            Comparator<Row<T>> cmp = comparator(column);
            out.sort(descending ? cmp.reversed() : cmp);
        }
        return out;
    }

    /** The first click's direction: wage, condition, spirits, fans and attributes high first; the rest low to high. */
    public static boolean defaultDescending(Column column) {
        return column == Column.WAGE || column == Column.CONDITION || column == Column.SPIRITS
                || column == Column.FAN || column.isAttribute();
    }

    private static <T> Comparator<Row<T>> comparator(Column column) {
        Comparator<Row<T>> byName = Comparator.comparing(r -> r.name() == null ? "" : r.name(),
                String.CASE_INSENSITIVE_ORDER);
        Comparator<Row<T>> main = switch (column) {
            case NAME -> byName;
            case AGE -> Comparator.comparingInt(Row::age);
            case COUNTRY -> Comparator.comparing(r -> r.country() == null ? "" : r.country(),
                    String.CASE_INSENSITIVE_ORDER);
            case POSITION -> Comparator.comparingInt(r -> r.position() == null ? 99 : r.position().displayOrder());
            case WAGE -> Comparator.comparingInt(Row::weeklyPence);
            case CONTRACT -> Comparator.comparingLong(Row::contractEnd);
            case CONDITION -> Comparator.comparingDouble(Row::condition);
            case INJURY -> Comparator.comparingInt(Row::injuryDays);
            case FAN -> Comparator.comparingInt(Row::fan);
            case SPIRITS -> Comparator.comparingDouble(Row::spirits);
            default -> Comparator.comparingDouble(r -> r.attribute(column));
        };
        return main.thenComparing(byName);
    }
}
