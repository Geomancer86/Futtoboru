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
import com.rndmodgames.futtoboru.engine.season.ReElectionRule;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-25 (D56, D61, D65/D67, D68): New Game offers 1925-26 (the {@code season-1925-26} start pack), the first season
 * under the two-opponent offside law. A career started there has four League divisions of twenty-two (First, Second,
 * Third North and Third South), every member able to field eleven (generated fill, D65), the 1925 offside law in
 * force from the opening day (Sat 29 August 1925), the bottom two of each Third section seeking re-election, and
 * 1920-21..1924-25 as history (results reference only, D17).
 */
@Tag("slow")
class StartSeason1925Tests extends BaseTest {

    private static final long SEED = 1925L;
    private static final String SEASON = "1925-26";

    static List<String> startable;
    static LocalDateTime gameStart;
    static Map<String, Integer> sizes = new LinkedHashMap<>();
    static Map<String, Integer> shortSquads = new LinkedHashMap<>();
    static EraProfile.Resolved eve;
    static EraProfile.Resolved opening;
    static Map<String, String> champions = new LinkedHashMap<>();
    static Map<String, HistoryEntry.Source> sources = new LinkedHashMap<>();
    static GameData data;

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
        owner.setBirthDate(LocalDateTime.of(1880, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("charlton-athletic")).seed(SEED));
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
        eve = app.getGameEngine().era().at(LocalDate.of(1925, 8, 28), null, "football-league");
        opening = app.getGameEngine().era().at(LocalDate.of(1925, 8, 29), null, "football-league");
        data = db.getGameData();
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
    void newGameOffers1925() {
        assertEquals(List.of("1888-89", "1889-90", "1890-91", "1892-93", "1893-94", "1898-99", "1905-06", "1919-20", SEASON, "1965-66", "1893", "1891", "1965", "1890"),
                startable);
        assertEquals(LocalDateTime.of(1925, 4, 1, 4, 0), gameStart);
    }

    @Test
    void fourDivisionsOfTwentyTwo() {
        assertEquals(Map.of("football-league-1925-26", 22, "football-league-second-1925-26", 22,
                "football-league-third-north-1925-26", 22, "football-league-third-south-1925-26", 22), sizes);
    }

    @Test
    void everyLeagueClubFieldsEleven() {
        assertTrue(shortSquads.isEmpty(), "short in 1925-26: " + shortSquads);
    }

    @Test
    void offsideWithTwoOpponentsFromTheOpeningDay() {
        assertEquals(3, eve.getInt("rules.offsideOpponents"), "the old law until the season opens");
        assertEquals(2, opening.getInt("rules.offsideOpponents"), "IFAB 1925, from Sat 29 August 1925");
        assertTrue(opening.appliedEvents().contains("ifab-1925-offside-two"));
        assertFalse(opening.getBoolean("rules.offsideFromThrowIn"), "IFAB 1920");
        assertTrue(opening.getBoolean("rules.goalFromCorner"), "IFAB 1924");
        assertEquals(3, opening.getInt("league.divisions"), "the Third Division of 1920");
        assertEquals(22, opening.getInt("league.topDivisionClubs"));
        assertEquals(22, opening.getInt("league.secondDivisionClubs"));
        assertTrue(opening.appliedEvents().contains("league-1921-third-division-north-formed"));
    }

    @Test
    void theBottomTwoOfEachThirdSectionSeekReElection() {
        for (String id : List.of("football-league-third-north", "football-league-third-south")) {
            ReElectionRule rule = ReElectionRule.of(data, id);
            assertNotNull(rule, id + " has a re-election rule");
            assertEquals(2, rule.getPlaces(), id);
            assertTrue(rule.appliesTo(1925), id + " after 1925-26");
            assertEquals(Integer.valueOf(3), data.competitionLevel(id), id + " sits below the Second Division");
        }
    }

    @Test
    void theSeasonsBeforeAreHistory() {
        assertEquals("Huddersfield Town", champions.get("1924-25"), "1924-25 champions");
        assertEquals(HistoryEntry.Source.REFERENCE, sources.get("1924-25"));
        assertEquals("Burnley", champions.get("1920-21"), "1920-21 champions");
        for (String s : List.of("1921-22", "1922-23", "1923-24")) {
            assertNotNull(champions.get(s), s + " champions are history");
        }
    }
}
