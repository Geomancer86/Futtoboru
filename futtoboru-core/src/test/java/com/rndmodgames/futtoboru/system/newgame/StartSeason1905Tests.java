package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-05 (D56, D61 Q-1/Q-6, D68): New Game offers 1905-06 (the {@code season-1905-06} start pack). A career started
 * there has both League divisions of twenty (the 1905 enlargements, core era events), every member able to field
 * eleven, the rules in force on the opening day (direct free kicks, the 1902 penalty area, the maximum wage) and
 * 1899-1900..1904-05 as history (results reference only, D17).
 */
@Tag("slow")
class StartSeason1905Tests extends BaseTest {

    private static final long SEED = 1905L;
    private static final String SEASON = "1905-06";

    static List<String> startable;
    static LocalDateTime gameStart;
    static Map<String, Integer> sizes = new LinkedHashMap<>();
    static Map<String, Integer> shortSquads = new LinkedHashMap<>();
    static EraProfile.Resolved opening;
    static Map<String, String> champions = new LinkedHashMap<>();
    static Map<String, HistoryEntry.Source> sources = new LinkedHashMap<>();

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season preview = null;
        for (NewCareerBuilder.SeasonOption o : builder.seasons()) {
            if (SEASON.equals(o.season().getDataId())) {
                preview = o.season();
            }
        }
        assertNotNull(preview, SEASON + " is offered");
        Season season = builder.useSeason(preview);
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(SEASON, db.getStartSeason(), "the world is built for " + SEASON);
        startable = new ArrayList<>(db.getGameData().startableSeasons());
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1860, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("chelsea")).seed(SEED));
        gameStart = game.getGameStartDate();
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() != null && e.getDataId().endsWith(SEASON)
                        && e.getDataId().startsWith("football-league")) {
                    sizes.put(e.getDataId(), e.getParticipantClubsIds().size());
                    for (Long id : e.getParticipantClubsIds()) {
                        Club club = game.getClubById(id);
                        if (club == null || club.getPlayers().size() < 11) {
                            shortSquads.put(club == null ? "#" + id : club.getDataId(),
                                    club == null ? 0 : club.getPlayers().size());
                        }
                    }
                }
            }
        }
        opening = app.getGameEngine().era().at(LocalDate.of(1905, 9, 2), null, "football-league");
        GameData data = db.getGameData();
        for (HistoryEntry e : HistoryProvider.winners(HistoryProvider.forGame(game, data))) {
            if (!e.cup && !champions.containsKey(e.season)) {
                champions.put(e.season, e.winner);
                sources.put(e.season, e.source);
            }
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void newGameOffers1905() {
        assertEquals(List.of("1888-89", "1889-90", "1890-91", "1892-93", "1893-94", "1898-99", SEASON, "1919-20", "1925-26", "1965-66", "1893", "1891", "1965", "1890"), startable); // PACK-19, PACK-25, PACK-AR93
        assertEquals(LocalDateTime.of(1905, 4, 1, 4, 0), gameStart);
    }

    @Test
    void twoDivisionsOfTwenty() {
        assertEquals(Map.of("football-league-1905-06", 20, "football-league-second-1905-06", 20), sizes);
    }

    @Test
    void everyLeagueClubFieldsEleven() {
        assertTrue(shortSquads.isEmpty(), "short in 1905-06: " + shortSquads);
    }

    @Test
    void theRulesOfSeptember1905AreInForce() {
        assertEquals(20, opening.getInt("league.topDivisionClubs"));
        assertEquals(20, opening.getInt("league.secondDivisionClubs"));
        assertEquals("AUTOMATIC", opening.getString("league.promotion"));
        assertEquals(4, opening.getInt("league.maxWagePerWeek"), "the 1901 maximum wage");
        assertEquals("BOX_1902", opening.getString("rules.penaltyArea"));
        assertEquals("ANY", opening.getString("rules.keeperHandlingPurpose"), "IFAB 1901");
        assertTrue(opening.getBoolean("rules.directFreeKicks"), "IFAB 1903");
        assertTrue(opening.getBoolean("rules.advantage"), "IFAB 1903");
        assertTrue(opening.getBoolean("rules.handballIntentOnly"), "IFAB 1898");
        for (String id : List.of("league-1905-twenty-clubs", "league-1905-second-division-twenty",
                "league-1901-maximum-wage", "ifab-1903-direct-free-kicks")) {
            assertTrue(opening.appliedEvents().contains(id), id);
        }
        assertFalse(opening.appliedEvents().contains("ifab-1907-offside-own-half"), "not before 1907");
    }

    @Test
    void theSeasonsBeforeAreHistory() {
        assertEquals("Newcastle United", champions.get("1904-05"), "1904-05 champions");
        assertEquals(HistoryEntry.Source.REFERENCE, sources.get("1904-05"));
        for (String s : List.of("1899-1900", "1900-01", "1901-02", "1902-03", "1903-04")) {
            assertNotNull(champions.get(s), s + " champions are history");
        }
    }
}
