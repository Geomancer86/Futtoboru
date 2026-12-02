package com.rndmodgames.futtoboru.engine.fans;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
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
}
