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
 * PACK-19 (D56, D61, D65/D67, D68): New Game offers 1919-20 (the {@code season-1919-20} start pack), the first
 * season after the war. A career started there has both League divisions of twenty-two (the 1919 enlargements, core
 * era events), every member able to field eleven (generated fill, D65), the rules in force on the opening day (keeper
 * handling in his own area, ten yards, offside still possible from a throw-in until 1920) and 1906-07..1914-15 as
 * history (results reference only, D17); the wartime seasons 1915-19 are history only, never startable.
 */
@Tag("slow")
class StartSeason1919Tests extends BaseTest {

    private static final long SEED = 1919L;
    private static final String SEASON = "1919-20";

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
                .club(db.getClubByDataId("huddersfield-town")).seed(SEED));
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
        opening = app.getGameEngine().era().at(LocalDate.of(1919, 8, 30), null, "football-league");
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
    void newGameOffers1919NotTheWartimeSeasons() {
        assertEquals(List.of("1888-89", "1889-90", "1890-91", "1892-93", "1893-94", "1898-99", "1905-06", SEASON, "1925-26", "1965-66", "1893", "1891", "1965", "1890"), startable);
        assertEquals(LocalDateTime.of(1919, 4, 1, 4, 0), gameStart);
    }

    @Test
    void twoDivisionsOfTwentyTwo() {
        assertEquals(Map.of("football-league-1919-20", 22, "football-league-second-1919-20", 22), sizes);
    }

    @Test
    void everyLeagueClubFieldsEleven() {
        assertTrue(shortSquads.isEmpty(), "short in 1919-20: " + shortSquads);
    }

    @Test
    void theRulesOfAugust1919AreInForce() {
        assertEquals(22, opening.getInt("league.topDivisionClubs"));
        assertEquals(22, opening.getInt("league.secondDivisionClubs"));
        assertFalse(opening.getBoolean("league.suspended"), "the League resumes after the war");
        assertEquals("PENALTY_AREA", opening.getString("rules.keeperHandling"), "IFAB 1912");
        assertEquals(10, opening.getInt("rules.restartDistanceYd"), "IFAB 1913");
        assertFalse(opening.getBoolean("rules.offsideOwnHalf"), "IFAB 1907");
        assertTrue(opening.getBoolean("rules.offsideFromThrowIn"), "no offside from a throw-in only from 1920");
        for (String id : List.of("league-1919-resumption", "league-1919-second-division-twentytwo",
                "ifab-1912-keeper-penalty-area", "ifab-1913-ten-yards")) {
            assertTrue(opening.appliedEvents().contains(id), id);
        }
        assertFalse(opening.appliedEvents().contains("ifab-1920-no-offside-throw-in"), "not before 1920");
        assertFalse(opening.appliedEvents().contains("league-1920-third-division"), "not before 1920");
    }

    @Test
    void theSeasonsBeforeAreHistory() {
        assertEquals("Everton", champions.get("1914-15"), "1914-15 champions, the last before the war");
        assertEquals(HistoryEntry.Source.REFERENCE, sources.get("1914-15"));
        for (String s : List.of("1906-07", "1907-08", "1908-09", "1909-10", "1910-11", "1911-12", "1912-13",
                "1913-14")) {
            assertNotNull(champions.get(s), s + " champions are history");
        }
    }
}
