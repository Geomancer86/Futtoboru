package com.rndmodgames.futtoboru.tables.competitions;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.tables.authority.AuthorityDirectory;

/**
 * MC-05 (D58 rail 5): the rows of the Competitions screen as data: grouped by country and governing body, and
 * filtered by country. No UI and no country named, so it is tested headless.
 */
public final class CompetitionListing {

    /**
     * One competition of the screen.
     *
     * @param name      the competition's name
     * @param count     clubs (a league) or teams (a cup)
     * @param country   where it is played, or null when unknown
     * @param authority the body that runs it, or null when unknown
     * @param open      what a click on the name does
     */
    public record Row(String name, int count, Country country, Authority authority, Runnable open) {
    }

    private CompetitionListing() {
    }

    /** @return the same country by data id, else by common name (two objects of one country are one) */
    public static String key(Country country) {
        if (country == null) {
            return "";
        }
        if (country.getDataId() != null) {
            return country.getDataId();
        }
        return country.getCommonName() == null ? "" : country.getCommonName();
    }

    /** FIX-REV3-ARG (REV3-06): a competition with no entrants this year is not listed */
    public static boolean hasNoEntrants(int count) {
        return count <= 0;
    }

    public static boolean sameCountry(Country a, Country b) {
        return a != null && b != null && key(a).equals(key(b));
    }

    /** @return the rows' countries, once each, by name (rows without a country add none) */
    public static List<Country> countries(List<Row> rows) {
        Map<String, Country> seen = new LinkedHashMap<>();
        for (Row row : rows) {
            if (row.country() != null) {
                seen.putIfAbsent(key(row.country()), row.country());
            }
        }
        List<Country> out = new ArrayList<>(seen.values());
        out.sort(Comparator.comparing(AuthorityDirectory::countryName));
        return out;
    }

    /** @return the rows of {@code country}; all of them for null */
    public static List<Row> filter(List<Row> rows, Country country) {
        if (country == null) {
            return new ArrayList<>(rows);
        }
        List<Row> out = new ArrayList<>();
        for (Row row : rows) {
            if (sameCountry(row.country(), country)) {
                out.add(row);
            }
        }
        return out;
    }

    /** @return the rows by country name, then governing body, then the order they came in */
    public static List<Row> grouped(List<Row> rows) {
        return grouped(rows, null);
    }

    /**
     * FIX-ARG-WORLD: {@link #grouped(List)} with the player's own country first ({@code home}, null: none), so the
     * screen opens on his league, not on another country's
     */
    public static List<Row> grouped(List<Row> rows, Country home) {
        List<Row> out = new ArrayList<>(rows);
        out.sort(Comparator.comparing((Row r) -> home != null && sameCountry(r.country(), home) ? 0 : 1)
                .thenComparing((Row r) -> AuthorityDirectory.countryName(r.country()))
                .thenComparing(r -> r.authority() == null || r.authority().getName() == null ? ""
                        : r.authority().getName()));
        return out;
    }
}
