package com.rndmodgames.futtoboru.engine.temporal;

import java.util.Map;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;

/**
 * FIX-ARG-MATCHDAY: which clubs can meet in a friendly or a fixture offer, the player's committee and the AI clubs
 * alike (D31). Two clubs are within reach when they play in the same country, or when their countries share a
 * {@code friendlyReach} group in {@code countries.json} (England, Scotland, Wales and Ireland: "british-isles", the
 * Football League clubs' Scottish and Irish friendlies; Argentina and Uruguay: "river-plate"). Lomas Athletic does not
 * write to Celtic for a Saturday friendly across the ocean; tours are another matter ({@code engine.travel.Tours}).
 * A club without a country is within reach of any (the rule never removes a partner it cannot place).
 */
public final class FriendlyReach {

    /** country data id to its reach group, installed from the game data at load */
    private static volatile Map<String, String> groups = Map.of();

    private FriendlyReach() {
    }

    /** DatabaseLoader: each country's {@code friendlyReach} group (countries without one are left out) */
    public static void install(Map<String, String> countryGroups) {
        groups = countryGroups == null ? Map.of() : Map.copyOf(countryGroups);
    }

    /** the groups installed now (tests restore them) */
    static Map<String, String> installed() {
        return groups;
    }

    /** @return true when clubs of the two countries (data ids) may meet in a friendly */
    public static boolean countriesWithinReach(String a, String b) {
        if (a == null || b == null || a.equals(b)) {
            return true;
        }
        String ga = groups.get(a);
        return ga != null && ga.equals(groups.get(b));
    }

    /** @return true when the two clubs may meet in a friendly (same club: true) */
    public static boolean withinReach(Club a, Club b) {
        if (a == null || b == null || a == b) {
            return true;
        }
        if (!countriesWithinReach(countryOf(a), countryOf(b))) {
            return false;
        }
        // FIX-ARGREV-09: two clubs of different regional bodies (Cordoba and La Rioja) are far apart: no Saturday friendly
        String ra = regionOf(a);
        String rb = regionOf(b);
        return ra == null || rb == null || ra.equals(rb);
    }

    /**
     * FIX-ARGREV-09: the regional body whose league the club plays in ({@code authorities.json} kind regional), or null
     * for a club outside every regional pyramid. Read from the data; no body or province id in Java.
     */
    public static String regionOf(Club c) {
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader
                .loadedOrNull();
        return db == null ? null : regionOf(c, db.getGameData());
    }

    /** {@link #regionOf(Club)} against the given data */
    public static String regionOf(Club c, com.rndmodgames.futtoboru.system.data.GameData data) {
        com.rndmodgames.futtoboru.data.League league = c == null ? null : c.getCurrentLeague();
        if (league == null || league.getDataId() == null || data == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.season.RegionalLeagues.Division d = com.rndmodgames.futtoboru.engine.season.RegionalLeagues
                .divisionOf(data, league.getDataId());
        return d == null ? null : d.body();
    }

    /** @return true when the two clubs play in the same country (both known) */
    public static boolean sameCountry(Club a, Club b) {
        String ca = countryOf(a);
        String cb = countryOf(b);
        return ca != null && cb != null && Objects.equals(ca, cb);
    }

    private static String countryOf(Club c) {
        return c == null || c.getCountry() == null ? null : c.getCountry().getDataId();
    }
}
