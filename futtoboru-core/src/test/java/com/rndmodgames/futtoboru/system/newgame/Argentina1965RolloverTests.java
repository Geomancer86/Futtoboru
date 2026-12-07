package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARG65-07 (START_1965): a 1965 Argentine career run through the calendar-year end rolls every level into 1966: the
 * Primera grows 18 to 20 (Colon and Quilmes up from B, nobody down), B takes Almirante Brown from C, C General Mitre
 * from D; the 1966 fixtures are generated; the player's club stays in its level. The reference 1966 lists are test
 * code (D17: real 1966 results are never read; the staged 1966 editions are the reference). ARG65-07b: Primera D's two
 * 1966 entrants (new affiliates, in the world from the start in no league, with a generated squad) join it, so D has 22;
 * the Primera's 1966 fixtures open on 6 March (the 1966 calendar block).
 */
@Tag("slow") // a 1965 Argentine world, ~10 s
class Argentina1965RolloverTests extends BaseTest {

    private static final long SEED = 1965L;

    private static final List<String> PRIMERA_1966 = List.of("argentinos-juniors", "banfield-athletic-club",
            "boca-juniors", "chacarita-juniors", "club-atletico-atlanta", "club-atletico-huracan",
            "club-atletico-independiente", "club-atletico-lanus", "colon-santa-fe", "estudiantes-la-plata",
            "ferro-carril-oeste", "gimnasia-y-esgrima-la-plata", "newells-old-boys", "platense", "quilmes-cricket-club",
            "racing-club-avellaneda", "river-plate-buenos-aires", "rosario-central", "san-lorenzo-de-almagro",
            "velez-sarsfield");
    private static final List<String> B_1966 = List.of("all-boys", "club-almagro", "argentino-de-quilmes",
            "arsenal-de-sarandi", "central-cordoba-rosario", "club-atletico-defensores-de-belgrano",
            "deportivo-espanol-buenos-aires", "club-deportivo-moron", "sportivo-dock-sud", "club-el-porvenir",
            "excursionistas-buenos-aires", "deportivo-italiano-buenos-aires", "club-atletico-los-andes",
            "nueva-chicago", "club-atletico-san-telmo", "club-atletico-sarmiento-junin",
            "talleres-remedios-de-escalada", "club-atletico-temperley", "club-atletico-tigre",
            "club-atletico-union-santa-fe", "villa-dalmine", "club-almirante-brown");
    private static final List<String> C_1966 = List.of("estudiantes-buenos-aires", "general-mitre-sarandi-1965",
            "liniers-1965", "comunicaciones-buenos-aires-1965", "club-atletico-colegiales-argentina", "flandria-1965",
            "leandro-n-alem-1965", "fenix-buenos-aires-1965", "jj-urquiza-1965", "defensores-de-cambaceres-1965",
            "lujan-1965", "porteno-ac-1965", "deportivo-riestra", "brown-de-adrogue-1965", "arsenal-de-llavallol-1965",
            "barracas-central", "sportivo-palermo-villa-lynch-1965", "sacachispas-1965");
    /** the two new affiliates of the 1966 Primera D (ARG65-07b) */
    private static final List<String> D_NEW_1966 = List.of("club-atletico-defensores-unidos", "pilar-1965");
    /** the staged 1966 Primera D without its two new affiliates */
    private static final List<String> D_1966_IN_PACK = List.of("9-de-julio-merlo-1965", "club-atletico-acassuso",
            "atlas-buenos-aires-1965", "central-argentino-san-martin-1965", "centro-espanol-villa-sarmiento-1965",
            "defensores-de-almagro-1965", "defensores-de-corrientes-1965", "deportivo-paraguayo-1965",
            "club-atletico-ferrocarril-midland", "general-lamadrid-1965", "general-san-martin-avellaneda-1965",
            "ituzaingo-1965", "juventud-unida-san-miguel-1965", "juventud-de-bernal-1965", "la-paternal-1965",
            "luz-y-fuerza-villa-udaondo-1965", "macabi-buenos-aires-1965", "pirana-buenos-aires-1965",
            "club-tristan-suarez", "victoriano-arenas-1965");

