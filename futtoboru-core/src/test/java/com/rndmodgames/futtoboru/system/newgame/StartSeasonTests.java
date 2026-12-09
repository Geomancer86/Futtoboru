package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.scripts.BasicScript;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.loaders.ScriptsLoader;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * START-1892 (D60 P7, D61 Q-6): a New Career offers the start seasons the data declares, and the world can be built
 * for a later one. The test-only pack {@code start-1892-fixture/data/fixture.start-1892} (a copy of the staged 1892-93
 * season: the two League divisions, the nine clubs core lacks, their grounds, squads and men; gamedata/core is not
 * touched, D42) proves it: 1892-93 is offered beside 1888-89, its world has the First Division of 16 and the Second
 * of 12, starts on 1 April 1892 and carries nothing of 1888; 1888-89 stays byte for byte what it was.
 */
@Tag("slow")
class StartSeasonTests extends BaseTest {

    static final long SEED = 1888L;
    static final String START_1892 = "1892-93";
    static final LocalDateTime SAVED_AT = LocalDateTime.of(2026, 12, 4, 12, 0);

    /** the shipped data plus the START-1892 fixture pack (as a mods folder) */
    static GameData withPack() {
        return StartSeasonFixture.data();
    }

    @AfterEach
    void defaultStart() {
        DatabaseLoader.chooseStartSeason(null);
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance(); // the next class loads the shipped data again
    }

    @Test
    void theStartSeasonsComeFromTheData() {
        // PACK-92: the shipped season-1892-93 and season-1893-94 packs declare their start seasons
        GameData data = withPack();
        assertEquals(List.of(), data.getReport().getErrors(), "the shipped packs are valid data");
        List<String> starts = data.startableSeasons();
        assertEquals(List.of("1888-89", "1889-90", "1890-91", START_1892, "1893-94", "1898-99", "1905-06", "1919-20", "1925-26", "1965-66", "1893", "1891", "1965", "1890", "1967"), starts, // FIX-ARGREV-07 re-pin: the season-1967 pack (ARG67-08)
                "the packs' start seasons, in order");
        assertEquals("1888-89", data.startSeason(), "the default stays 1888-89");
        data.useStartSeason("1891-92"); // SCOT-PLAY-1: 1890-91 starts Scotland
        assertEquals("1888-89", data.startSeason(), "not a start season");
        data.useStartSeason(START_1892);
        assertEquals(START_1892, data.startSeason());
        data.useStartSeason(null);
        assertEquals("1888-89", data.startSeason());
    }

    @Test
    void theSeasonStepOffersBothAndBuildsThePickedWorld() {
        DatabaseLoader.load(withPack(), RandomSource.seeded(SEED));
        application.prepareNewGame();
        NewCareerBuilder builder = new NewCareerBuilder(application);
        List<NewCareerBuilder.SeasonOption> options = builder.seasons();
        NewCareerBuilder.SeasonOption last = options.stream()
                .filter(o -> START_1892.equals(o.season().getDataId())).findFirst().orElseThrow(); // PACK-92
        assertEquals("1888-89", options.get(0).season().getDataId());
        assertTrue(built(options.get(0).season()), "the world is built for 1888-89");
        Season later = last.season();
        assertEquals(START_1892, later.getDataId());
        assertFalse(built(later), "1892-93 is a stand-in until picked");
        assertEquals(LocalDate.of(1892, 4, 1), last.startDate().toLocalDate());
        assertTrue(last.countries() > 0);
        assertEquals(List.of(1, 12), List.of(builder.leagueShape(options.get(0).season())[0],
                builder.leagueShape(options.get(0).season())[1]));
        assertEquals(List.of(2, 28), List.of(builder.leagueShape(later)[0], builder.leagueShape(later)[1]));

        Season built = useSeason(builder, START_1892);
        assertNotNull(built);
        assertTrue(built(built));
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals(1, db.getSeasons().size());
        assertEquals(START_1892, db.getSeasons().get(0).getDataId());
        assertNull(db.getSeasonByDataId("1888-89"), "no 1888-89 start state in an 1892 world");
        for (Competition c : db.getCompetitions()) {
            for (CompetitionEdition e : c.getEditions()) {
                assertTrue(e.getDataId().endsWith(START_1892), "only 1892-93 editions: " + e.getDataId());
            }
        }
        CompetitionEdition old = new CompetitionEdition();
        old.setDataId("football-league-1888-89");
        assertFalse(db.isPlayEdition(old), "the 1888-89 League is history in an 1892 world (D17)");
        assertTrue(db.getSeasonLeagueClubs(1892).contains("newton-heath"));
        assertTrue(db.getSeasonLeagueClubs(1892).contains("small-heath"));
        assertFalse(db.getEconomies(1892).isEmpty(), "money rules carry forward from the latest earlier season");
    }

