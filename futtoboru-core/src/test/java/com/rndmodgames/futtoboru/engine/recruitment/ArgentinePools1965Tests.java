package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.recruitment.Agent;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.schedule.FriendlyChoices;

/**
 * FIX-ARG65-POOLS (playtest sheet bugs 7, 10, 4): a 1965 Argentine career builds only the 1965 Argentine regions (no
 * British region, no 1893 British-community region), its men are Argentine (or Italian, Spanish, Uruguayan,
 * Paraguayan born) with Argentine names; River Plate's agents are Argentine representantes, never a Scot; an Argentine
 * club's "My region only" friendly list is not empty; the 1888 England career keeps its British regions and Scotch
 * agents.
 */
@Tag("slow")
class ArgentinePools1965Tests extends BaseTest {

    private static final LocalDateTime START_1965 = LocalDateTime.of(1965, 5, 1, 0, 0);
    private static final List<String> ARG65 = List.of("arg-capital-gba", "arg-la-plata", "arg-rosario-santa-fe",
            "arg-cordoba", "arg-interior");
    private static final List<String> BRITISH = List.of("lancashire", "liverpool", "birmingham", "derby-nottingham",
            "stoke", "sheffield", "lincolnshire", "north-east", "london", "scotland-west", "scotland-east",
            "north-wales", "ulster");
    private static final Set<String> BORN = Set.of("argentina", "italy", "spain", "uruguay", "paraguay");

