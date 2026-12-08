package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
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
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Newspaper;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ENG65-POOLS: a 1965-66 England career builds only the 1960s UK regions (none of the 1888 ones), its men are born
 * 1930-48 in England, Scotland, Wales, the two Irelands, South Africa or the West Indies with names of their family's
 * country; a club listed in an 1888 and a 1965 region is in the one of the game's season; the papers of the 1888
 * regions give way to the 1960s papers.
 */
@Tag("slow")
class EnglandPools1965Tests extends BaseTest {

    private static final LocalDateTime MAY_1965 = LocalDateTime.of(1965, 5, 1, 0, 0);
    static final List<String> UK65 = List.of("north-east-65", "lancashire-65", "merseyside-65", "yorkshire-65",
            "west-midlands-65", "east-midlands-65", "london-65", "south-east-65", "south-west-65", "east-anglia-65",
            "south-wales-65", "north-wales-65", "west-scotland-65", "east-scotland-65", "north-scotland-65",
            "northern-ireland-65");
    private static final Set<String> BORN = Set.of("england", "scotland", "wales", "ireland", "republic-of-ireland",
            "south-africa", "jamaica", "trinidad-and-tobago", "italy");

    @BeforeAll
    static void load1965() {
        DatabaseLoader.chooseStartSeason("1965-66");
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

    private static final Map<String, Set<String>> LAST_NAMES = new HashMap<>();

    /** every last name of a country's name pool, any decade (the birth years are checked apart) */
    private static Set<String> lastNames(String country) {
        return LAST_NAMES.computeIfAbsent(country, c -> {
            Set<String> out = new HashSet<>();
            try (java.io.InputStream in = EnglandPools1965Tests.class.getClassLoader()
                    .getResourceAsStream("gamedata/core/names/" + c + ".json")) {
                assertNotNull(in, c);
                JsonValue file = new JsonReader().parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                for (JsonValue pool = file.child; pool != null; pool = pool.next) {
                    for (JsonValue d = pool.get("decades").child; d != null; d = d.next) {
                        for (JsonValue n = d.get("lastNames").child; n != null; n = n.next) {
                            out.add(n.name);
                        }
                    }
                }
            } catch (java.io.IOException e) {
                throw new AssertionError(e);
            }
            return out;
        });
    }

    @Test
    void anEngland1965CareerBuildsOnlyThe1965UkRegionsWithMenOfTheirDecadeAndCountry() {
        SaveGame game = career(1965, MAY_1965, "england", "scotland");
        assertEquals(UK65, ids(CandidatePools.regions(game)));
        assertEquals(UK65, ids(CandidatePools.regions(new SaveGame(), 1965)), "no countries: the England game");
        assertFalse(game.getCandidates().isEmpty());
        Map<String, Integer> born = new HashMap<>();
        int scotsBornNamed = 0;
        int scotsBorn = 0;
        int englishNamed = 0;
        int english = 0;
        for (Candidate c : game.getCandidates()) {
            assertTrue(UK65.contains(c.getRegion()), c.getRegion());
            Person p = c.getPlayer().getPerson();
            String country = p.getCountry().getDataId();
            assertTrue(BORN.contains(country), country);
            int year = p.getBirthDate().getYear();
            assertTrue(year >= 1930 && year <= 1948, p.getName() + " " + p.getLastname() + " born " + year);
            born.merge(country, 1, Integer::sum);
            if ("scotland".equals(country) && "england".equals(p.getCurrentCountry().getDataId())) {
                scotsBorn++;
                scotsBornNamed += lastNames("scotland").contains(p.getLastname()) ? 1 : 0;
            }
            if ("england".equals(country)) {
                english++;
                englishNamed += lastNames("england").contains(p.getLastname()) || lastNames("ireland")
                        .contains(p.getLastname()) || lastNames("scotland").contains(p.getLastname())
                        || lastNames("jamaica").contains(p.getLastname()) || lastNames("italy").contains(p.getLastname())
                        ? 1 : 0;
            }
        }
        assertTrue(born.getOrDefault("england", 0) > game.getCandidates().size() / 2, born.toString());
        assertTrue(born.getOrDefault("scotland", 0) > 0 && born.getOrDefault("republic-of-ireland", 0) > 0,
                born.toString());
        assertEquals(scotsBorn, scotsBornNamed, "a Scots-born man in England has a Scottish name");
        assertEquals(english, englishNamed, "an English-born man has an English name or his family's");
    }

    @Test
    void aClubIsInTheRegionOfTheGamesSeason() {
        SaveGame g65 = new SaveGame();
        g65.setCandidatePoolSeason(1965);
        SaveGame g88 = new SaveGame();
        g88.setCandidatePoolSeason(1888);
        Club preston = club("preston-north-end", "england");
        assertEquals("lancashire-65", CandidatePools.homeRegionOf(g65, preston).dataId());
        assertEquals("lancashire", CandidatePools.homeRegionOf(g88, preston).dataId());
        assertEquals("lancashire-65", CandidatePools.regionOf(g65, preston).dataId());
        assertEquals("lancashire", CandidatePools.regionOf(g88, preston).dataId());
        assertEquals("west-midlands-65", CandidatePools.regionOf(g65, club("aston-villa", "england")).dataId());
        assertEquals("west-scotland-65", CandidatePools.homeRegionOf(g65, club("celtic", "scotland")).dataId());
        // a club of no region: the first 1965 region of its country
        assertEquals("west-scotland-65", CandidatePools.homeRegionOf(g65, club("no-such-side", "scotland")).dataId());
        assertEquals("scotland-west", CandidatePools.homeRegionOf(g88, club("no-such-side", "scotland")).dataId());
    }

    @Test
    void every1965LeagueClubOfTheGameIsInExactlyOne1965Region() {
        SaveGame g65 = new SaveGame();
        g65.setCandidatePoolSeason(1965);
        int n = 0;
        for (String id : List.of("newton-heath", "royal-arsenal", "liverpool", "celtic", "rangers", "aberdeen",
                "cardiff-city", "wrexham", "norwich-city", "plymouth-argyle", "workington", "stranraer-fc")) {
            PoolRegion r = CandidatePools.regionOf(g65, club(id, "england"));
            assertNotNull(r, id);
            assertTrue(UK65.contains(r.dataId()), id + " -> " + r.dataId());
            n++;
        }
        assertEquals(12, n);
    }

    @Test
    void theAdvertPapersAreThe1960sPapers() {
        List<String> papers1965 = new ArrayList<>();
        for (Newspaper p : DatabaseLoader.getInstance().getRecruitmentData().newspapersIn(1965)) {
            assertTrue(UK65.contains(p.region()), p.dataId() + " -> " + p.region());
            papers1965.add(p.dataId());
        }
        assertTrue(papers1965.contains("manchester-evening-news") && papers1965.contains("daily-record"),
                papers1965.toString());
        List<String> papers1888 = new ArrayList<>();
        for (Newspaper p : DatabaseLoader.getInstance().getRecruitmentData().newspapersIn(1888)) {
            papers1888.add(p.dataId());
        }
        assertTrue(papers1888.contains("athletic-news"), papers1888.toString());
        assertFalse(papers1888.contains("daily-record"), "founded 1895");
        assertFalse(papers1888.contains("manchester-evening-news"), "an 1888 game advertises in the 1888 papers");
    }
}
