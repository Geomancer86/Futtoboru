package com.rndmodgames.futtoboru.engine.fans;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RIV-01: a derby is a fixture between two clubs that list each other as {@code rivals} in {@code clubs.json}
 * (sourced per club, H-05; the same data the fan meter's derby goal reads, G-10). Reads only; any club, player or AI.
 */
public final class Derbies {

    private Derbies() {
    }

    /** True when either club lists the other as a rival. */
    public static boolean isDerby(Club a, Club b) {
        return FanMeter.isRival(a, b);
    }

    /** True when the match is between two clubs of the save that are rivals. */
    public static boolean isDerby(SaveGame game, Match match) {
        if (game == null || match == null || match.getHomeClubId() == null || match.getAwayClubId() == null) {
            return false;
        }
        return isDerby(game.getClubById(match.getHomeClubId()), game.getClubById(match.getAwayClubId()));
    }

    /** As {@link #isDerby(SaveGame, Match)}, looking the clubs up in the database (for screens without a save). */
    public static boolean isDerby(Match match) {
        if (match == null || match.getHomeClubId() == null || match.getAwayClubId() == null) {
            return false;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        return db != null && isDerby(db.getClubById(match.getHomeClubId()), db.getClubById(match.getAwayClubId()));
    }

    /**
     * ARGD-05: the name the rivalry between the two clubs is known by ("Superclasico"), from the clubs' {@code rivalryNames}
     * data (either club's row, either way round); null when the data gives none or they are no rivals. No country literal.
     */
    public static String rivalryName(Club a, Club b) {
        if (a == null || b == null || a.getDataId() == null || b.getDataId() == null || !isDerby(a, b)) {
            return null;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        return rivalryName(db == null ? null : db.getGameData(), a.getDataId(), b.getDataId());
    }

    /** The rivalry name of two clubs by data id, read from {@code data} (either club's row); null when none. */
    public static String rivalryName(GameData data, String clubA, String clubB) {
        if (data == null || clubA == null || clubB == null) {
            return null;
        }
        String named = nameOn(data, clubA, clubB);
        return named != null ? named : nameOn(data, clubB, clubA);
    }

    private static String nameOn(GameData data, String clubId, String otherId) {
        DataRecord rec = data.get(GameData.CLUB, clubId);
        String other = data.resolve(GameData.CLUB, otherId);
        com.badlogic.gdx.utils.JsonValue rows = rec == null || other == null ? null : rec.raw("rivalryNames");
        if (rows == null) {
            return null;
        }
        for (com.badlogic.gdx.utils.JsonValue row = rows.child; row != null; row = row.next) {
            if (other.equals(data.resolve(GameData.CLUB, row.getString("club", "")))) {
                return row.getString("name", null);
            }
        }
        return null;
    }

    /** The rivalry name of a fixture of the save (null: no derby, or an unnamed one). */
    public static String rivalryName(SaveGame game, Match match) {
        if (game == null || match == null || match.getHomeClubId() == null || match.getAwayClubId() == null) {
            return null;
        }
        return rivalryName(game.getClubById(match.getHomeClubId()), game.getClubById(match.getAwayClubId()));
    }

    /** The rivalry name of a fixture, clubs looked up in the database (screens without a save). */
    public static String rivalryName(Match match) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        if (db == null || match == null || match.getHomeClubId() == null || match.getAwayClubId() == null) {
            return null;
        }
        return rivalryName(db.getClubById(match.getHomeClubId()), db.getClubById(match.getAwayClubId()));
    }
}
