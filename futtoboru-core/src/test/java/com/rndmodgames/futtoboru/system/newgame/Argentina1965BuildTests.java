package com.rndmodgames.futtoboru.system.newgame;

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

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.era.Bodies;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG65-05 (START_1965): a career started from the season-1965 pack (by id; listed since ARG65-09) builds the AFA's four divisions
 * (A 18, B 23, C 18, D 21) with the pack's 80 clubs each in its level, all four Full (W65-13 T1, no digest: one
 * source per league), the AFA live, and a Primera A club the player manages.
 */
@Tag("slow") // D111: 2.3 s, over the 2 s of a per-merge test
class Argentina1965BuildTests extends BaseTest {

    private static final long SEED = 1965L;
    private static final String SEASON = "1965";
    private static final Map<String, Integer> DIVISIONS = new LinkedHashMap<>();
    static {
        DIVISIONS.put("argentine-primera-division-1965", 18);
        DIVISIONS.put("argentine-primera-b-1965", 23);
        DIVISIONS.put("argentine-primera-c-1965", 18);
        DIVISIONS.put("argentine-primera-d-1965", 21);
    }

    static Map<String, Set<String>> members = new LinkedHashMap<>();
    static Set<String> clubsInGame = new HashSet<>();
    static int shortSquads;
    static boolean hidden;
    static String startSeason;
    static String managedClub;
    static boolean managedPlayable;
    static boolean digestAtStart;
    static List<Boolean> levelsFull = new ArrayList<>();
    static List<String> bodiesOn1965;
    static Map<String, String> authorityOf = new LinkedHashMap<>();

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
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        SaveGame game = builder.start(new NewCareerChoices().season(season).manager(owner).countries(selected)
                .startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("boca-juniors")).seed(SEED));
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
        for (Club c : game.getAllClubs()) {
            clubsInGame.add(c.getDataId());
        }
        Club mine = game.getCurrentClub();
        managedClub = mine == null ? null : mine.getDataId();
        managedPlayable = mine != null && LeagueDetail.playable(game, "argentine-primera-division");
        digestAtStart = ForeignLeagues.runs(game, ForeignLeagues.ARGENTINA);
        GameData data = db.getGameData();
        for (int level = 1; level <= 4; level++) {
            levelsFull.add(LeagueDetail.atBuild(data, "argentine-primera-division", "argentina", level).builds());
        }
        bodiesOn1965 = Bodies.table().bodiesOn("argentina", LocalDate.of(1965, 5, 2));
        for (String c : List.of("argentine-primera-division", "argentine-primera-b", "argentine-primera-c",
                "argentine-primera-d")) {
            Competition comp = db.getCompetitionByDataId(c);
            Authority a = comp == null || comp.getAuthorityId() == null ? null
                    : db.getAuthorities().stream().filter(x -> x.getId().equals(comp.getAuthorityId())).findFirst()
                            .orElse(null);
            authorityOf.put(c, a == null ? null : a.getDataId());
        }
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void builtFromTheHiddenPackById() {
        assertEquals(SEASON, startSeason);
        assertFalse(hidden, "New Game lists 1965 (Argentina) since ARG65-09");
    }

    @Test
    void fourDivisionsWithTheirClubs() {
        Map<String, Integer> sizes = new LinkedHashMap<>();
        members.forEach((k, v) -> sizes.put(k, v.size()));
        assertEquals(DIVISIONS, sizes);
        Set<String> all = new HashSet<>();
        for (Set<String> m : members.values()) {
            for (String c : m) {
                assertTrue(all.add(c), "one division only: " + c);
            }
        }
        assertEquals(80, all.size(), "80 clubs");
        assertTrue(clubsInGame.containsAll(all), "every club is in the game");
        assertTrue(members.get("argentine-primera-division-1965").contains("boca-juniors"));
        assertEquals(0, shortSquads, "every member fields eleven");
    }

    @Test
    void allFourLevelsFullNoDigestAndAPrimeraClubPlayable() {
        assertEquals(List.of(true, true, true, true), levelsFull, "Q1: all four levels built, no digest");
        assertEquals("boca-juniors", managedClub);
        assertTrue(managedPlayable, "a Primera A club is playable");
    }

    @Test
    void theForeignLeagueDigestIsOffForArgentina() {
        assertTrue(!digestAtStart, "one source per league: the digest does not run beside the real AFA divisions");
    }

    @Test
    void theAfaIsLive() {
        assertTrue(bodiesOn1965.contains("fifa"), "continental bodies live: " + bodiesOn1965);
        for (Map.Entry<String, String> e : authorityOf.entrySet()) {
            assertEquals("argentine-association-football-league", e.getValue(), e.getKey());
        }
    }
}
