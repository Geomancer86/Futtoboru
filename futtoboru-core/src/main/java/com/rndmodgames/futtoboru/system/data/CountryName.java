package com.rndmodgames.futtoboru.system.data;

import java.io.Serializable;
import java.util.List;

/**
 * W65-01: one dated name of a country ({@code nameHistory} in {@code countries.json}): in force from {@code from}
 * to {@code until} inclusive (null = until the next entry or on). Dates are {@code yyyy}, {@code yyyy-mm} or
 * {@code yyyy-mm-dd} and compare as text, so {@code 1949} sorts before {@code 1949-05-23}; a partial
 * {@code until} covers its whole year or month. Same rule as {@code country_name_on} in validate.py.
 */
public final class CountryName implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String from;
    private final String until;
    private final String name;

    public CountryName(String from, String until, String name) {
        this.from = from;
        this.until = until;
        this.name = name;
    }

    public String getFrom() {
        return from;
    }

    /** @return the last day of the name, or null when it runs to the next entry */
    public String getUntil() {
        return until;
    }

    public String getName() {
        return name;
    }

    /** @return true when the name was in force on the day */
    public boolean inForceOn(String day) {
        return from != null && from.compareTo(day) <= 0
                && (until == null || day.compareTo(until) <= 0 || day.startsWith(until));
    }

    /** @return the latest name in force on the day, else {@code fallback} (the record's own name) */
    public static String nameOn(List<CountryName> names, String day, String fallback) {
        if (names == null || day == null) {
            return fallback;
        }
        CountryName best = null;
        for (CountryName n : names) {
            if (n.inForceOn(day) && (best == null || n.from.compareTo(best.from) >= 0)) {
                best = n;
            }
        }
        return best == null ? fallback : best.name;
    }

    @Override
    public String toString() {
        return name;
    }
}
