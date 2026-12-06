package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Country;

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