    /** the champions the sourced links move up (RP-18, C2-18c): the head of each final table */
    private static final Map<String, List<String>> CHAMPIONS = new LinkedHashMap<>();
    static {
        CHAMPIONS.put("argentine-primera-division", List.of("boca-juniors"));
        CHAMPIONS.put("argentine-primera-b", List.of("colon-santa-fe", "quilmes-cricket-club"));
        CHAMPIONS.put("argentine-primera-c", List.of("club-almirante-brown"));
        CHAMPIONS.put("argentine-primera-d", List.of("general-mitre-sarandi-1965"));
    }

    static SaveGame game;
    static Map<String, Set<String>> before = new LinkedHashMap<>();
    static Map<String, Set<String>> after = new LinkedHashMap<>();
    static Map<String, Integer> fixtures1966 = new LinkedHashMap<>();
    static Map<String, String> lastEdition = new LinkedHashMap<>();
    static LocalDateTime primeraOpening1966;
    static Map<String, Integer> newcomerMen = new LinkedHashMap<>();
    static String managed;
    static String managedLeague;

    private static Set<String> members(SaveGame g, String division) {
        Set<String> out = new HashSet<>();
        League l = Leagues.byDataId(g, division);
        for (Club c : l.getLeagueClubs()) {
            out.add(c.getDataId());
        }
        return out;
    }

    @BeforeAll
    static void start() {
        Futtoboru app = new Futtoboru(SEED);
        app.prepareNewGame(SEED, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Season season = db.getSeasonByDataId("1965");
        Country argentina = db.getCountryByDataId("argentina");
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretary");
        owner.setBirthDate(LocalDateTime.of(1930, 7, 14, 0, 0));
        owner.setCountry(argentina);
        List<Country> selected = new ArrayList<>();
        selected.add(argentina);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(season).manager(owner)
                .countries(selected).startingCountry(argentina).profession(db.getProfessionByDataId(Profession.MANAGER))
                .club(db.getClubByDataId("boca-juniors")).seed(SEED));
        managed = game.getCurrentClub().getDataId();
        // the founding scripts of the four divisions run (a month before the Primera opens on 18 April)
        game.setGameDate(LocalDateTime.of(1965, 4, 17, 20, 0));
        app.getScriptsManager().checkGameScripts();
        for (String division : CHAMPIONS.keySet()) {
            before.put(division, members(game, division));
        }
        // the end of 1965: every level's table is final, the sourced champions at its head (the instant results of a
        // played year are not needed: the moves read only the final tables)
        for (Map.Entry<String, List<String>> e : CHAMPIONS.entrySet()) {
            League l = Leagues.byDataId(game, e.getKey());
            CompetitionEdition ed = l.getEditions().get(l.getEditions().size() - 1);
            List<Club> order = new ArrayList<>();
            for (String id : e.getValue()) {
                order.add(clubOf(l, id));
            }
            for (Club c : l.getLeagueClubs()) {
                if (!order.contains(c)) {
                    order.add(c);
                }
            }
            List<LeagueStandingRow> rows = new ArrayList<>();
            for (int i = 0; i < order.size(); i++) {
                rows.add(LeagueStandingRow.of(i + 1, order.get(i).getId(), 34, 0, 0, 0, 0, 0, order.size() - i));
            }
            ed.setFinalStandings(rows);
            lastEdition.put(e.getKey(), ed.getName());
        }
        game.setGameDate(LocalDateTime.of(1966, 1, 2, 0, 0));
        for (int i = 0; i < 3; i++) { // a few days: each level rolls once, in any order
            app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
        }
        for (String division : CHAMPIONS.keySet()) {
            after.put(division, members(game, division));
            League l = Leagues.byDataId(game, division);
            CompetitionEdition ed = l.getEditions().get(l.getEditions().size() - 1);
            lastEdition.put(division + "#new", ed.getName());
            Set<Match> seen = new HashSet<>();
            for (Club c : l.getLeagueClubs()) {
                for (Match m : c.getScheduledMatches()) {
                    if (m.getMatchDateTime() != null && m.getMatchDateTime().getYear() == 1966) {
                        seen.add(m);
                    }
                }
            }
            fixtures1966.put(division, seen.size());
            if (division.equals("argentine-primera-division")) {
                primeraOpening1966 = seen.stream().map(Match::getMatchDateTime).min(LocalDateTime::compareTo).orElse(null);
            }
            for (Club c : l.getLeagueClubs()) {
                if (D_NEW_1966.contains(c.getDataId())) {
                    newcomerMen.put(c.getDataId(), c.getPlayers().size());
                }
            }
            if (l.getLeagueClubs().stream().anyMatch(c -> c.getDataId().equals(managed))) {
                managedLeague = division;
            }
        }
    }

