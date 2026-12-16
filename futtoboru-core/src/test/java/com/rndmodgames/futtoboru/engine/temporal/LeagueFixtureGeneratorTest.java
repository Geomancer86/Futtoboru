package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * Unit tests for LeagueFixtureGenerator
 * 
 * These tests can run WITHOUT starting the full game - they test fixture generation in isolation.
 * Run with: mvn test -Dtest=LeagueFixtureGeneratorTest
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
public class LeagueFixtureGeneratorTest {
    
    private LeagueFixtureGenerator fixtureGenerator;
    private SaveGame testGame;
    private Futtoboru mockGame;
    
    @BeforeAll
    static void initializeLibGDX() {
        // Initialize LibGDX for headless testing
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(), config);
        com.rndmodgames.futtoboru.BaseTest.awaitHeadlessCreate(); // create() must finish: DatabaseLoader publishes its instance before loading
    }
    
    @BeforeEach
    void setUp() {
        // Create minimal test game without LibGDX
        testGame = new SaveGame();
        testGame.setAllClubs(new ArrayList<>());
        
        // Create mock game instance
        mockGame = new Futtoboru() {
            @Override
            public SaveGame getCurrentGame() {
                return testGame;
            }
        };
        
        fixtureGenerator = new LeagueFixtureGenerator(mockGame);
    }
    
    /**
     * Create a test club with minimal required data
     */
    private Club createTestClub(String name, Long id) {
        Club club = new Club();
        club.setId(id);
        club.setName(name);
        
        // Add minimum 11 players
        club.setPlayers(new ArrayList<>());
        for (int i = 0; i < 11; i++) {
            Player player = new Player();
            player.setId((long) i);
            // Player extends Person, so we can set name via Person methods if needed
            // For fixture generation, we just need the player to exist
            club.getPlayers().add(player);
        }
        
        // Add stadium
        Stadium stadium = new Stadium();
        stadium.setCapacity(10000);
        club.setStadium(stadium);
        
        // Add to SaveGame
        testGame.getAllClubs().add(club);
        
        return club;
    }
    
    /**
     * A-01 (PlayerBot, mid scenario): the engine's generator is built by prepareNewGame before New Game makes the
     * game, so its copy of the game was null and the second season's fixtures failed with an NPE at the rollover.
     */
    @Test
    void aGeneratorBuiltBeforeTheGameExistsUsesTheGameOfTheDay() {
        SaveGame[] current = { null };
        Futtoboru app = new Futtoboru() {
            @Override
            public SaveGame getCurrentGame() {
                return current[0];
            }
        };
        LeagueFixtureGenerator early = new LeagueFixtureGenerator(app);
        current[0] = testGame;
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        for (int i = 0; i < 4; i++) {
            league.getLeagueClubs().add(createTestClub("Club " + i, (long) i));
        }
        List<Match> fixtures = early.generateLeagueFixtures(league, LocalDateTime.of(1889, 9, 7, 0, 0),
                LocalDateTime.of(1890, 4, 30, 0, 0));
        assertEquals(12, fixtures.size());
        assertEquals(6, league.getLeagueClubs().get(0).getScheduledMatches().size());
    }

    /**
     * SAVE-02 (D31): the next season's fixtures are drawn in the close season; a club whose engagements ended and that
     * has re-engaged only ten men (or none yet) keeps its fixtures instead of stopping the game.
     */
    @Test
    void aClubShortOfElevenKeepsItsFixtures() {
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        for (int i = 0; i < 4; i++) {
            league.getLeagueClubs().add(createTestClub("Club " + i, (long) i));
        }
        league.getLeagueClubs().get(0).getPlayers().remove(0);
        league.getLeagueClubs().get(1).getPlayers().clear();
        List<Match> fixtures = fixtureGenerator.generateLeagueFixtures(league, LocalDateTime.of(1889, 9, 7, 0, 0),
                LocalDateTime.of(1890, 4, 30, 0, 0));
        assertEquals(12, fixtures.size());
        assertEquals(6, league.getLeagueClubs().get(0).getScheduledMatches().size());
        assertEquals(6, league.getLeagueClubs().get(1).getScheduledMatches().size());
    }

    @Test
    void testGenerateFixturesFor12Clubs() {
        // Create 12 clubs
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        
        for (int i = 0; i < 12; i++) {
            Club club = createTestClub("Club " + i, (long) i);
            league.getLeagueClubs().add(club);
        }
        
        LocalDateTime seasonStart = LocalDateTime.of(1888, 9, 1, 0, 0);
        LocalDateTime seasonEnd = LocalDateTime.of(1889, 5, 31, 0, 0);
        
        List<Match> fixtures = fixtureGenerator.generateLeagueFixtures(league, seasonStart, seasonEnd);
        
        // Verify: 12 clubs = 12 * 11 / 2 = 66 matches (each club plays 11 others, home and away)
        assertEquals(132, fixtures.size(), "12 clubs should generate 132 matches (66 home + 66 away)");
        
        // Verify each club plays exactly 22 matches (11 home + 11 away)
        for (Club club : league.getLeagueClubs()) {
            int matchCount = club.getScheduledMatches() != null ? club.getScheduledMatches().size() : 0;
            assertEquals(22, matchCount, "Club " + club.getName() + " should have 22 matches");
        }
        
        // Verify no duplicate matches
        Set<Long> matchIds = new HashSet<>();
        for (Match match : fixtures) {
            assertNotNull(match.getId(), "Match should have an ID");
            assertFalse(matchIds.contains(match.getId()), "Duplicate match ID: " + match.getId());
            matchIds.add(match.getId());
        }
        
        // Verify each pair of clubs plays exactly twice (home and away)
        for (int i = 0; i < 12; i++) {
            for (int j = i + 1; j < 12; j++) {
                Club club1 = league.getLeagueClubs().get(i);
                Club club2 = league.getLeagueClubs().get(j);
                
                int matchesBetween = 0;
                for (Match match : fixtures) {
                    boolean club1Home = match.getHomeClubId().equals(club1.getId()) && 
                                       match.getAwayClubId().equals(club2.getId());
                    boolean club2Home = match.getHomeClubId().equals(club2.getId()) && 
                                       match.getAwayClubId().equals(club1.getId());
                    if (club1Home || club2Home) {
                        matchesBetween++;
                    }
                }
                assertEquals(2, matchesBetween, 
                    "Clubs " + club1.getName() + " and " + club2.getName() + " should play exactly 2 matches");
            }
        }
    }
    
    /** LG-14: the 1891-92 League of fourteen: 26 match days, every pair home and away, each club once a day. */
    @Test
    void fourteenClubsPlayADoubleRoundRobinOverTwentySixDays() {
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        for (int i = 0; i < 14; i++) {
            league.getLeagueClubs().add(createTestClub("Club " + i, (long) i));
        }
        List<Match> fixtures = fixtureGenerator.generateLeagueFixtures(league, LocalDateTime.of(1891, 9, 1, 0, 0),
                LocalDateTime.of(1892, 4, 30, 0, 0));
        assertEquals(14 * 13, fixtures.size(), "182 matches");
        java.util.Map<LocalDateTime, List<Match>> byDay = new java.util.TreeMap<>();
        for (Match m : fixtures) {
            byDay.computeIfAbsent(m.getMatchDateTime(), d -> new ArrayList<>()).add(m);
        }
        assertEquals(26, byDay.size(), "26 rounds on 26 days");
        for (java.util.Map.Entry<LocalDateTime, List<Match>> day : byDay.entrySet()) {
            assertEquals(7, day.getValue().size(), "7 matches on " + day.getKey());
            Set<Long> playing = new HashSet<>();
            for (Match m : day.getValue()) {
                assertTrue(playing.add(m.getHomeClubId()) && playing.add(m.getAwayClubId()), "once a day: " + day.getKey());
            }
            assertTrue(day.getKey().getYear() == 1891 || day.getKey().getYear() == 1892, "in the season: " + day.getKey());
        }
        for (int i = 0; i < 14; i++) {
            assertEquals(26, league.getLeagueClubs().get(i).getScheduledMatches().size());
            for (int j = 0; j < 14; j++) {
                if (i == j) {
                    continue;
                }
                long a = league.getLeagueClubs().get(i).getId();
                long b = league.getLeagueClubs().get(j).getId();
                assertEquals(1, fixtures.stream().filter(m -> m.getHomeClubId() == a && m.getAwayClubId() == b).count(),
                        i + " at home to " + j + " once");
            }
        }
    }

    @Test
    void testGenerateFixturesForOddNumberOfClubs() {
        // Create 11 clubs (odd number)
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        
        for (int i = 0; i < 11; i++) {
            Club club = createTestClub("Club " + i, (long) i);
            league.getLeagueClubs().add(club);
        }
        
        LocalDateTime seasonStart = LocalDateTime.of(1888, 9, 1, 0, 0);
        LocalDateTime seasonEnd = LocalDateTime.of(1889, 5, 31, 0, 0);
        
        List<Match> fixtures = fixtureGenerator.generateLeagueFixtures(league, seasonStart, seasonEnd);
        
        // LG-14: with 11 clubs one club rests each round (a bye seat in the circle): 11 rounds of 5 matches each way,
        // every pair meets twice (before LG-14 the circle had 10 rounds and 10 pairs never met: 100 matches)
        assertEquals(110, fixtures.size(), "11 clubs should generate 110 matches (each pair home and away)");
        for (Club club : league.getLeagueClubs()) {
            int matchCount = club.getScheduledMatches() != null ? club.getScheduledMatches().size() : 0;
            assertEquals(20, matchCount, "Club " + club.getName() + " plays the other 10 home and away");
        }
        for (int i = 0; i < 11; i++) {
            for (int j = i + 1; j < 11; j++) {
                long a = league.getLeagueClubs().get(i).getId();
                long b = league.getLeagueClubs().get(j).getId();
                long home = fixtures.stream().filter(m -> m.getHomeClubId() == a && m.getAwayClubId() == b).count();
                long away = fixtures.stream().filter(m -> m.getHomeClubId() == b && m.getAwayClubId() == a).count();
                assertEquals(1, home, "pair " + i + "-" + j + " at home");
                assertEquals(1, away, "pair " + i + "-" + j + " away");
            }
        }
    }
    
    @Test
    void testMatchDatesAreScheduled() {
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        
        for (int i = 0; i < 6; i++) {
            Club club = createTestClub("Club " + i, (long) i);
            league.getLeagueClubs().add(club);
        }
        
        LocalDateTime seasonStart = LocalDateTime.of(1888, 9, 1, 0, 0);
        LocalDateTime seasonEnd = LocalDateTime.of(1889, 5, 31, 0, 0);
        
        List<Match> fixtures = fixtureGenerator.generateLeagueFixtures(league, seasonStart, seasonEnd);
        
        // Verify all matches have dates
        for (Match match : fixtures) {
            assertNotNull(match.getMatchDateTime(), "Match should have a date");
            assertTrue(match.getMatchDateTime().isAfter(seasonStart.minusDays(1)), 
                "Match date should be after season start");
            assertTrue(match.getMatchDateTime().isBefore(seasonEnd.plusDays(1)), 
                "Match date should be before season end");
        }
    }
    
    @Test
    void testNoDuplicateMatches() {
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        
        for (int i = 0; i < 8; i++) {
            Club club = createTestClub("Club " + i, (long) i);
            league.getLeagueClubs().add(club);
        }
        
        LocalDateTime seasonStart = LocalDateTime.of(1888, 9, 1, 0, 0);
        LocalDateTime seasonEnd = LocalDateTime.of(1889, 5, 31, 0, 0);
        
        List<Match> fixtures = fixtureGenerator.generateLeagueFixtures(league, seasonStart, seasonEnd);
        
        // Check for duplicate match pairs - use normalized format (smaller ID first)
        // Also track direction to ensure we have exactly 2 matches per pair (home and away)
        Map<String, Integer> matchPairCounts = new HashMap<>();
        Map<String, List<String>> matchDirections = new HashMap<>();
        
        for (Match match : fixtures) {
            Long homeId = match.getHomeClubId();
            Long awayId = match.getAwayClubId();
            
            // Normalize: always use smaller ID first
            String normalizedPair = (homeId < awayId) ? (homeId + "-" + awayId) : (awayId + "-" + homeId);
            String direction = homeId + "->" + awayId;
            
            matchPairCounts.put(normalizedPair, matchPairCounts.getOrDefault(normalizedPair, 0) + 1);
            
            if (!matchDirections.containsKey(normalizedPair)) {
                matchDirections.put(normalizedPair, new ArrayList<>());
            }
            matchDirections.get(normalizedPair).add(direction);
        }
        
        // Log all matches for debugging
        System.out.println("TEST: Total matches generated: " + fixtures.size());
        System.out.println("TEST: Unique match pairs: " + matchPairCounts.size());
        
        // Check for duplicates (more than 2 matches for a pair, or same direction twice)
        for (Map.Entry<String, Integer> entry : matchPairCounts.entrySet()) {
            String pair = entry.getKey();
            int count = entry.getValue();
            List<String> directions = matchDirections.get(pair);
            
            System.out.println("TEST: Pair " + pair + " appears " + count + " times. Directions: " + directions);
            
            if (count > 2) {
                assertTrue(false, "Pair " + pair + " appears " + count + " times (should be max 2: home and away)");
            }
            
            // Check for duplicate directions
            Set<String> uniqueDirections = new HashSet<>(directions);
            if (uniqueDirections.size() < directions.size()) {
                assertTrue(false, "Duplicate direction found for pair " + pair + ". Directions: " + directions);
            }
        }
        
        // Verify each pair appears exactly twice (home and away)
        for (Map.Entry<String, Integer> entry : matchPairCounts.entrySet()) {
            assertEquals(2, entry.getValue(), 
                "Pair " + entry.getKey() + " should appear exactly 2 times (home and away)");
        }
    }
    
    @Test
    void testAllMatchesAreLeagueMatches() {
        League league = new League();
        league.setName("Test League");
        league.setLeagueClubs(new ArrayList<>());
        
        for (int i = 0; i < 6; i++) {
            Club club = createTestClub("Club " + i, (long) i);
            league.getLeagueClubs().add(club);
        }
        
        LocalDateTime seasonStart = LocalDateTime.of(1888, 9, 1, 0, 0);
        LocalDateTime seasonEnd = LocalDateTime.of(1889, 5, 31, 0, 0);
        
        List<Match> fixtures = fixtureGenerator.generateLeagueFixtures(league, seasonStart, seasonEnd);
        
        // Verify all matches are league matches
        for (Match match : fixtures) {
            assertEquals(Match.LEAGUE_MATCH, match.getMatchType(), 
                "All generated matches should be league matches");
            assertTrue(match.getIsAccepted(), "League matches should be automatically accepted");
            assertFalse(match.getIsPlayed(), "New matches should not be played");
        }
    }
}

