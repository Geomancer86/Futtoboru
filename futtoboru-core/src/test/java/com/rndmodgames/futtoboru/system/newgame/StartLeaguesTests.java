package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.loaders.ScriptsLoader;

/**
 * FIX-START-LEAGUES (D31): a league older than the start season exists on the career's first day with its fixtures
 * (the producer's 1965 River Plate career had no league until 17 April 1965, the 1888 League's founding day); a real
 * founding season keeps its authority's founding day (the Football League on 17 April 1888, the Scottish League on 30
 * April 1890, Argentina's 1891 and 1893 leagues on theirs).
 */
@Tag("slow")
class StartLeaguesTests extends BaseTest {

    private static final long SEED = 1965L;

    @AfterEach
    void defaultStart() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame career(String seasonDataId, String countryDataId, String clubDataId) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, seasonDataId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(seasonDataId);
        Country home = db.getCountryByDataId(countryDataId);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(home);
        List<Country> selected = new ArrayList<>();
        selected.add(home);
        return new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(home).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId(clubDataId)).seed(SEED));
    }

    /** the execution days of a season's league creation scripts */
    private static List<LocalDateTime> leagueScriptTimes(String seasonDataId) {
        return leagueScriptTimes(seasonDataId, new ArrayList<>());
    }

    /** as above, with the scripts' names in {@code names} */
    private static List<LocalDateTime> leagueScriptTimes(String seasonDataId, List<String> names) {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        new Futtoboru(SEED).prepareNewGame(SEED, seasonDataId);
        Season season = DatabaseLoader.getInstance().getSeasonByDataId(seasonDataId);
        assertNotNull(season, seasonDataId);
        List<LocalDateTime> out = new ArrayList<>();
        for (BasicScript s : season.getSeasonScripts()) {
            if (s.getScriptType() == BasicScript.LEAGUE_CREATION_SCRIPT) {
                out.add(s.getExecutionTime());
                names.add(s.getName());
                assertEquals(s.getExecutionTime(), s.getScriptValues().get(ScriptsLoader.LEAGUE_CREATION_DATE));
            }
        }
        assertFalse(out.isEmpty(), seasonDataId + " has league scripts");
        return out;
    }

    @Test
    void argentinaNineteenSixtyFiveHasItsFourLeaguesAndFixturesOnDayOne() {
        SaveGame game = career("1965", "argentina", "river-plate-buenos-aires");
        assertEquals(LocalDate.of(1965, 1, 1), game.getGameDate().toLocalDate(), "still the first day");
        assertNotNull(game.getMainAuthority());
        assertEquals(4, game.getMainAuthority().getLeagues().size(), "the AFA's four divisions on 1 January 1965");

        League primera = Leagues.byDataId(game, "argentine-primera-division");
        assertNotNull(primera, "the Primera exists on day one");
        assertEquals(18, primera.getLeagueClubs().size());

        LocalDate opening = SeasonCalendar.forSeason(1965, "argentina").leagueOpening();
        LocalDate first = null;
        Club river = game.getCurrentClub();
        assertEquals("river-plate-buenos-aires", river.getDataId());
        for (Match m : river.getScheduledMatches()) {
            if (m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH) {
                LocalDate d = m.getMatchDateTime().toLocalDate();
                first = first == null || d.isBefore(first) ? d : first;
            }
        }
        assertNotNull(first, "River's league fixtures (the Fixtures screen) are there on day one");
        assertFalse(first.isBefore(opening), "fixtures from the opening day " + opening + ", got " + first);
        assertTrue(first.isBefore(opening.plusDays(8)), "the first round on the opening week: " + first);

        // AI clubs alike: every Primera club has its fixtures
        for (Club c : primera.getLeagueClubs()) {
            assertTrue(c.getScheduledMatches().stream()
                    .anyMatch(m -> m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH),
                    c.getDataId() + " has league fixtures");
        }
    }

    @Test
    void theFootballLeagueIsStillFoundedOnSeventeenthAprilEighteenEightyEight() {
        assertEquals(List.of(LocalDateTime.of(1888, 4, 17, 19, 30)), leagueScriptTimes("1888-89"));
    }

    @Test
    void foundingSeasonsKeepTheirAuthorityFoundingDay() {
        // 1890-91: the Irish League (no authority date: Ireland's calendar founding day) is founded in its season; the
        // Football League (1888) is older and is there from 1 April 1890
        List<String> names = new ArrayList<>();
        List<LocalDateTime> times = leagueScriptTimes("1890-91", names);
        for (int i = 0; i < names.size(); i++) {
            if (names.get(i).contains("Irish")) {
                assertEquals(SeasonCalendar.forSeason(1890, "ireland").foundingDay(), times.get(i).toLocalDate(),
                        names.get(i)); // 14 March 1890, unchanged
            } else {
                assertEquals(LocalDateTime.of(1890, 4, 1, 4, 0), times.get(i), names.get(i));
            }
        }
        assertTrue(names.stream().anyMatch(n -> n.contains("Irish")), names.toString());
        // the Scottish League is founded by its data (SCO-1890), on 30 April 1890
        assertTrue(DatabaseLoader.getInstance().getFoundedLeagues().stream()
                .anyMatch(f -> "scottish-league".equals(f.competitionDataId())
                        && LocalDateTime.of(1890, 4, 30, 0, 0).equals(f.founded())));
        for (LocalDateTime t : leagueScriptTimes("1891")) {
            assertEquals(LocalDate.of(1891, 1, 1), t.toLocalDate(), "the 1891 Argentine league's founding day");
        }
        for (LocalDateTime t : leagueScriptTimes("1893")) {
            assertEquals(LocalDate.of(1893, 2, 21), t.toLocalDate(), "the AAFL's founding day");
        }
    }

    @Test
    void anOlderLeagueIsCreatedOnTheSeasonsFirstDay() {
        for (LocalDateTime t : leagueScriptTimes("1965")) {
            assertEquals(LocalDateTime.of(1965, 1, 1, 4, 0), t);
        }
        for (LocalDateTime t : leagueScriptTimes("1965-66")) {
            assertEquals(LocalDateTime.of(1965, 4, 1, 4, 0), t);
        }
    }
}
