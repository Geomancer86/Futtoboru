package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.rndmodgames.futtoboru.engine.cup.Qualification;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ARG67-04: the regional pyramids read from data by the body's {@code kind: regional} (the fictional Testland fixture
 * {@code src/test/resources/regional/data}: a North Federation with four clubs that have squads, a South League whose
 * four clubs have none), the names-only table as a pure function of the seed, the national pyramid of a country never
 * a regional one, the qualification edge's {@code season}, and the shipped data with no regional pyramid at all.
 */
@Tag("slow") // the shipped data and the fixture read, ~4 s
class RegionalLeaguesTests {

    static final String NORTH = "testland-north-league";
    static final String SOUTH = "testland-south-league";

    static GameData fixture;

    @BeforeAll
    static void load() throws Exception {
        File mods = new File(RegionalLeaguesTests.class.getClassLoader().getResource("regional/data").toURI());
        fixture = GameData.load(new GameData.ClasspathSource("gamedata"), mods);
    }

    @Test
    void theShippedDataHoldsTheArgentineRegionalLeaguesNamesOnly() {
        // ARG67-07 (D85), ARG68-04r/s/t/u (Jujuy, Catamarca, San Luis, La Rioja, Chaco, Parana, Santiago del Estero): sixteen provincial bodies of the season-1965 pack, each its own pyramid; no source prints a
        // club list for 1965-66, so no edition may list only clubs that have squads (it would play as a full league)
        GameData shipped = GameData.loadDefault();
        assertEquals(16, RegionalLeagues.bodies(shipped).size());
        assertTrue(RegionalLeagues.bodies(shipped).contains("liga-cordobesa-de-futbol"));
        List<RegionalLeagues.Division> divisions = RegionalLeagues.divisions(shipped, 1965);
        assertEquals(16, divisions.size());
        assertTrue(divisions.stream().allMatch(d -> d.country().equals("argentina") && d.level() == 1));
        assertFalse(RegionalLeagues.isRegionalDivision(shipped, "argentine-primera-division"));
        java.util.Set<String> withSquads = new java.util.HashSet<>();
        for (DataRecord sq : shipped.records("squad", "1965")) {
            withSquads.add(sq.str("club"));
        }
        int editions = 0;
        for (RegionalLeagues.Division d : divisions) {
            assertTrue(RegionalLeagues.namesOnly(shipped, d.competition(), 1965, withSquads::contains),
                    d.competition() + " is names only");
            assertTrue(RegionalLeagues.namesOnly(shipped, d.competition(), 1966, withSquads::contains),
                    d.competition() + " is names only in 1966");
            if (RegionalLeagues.editionFor(shipped, d.competition(), 1965) != null) {
                editions++;
            }
        }
        assertEquals(12, editions, "Santa Fe, Rosario, Mar del Plata and Mendoza name no club without a squad");
        // ARG68-04s: Catamarca's clubs are the printed ones of each year; Juventud Unida went down and Sumalao came up in 1965
        for (int year : new int[] { 1965, 1966 }) {
            Set<String> clubs = new java.util.HashSet<>(Set.of("atletico-policial-catamarca", "velez-sarsfield-catamarca",
                    "americo-tesorieri-catamarca", "defensores-del-norte-catamarca", "san-lorenzo-de-alem-catamarca"));
            clubs.add(year == 1965 ? "juventud-unida-de-santa-rosa-catamarca" : "deportivo-sumalao-catamarca");
            assertEquals(clubs, RegionalLeagues.namesOnlyTable(shipped, 7L, "liga-catamarquena-primera", year, 2, 1)
                    .stream().map(RegionalLeagues.Row::club).collect(java.util.stream.Collectors.toSet()));
        }
        for (int year : new int[] { 1965, 1966 }) { // ARG68-04r: the champions printed for 1960-72
            assertEquals(Set.of("gimnasia-y-esgrima-de-jujuy", "talleres-perico", "altos-hornos-zapla", "independiente-jujuy",
                    "atletico-gorriti-jujuy"), RegionalLeagues.namesOnlyTable(shipped, 7L, "liga-jujena-primera", year, 2, 1)
                            .stream().map(RegionalLeagues.Row::club).collect(java.util.stream.Collectors.toSet()));
        }
        assertEquals(List.of("club-atletico-tucuman"), shipped.get("club", "club-atletico-san-martin-tucuman").refs("rivals"));
        // FIX-TUC65: Sportivo Guzman has a 1965 squad, yet the Tucumana list is a sample (namesOnly flag), not played
        assertTrue(withSquads.contains("sportivo-guzman-1965"));
    }

