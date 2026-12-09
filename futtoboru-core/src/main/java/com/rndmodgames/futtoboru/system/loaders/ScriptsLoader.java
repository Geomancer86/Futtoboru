package com.rndmodgames.futtoboru.system.loaders;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Map;
import java.util.function.Function;

import com.badlogic.gdx.utils.Array;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;

/**
 * Scripts Loader v2
 * 
 *  - Builds the Season scripts from the season's editions in the game data (season.json): one league creation
 *    script per LEAGUE edition (its participants are the founders), one cup creation script per CUP edition
 *  - Load the generic game scripts         [TBD]
 *  
 * 
 * @author Geomancer86
 */
public class ScriptsLoader {

    /**
     * Supported
     */
    public static final String LEAGUE_NAME              = "LEAGUE_NAME";
    public static final String LEAGUE_CREATION_DATE     = "LEAGUE_CREATION_DATE";
    public static final String LEAGUE_COUNTRY           = "LEAGUE_COUNTRY";
    public static final String LEAGUE_FOUNDING_TEAMS    = "LEAGUE_FOUNDING_TEAMS";
    public static final String LEAGUE_RULES             = "LEAGUE_RULES";
    public static final String LEAGUE_COMPETITION       = "LEAGUE_COMPETITION"; // competition runtime id
    public static final String LEAGUE_EDITION           = "LEAGUE_EDITION"; // the season's edition runtime id (P2-9)
    /** FIX-COMPANION-SEASON: the script's own season start when it is not the career's (a companion season) */
    public static final String SEASON_START             = "SEASON_START";
    /**
     * FIX-ARGREV-07 (D31): Boolean.TRUE when the league was running before the start season (its body was founded in
     * an earlier year): it joins the game with its fixtures, but no "has been formed with N founding clubs" letter
     * goes out for it (a 1967 career's Primera, B, C, D and the provincial leagues are decades old)
     */
    public static final String LEAGUE_EXISTING          = "LEAGUE_EXISTING";
    
    // Cup Support
    public static final String CUP_NAME                 = "CUP_NAME";
    public static final String CUP_COUNTRY              = "CUP_COUNTRY";
    public static final String CUP_PARTICIPANTS         = "CUP_PARTICIPANTS";
    public static final String CUP_COMPETITION          = "CUP_COMPETITION"; // competition runtime id
    public static final String CUP_EDITION              = "CUP_EDITION"; // the season's edition runtime id (P2-9)
    
    /**
     * Load the Scripts bundled with a Season
     * 
     * MC-03 (D58 rail 4): each edition takes the country of its own competition. A league is founded on its
     * authority's founding day when that falls in the season's start year (the Football League, 17 April 1888), on
     * the season's first day when the authority is older (FIX-START-LEAGUES: Argentina 1965 on 1 January), else on the
     * country calendar's `founding` day (17 April by default); a cup opens on its season calendar's opening
     * day (P2-14, season.json `calendar`, the country's own one when it has one).
     * 
     * @param editions the season's editions (in data order) with their competition
     */
    public static void load(Season season, Map<CompetitionEdition, Competition> editions) {
        load(season, editions, null, null);
    }

