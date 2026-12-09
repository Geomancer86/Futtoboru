package com.rndmodgames.futtoboru.system;

import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;

/**
 * The competitions and clubs of a new game (NewGameOverviewScreen step 6; tests build their games with it too).
 *
 * <p>P2-13: every club is listed once. The screen used to add the competitions' participants (some from countries
 * nobody selected, e.g. Linfield in the FA Cup) and then every club of each selected country again, so the clubs of
 * the selected countries were in {@link SaveGame#getAllClubs()} twice and every per-club daily and weekly step (tickets,
 * attribute drift, weekly expenses and snapshots) ran twice for them.
 */
public final class NewGameClubs {

    private NewGameClubs() {
    }

    /**
     * Adds the competitions to the game's cup and league lists, then the participants of their start-season editions
     * (LOAD-02), then the
     * clubs of the selected countries, each club once by id, in that order (stable: the data's order).
     *
     * @return the number of clubs the game lists afterwards
     */
    public static int addTo(SaveGame game, List<Competition> competitions, List<Country> selectedCountries) {
        if (competitions != null) {
            for (Competition comp : competitions) {
                if (comp == null || foundedLater(game, comp)) {
                    continue; // SCO-1890: a league founded during the game joins the lists on its founding day
                }
                if (com.rndmodgames.futtoboru.engine.cup.NationalCups.ownCalendar(comp)) {
                    continue; // SCO-CUP: a cup on its country's calendar joins with that country's clubs (NationalCups)
                }
                if (cupOfAnotherCountry(comp, selectedCountries)) {
                    continue; // FIX-ARG-WORLD: no FA Cup (its clubs, draws and letters) in an Argentine career
                }
                if (companionOfAnotherCountry(comp, selectedCountries)) {
                    continue; // FIX-ARG65-WORLD: England 1965-66's league, not ticked, brings no clubs to an Argentine one
                }
                // FIX-COMPANION-SEASON: a ticked country on another calendar (England 1965-66 in an Argentine 1 January
                // 1965 start) joins on its own season's day: its leagues and cups enter the lists by their creation
                // scripts, never before (an "FA Cup 1964-65" opened in January 1965); its clubs are there from day one
                boolean joinsLater = companionJoinsLater(game, comp);
                // FIX-CUPSHARE: the game gets its own copy (the loaded data stays as loaded), once per competition id
                if (joinsLater) {
                    Log.info(Log.UI_MENU, "NewGameClubs", comp.getName() + " joins on its own season's day");
                } else if (Competition.COMPETITION_CUP.equals(comp.getCompetitionType())) {
                    if (!listsCompetition(game.getAllCups(), comp)) {
                        game.getAllCups().add(comp.copyForGame());
                    }
                } else if (Competition.COMPETITION_LEAGUE.equals(comp.getCompetitionType())) {
                    if (!listsCompetition(game.getAllLeagues(), comp)) {
                        game.getAllLeagues().add(comp.copyForGame());
                    }
                }
                if (comp.getEditions() == null) {
                    continue;
                }
                for (CompetitionEdition edition : comp.getEditions()) {
                    // LOAD-02: only the start season's editions bring clubs; a later season's real participants
                    // never enter the world (D17)
                    if (edition == null || edition.getParticipantClubsIds() == null
                            || !DatabaseLoader.getInstance().isPlayEdition(edition)) {
                        continue;
                    }
                    for (Long clubId : edition.getParticipantClubsIds()) {
                        Club club = DatabaseLoader.getInstance().getClubById(clubId);
                        if (club != null && game.addClub(club)) {
                            Log.debug(Log.UI_MENU, "NewGameClubs", "participant " + club.getName() + " (" + clubId
                                    + ") of " + comp.getName());
                        }
                    }
                }
            }
        }
        Map<Long, List<Club>> byCountry = DatabaseLoader.getInstance().getClubsByCountry();
        if (selectedCountries != null && byCountry != null) {
            for (Country country : selectedCountries) {
                if (country == null || country.getId() == null) {
                    Log.error(Log.UI_MENU, "NewGameClubs", "a selected country is null or has no id: " + country);
                    continue;
                }
                List<Club> clubs = byCountry.get(country.getId());
                if (clubs == null) {
                    Log.error(Log.UI_MENU, "NewGameClubs", "no clubs for country " + country.getId() + " ("
                            + country.getCommonName() + ")");
                    continue;
                }
                int added = 0;
                // FIX-ENTERSLATER: with other countries ticked too, a later founder (the Scots in an 1888 start) waits
                // for its founding day like in a one-country career; a career of that country alone keeps them
                boolean otherCountries = selectedCountries.stream()
                        .anyMatch(c -> c != null && c.getId() != null && !c.getId().equals(country.getId()));
                for (Club club : clubs) {
                    if (otherCountries && DatabaseLoader.getInstance().entersLater(club.getDataId())) {
                        continue; // enters on its founding day (LeagueFoundingDay.daily), PACK-89
                    }
                    if (DatabaseLoader.getInstance().entersWithItsLeague(club.getDataId())) {
                        continue; // ARG-PLAY-7: an 1893 founder in an 1891 start enters on its league's day
                    }
                    if (game.addClub(club)) {
                        added++;
                    }
                }
                Log.info(Log.UI_MENU, "NewGameClubs", country.getCommonName() + ": " + clubs.size() + " clubs, "
                        + added + " not already listed as competition participants");
            }
        }
        return game.getAllClubs().size();
    }

