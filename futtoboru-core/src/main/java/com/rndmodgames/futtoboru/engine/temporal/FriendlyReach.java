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
        if (isFiller(a) || isFiller(b)) {
            return false; // FIX-L4-MISC: a generated cup-qualifier name is no club to write to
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

    /**
     * FIX-L4-MISC (L4-08): true for a generated filler club (a cup-qualifying entrant the sources do not name): friendlies
     * come from real clubs in the data, never from these. False when the club or its record is unknown. FILLER-FLAG: the
     * record's {@code generated} flag (set by the builder that made the club), never its note text.
     */
    public static boolean isFiller(Club c) {
        if (c != null && c.isPlaceholderEntrant()) {
            return true; // NAC67-30: an invented continental entrant is no club to write to
        }
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader
                .loadedOrNull();
        if (c == null || c.getDataId() == null || db == null || db.getGameData() == null) {
            return false;
        }
        return isFiller(db.getGameData().get(com.rndmodgames.futtoboru.system.data.GameData.CLUB, c.getDataId()));
    }

    /** FILLER-FLAG: true when the club record carries {@code generated: true} */
    static boolean isFiller(com.rndmodgames.futtoboru.system.data.DataRecord r) {
        return r != null && Boolean.TRUE.equals(r.bool("generated", false));
    }

    /** SCO65-04 (placeholder, D30): the share of foreign-but-in-reach pairings an AI club's friendly search accepts, per day */
    public static final double VISIT_SHARE = 0.1;

    /**
     * SCO65-04: whether two clubs of different countries in one reach group may be paired by a search on {@code day}: a
     * club of the same country always (or unknown countries), a visit from the neighbour country only occasionally
     * (a fixed share, decided by the pair and the day so a seeded game repeats). The manager's own invitations are not
     * limited by this ({@link #withinReach}).
     */
    public static boolean pairingAllowed(Club a, Club b, java.time.LocalDate day) {
        if (!withinReach(a, b) || metRecently(a, b, day)) {
            return false;
        }
        if (sameCountry(a, b) || countryOf(a) == null || countryOf(b) == null) {
            return true;
        }
        long lo = Math.min(String.valueOf(a.getId()).hashCode(), String.valueOf(b.getId()).hashCode());
        long hi = Math.max(String.valueOf(a.getId()).hashCode(), String.valueOf(b.getId()).hashCode());
        long x = (lo * 31 + hi) * 0x9E3779B97F4A7C15L + day.toEpochDay() * 0xBF58476D1CE4E5B9L;
        x ^= x >>> 31;
        x *= 0x94D049BB133111EBL;
        x ^= x >>> 29;
        int h = (int) Math.floorMod(x, 1000L);
        return h < VISIT_SHARE * 1000;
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

    /** ARG68-16 (placeholder, D30): the days either side of a match between two clubs in which an AI friendly is not arranged */
    public static final int REMATCH_DAYS = 14;

    /**
     * ARG68-16 (D31): true when the two clubs played (or are to play) each other, in any competition or friendly, within
     * {@link #REMATCH_DAYS} days of {@code day}: the arranger does not book an opponent met a few days ago.
     */
    public static boolean metRecently(Club a, Club b, java.time.LocalDate day) {
        if (a == null || b == null || a.getId() == null || b.getId() == null || day == null) {
            return false;
        }
        for (java.util.List<com.rndmodgames.futtoboru.data.Match> list : java.util.Arrays.asList(a.getPlayedMatches(),
                a.getScheduledMatches())) {
            for (com.rndmodgames.futtoboru.data.Match m : list != null ? list : java.util.List.<com.rndmodgames.futtoboru.data.Match>of()) {
                if (m == null || m.getMatchDateTime() == null) {
                    continue;
                }
                boolean pair = (b.getId().equals(m.getHomeClubId()) && a.getId().equals(m.getAwayClubId()))
                        || (a.getId().equals(m.getHomeClubId()) && b.getId().equals(m.getAwayClubId()));
                if (pair && Math.abs(java.time.temporal.ChronoUnit.DAYS.between(m.getMatchDateTime().toLocalDate(), day))
                        < REMATCH_DAYS) {
                    return true;
                }
            }
        }
        return false;
    }
}