    @Test
    void anEighteenNinetyTwoCareerHasTwoDivisionsAndNoEighteenEightyEightLeftovers() {
        DatabaseLoader.load(withPack(), RandomSource.seeded(SEED));
        application.prepareNewGame();
        SaveGame game = career(START_1892, "small-heath");

        assertEquals(LocalDateTime.of(1892, 4, 1, 4, 0), game.getGameStartDate());
        assertEquals("1892", game.getWorld().get(WorldOptions.START_SEASON));
        Season season = DatabaseLoader.getInstance().getSeasonByDataId(START_1892);
        List<Integer> sizes = new ArrayList<>();
        for (BasicScript s : season.getSeasonScripts()) {
            if (s.getScriptType() == BasicScript.LEAGUE_CREATION_SCRIPT) {
                sizes.add(((com.badlogic.gdx.utils.Array<?>) s.getScriptValues()
                        .get(ScriptsLoader.LEAGUE_FOUNDING_TEAMS)).size);
                // FIX-START-LEAGUES: the League (founded 1888) is older than 1892-93: there from the first day
                assertEquals(LocalDate.of(1892, 4, 1), s.getExecutionTime().toLocalDate());
            }
        }
        assertEquals(List.of(16, 12), sizes);

        for (Club club : game.getAllClubs()) {
            assertNotNull(club.getDataId());
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c.getEndDate() != null) {
                    assertFalse(c.getEndDate().toLocalDate().isBefore(LocalDate.of(1893, 4, 30)),
                            club.getDataId() + ": engaged for 1892-93, not 1888-89: " + c.getEndDate());
                }
            }
        }

        // the League forms on its day: the First of 16 and the Second of 12, each with its 1892-93 fixtures
        game.setGameDate(LocalDateTime.of(1892, 4, 17, 19, 30));
        application.getScriptsManager().checkGameScripts();
        League first = Leagues.byDataId(game, "football-league");
        League second = Leagues.byDataId(game, "football-league-second");
        assertNotNull(first);
        assertNotNull(second);
        assertEquals(16, first.getLeagueClubs().size());
        assertEquals(12, second.getLeagueClubs().size());
        assertTrue(dataIds(first).containsAll(List.of("sunderland", "newton-heath", "nottingham-forest",
                "sheffield-wednesday", "accrington")));
        assertTrue(dataIds(second).containsAll(List.of("small-heath", "darwen", "sheffield-united", "ardwick",
                "burslem-port-vale", "lincoln-city", "walsall")));
        assertTrue(Leagues.inTwoLeagues(game).isEmpty(), "no club in both divisions");
        assertEquals(240, fixtures(first).size());
        assertEquals(132, fixtures(second).size());
        for (League l : List.of(first, second)) {
            for (Match m : fixtures(l)) {
                LocalDate day = m.getMatchDateTime().toLocalDate();
                assertTrue(day.isAfter(LocalDate.of(1892, 8, 1)) && day.isBefore(LocalDate.of(1893, 5, 1)),
                        l.getName() + " match on " + day);
            }
        }
        assertEquals(LocalDate.of(1892, 4, 1), game.getGameStartDate().toLocalDate());
    }

    @Test
    void aLeagueFoundedBeforeTheStartExistsFromTheStart() {
        DatabaseLoader.load(withPack(), RandomSource.seeded(SEED));
        application.prepareNewGame();
        SaveGame game = career(START_1892, "small-heath", "scotland"); // D80 DC-03c: an unticked country founds no league
        League scottish = Leagues.byDataId(game, "scottish-league");
        assertNotNull(scottish, "the Scottish League (30 April 1890) is there on 1 April 1892");
        assertEquals(11, scottish.getLeagueClubs().size(), "its founders, from their latest squads");
        assertEquals(1, scottish.getEditions().size());
        CompetitionEdition edition = scottish.getEditions().get(0);
        assertTrue(edition.getName().endsWith("1892-93"), edition.getName());
        assertEquals(1892, edition.getStartDate().getYear());
        for (Club c : scottish.getLeagueClubs()) {
            assertNotNull(game.getClubById(c.getId()), c.getDataId() + " is in the world");
            assertNotNull(c.getCommittee(), c.getDataId() + " has its committee");
        }
        assertEquals(110, fixtures(scottish).size());
        assertTrue(Leagues.inTwoLeagues(game).isEmpty());
        // PACK-89: the league-less Scottish clubs are there from the start too, outside the League
        int outside = 0;
        for (String id : java.util.List.of("queens-park", "hibernian", "leith-athletic", "motherwell", "ayr")) {
            Club c = DatabaseLoader.getInstance().getClubByDataId(id);
            if (c != null && game.getClubById(c.getId()) != null) {
                outside++;
                assertNull(Leagues.of(game, c), id + " plays in no league");
                assertNotNull(c.getCommittee(), id + " has its committee");
            }
        }
        assertEquals(5, outside, "the league-less Scots in an 1892 world");

        // an 1888-89 start: the Scottish League is still founded on its day, not at the start
        DatabaseLoader.load(withPack(), RandomSource.seeded(SEED));
        application.prepareNewGame();
        assertNull(Leagues.byDataId(career("1888-89", "preston-north-end"), "scottish-league"));
    }

    @Test
    void eighteenEightyEightIsByteIdenticalAfterLookingAtEighteenNinetyTwo() {
        DatabaseLoader.load(withPack(), RandomSource.seeded(SEED));
        application.prepareNewGame(SEED);
        String direct = SaveCodec.encode(career("1888-89", "preston-north-end"), "start", SAVED_AT);

        DatabaseLoader.load(withPack(), RandomSource.seeded(SEED));
        application.prepareNewGame(SEED);
        NewCareerBuilder builder = new NewCareerBuilder(application);
        assertNotNull(useSeason(builder, START_1892));
        assertNotNull(useSeason(builder, "1888-89"));
        String round = SaveCodec.encode(career("1888-89", "preston-north-end"), "start", SAVED_AT);
        assertTrue(direct.contains("preston-north-end"));
        assertEquals(direct, round, "picking 1892-93 and back gives the same 1888-89 world");
    }

    @Test
    void aSaveIsRebuiltOnItsOwnStartSeason() {
        GameData data = withPack();
        assertEquals(START_1892, DatabaseLoader.startSeasonOf(data, LocalDateTime.of(1892, 4, 1, 4, 0)));
        assertEquals(START_1892, DatabaseLoader.startSeasonOf(data, LocalDateTime.of(1892, 8, 1, 4, 0)),
                "an August start is in its April season");
        assertEquals("1888-89", DatabaseLoader.startSeasonOf(data, LocalDateTime.of(1888, 4, 1, 4, 0)));
        assertFalse(START_1892.equals(DatabaseLoader.startSeasonOf(data, LocalDateTime.of(1891, 4, 1, 4, 0))));
    }

    /** the database is built for this season (its start state is loaded) */
    private static boolean built(Season season) {
        return season != null && DatabaseLoader.getInstance().getSeasonByDataId(season.getDataId()) == season;
    }

    /** the season step's pick of {@code seasonId} (START-89's useSeason builds its world) */
    private static Season useSeason(NewCareerBuilder builder, String seasonId) {
        for (NewCareerBuilder.SeasonOption option : builder.seasons()) {
            if (option.season().getDataId().equals(seasonId)) {
                Season season = builder.useSeason(option.season());
                return built(season) ? season : null;
            }
        }
        return null;
    }

    /** a new career in {@code seasonId} as secretary-manager of {@code clubDataId} */
    private static SaveGame career(String seasonId, String clubDataId, String... alsoCountries) {
        NewCareerBuilder builder = new NewCareerBuilder(application);
        Season season = useSeason(builder, seasonId);
        assertNotNull(season, seasonId);
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country england = db.getCountryByDataId("england");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1850, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        for (String c : alsoCountries) {
            selected.add(db.getCountryByDataId(c));
        }
        Club club = db.getClubByDataId(clubDataId);
        assertNotNull(club, clubDataId);
        return builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER)).club(club));
    }

    private static Set<String> dataIds(League league) {
        Set<String> out = new java.util.HashSet<>();
        for (Club c : league.getLeagueClubs()) {
            out.add(c.getDataId());
        }
        return out;
    }

    /** the distinct scheduled matches between two clubs of the league */
    private static List<Match> fixtures(League league) {
        Map<Match, Boolean> seen = new IdentityHashMap<>();
        Set<Long> ids = new java.util.HashSet<>();
        for (Club c : league.getLeagueClubs()) {
            ids.add(c.getId());
        }
        for (Club c : league.getLeagueClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (m.getHomeClubId() != null && ids.contains(m.getHomeClubId()) && ids.contains(m.getAwayClubId())) {
                    seen.put(m, Boolean.TRUE);
                }
            }
        }
        return new ArrayList<>(seen.keySet());
    }
}