    /**
     * FIX-ARG-WORLD: true for a cup played in a country the career did not select (the FA Cup in an Argentina-only
     * career). A cup without a country, or with no country selected, stays. Leagues abroad stay as background.
     */
    static boolean cupOfAnotherCountry(Competition comp, List<Country> selectedCountries) {
        if (!Competition.COMPETITION_CUP.equals(comp.getCompetitionType()) || comp.getCountryId() == null
                || selectedCountries == null || selectedCountries.isEmpty()) {
            return false;
        }
        for (Country country : selectedCountries) {
            if (country != null && comp.getCountryId().equals(country.getId())) {
                return false;
            }
        }
        return true;
    }

    /**
     * FIX-ARG65-WORLD: true for a competition whose play editions all come from a companion season (another
     * country's start season, DatabaseLoader.loadCompanions) of a country the career did not select.
     */
    static boolean companionOfAnotherCountry(Competition comp, List<Country> selectedCountries) {
        if (comp.getCountryId() == null || comp.getEditions() == null || selectedCountries == null) {
            return false;
        }
        for (Country country : selectedCountries) {
            if (country != null && comp.getCountryId().equals(country.getId())) {
                return false;
            }
        }
        boolean companion = false;
        for (CompetitionEdition e : comp.getEditions()) {
            if (DatabaseLoader.getInstance().isPlayEdition(e)) {
                if (!DatabaseLoader.getInstance().isCompanionEdition(e)) {
                    return false;
                }
                companion = true;
            }
        }
        return companion;
    }

    /**
     * FIX-COMPANION-SEASON: true for a competition whose play editions all come from a companion season that starts
     * after the career's first day (England's 1965-66 leagues and cups in an Argentina 1965 start).
     */
    static boolean companionJoinsLater(SaveGame game, Competition comp) {
        if (comp.getEditions() == null || game.getGameStartDate() == null) {
            return false;
        }
        boolean later = false;
        for (CompetitionEdition e : comp.getEditions()) {
            if (!DatabaseLoader.getInstance().isPlayEdition(e)) {
                continue;
            }
            java.time.LocalDateTime start = DatabaseLoader.getInstance().getCompanionStart(e);
            if (start == null || !start.isAfter(game.getGameStartDate())) {
                return false;
            }
            later = true;
        }
        return later;
    }

    /** SCO-1890: true when the competition is a league founded after the game's start (competitions.json `founded`). */
    static boolean foundedLater(SaveGame game, Competition comp) {
        if (comp.getDataId() == null || game.getGameStartDate() == null) {
            return false;
        }
        if (comp.getEditions() != null) { // ARG-PLAY-7: the start season opens it by its edition (Argentina 1893)
            for (CompetitionEdition e : comp.getEditions()) {
                if (DatabaseLoader.getInstance().isPlayEdition(e)) {
                    return false;
                }
            }
        }
        for (com.rndmodgames.futtoboru.system.data.FoundedLeague f : DatabaseLoader.getInstance().getFoundedLeagues()) {
            if (f.competitionDataId().equals(comp.getDataId()) && f.founded().isAfter(game.getGameStartDate())) {
                return true;
            }
        }
        return false;
    }

    /** @return whether the list already holds the competition (the same object or one with its id) */
    static boolean listsCompetition(List<Competition> list, Competition comp) {
        for (Competition c : list) {
            if (c == comp || (c != null && c.getId() != null && c.getId().equals(comp.getId()))) {
                return true;
            }
        }
        return false;
    }
}
