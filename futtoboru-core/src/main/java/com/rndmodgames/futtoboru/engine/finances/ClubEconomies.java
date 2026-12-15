package com.rndmodgames.futtoboru.engine.finances;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * G-12a: the economy ({@code economy.json}) a club runs on, by its standing in the season running on a day; ECO65-PH2:
 * with the club's own members' money when its squad names one ({@link ClubEconomy#forClub}).
 */
public final class ClubEconomies {

    private ClubEconomies() {
    }

    /**
     * POL-02: the dated reader every estimate uses. @return the economy of {@code club}'s standing in the season of
     * {@code day} on the club's own calendar (its country's, else the career's): the row in force that day, the
     * earlier row when no row starts in that season (built-in without game data)
     */
    public static ClubEconomy of(SaveGame game, Club club, LocalDate day) {
        int season = club != null ? ContractCalendar.seasonOf(club, day) : ContractCalendar.seasonOf(day);
        return ClubEconomy.forStanding(rows(club, season), ContractManager.standingOf(game, club, season), countryId(club)).forClub(club);
    }

    /** POL-02: the rows in force in {@code season} (the club's own calendar) for a club of {@code standing} */
    public static ClubEconomy ofSeason(Club club, int season, String standing) {
        return ClubEconomy.forStanding(rows(club, season), standing, countryId(club)).forClub(club);
    }

    /** ECO-SCO65: the club's country (data id) for a country's own economy rows, null without one */
    private static String countryId(Club club) {
        return club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
    }

    private static java.util.List<ClubEconomy> rows(Club club, int season) {
        boolean calendarYear = club != null
                ? ContractCalendar.isCalendarYear(ContractCalendar.countryOf(club))
                : ContractCalendar.isCalendarYear();
        return DatabaseLoader.getInstance().getEconomies(season, calendarYear);
    }
}
