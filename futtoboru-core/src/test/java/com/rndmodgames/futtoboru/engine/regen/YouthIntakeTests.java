package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-15 (REGENS.md section 12, P5 youth): the yearly intake of boys on 1 May: the date file and its era gate per
 * region, the day gate, the one-third share, the AI clubs' own lists, determinism, ageing and the save.
 */
class YouthIntakeTests extends BaseTest {

    private static final int POOL = 400;
    private static final LocalDateTime MAY_1892 = LocalDateTime.of(1892, 5, 1, 0, 0);

    private static RegenProfile template(String id, String dataId) {
        RegenProfile r = new RegenProfile();
        r.setId(id);
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Template " + id);
        r.setCountry("england");
        r.setBirthArea("lancashire");
        r.setEra(1880);
        r.setPosition(Position.RIGHT_WING.name());
        TreeMap<String, Double> shape = new TreeMap<>();
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int i = 0; i < attrs.length; i++) {
            shape.put(attrs[i], (double) ((i * 7) % 11 - 5));
        }
        shape.put("speed", 6.0);
        r.setShape(shape);
        r.setPeakR(0.8);
        r.setPeakAge(26);
        r.setTemperament(80.0);
        r.setConstitution(20.0);
        r.setFame(50);
        r.setPersonDataId(dataId);
        return r;
    }

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        List<RegenProfile> pool = new ArrayList<>();
        for (int i = 0; i < POOL; i++) {
            pool.add(template("A:old-" + i, "old-" + i));
        }
        g.setRegenProfiles(pool);
        return g;
    }

    private static Regens.Door door(SaveGame g) {
        return new Regens.Door(g.getRegenProfiles(), new HashSet<>(), WorldMode.DEFAULT);
    }

    private static PoolRegion region(String id, int size) {
        return new PoolRegion(id, 1L, id, "england", "england-other", List.of(), List.of(), size, 1, List.of(),
                List.of(), List.of(), new TreeMap<>(), new PoolRegion.Upbringing("x", new TreeMap<>(), 0.0), List.of());
    }

    private static int intake(SaveGame g, LocalDateTime now, long seed, List<PoolRegion> regions, List<Club> clubs,
            boolean sourcedOnly) {
        for (RegenProfile r : g.getRegenProfiles()) {
            r.setLastRegenSeason(null);
        }
        return YouthIntake.intake(g, now, RandomSource.seeded(seed), regions, clubs, door(g), YouthIntake.entries(),
                sourcedOnly);
    }

    @Test
    void theDateFileGatesEachRegionByYear() {
        var e = YouthIntake.entries();
        assertEquals(3, e.size());
        assertTrue(YouthIntake.entryFor(e, "sheffield").sourced());
        assertTrue(YouthIntake.entryFor(e, "london").sourced());
        assertFalse(YouthIntake.entryFor(e, "liverpool").sourced());
        assertFalse(YouthIntake.open(e, "sheffield", 1888, false), "none before Sheffield 1889");
        assertTrue(YouthIntake.open(e, "sheffield", 1889, false));
        assertFalse(YouthIntake.open(e, "london", 1891, false));
        assertTrue(YouthIntake.open(e, "london", 1892, false));
        assertFalse(YouthIntake.open(e, "liverpool", 1903, false), "elsewhere not before 1904");
        assertTrue(YouthIntake.open(e, "liverpool", 1904, false));
        assertFalse(YouthIntake.open(e, "liverpool", 1950, true), "sourced only: no placeholder region");
        assertTrue(YouthIntake.open(e, "sheffield", 1950, true), "sourced only keeps Sheffield");
    }

    @Test
    void onlyTheRegionsWhoseDateHasComeNoteBoys() {
        List<PoolRegion> regions = List.of(region("sheffield", 60), region("london", 60), region("liverpool", 60));
        SaveGame g = game();
        assertEquals(0, intake(g, LocalDateTime.of(1888, 5, 1, 0, 0), 5L, regions, List.of(), false),
                "no boys before the 1889 Sheffield date");
        SaveGame h = game();
        intake(h, LocalDateTime.of(1889, 5, 1, 0, 0), 5L, List.of(region("sheffield", 200)), List.of(), false);
        assertTrue(h.getBoys().size() > 0, "Sheffield notes boys in 1889");
        assertTrue(h.getBoys().stream().allMatch(b -> "england".equals(b.getHomeCountry())));
        SaveGame k = game();
        intake(k, MAY_1892, 5L, List.of(region("liverpool", 200)), List.of(), false);
        assertEquals(0, k.getBoys().size(), "Liverpool waits for 1904");
        SaveGame m = game();
        intake(m, LocalDateTime.of(1904, 5, 1, 0, 0), 5L, List.of(region("liverpool", 200)), List.of(), false);
        assertTrue(m.getBoys().size() > 0);
        SaveGame s = game();
        intake(s, LocalDateTime.of(1904, 5, 1, 0, 0), 5L, List.of(region("liverpool", 200)), List.of(), true);
        assertEquals(0, s.getBoys().size(), "sourced-only mode: no boys where the date is a placeholder");
    }

    @Test
    void theIntakeRunsOnlyOnThe1stOfMay() {
        SaveGame g = game();
        assertFalse(YouthIntake.intakeDay(LocalDate.of(1900, 4, 30)));
        assertFalse(YouthIntake.intakeDay(LocalDate.of(1900, 5, 2)));
        assertFalse(YouthIntake.intakeDay(LocalDate.of(1900, 6, 1)));
        assertTrue(YouthIntake.intakeDay(LocalDate.of(1900, 5, 1)));
        assertEquals(0, YouthIntake.daily(g, LocalDateTime.of(1905, 5, 2, 0, 0), RandomSource.seeded(1L)));
        assertEquals(0, YouthIntake.daily(g, LocalDateTime.of(1905, 4, 30, 0, 0), RandomSource.seeded(1L)));
        assertTrue(g.getBoys().isEmpty());
    }

    @Test
    void aboutAThirdOfTheRegensComeAsBoys() {
        SaveGame g = game();
        int size = 1200;
        int noted = intake(g, LocalDateTime.of(1904, 5, 1, 0, 0), 77L, List.of(region("liverpool", size)), List.of(),
                false);
        double expected = WorldOptions.regenShare(g).share() * YouthIntake.BOY_SHARE;
        double got = noted / (double) size;
        assertEquals(expected, got, 0.03, "boys per slot " + got + " expected " + expected);
        assertEquals(noted, g.getBoys().size());
        assertEquals(1.0 / 3.0, YouthIntake.BOY_SHARE, 1e-9);
    }

    @Test
    void everyAiClubOfAFullOrQuickLeagueHasItsOwnList() {
        PoolRegion any = null;
        for (PoolRegion r : DatabaseLoader.getInstance().getRecruitmentData().getPools().values()) {
            if (!r.clubs().isEmpty()) {
                any = r;
                break;
            }
        }
        assertNotNull(any, "a pool region lists clubs");
        SaveGame g = game();
        List<Club> clubs = new ArrayList<>();
        for (int i = 0; i < Math.min(5, any.clubs().size()); i++) {
            Club c = new Club();
            c.setId(9000L + i);
            c.setDataId(any.clubs().get(i));
            clubs.add(c);
        }
        assertNotNull(CandidatePools.homeRegionOf(clubs.get(0)));
        int noted = intake(g, LocalDateTime.of(1930, 5, 1, 0, 0), 3L, List.of(), clubs, false);
        assertEquals(clubs.size() * YouthIntake.CLUB_BOYS, noted, "one boy for each club that is simulated");
        for (Club c : clubs) {
            List<Boy> list = YouthIntake.listOf(g, c);
            assertEquals(YouthIntake.CLUB_BOYS, list.size(), c.getDataId());
            assertEquals(List.of(c.getId()), list.get(0).getFollowedBy());
        }
        SaveGame early = game();
        assertEquals(0, intake(early, LocalDateTime.of(1888, 5, 1, 0, 0), 3L, List.of(), clubs, false),
                "a club's region still gated: no list yet");
    }

    @Test
    void theSameSeedNotesTheSameBoys() {
        SaveGame a = game();
        SaveGame b = game();
        List<PoolRegion> regions = List.of(region("sheffield", 200));
        intake(a, MAY_1892, 31L, regions, List.of(), false);
        intake(b, MAY_1892, 31L, regions, List.of(), false);
        assertTrue(a.getBoys().size() > 0);
        assertEquals(a.getBoys().size(), b.getBoys().size());
        for (int i = 0; i < a.getBoys().size(); i++) {
            Boy x = a.getBoys().get(i);
            Boy y = b.getBoys().get(i);
            assertEquals(x.getAge(), y.getAge());
            assertEquals(x.getPlayer().getPerson().getName(), y.getPlayer().getPerson().getName());
            assertEquals(x.getPlayer().getPerson().getRegenOf(), y.getPlayer().getPerson().getRegenOf());
        }
        SaveGame c = game();
        intake(c, MAY_1892, 32L, regions, List.of(), false);
        boolean differs = c.getBoys().size() != a.getBoys().size() || !c.getBoys().get(0).getPlayer().getPerson()
                .getName().equals(a.getBoys().get(0).getPlayer().getPerson().getName());
        assertTrue(differs, "another seed, other boys");
    }

    @Test
    void boysAgeEachYearAndComeToThePoolsAt17() {
        SaveGame g = game();
        intake(g, MAY_1892, 4L, List.of(region("sheffield", 300)), List.of(), false);
        List<Boy> first = new ArrayList<>(g.getBoys());
        assertTrue(first.size() > 3);
        int[] ages = first.stream().mapToInt(Boy::getAge).toArray();
        intake(g, LocalDateTime.of(1893, 5, 1, 0, 0), 4L, List.of(region("sheffield", 300)), List.of(), false);
        for (int i = 0; i < first.size(); i++) {
            if (ages[i] + 1 < 17) {
                assertEquals(ages[i] + 1, first.get(i).getAge(), "a year older");
                assertTrue(g.getBoys().contains(first.get(i)));
            } else {
                Boy b = first.get(i);
                assertFalse(g.getBoys().contains(b), "17: off the list (RG-17: he is a candidate now)");
                assertTrue(g.getCandidates().stream().anyMatch(c -> c.getPlayer() == b.getPlayer()));
            }
        }
        for (int year = 1894; year <= 1896; year++) {
            intake(g, LocalDateTime.of(year, 5, 1, 0, 0), 4L, List.of(region("sheffield", 300)), List.of(), false);
        }
        for (Boy b : first) {
            assertFalse(g.getBoys().contains(b), "every first boy is 17 and in the pools");
            assertTrue(g.getCandidates().stream().anyMatch(c -> c.getPlayer() == b.getPlayer()), "as the same man");
        }
    }

    @Test
    void theIntakeBoysSurviveSaveAndLoad() {
        SaveGame g = game();
        intake(g, MAY_1892, 8L, List.of(region("sheffield", 150)), List.of(), false);
        int n = g.getBoys().size();
        assertTrue(n > 0);
        LoadResult loaded = SaveCodec.decode(SaveCodec.encode(g, "RG-15", MAY_1892));
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(n, loaded.getGame().getBoys().size());
        assertEquals(g.getBoys().get(0).getId(), loaded.getGame().getBoys().get(0).getId());
    }

    @Test
    void noDoorMeansNoBoys() {
        SaveGame g = new SaveGame();
        assertEquals(0, YouthIntake.intake(g, MAY_1892, RandomSource.seeded(1L), List.of(region("sheffield", 50)),
                List.of(), null, YouthIntake.entries(), false));
        assertEquals(0, YouthIntake.daily(g, MAY_1892, RandomSource.seeded(1L)), "no profiles, no door");
    }
}