    @BeforeAll
    static void load1965() {
        DatabaseLoader.chooseStartSeason("1965");
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterAll
    static void reset() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame career(int season, LocalDateTime start, String... countries) {
        SaveGame game = new SaveGame();
        List<Country> selected = new ArrayList<>();
        for (String id : countries) {
            Country c = DatabaseLoader.getInstance().getCountryByDataId(id);
            assertNotNull(c, id);
            selected.add(c);
        }
        game.setSelectedCountries(selected);
        CandidatePools.build(game, season, start, RandomSource.seeded(season));
        return game;
    }

    private static List<String> ids(List<PoolRegion> regions) {
        List<String> out = new ArrayList<>();
        for (PoolRegion r : regions) {
            out.add(r.dataId());
        }
        return out;
    }

    private static Club club(String dataId, String country) {
        Club c = new Club(dataId);
        c.setDataId(dataId);
        c.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        return c;
    }

    /** every last name of the argentina name pool, any decade */
    private static Set<String> argentineLastNames() {
        JsonValue file = new JsonReader().parse(new String(readResource("gamedata/core/names/argentina.json"),
                StandardCharsets.UTF_8));
        Set<String> out = new HashSet<>();
        for (JsonValue pool = file.child; pool != null; pool = pool.next) {
            for (JsonValue d = pool.get("decades").child; d != null; d = d.next) {
                for (JsonValue n = d.get("lastNames").child; n != null; n = n.next) {
                    out.add(n.name);
                }
            }
        }
        return out;
    }

    private static byte[] readResource(String path) {
        try (java.io.InputStream in = ArgentinePools1965Tests.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(in, path);
            return in.readAllBytes();
        } catch (java.io.IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    void anArgentine1965CareerBuildsOnlyThe1965ArgentineRegions() {
        SaveGame game = career(1965, START_1965, "argentina");
        assertEquals(ARG65, ids(CandidatePools.regions(game)));
        Set<String> lastNames = argentineLastNames();
        int native_ = 0;
        int named = 0;
        assertFalse(game.getCandidates().isEmpty());
        for (Candidate c : game.getCandidates()) {
            assertTrue(ARG65.contains(c.getRegion()), c.getRegion());
            Person p = c.getPlayer().getPerson();
            assertTrue(BORN.contains(p.getCountry().getDataId()), p.getCountry().getDataId());
            assertEquals("argentina", p.getCurrentCountry().getDataId());
            if ("argentina".equals(p.getCountry().getDataId())) {
                native_++;
                if (lastNames.contains(p.getLastname())) {
                    named++;
                }
            }
        }
        assertTrue(native_ > game.getCandidates().size() / 2, "most men born in Argentina: " + native_);
        assertEquals(native_, named, "every Argentine-born man has a name of the argentina pool");
    }

    @Test
    void everyArgentineClubOf1965HasARegionAndRiverPlateIsInTheCapital() {
        assertEquals("arg-capital-gba",
                CandidatePools.regionOf(club("river-plate-buenos-aires", "argentina")).dataId());
        assertEquals("arg-rosario-santa-fe", CandidatePools.regionOf(club("rosario-central", "argentina")).dataId());
        for (Club c : DatabaseLoader.getInstance().getClubs()) {
            if (c.getDataId() != null && c.getCountry() != null && "argentina".equals(c.getCountry().getDataId())) {
                PoolRegion r = CandidatePools.regionOf(c);
                assertNotNull(r, c.getDataId());
                assertTrue(ARG65.contains(r.dataId()), c.getDataId() + " -> " + r.dataId());
            }
        }
    }

    @Test
    void riverPlateNeverGetsAScotchAgent() {
        SaveGame game = career(1965, START_1965, "argentina");
        Club river = club("river-plate-buenos-aires", "argentina");
        Set<String> seen = new HashSet<>();
        for (int month = 0; month < 24; month++) {
            LocalDateTime day = START_1965.plusMonths(month);
            List<Agent> agents = CandidateSources.agentsFor(game, river, day);
            assertFalse(agents.isEmpty(), day.toString());
            for (long seed = 0; seed < 50; seed++) {
                Agent a = agents.get(RandomSource.seeded(seed).nextInt(agents.size()));
                assertFalse(a.region().startsWith("scotland"), a.dataId());
                assertTrue(ARG65.contains(a.region()), a.dataId());
                seen.add(a.dataId());
            }
        }
        assertTrue(seen.size() > 1, seen.toString());
    }

    @Test
    void anArgentineClubsRegionFriendlyListIsNotEmpty() {
        Club boca = club("boca-juniors", "argentina");
        List<Club> all = List.of(boca, club("river-plate-buenos-aires", "argentina"),
                club("rosario-central", "argentina"), club("estudiantes-la-plata", "argentina"));
        List<FriendlyChoices.Opponent> near = FriendlyChoices.opponents(boca, all, FriendlyChoices.Filter.REGION);
        assertEquals(1, near.size());
        assertEquals("river-plate-buenos-aires", near.get(0).club().getDataId());
        assertFalse(FriendlyChoices.regionFallsBack(boca, all));
        // a club in a region of no other club (Córdoba has none in 1965): its country's clubs, and the screen says so
        Club stray = club("some-argentine-side", "argentina");
        List<FriendlyChoices.Opponent> country = FriendlyChoices.opponents(stray, all, FriendlyChoices.Filter.REGION);
        assertEquals(4, country.size());
        assertTrue(FriendlyChoices.regionFallsBack(stray, all));
    }

    @Test
    void theEnglandCareerOf1888KeepsItsBritishRegionsAndScotchAgents() {
        LocalDateTime may1888 = LocalDateTime.of(1888, 5, 1, 0, 0);
        SaveGame england = career(1888, may1888, "england");
        assertEquals(BRITISH, ids(CandidatePools.regions(england)));
        assertEquals(BRITISH, ids(CandidatePools.regions(new SaveGame(), 1888)), "no countries: the England game");
        List<Agent> agents = CandidateSources.agentsFor(england, club("preston-north-end", "england"), may1888);
        assertEquals(List.of("agent-glasgow-mcintyre", "agent-glasgow-rankin", "agent-dumbarton-gillies",
                "agent-edinburgh-forbes"), agents.stream().map(Agent::dataId).toList());
        // 1893 Argentina: the British-community regions, and no Scotch agent for an Argentine club
        LocalDateTime may1893 = LocalDateTime.of(1893, 5, 1, 0, 0);
        SaveGame arg93 = career(1893, may1893, "argentina");
        List<String> regions = ids(CandidatePools.regions(arg93));
        assertTrue(regions.containsAll(List.of("buenos-aires", "rosario")), regions.toString());
        assertFalse(regions.stream().anyMatch(ARG65::contains), regions.toString());
        assertTrue(CandidateSources.agentsFor(arg93, club("lomas-athletic", "argentina"), may1893).isEmpty());
    }
}
