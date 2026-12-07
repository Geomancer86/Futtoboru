package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.StateSpan;

/**
 * W65-02 (WORLD_1965 4.1): which countries a New Game on a day offers. A state is offered when it exists on the day
 * ({@code from}/{@code until}) and no state existing on that day names it among its {@code successors}: in 1965 the
 * Soviet Union stands for Russia and Ukraine, West and East Germany for Germany, Yugoslavia and Czechoslovakia for
 * their modern states; in 1888 none of them exists and the modern records show as before.
 */
public final class StatesByDate {

    private StatesByDate() {
    }

    /** W65-01/W65-02: puts the record's names by date, dates and successors on the country (DatabaseLoader) */
    public static void dateFrom(Country country, DataRecord record, GameData data) {
        country.setNameHistory(data.countryNames(record));
        country.setDates(record.str("from", null), record.str("until", null));
        country.setSuccessors(record.has("successors") ? new ArrayList<>(record.refs("successors")) : null);
    }

    /**
     * W65-15: links each country to the dated states that name it among their successors (the Soviet Union for
     * Ukraine, both Germanies for Germany), in the given order; {@link #stateOf} reads the links.
     */
    public static void linkPredecessors(List<Country> countries) {
        if (countries == null) {
            return;
        }
        Map<String, List<Country>> before = new HashMap<>();
        for (Country c : countries) {
            if (c != null) {
                for (String s : c.getSuccessors()) {
                    before.computeIfAbsent(s, k -> new ArrayList<>()).add(c);
                }
            }
        }
        for (Country c : countries) {
            if (c != null) {
                c.setPredecessors(before.get(c.getDataId()));
            }
        }
    }

    /** W65-15: the club's {@code stateHistory} [{from?, until?, country}] from its record (null when absent) */
    public static List<StateSpan> stateHistoryOf(DataRecord record) {
        JsonValue v = record == null ? null : record.raw("stateHistory");
        if (v == null || !v.isArray()) {
            return null;
        }
        List<StateSpan> out = new ArrayList<>();
        for (JsonValue s = v.child; s != null; s = s.next) {
            if (s.isObject() && s.getString("country", null) != null) {
                out.add(new StateSpan(s.getString("from", null), s.getString("until", null), s.getString("country")));
            }
        }
        return out.isEmpty() ? null : out;
    }

    /**
     * W65-15 (WORLD_1965 Q2): the state a club played for on the day. The club keeps its modern country (the place);
     * when a dated state standing on the day names that country among its successors, the club belongs to it (a Kyiv
     * club is Soviet in 1965, Ukrainian in 1995). A {@code stateHistory} spell covering the day decides when the
     * successors are ambiguous; without one, the earliest-founded standing state wins (West Germany, founded before
     * East Germany, for a German club 1949-1990). No change for a club whose country has no predecessor standing.
     *
     * @return the state, or the club's own country (null only when the club has none)
     */
    public static Country stateOf(Club club, LocalDate day) {
        Country own = club == null ? null : club.getCountry();
        if (own == null || day == null || own.getPredecessors().isEmpty()) {
            return own;
        }
        String d = day.toString();
        for (StateSpan span : club.getStateHistory()) {
            if (span.covers(d)) {
                if (span.getCountry().equals(own.getDataId())) {
                    return own;
                }
                for (Country p : own.getPredecessors()) {
                    if (span.getCountry().equals(p.getDataId()) && p.existsOn(d)) {
                        return p;
                    }
                }
            }
        }
        Country best = null;
        for (Country p : own.getPredecessors()) {
            if (p.existsOn(d) && (best == null || p.getFrom() != null
                    && (best.getFrom() == null || p.getFrom().compareTo(best.getFrom()) < 0))) {
                best = p;
            }
        }
        return best == null ? own : best;
    }

    /**
     * W65-15: the name of the club's country to show on the day: the state's dated name when the club belongs to a
     * historical state ("Soviet Union"), else the country's common name as before (null when the club has none).
     */
    public static String countryNameOf(Club club, LocalDate day) {
        Country own = club == null ? null : club.getCountry();
        Country state = stateOf(club, day);
        if (state == null) {
            return null;
        }
        return state == own ? own.getCommonName() : state.getNameOn(day);
    }

    /** W65-15: "Dynamo Kyiv (Soviet Union)" while the club belongs to a historical state, else the club's name */
    public static String displayName(Club club, LocalDate day) {
        if (club == null) {
            return null;
        }
        Country state = stateOf(club, day);
        return state == null || state == club.getCountry() ? club.getName()
                : club.getName() + " (" + state.getNameOn(day) + ")";
    }

    /** @return the countries of a career starting on the day, in the given order (all of them when day is null) */
    public static List<Country> offered(List<Country> countries, LocalDate day) {
        List<Country> out = new ArrayList<>();
        if (countries == null) {
            return out;
        }
        if (day == null) {
            out.addAll(countries);
            return out;
        }
        Set<String> covered = new HashSet<>();
        for (Country c : countries) {
            if (c != null && c.existsOn(day)) {
                covered.addAll(c.getSuccessors());
            }
        }
        for (Country c : countries) {
            if (c != null && c.existsOn(day) && !covered.contains(c.getDataId())) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * POL-04: the country a state-bound record (a national body) reads as on the day: its own id while that state
     * exists; once it has ended ({@code until} passed) its only successor, followed on (west-germany reads as germany
     * from 3 Oct 1990). Unknown ids, a null day, a state still standing and an ambiguous or missing successor change
     * nothing, so every read before the end date is the stored id.
     *
     * @param lookup country by data id (null result = unknown)
     */
    public static String countryIdOn(String countryId, LocalDate day, java.util.function.Function<String, Country> lookup) {
        String id = countryId;
        for (int hops = 0; id != null && day != null && lookup != null && hops < 5; hops++) {
            Country c = lookup.apply(id);
            if (c == null || c.existsOn(day) || c.getSuccessors().size() != 1) {
                break;
            }
            id = c.getSuccessors().get(0);
        }
        return id;
    }

    /** @return true when a career starting on the day offers the country */
    public static boolean isOffered(Country country, List<Country> countries, LocalDate day) {
        return offered(countries, day).contains(country);
    }

    /**
     * @return the countries a man can be born in before the day: every state founded by then (a dissolved one stays,
     *         "born in Kyiv, USSR"), in the given order
     */
    public static List<Country> bornBy(List<Country> countries, LocalDate day) {
        List<Country> out = new ArrayList<>();
        if (countries == null) {
            return out;
        }
        String d = day == null ? null : day.toString();
        for (Country c : countries) {
            if (c != null && (d == null || c.getFrom() == null || c.getFrom().compareTo(d) <= 0)) {
                out.add(c);
            }
        }
        return out;
    }
}
