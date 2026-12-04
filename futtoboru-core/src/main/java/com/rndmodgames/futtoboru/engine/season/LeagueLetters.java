package com.rndmodgames.futtoboru.engine.season;

import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MC-05 (D58 rail 5): the wording of a league's season letters comes from the league, not from England. A league's
 * formal name in running text ("English Football League", "Scottish Football League") is the bundle line
 * {@code league_formal_<competition data id>}; a league without one is called by its own name.
 */
public final class LeagueLetters {

    /** bundle key prefix of a league's formal name (the competition data id follows) */
    public static final String FORMAL_KEY = "league_formal_";

    private LeagueLetters() {
    }

    /** @return the league's formal name for a letter: the bundle's line for its data id, else its own name */
    public static String formalName(SaveGame game, League league) {
        if (league == null) {
            return "";
        }
        String dataId = Leagues.declaredIdOf(game, league);
        if (dataId != null) {
            String key = FORMAL_KEY + dataId;
            String value = LanguageModLoader.getValue(key);
            if (value != null && !value.equals(key)) {
                return value;
            }
        }
        return league.getName() == null ? "" : league.getName();
    }
}
