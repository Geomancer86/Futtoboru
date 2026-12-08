package com.rndmodgames.futtoboru.engine.country;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * DC-02 (D80: a new country is data only; England is a country like any other): the one resolver for the country
 * (data id) of a club, a league, a competition, an edition and the game itself. Every league, competition and club
 * carries its country from the data (competition records' {@code country}, club records' {@code country}), England's
 * explicitly like any other; a save made before DC-02 is given England on load (SaveMigrations v12 -> v13), the only
 * country that could be missing then.
 *
 * <p>Pure lookups: nothing is logged or thrown, nothing is drawn. The "else England" fallbacks still spread over the
 * engine move here card by card (DC-03a-c); {@link #LEGACY_COUNTRY} is the one place that names the old default.
 */
public final class CountryContext {

    /**
     * The country an object with no country meant before DC-02 (England, the first and long the only playable
     * country). Read by the save migration and by {@link #of(League)} for a league that names none at all.
     */
    public static final String LEGACY_COUNTRY = "england";

    private CountryContext() {
    }

    /** @return the club's country (data id): its own, else its data record's; null for a club of no country */
    public static String of(Club club) {
        if (club == null) {
            return null;
        }
        if (club.getCountry() != null && club.getCountry().getDataId() != null) {
            return club.getCountry().getDataId();
        }
        DataRecord record = record(GameData.CLUB, club.getDataId());
        return record != null ? record.ref("country") : null;
    }

    /**
     * @return the league's country (data id), never null for a league: its own country, else its calendar country,
     *         else its competition record's, else {@link #LEGACY_COUNTRY} (a league built with none: a test world)
     */
    public static String of(League league) {
        if (league == null) {
            return null;
        }
        if (league.getCountry() != null && league.getCountry().getDataId() != null) {
            return league.getCountry().getDataId();
        }
        if (league.getCountryDataId() != null) {
            return league.getCountryDataId();
        }
        String data = EraRules.competitionScope(league.getDataId())[0];
        return data != null ? data : LEGACY_COUNTRY;
    }

    /**
     * @return the competition's country (data id): its own, else its data record's, else its authority's; null for
     *         a competition of no one country (a continental cup, an international tournament)
     */
    public static String of(Competition competition) {
        if (competition == null) {
            return null;
        }
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        if (competition.getCountryId() != null && db != null) {
            Country c = db.getCountryById(competition.getCountryId());
            if (c != null && c.getDataId() != null) {
                return c.getDataId();
            }
        }
        if (competition.isContinental()) {
            return null;
        }
        DataRecord record = record(GameData.COMPETITION, competition.getDataId());
        if (record != null) {
            String country = record.ref("country");
            if (country != null) {
                return country;
            }
            com.rndmodgames.futtoboru.data.Authority authority = db != null && record.ref("authority") != null
                    ? db.getAuthorityByDataId(record.ref("authority")) : null;
            return authority != null && authority.getCountry() != null ? authority.getCountry().getDataId() : null;
        }
        return null;
    }

    /**
     * @return the country (data id) of an edition: the league's or the competition's that holds it in {@code game};
     *         null when no league or competition of the game holds it
     */
    public static String of(SaveGame game, CompetitionEdition edition) {
        if (game == null || edition == null) {
            return null;
        }
        for (League league : Leagues.all(game)) {
            if (holds(league.getEditions(), edition)) {
                return of(league);
            }
        }
        if (game.getAllLeagues() != null) {
            for (Competition competition : game.getAllLeagues()) {
                if (competition != null && holds(competition.getEditions(), edition)) {
                    return of(competition);
                }
            }
        }
        return null;
    }

    /**
     * @return the game's home country (data id): the player's club's, else the career calendar's country, else
     *         {@link #LEGACY_COUNTRY}; never null
     */
    public static String home(SaveGame game) {
        String club = game != null ? of(game.getCurrentClub()) : null;
        if (club != null) {
            return club;
        }
        String calendar = ContractCalendar.country();
        return calendar != null ? calendar : LEGACY_COUNTRY;
    }

    /**
     * DC-03b (D80): the default country (data id) of the money, contract and name rules: the one the data flags with
     * {@code default: true} in {@code transfers/markets.json} (England's in the shipped data). What a country with no
     * rows of its own reads, never a name in the code.
     */
    public static String economyDefault() {
        return com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets.defaultCountry();
    }

    /**
     * ENG65-POOLS (D80): the country whose name pool men of {@code dataId} draw from: the country's {@code namesFrom}
     * in the data (the Republic of Ireland's men: Ireland's pool), else itself.
     */
    public static String namesFrom(String dataId) {
        DataRecord r = record(GameData.COUNTRY, dataId);
        String other = r != null ? r.ref("namesFrom") : null;
        return other != null ? other : dataId;
    }

    /** @return the loaded {@link Country} of a data id, or null (no database, unknown id) */
    public static Country country(String dataId) {
        DatabaseLoader db = dataId == null ? null : DatabaseLoader.loadedOrNull();
        return db != null ? db.getCountryByDataId(dataId) : null;
    }

    private static boolean holds(java.util.List<CompetitionEdition> editions, CompetitionEdition edition) {
        if (editions == null) {
            return false;
        }
        for (CompetitionEdition e : editions) {
            if (e == edition || (e != null && e.getId() != null && e.getId().equals(edition.getId()))) {
                return true;
            }
        }
        return false;
    }

    private static DataRecord record(String kind, String id) {
        if (id == null) {
            return null;
        }
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        return data != null ? data.get(kind, id) : null;
    }
}