    private static Club clubOf(League l, String dataId) {
        for (Club c : l.getLeagueClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new IllegalStateException(dataId + " is not in " + l.getName());
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void thePrimeraGrowsFrom18To20WithNobodyDown() {
        assertEquals(18, before.get("argentine-primera-division").size());
        assertEquals(new HashSet<>(PRIMERA_1966), after.get("argentine-primera-division"));
        assertEquals(20, after.get("argentine-primera-division").size());
        assertTrue(after.get("argentine-primera-division").containsAll(before.get("argentine-primera-division")));
    }

    @Test
    void bcdMoveAsSourced() {
        assertEquals(new HashSet<>(B_1966), after.get("argentine-primera-b"));
        assertEquals(22, after.get("argentine-primera-b").size());
        assertEquals(new HashSet<>(C_1966), after.get("argentine-primera-c"));
        assertEquals(18, after.get("argentine-primera-c").size());
        Set<String> d1966 = new HashSet<>(D_1966_IN_PACK);
        d1966.addAll(D_NEW_1966);
        assertEquals(d1966, after.get("argentine-primera-d"));
        assertEquals(22, after.get("argentine-primera-d").size());
    }

    @Test
    void every1966ClubIsInOneLevelOnly() {
        Set<String> all = new HashSet<>();
        int total = 0;
        for (Set<String> s : after.values()) {
            total += s.size();
            all.addAll(s);
        }
        assertEquals(total, all.size());
        assertEquals(82, total, "82 clubs: the 80 of 1965 and the two new Primera D affiliates of 1966");
    }

    @Test
    void theNewAffiliatesPlayWithAGeneratedSquad() {
        assertEquals(2, newcomerMen.size(), "both are in Primera D: " + newcomerMen);
        for (Map.Entry<String, Integer> e : newcomerMen.entrySet()) {
            assertTrue(e.getValue() >= 18, e.getKey() + " has its squad: " + e.getValue());
        }
    }

    @Test
    void thePrimera1966OpensOnSixMarch() {
        assertNotNull(primeraOpening1966);
        assertEquals(java.time.LocalDate.of(1966, 3, 6), primeraOpening1966.toLocalDate());
    }

    @Test
    void the1966SeasonIsGenerated() {
        for (String division : CHAMPIONS.keySet()) {
            assertNotNull(lastEdition.get(division + "#new"), division);
            assertTrue(lastEdition.get(division + "#new").contains("1966"), lastEdition.get(division + "#new"));
            assertFalse(lastEdition.get(division + "#new").equals(lastEdition.get(division)), division);
            assertTrue(fixtures1966.get(division) > 0, division + " has 1966 fixtures: " + fixtures1966);
        }
    }

    @Test
    void thePlayersClubStaysInItsLevel() {
        assertEquals("boca-juniors", managed);
        assertEquals("argentine-primera-division", managedLeague);
    }
}
