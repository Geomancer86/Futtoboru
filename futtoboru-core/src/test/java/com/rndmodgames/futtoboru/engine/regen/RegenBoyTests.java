package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-14 (REGENS.md §12, P5 youth): the {@code Boy} record, the optional {@code boys} list of the save, and
 * {@code Regens.Door#boy}: a boy of 14-16 made by the same template rules as a regen, his body scaled to his age, every
 * draw on the {@code "regen"} fork.
 */
class RegenBoyTests extends BaseTest {

    private static final LocalDateTime NOW = LocalDateTime.of(1892, 5, 1, 0, 0);
    private static final int SEASON = 1892;

    private static RegenProfile template(String id, String dataId) {
        RegenProfile r = new RegenProfile();
        r.setId(id);
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Template " + id);
        r.setCountry("england");
        r.setBirthArea("lancashire");
        r.setEra(1890);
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
        pool.add(template("A:old-1", "old-1"));
        pool.add(template("A:old-2", "old-2"));
        g.setRegenProfiles(pool);
        return g;
    }

    private static Regens.Door door(SaveGame g) {
        return new Regens.Door(g.getRegenProfiles(), new HashSet<>(), WorldMode.DEFAULT);
    }

    private static Boy boy(SaveGame g, long seed, int n) {
        // the cooldown rule applies to boys as to every regen (a template rests 10 seasons): lift it between draws
        for (RegenProfile r : g.getRegenProfiles()) {
            r.setLastRegenSeason(null);
        }
        Boy b = door(g).boy(g, "england", "lancashire", SEASON, NOW, RandomSource.seeded(seed).fork("boy:" + n));
        assertNotNull(b);
        return b;
    }

    private static int ageOn(Person p) {
        return (int) ChronoUnit.YEARS.between(p.getBirthDate(), NOW);
    }

    @Test
    void theDoorMakesA14To16BoyFollowingTheTemplate() {
        SaveGame g = game();
        Set<Integer> ages = new HashSet<>();
        for (int n = 0; n < 40; n++) {
            Boy b = boy(g, 7L, n);
            Player p = b.getPlayer();
            assertTrue(b.getAge() >= Regens.BOY_YOUNGEST && b.getAge() <= Regens.BOY_OLDEST, "age " + b.getAge());
            assertEquals(b.getAge(), ageOn(p.getPerson()), "the birth date matches the age");
            ages.add(b.getAge());
            assertNotNull(p.getPerson().getRegenOf(), "a regen of a template");
            assertTrue(p.getPerson().getRegenOf().startsWith("A:old-"));
            assertEquals(Position.RIGHT_WING, p.getPosition(), "the template's position");
            assertEquals(p.getId(), p.getPerson().getId(), "one id for the man");
            assertEquals(p.getId(), b.getId());
            assertEquals(1892, b.getYearNoted());
            assertEquals("england", b.getHomeCountry());
            assertEquals(Boy.NONE, b.getStatus());
            assertTrue(b.getFollowedBy().isEmpty());
            assertNotNull(p.getCeiling());
            assertFalse(Regens.sameName(p.getPerson().getName(), p.getPerson().getLastname(),
                    Regens.profile(g, p.getPerson().getRegenOf())), "never the template's name");
        }
        assertEquals(Set.of(14, 15, 16), ages, "the whole range is drawn");
        SaveGame empty = new SaveGame();
        empty.setRegenProfiles(new ArrayList<>());
        assertNull(door(empty).boy(empty, "england", "lancashire", SEASON, NOW, RandomSource.seeded(1L)),
                "no template, no boy");
    }

    @Test
    void aBoysAttributesAreScaledToHisAgeAndTheOlderBoyIsStronger() {
        double[] sum = new double[17];
        int[] count = new int[17];
        SaveGame g = game();
        for (int n = 0; n < 120; n++) {
            Boy b = boy(g, 11L, n);
            Player p = b.getPlayer();
            double mean = 0;
            int k = 0;
            for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
                Float v = RegenProfiles.attribute(p, a);
                if (v != null) {
                    mean += v;
                    k++;
                    assertTrue(v >= 3 && v <= 23, a + " " + v);
                }
            }
            sum[b.getAge()] += mean / k;
            count[b.getAge()]++;
        }
        double m14 = sum[14] / count[14];
        double m15 = sum[15] / count[15];
        double m16 = sum[16] / count[16];
        assertTrue(m14 < m15 && m15 < m16, "boys grow: " + m14 + " " + m15 + " " + m16);
        Player man = boy(g, 3L, 0).getPlayer();
        float before = RegenProfiles.attribute(man, "speed");
        Regens.scaleToAge(man, 14);
        assertTrue(RegenProfiles.attribute(man, "speed") <= before);
    }

    @Test
    void theSameSeedGivesTheSameBoysAndTheDrawsStayOnTheirOwnFork() {
        SaveGame a = game();
        SaveGame b = game();
        for (int n = 0; n < 10; n++) {
            Boy x = boy(a, 99L, n);
            Boy y = boy(b, 99L, n);
            assertEquals(x.getAge(), y.getAge());
            assertEquals(x.getPlayer().getPerson().getName(), y.getPlayer().getPerson().getName());
            assertEquals(x.getPlayer().getPerson().getLastname(), y.getPlayer().getPerson().getLastname());
            assertEquals(x.getPlayer().getPerson().getRegenOf(), y.getPlayer().getPerson().getRegenOf());
            assertEquals(RegenProfiles.shape(x.getPlayer()), RegenProfiles.shape(y.getPlayer()));
            assertEquals(x.getPlayer().getCeiling(), y.getPlayer().getCeiling());
        }
        Set<String> distinct = new HashSet<>();
        for (long seed = 100; seed < 106; seed++) {
            Boy s = boy(a, seed, 0);
            distinct.add(s.getPlayer().getPerson().getName() + s.getPlayer().getPerson().getLastname()
                    + RegenProfiles.shape(s.getPlayer()));
        }
        assertTrue(distinct.size() > 1, "another seed, another boy");
        // making a boy leaves the man's own stream where it was: what is drawn next is unchanged
        RandomSource touched = RandomSource.seeded(5L);
        RandomSource clean = RandomSource.seeded(5L);
        SaveGame g = game();
        assertNotNull(door(g).boy(g, "england", "lancashire", SEASON, NOW, touched));
        assertEquals(clean.nextInt(1_000_000), touched.nextInt(1_000_000), "only the regen fork was drawn");
        assertEquals(clean.fork("x").nextInt(1_000_000), touched.fork("x").nextInt(1_000_000));
    }

    @Test
    void aManNotDrawnAsABoyComesOutAsBefore() {
        // the regen roll of a man (RG-5/6) is untouched by the boy code: same seed, same roll
        SaveGame g = game();
        Regens.Pick p1 = door(g).roll("england", "lancashire", SEASON, 17, 19, RandomSource.seeded(8L));
        boy(g, 8L, 0);
        Regens.Pick p2 = door(g).roll("england", "lancashire", SEASON, 17, 19, RandomSource.seeded(8L));
        assertEquals(p1 == null, p2 == null);
        if (p1 != null) {
            assertEquals(p1.age(), p2.age());
            assertEquals(p1.template().getId(), p2.template().getId());
            assertTrue(p2.age() >= Regens.YOUNGEST && p2.age() <= Regens.OLDEST);
        }
        assertNull(door(g).roll("england", "lancashire", SEASON, 14, 16, RandomSource.seeded(8L)),
                "a door of boys' ages is not the regen door: 17-19 only");
    }

    @Test
    void boysSurviveSaveAndLoadAndTheTextIsStable() {
        SaveGame g = game();
        for (int n = 0; n < 3; n++) {
            Boy b = boy(g, 21L, n);
            b.setStatus(n == 0 ? Boy.NOTED : Boy.NONE);
            b.getFollowedBy().add(40L + n);
            g.getBoys().add(b);
        }
        String text = SaveCodec.encode(g, "RG-14", NOW);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(3, back.getBoys().size());
        for (int n = 0; n < 3; n++) {
            Boy x = g.getBoys().get(n);
            Boy y = back.getBoys().get(n);
            assertEquals(x.getId(), y.getId());
            assertEquals(x.getAge(), y.getAge());
            assertEquals(x.getYearNoted(), y.getYearNoted());
            assertEquals(x.getHomeCountry(), y.getHomeCountry());
            assertEquals(x.getHomeArea(), y.getHomeArea());
            assertEquals(x.getStatus(), y.getStatus());
            assertEquals(x.getFollowedBy(), y.getFollowedBy());
            assertEquals(x.getPlayer().getPerson().getRegenOf(), y.getPlayer().getPerson().getRegenOf());
            assertEquals(x.getPlayer().getPerson().getBirthDate(), y.getPlayer().getPerson().getBirthDate());
            assertEquals(RegenProfiles.shape(x.getPlayer()), RegenProfiles.shape(y.getPlayer()));
            assertEquals(x.getPlayer().getCeiling(), y.getPlayer().getCeiling());
        }
        assertEquals(text, SaveCodec.encode(back, "RG-14", NOW), "save, load, save: the same text");
    }

    @Test
    void anOldSaveLoadsWithNoBoys() throws IOException {
        String text;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("saves/v1_1888-89_new_game.json")) {
            assertNotNull(in);
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertFalse(text.contains("boys"), "a save made before RG-14");
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertNotNull(loaded.getGame().getBoys());
        assertTrue(loaded.getGame().getBoys().isEmpty());
    }
}