    /**
     * @param countryById a country by runtime id (null = the season's countries)
     * @param authorityFounded the founding date of a competition's authority, or null (null function = none)
     */
    public static void load(Season season, Map<CompetitionEdition, Competition> editions,
            Function<Long, Country> countryById, Function<Competition, LocalDateTime> authorityFounded) {
        
        // Season Scripts List
        season.setSeasonScripts(new ArrayList<>());
        
        int year = season.getStartDate() != null ? season.getStartDate().getYear() : 1888;
        Long seasonCountryId = season.getCountries() != null && !season.getCountries().isEmpty()
                ? season.getCountries().get(0).getId() : null; // a competition with no country of its own
        
        for (Map.Entry<CompetitionEdition, Competition> entry : editions.entrySet()) {
            
            CompetitionEdition edition = entry.getKey();
            Competition competition = entry.getValue();
            Long countryId = competition.getCountryId() != null ? competition.getCountryId() : seasonCountryId;
            Country country = countryId == null ? null
                    : countryById != null ? countryById.apply(countryId) : seasonCountry(season, countryId);
            String countryDataId = country != null ? country.getDataId() : null;
            
            Array<Long> clubIds = new Array<>();
            for (Long clubId : edition.getParticipantClubsIds()) {
                clubIds.add(clubId);
            }
            
            if (Competition.COMPETITION_LEAGUE.equals(competition.getCompetitionType())) {
                
                /**
                 * 1) LEAGUE_CREATION_SCRIPT
                 */
                BasicScript theLeagueCreationScript = new BasicScript();
                
                // Name & Description
                theLeagueCreationScript.setName("The " + competition.getName() + " Creation");
                theLeagueCreationScript.setDescription("This will create the " + edition.getName()
                        + " with its Rules and add the " + clubIds.size + " founder clubs");
                
                // Set Script Type
                theLeagueCreationScript.setScriptType(BasicScript.LEAGUE_CREATION_SCRIPT);
                
                /**
                 * Script execution date
                 */
                LocalDateTime founded = authorityFounded != null ? authorityFounded.apply(competition) : null;
                LocalDateTime creation;
                if (founded != null && founded.getYear() < year && season.getStartDate() != null) {
                    // FIX-START-LEAGUES (D31): a league already running before the start season (Argentina 1965,
                    // England 1892-93) exists from the career's first day with its fixtures; it waited for the
                    // calendar's founding day (17 April), so a 1 January 1965 start had no league until mid-April
                    creation = season.getStartDate();
                } else {
                    LocalDate day = founded != null && founded.getYear() == year ? founded.toLocalDate()
                            : SeasonCalendar.forSeason(year, countryDataId).foundingDay(); // 17 April 1888 in England
                    creation = day.atTime(19, 30);
                }
                theLeagueCreationScript.setExecutionTime(creation);
                
                /**
                 * Add Required Script Values (clubs by runtime id, from the edition's participants)
                 */
                theLeagueCreationScript.getScriptValues().put(LEAGUE_NAME, competition.getName());
                theLeagueCreationScript.getScriptValues().put(LEAGUE_CREATION_DATE, creation);
                theLeagueCreationScript.getScriptValues().put(LEAGUE_COUNTRY, countryId);
                theLeagueCreationScript.getScriptValues().put(LEAGUE_COMPETITION, competition.getId());
                theLeagueCreationScript.getScriptValues().put(LEAGUE_EDITION, edition.getId());
                theLeagueCreationScript.getScriptValues().put(LEAGUE_FOUNDING_TEAMS, clubIds);
                theLeagueCreationScript.getScriptValues().put(LEAGUE_RULES, null);
                if (founded != null && founded.getYear() < year) {
                    theLeagueCreationScript.getScriptValues().put(LEAGUE_EXISTING, Boolean.TRUE); // FIX-ARGREV-07
                }

                season.getSeasonScripts().add(theLeagueCreationScript);
                
            } else if (Competition.COMPETITION_CUP.equals(competition.getCompetitionType())) {
                
                /**
                 * 2) CUP_CREATION_SCRIPT (FA Cup)
                 * P2-14: executed on the day the season calendar opens the cup (season.json `calendar`): 6 Oct 1888,
                 * with the qualifying rounds; it was 1 May until then. The draw comes later (SeasonCalendar).
                 */
                BasicScript theCupCreationScript = new BasicScript();
                theCupCreationScript.setName("The " + edition.getName() + " Creation");
                theCupCreationScript.setDescription("This will create the " + edition.getName() + " edition and add all participants");
                theCupCreationScript.setScriptType(BasicScript.CUP_CREATION_SCRIPT);
                theCupCreationScript.setExecutionTime(SeasonCalendar
                        .forSeason(year, countryDataId).withCup(competition.getDataId()).cupOpens().atStartOfDay());
                
                theCupCreationScript.getScriptValues().put(CUP_NAME, competition.getName());
                theCupCreationScript.getScriptValues().put(CUP_COUNTRY, countryId);
                theCupCreationScript.getScriptValues().put(CUP_COMPETITION, competition.getId());
                theCupCreationScript.getScriptValues().put(CUP_EDITION, edition.getId());
                theCupCreationScript.getScriptValues().put(CUP_PARTICIPANTS, clubIds);
                
                season.getSeasonScripts().add(theCupCreationScript);
            }
        }
    }

    private static Country seasonCountry(Season season, Long countryId) {
        if (season.getCountries() != null) {
            for (Country c : season.getCountries()) {
                if (c != null && countryId.equals(c.getId())) {
                    return c;
                }
            }
        }
        return null;
    }
}
