package com.rndmodgames.futtoboru.engine.positions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Position;

/**
 * POS-a (D80): the table of {@code era/positions.json}: the sets of places and the dated rows that say which set holds
 * for a country. A day and a country read the latest begun row of that country, else the latest begun row with no
 * country; with no row at all the old places hold ({@link #OLD}). Sets and rows merge by id across packs (a mod's row
 * replaces the core row of its id). validate.py checks the same rules.
 */
public final class PositionEra {

    /** A dated row: from {@code from}, {@code country} (null: every country without its own rows) plays {@code set}. */
    public record Row(String id, String set, String country, LocalDate from) {
    }

    /** The old places, each stored position its own place: what holds when no row has begun. */
    public static final List<Place> OLD;
    static {
        List<Place> old = new ArrayList<>();
        for (Position p : Position.values()) {
            old.add(Place.own(p));
        }
        OLD = List.copyOf(old);
    }

    /** No file read: the old places always. */
    public static final PositionEra EMPTY = new PositionEra(Map.of(), List.of());

    private static final Set<String> SIDES = Set.of("right", "left");

    private final Map<String, List<Place>> sets;
    private final List<Row> rows;

    private PositionEra(Map<String, List<Place>> sets, List<Row> rows) {
        this.sets = sets;
        this.rows = rows;
    }

    /** @return the places of the set that holds on {@code date} for {@code country} (data id, null = no country) */
    public List<Place> placesAt(LocalDate date, String country) {
        Row row = rowAt(date, country);
        return row == null ? OLD : sets.get(row.set());
    }

    /** @return the row that holds on {@code date} for {@code country}, or null (none has begun) */
    public Row rowAt(LocalDate date, String country) {
        if (date == null) {
            return null;
        }
        Row own = null;
        Row any = null;
        for (Row r : rows) {
            if (r.from().isAfter(date)) {
                continue;
            }
            if (r.country() == null) {
                any = later(any, r);
            } else if (r.country().equals(country)) {
                own = later(own, r);
            }
        }
        return own != null ? own : any;
    }

    /** TAC66-09: the places of every set (a place id may repeat across sets), in file order. */
    public List<Place> allPlaces() {
        List<Place> out = new ArrayList<>();
        for (List<Place> set : sets.values()) {
            out.addAll(set);
        }
        return out;
    }

    /** @return every row, in file order */
    public List<Row> rows() {
        return rows;
    }

    private static Row later(Row a, Row b) {
        return a == null || !b.from().isBefore(a.from()) ? b : a;
    }

    /**
     * @param filesJson the text of every {@code era/positions.json} (core first, then mods)
     * @throws IllegalArgumentException an unknown line, position, side or set, a bad date, a set with no places
     */
    public static PositionEra parse(List<String> filesJson) {
        Map<String, List<Place>> sets = new LinkedHashMap<>();
        Map<String, Row> rows = new LinkedHashMap<>();
        for (String text : filesJson) {
            JsonValue root = new JsonReader().parse(text);
            JsonValue setList = root.get("sets");
            for (JsonValue s = setList == null ? null : setList.child; s != null; s = s.next) {
                String id = s.getString("id", "");
                List<Place> places = new ArrayList<>();
                JsonValue pl = s.get("places");
                for (JsonValue p = pl == null ? null : pl.child; p != null; p = p.next) {
                    places.add(place(id, p));
                }
                if (id.isEmpty() || places.isEmpty()) {
                    throw new IllegalArgumentException("position set `" + id + "` needs an id and places");
                }
                sets.put(id, List.copyOf(places));
            }
            JsonValue rowList = root.get("rows");
            for (JsonValue r = rowList == null ? null : rowList.child; r != null; r = r.next) {
                String id = r.getString("id", "");
                LocalDate from;
                try {
                    from = LocalDate.parse(r.getString("from", ""));
                } catch (java.time.format.DateTimeParseException e) {
                    throw new IllegalArgumentException("position row `" + id + "`: `from` must be yyyy-mm-dd");
                }
                rows.put(id, new Row(id, r.getString("set", ""), r.getString("country", null), from));
            }
        }
        for (Row r : rows.values()) {
            if (!sets.containsKey(r.set())) {
                throw new IllegalArgumentException("position row `" + r.id() + "`: unknown set `" + r.set() + "`");
            }
        }
        return new PositionEra(Map.copyOf(sets), List.copyOf(rows.values()));
    }

    private static Place place(String set, JsonValue p) {
        String id = p.getString("id", "");
        String where = "position set `" + set + "` place `" + id + "`";
        Place.Line line;
        try {
            line = Place.Line.valueOf(p.getString("line", "").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(where + ": unknown line");
        }
        List<Position> from = new ArrayList<>();
        JsonValue f = p.get("from");
        for (JsonValue v = f == null ? null : f.child; v != null; v = v.next) {
            Position pos = Position.fromDataId(v.asString());
            if (pos == null || !pos.getDataId().equals(v.asString())) {
                throw new IllegalArgumentException(where + ": unknown position `" + v.asString() + "`");
            }
            from.add(pos);
        }
        if (from.isEmpty()) {
            throw new IllegalArgumentException(where + ": reads no position");
        }
        List<String> skills = new ArrayList<>();
        JsonValue sk = p.get("skills");
        for (JsonValue v = sk == null ? null : sk.child; v != null; v = v.next) {
            skills.add(v.asString());
        }
        String side = p.getString("side", null);
        if (side != null && !SIDES.contains(side)) {
            throw new IllegalArgumentException(where + ": side is right or left");
        }
        return new Place(id, line, from, skills, side);
    }
}
