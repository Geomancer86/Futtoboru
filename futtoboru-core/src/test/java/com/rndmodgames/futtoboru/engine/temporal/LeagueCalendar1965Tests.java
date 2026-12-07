package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * START65-10 (START_1965): the generated League calendar of a 1965-66 career. The anchors are the season's own rules
 * (RP-37), never the staged results (D17: nothing here reads a results file): 42/42/46/46 games per club in England,
 * 34/36 in Scotland, no club twice on a day, the first fixture on the opening anchor, and none on a cup round day.
 */
class LeagueCalendar1965Tests extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";
    private static final Map<String, Integer> GAMES = new LinkedHashMap<>();
    static {
        GAMES.put("football-league-1965-66", 42);
        GAMES.put("football-league-second-1965-66", 42);
        GAMES.put("football-league-third-1965-66", 46);
        GAMES.put("football-league-fourth-1965-66", 46);
        GAMES.put("scottish-league-1965-66", 34);
        GAMES.put("scottish-league-second-1965-66", 36);
    }

    static final Map<String, List<Match>> fixtures = new LinkedHashMap<>();
    static final Map<String, Long> countsOfDay = new LinkedHashMap<>();
    static SaveGame game;

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season);
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        selected.add(db.getCountryByDataId("scotland"));
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(england)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("liverpool"))
                .seed(SEED));
        LeagueFixtureGenerator generator = new LeagueFixtureGenerator(game);
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() == null || !GAMES.containsKey(e.getDataId())) {
                    continue;
                }
                League league = new League();
                league.setName(e.getDataId());
                league.setDataId(c.getDataId());
                league.setCountryDataId(e.getDataId().startsWith("scottish") ? "scotland" : null);
                List<Club> clubs = new ArrayList<>();
                for (Long id : e.getParticipantClubsIds()) {
                    clubs.add(game.getClubById(id));
                }
                league.setLeagueClubs(clubs);
                // as AuthorityManager.seasonStartFor: the edition's own start, never before the game's
                LocalDateTime from = e.getStartDate() != null && e.getStartDate().isAfter(game.getGameStartDate())
                        ? e.getStartDate() : game.getGameStartDate();
                fixtures.put(e.getDataId(), generator.generateLeagueFixtures(league, from, from.plusYears(1)));
            }
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Map<Long, List<Match>> byClub(List<Match> matches) {
        Map<Long, List<Match>> m = new LinkedHashMap<>();
        for (Match x : matches) {
            m.computeIfAbsent(x.getHomeClubId(), k -> new ArrayList<>()).add(x);
            m.computeIfAbsent(x.getAwayClubId(), k -> new ArrayList<>()).add(x);
        }
        return m;
    }

    private static TreeSet<LocalDate> days(List<Match> matches) {
        TreeSet<LocalDate> d = new TreeSet<>();
        for (Match m : matches) {
            d.add(m.getMatchDateTime().toLocalDate());
        }
        return d;
    }

    @Test
    void gamesPerClubAndNoDoubleDays() {
        assertEquals(GAMES.keySet(), fixtures.keySet());
        for (Map.Entry<String, List<Match>> e : fixtures.entrySet()) {
            Map<Long, List<Match>> clubs = byClub(e.getValue());
            assertFalse(clubs.isEmpty(), e.getKey());
            for (Map.Entry<Long, List<Match>> c : clubs.entrySet()) {
                assertEquals(GAMES.get(e.getKey()), c.getValue().size(), e.getKey() + " games per club");
                Set<LocalDate> seen = new HashSet<>();
                for (Match m : c.getValue()) {
                    assertTrue(seen.add(m.getMatchDateTime().toLocalDate()),
                            e.getKey() + ": a club plays twice on " + m.getMatchDateTime());
                }
            }
        }
    }

    @Test
    void englandOpensOnTheAnchorAndRunsToEarlyMay() {
        for (String d : List.of("football-league-1965-66", "football-league-second-1965-66",
                "football-league-third-1965-66", "football-league-fourth-1965-66")) {
            TreeSet<LocalDate> days = days(fixtures.get(d));
            assertEquals(LocalDate.of(1965, 8, 21), days.first(), d + " opens Sat 21 Aug 1965");
            assertEquals(LocalDate.of(1966, 5, 7), days.last(), d + " closes in early May");
            for (LocalDate day : List.of(LocalDate.of(1965, 12, 27), LocalDate.of(1965, 12, 28),
                    LocalDate.of(1966, 1, 1), LocalDate.of(1966, 4, 8), LocalDate.of(1966, 4, 9),
                    LocalDate.of(1966, 4, 11), LocalDate.of(1966, 4, 12))) {
                assertTrue(days.contains(day), d + " plays on the anchor " + day);
            }
            assertFalse(days.contains(LocalDate.of(1965, 12, 25)), d + ": no League match on Christmas Day");
            assertFalse(days.contains(LocalDate.of(1965, 12, 26)), d + ": none on Boxing Day");
        }
    }

    @Test
    void scotlandOpensOnWednesday25AugustAndPlaysChristmasDay() {
        for (String d : List.of("scottish-league-1965-66", "scottish-league-second-1965-66")) {
            TreeSet<LocalDate> days = days(fixtures.get(d));
            assertEquals(LocalDate.of(1965, 8, 25), days.first(), d);
            assertTrue(days.last().isBefore(LocalDate.of(1966, 5, 8)) && days.last().isAfter(LocalDate.of(1966, 4, 20)),
                    d + " ends in early May: " + days.last());
            assertTrue(days.contains(LocalDate.of(1965, 12, 25)), d + " plays Christmas Day");
            assertTrue(days.contains(LocalDate.of(1966, 1, 1)) && days.contains(LocalDate.of(1966, 1, 3)) && days.contains(LocalDate.of(1966, 4, 11))
                    && days.contains(LocalDate.of(1966, 4, 13)), d + " plays 3 Jan and Easter 11/13 April");
        }
    }

    @Test
    void noLeagueMatchOnACupRoundDay() {
        List<LocalDate> fa = List.of(LocalDate.of(1965, 11, 13), LocalDate.of(1965, 12, 4), LocalDate.of(1966, 1, 22),
                LocalDate.of(1966, 2, 12), LocalDate.of(1966, 3, 5), LocalDate.of(1966, 3, 26),
                LocalDate.of(1966, 4, 23), LocalDate.of(1966, 5, 14));
        List<LocalDate> scottishCup = List.of(LocalDate.of(1966, 1, 8), LocalDate.of(1966, 1, 22),
                LocalDate.of(1966, 2, 5), LocalDate.of(1966, 2, 19), LocalDate.of(1966, 3, 5),
                LocalDate.of(1966, 3, 26), LocalDate.of(1966, 4, 23));
        assertEquals(fa, SeasonCalendar.forSeason(1965).cupSaturdays(), "the FA Cup's days are the season's own");
        for (Map.Entry<String, List<Match>> e : fixtures.entrySet()) {
            List<LocalDate> barred = e.getKey().startsWith("scottish") ? scottishCup : fa;
            for (LocalDate d : days(e.getValue())) {
                assertFalse(barred.contains(d), e.getKey() + " plays on a cup round day " + d);
            }
        }
    }
}