    @Test
    void theFixturesRegionalPyramidsLoadByTheBodysKind() {
        assertEquals("", fixture.getReport().errorsText());
        assertEquals(Set.of("testland-north-fa", "testland-south-fa"), RegionalLeagues.bodies(fixture).stream()
                .filter(b -> b.startsWith("testland")).collect(java.util.stream.Collectors.toSet()));
        List<RegionalLeagues.Division> divisions = RegionalLeagues.divisions(fixture, 1900);
        assertEquals(List.of(NORTH, SOUTH), divisions.stream().map(RegionalLeagues.Division::competition).toList());
        assertEquals("testland", divisions.get(0).country());
        assertEquals(1, divisions.get(0).level());
        assertFalse(RegionalLeagues.isRegionalDivision(fixture, "testland-league"));
        assertEquals("testland-north-league-1900", RegionalLeagues.editionFor(fixture, NORTH, 1900).id());
        assertEquals("testland-north-league-1900", RegionalLeagues.editionFor(fixture, NORTH, 1903).id(),
                "a later season with no list of its own keeps the latest one");
        assertEquals(null, RegionalLeagues.editionFor(fixture, NORTH, 1899));
        assertFalse(RegionalLeagues.namesOnly(fixture, NORTH, 1900, club -> true));
        assertTrue(RegionalLeagues.namesOnly(fixture, SOUTH, 1900, club -> !club.startsWith("testland-moss")));
    }

    @Test
    void aRegionalPyramidIsNeverItsCountrysLeaguePyramid() {
        // "testland-north" sorts before "testland-pyramid": without the regional mark it would be the country's
        Map<String, Pyramids.Pyramid> marked = Pyramids.read(fixture.all(GameData.PYRAMID),
                RegionalLeagues.bodies(fixture));
        assertEquals("testland-pyramid", Pyramids.ofCountry(marked, "testland"));
        assertTrue(marked.get("testland-north").regional());
        assertFalse(marked.get("testland-pyramid").regional());
    }

    @Test
    void aNamesOnlyTableIsAPureFunctionOfTheSeedTheLeagueAndTheYear() {
        List<RegionalLeagues.Row> table = RegionalLeagues.namesOnlyTable(fixture, 7L, SOUTH, 1900, 2, 1);
        assertEquals(table, RegionalLeagues.namesOnlyTable(fixture, 7L, SOUTH, 1900, 2, 1));
        assertEquals(4, table.size());
        int points = 0;
        int goalsFor = 0;
        int goalsAgainst = 0;
        for (RegionalLeagues.Row r : table) {
            assertEquals(6, r.played(), r.toString());
            assertEquals(r.played(), r.won() + r.drawn() + r.lost());
            assertEquals(2 * r.won() + r.drawn(), r.points());
            assertNotNull(r.name());
            points += r.points();
            goalsFor += r.goalsFor();
            goalsAgainst += r.goalsAgainst();
        }
        assertEquals(goalsFor, goalsAgainst);
        assertEquals(2 * 12, points, "twelve matches at two points each");
        assertTrue(table.stream().anyMatch(r -> r.name().equals("Moss Side Juniors")));
        for (int i = 1; i < table.size(); i++) {
            assertTrue(table.get(i - 1).points() >= table.get(i).points(), "best first");
        }
        assertNotEquals(seeds(1900), seeds(1901), "another year draws another season");
        assertEquals(List.of(), RegionalLeagues.namesOnlyTable(fixture, 7L, "testland-league", 1900, 2, 1));
    }

    private static List<List<RegionalLeagues.Row>> seeds(int year) {
        return List.of(RegionalLeagues.namesOnlyTable(fixture, 1L, SOUTH, year, 2, 1),
                RegionalLeagues.namesOnlyTable(fixture, 2L, SOUTH, year, 2, 1),
                RegionalLeagues.namesOnlyTable(fixture, 3L, SOUTH, year, 2, 1));
    }

    @Test
    void aSeasonEdgeReadsThatSeasonsTable() {
        Qualification.Rule rule = Qualification.parse(new JsonReader().parse("{\"to\": \"x-cup\", \"from\": \"1900\","
                + " \"edges\": [{\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"testland-north\", \"level\": 1,"
                + " \"places\": [1], \"season\": \"previous\"},"
                + " {\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"testland-north\", \"level\": 1, \"places\": [1],"
                + " \"season\": \"current\"},"
                + " {\"source\": \"LEAGUE_PLACE\", \"pyramid\": \"testland-north\", \"level\": 1, \"places\": [2]}]}"));
        assertEquals("previous", rule.edges().get(0).season());
        Qualification.Outcomes world = new Qualification.Outcomes() {
            @Override
            public Long holder(String competition, LocalDate by) {
                return null;
            }

            @Override
            public List<Long> finalists(String competition, LocalDate by) {
                return List.of();
            }

            @Override
            public List<Long> table(String competition, LocalDate by) {
                return List.of();
            }

            @Override
            public List<Long> table(String pyramid, int level, LocalDate by) {
                return List.of(30L, 31L); // the last finished table
            }

            @Override
            public List<Long> seasonTable(String competition, String pyramid, int level, int seasonYear) {
                return seasonYear == 1904 ? List.of(10L, 11L) : seasonYear == 1905 ? List.of(20L, 21L) : List.of();
            }

            @Override
            public List<Long> reached(String competition, String stage, LocalDate by) {
                return List.of();
            }

            @Override
            public Set<Long> entrants(String competition) {
                return Set.of();
            }

            @Override
            public Long club(String dataId) {
                return null;
            }

            @Override
            public String town(Long club) {
                return null;
            }
        };
        assertEquals(List.of(10L, 20L, 31L), Qualification.resolve(rule, world, 1905, id -> true, 0).clubs(),
                "previous = 1904's champion, current = 1905's, no season = the last finished table's second");
    }
}
