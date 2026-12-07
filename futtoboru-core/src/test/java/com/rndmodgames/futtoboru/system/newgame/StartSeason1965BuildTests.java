package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.era.Bodies;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * START65-08 (START_1965): a career started from the hidden season-1965-66 pack (by id, New Game does not list it)
 * builds England's four divisions (22/22/24/24) and Scotland's two (18/19) with the pack's 129 clubs, each in its
 * division, both countries Full (Q1: no digest), the Football League, FA, Scottish League and Scottish FA live with
 * their 1965-66 rules, and the four cups' editions registered.
 */
class StartSeason1965BuildTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965-66";
    private static final Map<String, Integer> DIVISIONS = new LinkedHashMap<>();
    static {
        DIVISIONS.put("football-league-1965-66", 22);
        DIVISIONS.put("football-league-second-1965-66", 22);
        DIVISIONS.put("football-league-third-1965-66", 24);
        DIVISIONS.put("football-league-fourth-1965-66", 24);
        DIVISIONS.put("scottish-league-1965-66", 18);
        DIVISIONS.put("scottish-league-second-1965-66", 19);
    }

    private static final Map<String, String> AUTHORITY = new LinkedHashMap<>();
    static {
        AUTHORITY.put("football-league", "football-league");
        AUTHORITY.put("football-league-second", "football-league");
        AUTHORITY.put("football-league-third", "football-league");
        AUTHORITY.put("football-league-fourth", "football-league");
        AUTHORITY.put("fa-cup", "football-association");
        AUTHORITY.put("scottish-league", "scottish-football-league");
        AUTHORITY.put("scottish-league-second", "scottish-football-league");
        AUTHORITY.put("scottish-cup", "scottish-fa");
    }
    static Map<String, String> authorityOf = new LinkedHashMap<>();
    static Map<String, Set<String>> members = new LinkedHashMap<>();
    static Set<String> editionIds = new HashSet<>();
    static Set<String> clubsInGame = new HashSet<>();
    static List<String> bodies = new ArrayList<>();
    static List<String> englandBodies;
    static List<String> scotlandBodies;
    static EraProfile.Resolved rules;
    static int shortSquads;
    static boolean englandFull;
    static boolean scotlandFull;
    static String startSeason;
    static boolean hidden;

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, SEASON);
        DatabaseLoader db = DatabaseLoader.getInstance();
        startSeason = db.getStartSeason();
        hidden = !db.getGameData().startableSeasons().contains(SEASON);
        NewCareerBuilder builder = new NewCareerBuilder(app);
        Season season = db.getSeasonByDataId(SEASON);
        assertNotNull(season, SEASON + " is built");
        Country england = db.getCountryByDataId("england");
        Country scotland = db.getCountryByDataId("scotland");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(england);
        List<Country> selected = new ArrayList<>();
        selected.add(england);
        selected.add(scotland);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(england).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("liverpool")).seed(SEED));
        for (Competition c : game.getAllLeagues()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() != null && DIVISIONS.containsKey(e.getDataId())) {
                    Set<String> ids = new HashSet<>();
                    for (Long id : e.getParticipantClubsIds()) {
                        Club club = game.getClubById(id);
                        ids.add(club == null ? "#" + id : club.getDataId());
                        if (club == null || club.getPlayers().size() < 11) {
                            shortSquads++;
                        }
                    }
                    members.put(e.getDataId(), ids);
                }
            }
        }
        for (Competition c : game.getAllCups()) {
            for (CompetitionEdition e : c.getEditions()) {
                if (e.getDataId() != null) {
                    editionIds.add(e.getDataId());
                }
            }
        }
        for (Club c : game.getAllClubs()) {
            clubsInGame.add(c.getDataId());
        }
        LocalDate day = LocalDate.of(1965, 8, 21);
        englandBodies = Bodies.table().bodiesOn("england", day);
        scotlandBodies = Bodies.table().bodiesOn("scotland", day);
        rules = app.getGameEngine().era().at(day, null, "football-league");
        for (String a : new String[] { "football-association", "football-league", "scottish-fa",
                "scottish-football-league" }) {
            if (db.getAuthorityByDataId(a) != null) {
                bodies.add(a);
            }
        }
        for (String c : AUTHORITY.keySet()) {
            Competition comp = db.getCompetitionByDataId(c);
            com.rndmodgames.futtoboru.data.Authority a = comp == null || comp.getAuthorityId() == null ? null
                    : db.getAuthorities().stream().filter(x -> x.getId().equals(comp.getAuthorityId())).findFirst()
                            .orElse(null);
            authorityOf.put(c, a == null ? null : a.getDataId());
        }
        GameData data = db.getGameData();
        englandFull = LeagueDetail.atBuild(data, "football-league", "england", 1).builds();
        scotlandFull = LeagueDetail.atBuild(data, "scottish-league", "scotland", 1).builds();
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void builtFromTheHiddenPackById() {
        assertEquals(SEASON, startSeason);
        assertTrue(hidden, "New Game does not list 1965-66 yet (Q4 A)");
    }

    @Test
    void sixDivisionsWithTheirClubs() {
        Map<String, Integer> sizes = new LinkedHashMap<>();
        members.forEach((k, v) -> sizes.put(k, v.size()));
        assertEquals(DIVISIONS, sizes);
        Set<String> all = new HashSet<>();
        for (Set<String> m : members.values()) {
            for (String c : m) {
                assertTrue(all.add(c), "one division only: " + c);
            }
        }
        assertEquals(129, all.size(), "129 clubs");
        assertTrue(clubsInGame.containsAll(all), "every club is in the game");
        assertTrue(members.get("football-league-1965-66").contains("liverpool"));
        assertEquals(0, shortSquads, "every member fields eleven");
    }

    @Test
    void bothCountriesFullAndBodiesLive() {
        assertTrue(englandFull && scotlandFull, "Q1: both countries built in full, no digest");
        assertTrue(englandBodies.contains("fifa") && scotlandBodies.contains("fifa"), "continental bodies live");
        for (Map.Entry<String, String> e : AUTHORITY.entrySet()) {
            assertEquals(e.getValue(), authorityOf.get(e.getKey()), e.getKey());
        }
        assertEquals(List.of("football-association", "football-league", "scottish-fa", "scottish-football-league"),
                bodies);
    }

    @Test
    void eraRulesOf1965() {
        assertNotNull(rules);
        assertEquals(4, rules.getInt("league.divisions"));
        assertEquals(22, rules.getInt("league.topDivisionClubs"));
    }

    @Test
    void cupEditionsRegistered() {
        for (String id : List.of("fa-cup-1965-66", "football-league-cup-1965-66", "scottish-cup-1965-66",
                "scottish-league-cup-1965-66")) {
            assertTrue(editionIds.contains(id), id);
        }
    }
}
