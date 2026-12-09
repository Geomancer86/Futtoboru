package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePoolsAccess;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * RG-5 (D75, REGENS.md §4, §7, §11): regens in the candidate pools. A regen's shape follows its template; the template
 * pick keeps the cooldown, the "still playing" rule, the country, the era window (and its §11 widening) and leans to
 * the same area; the regen never carries the template's name; the same seed gives the same regens; a man who is not a
 * regen is drawn exactly as before; the pools are one path for every club.
 */
class RegensTests extends BaseTest {

    private static final LocalDateTime START = LocalDateTime.of(1889, 5, 1, 0, 0);
    private static final int SEASON = 1889;

    /** a strong, uneven shape: speed and trick shots high, heading and goalkeeping low */
    private static TreeMap<String, Double> strongShape() {
        TreeMap<String, Double> s = new TreeMap<>();
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int i = 0; i < attrs.length; i++) {
            s.put(attrs[i], (double) ((i * 7) % 11 - 5)); // -5..+5, spread over the attributes
        }
        s.put("speed", 6.0);
        s.put("trickShots", 6.0);
        s.put("heading", -6.0);
        s.put("shotStopping", -6.0);
        return s;
    }

    private static RegenProfile profile(String id, String country, String area, int era, String dataId) {
        RegenProfile r = new RegenProfile();
        r.setId(id);
        r.setSource(id.startsWith("B:") ? RegenProfile.CAREER : RegenProfile.RECORD);
        r.setLabel("Template " + id);
        r.setCountry(country);
        r.setBirthArea(area);
        r.setEra(era);
        r.setPosition(Position.RIGHT_WING.name());
        r.setShape(strongShape());
        r.setPeakR(0.8);
        r.setPeakAge(26);
        r.setTemperament(80.0);
        r.setConstitution(20.0);
        r.setFame(50);
        r.setPersonDataId(dataId);
        return r;
    }

    private static Regens.Door door(List<RegenProfile> pool, WorldMode mode, String... playing) {
        return new Regens.Door(pool, new HashSet<>(Set.of(playing)), mode);
    }

    /** a game with one template of England, Lancashire, retired in 1888 */
    private static SaveGame gameWithTemplate() {
        SaveGame g = new SaveGame();
        List<RegenProfile> pool = new ArrayList<>();
        pool.add(profile("A:old-man-1860", "england", "lancashire", 1888, "old-man-1860"));
        g.setRegenProfiles(pool);
        return g;
    }

    /** generated men of the Lancashire region, each on its own fork, with the game's regen door */
    private static List<Candidate> men(SaveGame g, long seed, int count, boolean withDoor) {
        List<Candidate> out = new ArrayList<>();
        RandomSource root = RandomSource.seeded(seed);
        for (int n = 0; n < count; n++) {
            // a fresh door per man: the cooldown would otherwise stop the single template after its first regen
            Regens.Door door = withDoor ? Regens.Door.of(g) : null;
            if (door != null) {
                for (RegenProfile r : g.getRegenProfiles()) {
                    r.setLastRegenSeason(null);
                }
            }
            out.add(CandidatePoolsAccess.generated(g, "lancashire", SEASON, START,
                    root.fork("recruit:cand:" + SEASON + ":lancashire:" + n), door));
        }
        return out;
    }

    // ----------------------------------------------------------------------------------------------- the body

    @Test
    void aRegensShapeFollowsHisTemplate() {
        SaveGame g = gameWithTemplate();
        RegenProfile t = g.getRegenProfiles().get(0);
        List<Candidate> regens = new ArrayList<>();
        for (Candidate c : men(g, 5L, 300, true)) {
            if (c.getPlayer().getPerson().getRegenOf() != null) {
                regens.add(c);
            }
        }
        assertTrue(regens.size() >= 30, "about a third of the young men: " + regens.size());
        // his shape, averaged over the regens, against the template's (tolerance: correlation over 0.8, and each
        // marked attribute on the template's side of his mean by at least a third of the template's step)
        List<String> attrs = new ArrayList<>();
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
            if (!Regens.DERIVED.contains(a)) {
                attrs.add(a);
            }
        }
        double[] avg = new double[attrs.size()];
        for (Candidate c : regens) {
            Player p = c.getPlayer();
            assertEquals(t.getId(), p.getPerson().getRegenOf());
            TreeMap<String, Double> shape = RegenProfiles.shape(p);
            for (int i = 0; i < attrs.size(); i++) {
                avg[i] += shape.get(attrs.get(i)) / regens.size();
            }
            int age = (int) java.time.temporal.ChronoUnit.YEARS.between(p.getPerson().getBirthDate(), START);
            assertTrue(age >= Regens.YOUNGEST && age <= Regens.OLDEST, "a regen is 17-19 at the door: " + age);
            assertEquals(t.getPosition(), p.getPosition().name(), "the template's position");
            assertEquals("england", p.getPerson().getCountry().getDataId());
        }
        double[] tpl = new double[attrs.size()];
        for (int i = 0; i < attrs.size(); i++) {
            tpl[i] = t.getShape().get(attrs.get(i));
        }
        assertTrue(correlation(avg, tpl) > 0.8, "correlation " + correlation(avg, tpl));
        for (String a : List.of("speed", "trickShots", "heading", "shotStopping")) {
            int i = attrs.indexOf(a);
            assertTrue(Math.signum(avg[i]) == Math.signum(tpl[i]) && Math.abs(avg[i]) >= Math.abs(tpl[i]) / 3,
                    a + " " + avg[i] + " vs " + tpl[i]);
        }
    }

    @Test
    void aRegensCeilingAndTraitsLeanToHisTemplate() {
        SaveGame g = gameWithTemplate();
        double ceilings = 0;
        double temper = 0;
        int n = 0;
        for (Candidate c : men(g, 9L, 300, true)) {
            Player p = c.getPlayer();
            if (p.getPerson().getRegenOf() == null) {
                continue;
            }
            assertNotNull(p.getCeiling());
            assertTrue(p.getCeiling() <= 1.0 && p.getCeiling() >= com.rndmodgames.futtoboru.engine.season.Ceiling
                    .currentR(p) - 1e-9);
            ceilings += p.getCeiling();
            temper += p.getTemperament();
            n++;
        }
        assertTrue(n > 20);
        // mean + k (peakR - mean) = 0.5 + 0.5 * 0.3 = 0.65, give or take the era spread
        assertEquals(0.65, ceilings / n, 0.06, "ceiling pulled from peak 0.8 toward the era mean");
        assertTrue(temper / n > 55, "temperament leans toward the template's 80: " + temper / n);
    }

    // ----------------------------------------------------------------------------------------------- the pick

    @Test
    void cooldownOnePerTenSeasonsAndCareerProfileFirst() {
        List<RegenProfile> pool = new ArrayList<>();
        RegenProfile a = profile("A:holt-1865", "england", "lancashire", 1888, "holt-1865");
        RegenProfile b = profile("B:holt-1865", "england", "lancashire", 1888, "holt-1865");
        b.setRetiredSeason(1890);
        pool.add(a);
        pool.add(b);
        Regens.Door door = door(pool, WorldMode.HISTORICAL);
        assertEquals(List.of(b), door.eligible("england", 1891), "a man with a career profile is drawn through it");
        Regens.label(new Person(), b, 1891);
        assertTrue(door.eligible("england", 1891).isEmpty());
        assertTrue(door.eligible("england", 1900).isEmpty(), "nine seasons on");
        assertEquals(List.of(b), door.eligible("england", 1901), "ten seasons on");
        // the cooldown is the man's, not the profile's: a regen of his A profile blocks the B one too
        b.setLastRegenSeason(null);
        a.setLastRegenSeason(1895);
        assertTrue(door.eligible("england", 1900).isEmpty());
    }

    @Test
    void neverWhileTheOriginalStillPlays() {
        List<RegenProfile> pool = new ArrayList<>();
        pool.add(profile("A:holt-1865", "england", "lancashire", 1888, "holt-1865"));
        assertTrue(door(pool, WorldMode.HISTORICAL, "d:holt-1865").eligible("england", 1895).isEmpty());

        SaveGame g = new SaveGame();
        g.setRegenProfiles(pool);
        Player holt = new Player();
        Person person = new Person();
        person.setDataId("holt-1865");
        holt.setPerson(person);
        g.getFreeAgents().add(holt);
        assertTrue(Regens.Door.of(g).eligible("england", 1895).isEmpty(), "a free agent still plays");
        person.setRetiredSeason(1894);
        assertEquals(1, Regens.Door.of(g).eligible("england", 1895).size(), "retired: his profile is free");
        assertNull(Regens.Door.of(new SaveGame()), "no pool, no regens");
    }

    @Test
    void sameCountryAndTheHistoricalEraWindow() {
        List<RegenProfile> pool = new ArrayList<>();
        for (int i = 0; i < Regens.THIN_WINDOW; i++) {
            pool.add(profile("A:m" + i, "england", "lancashire", 1950, "m" + i));
        }
        RegenProfile old = profile("A:old", "england", "lancashire", 1910, "old"); // 55 seasons back
        RegenProfile scot = profile("A:scot", "scotland", "glasgow", 1960, "scot");
        RegenProfile later = profile("A:later", "england", "lancashire", 1970, "later");
        pool.add(old);
        pool.add(scot);
        pool.add(later);
        List<RegenProfile> hist = door(pool, WorldMode.HISTORICAL).eligible("england", 1965);
        assertEquals(Regens.THIN_WINDOW, hist.size());
        assertFalse(hist.contains(old), "Historical: at most 40 seasons back");
        assertFalse(hist.contains(scot), "never cross-country outside Sandbox");
        assertFalse(hist.contains(later), "never a man of a later season");
        assertTrue(door(pool, WorldMode.LIVING_HISTORY).eligible("england", 1965).contains(old), "Living: wider");
        List<RegenProfile> sandbox = door(pool, WorldMode.SANDBOX).eligible("england", 1965);
        assertTrue(sandbox.contains(old) && sandbox.contains(scot), "Sandbox: cross-era and cross-country");

        // §11: a window thinner than 50 widens to the country's whole record, still the same country
        List<RegenProfile> thin = new ArrayList<>(List.of(old, scot,
                profile("A:arg", "argentina", null, 1893, "arg")));
        List<RegenProfile> widened = door(thin, WorldMode.HISTORICAL).eligible("argentina", 1965);
        assertEquals(1, widened.size());
        assertEquals("A:arg", widened.get(0).getId());
    }

    @Test
    void theSameAreaIsLikelier() {
        List<RegenProfile> pool = new ArrayList<>();
        pool.add(profile("A:here", "england", "lancashire", 1888, "here"));
        pool.add(profile("A:there", "england", "england-other", 1888, "there"));
        Regens.Door door = door(pool, WorldMode.HISTORICAL);
        RandomSource root = RandomSource.seeded(3L);
        int here = 0;
        for (int i = 0; i < 2000; i++) {
            here += "A:here".equals(door.pick("england", "lancashire", 1889, root.fork("p" + i)).getId()) ? 1 : 0;
        }
        assertEquals(0.75, here / 2000.0, 0.04, "weight 3 to 1");
    }

    // ----------------------------------------------------------------------------------------------- the name

    @Test
    void aRegenNeverCarriesHisTemplatesName() {
        assertTrue(Regens.sameName("Jimmy", "Ross", label("Jimmy Ross")));
        assertTrue(Regens.sameName("jimmy ", "ROSS", label("Jimmy Ross")));
        assertFalse(Regens.sameName("Nick", "Ross", label("Jimmy Ross")));

        // the first regen of a seed, then the same seed with the template named as that regen: he is re-named
        SaveGame g = gameWithTemplate();
        int at = -1;
        List<Candidate> first = men(g, 11L, 60, true);
        for (int i = 0; i < first.size() && at < 0; i++) {
            at = first.get(i).getPlayer().getPerson().getRegenOf() != null ? i : -1;
        }
        assertTrue(at >= 0);
        Person was = first.get(at).getPlayer().getPerson();
        g.getRegenProfiles().get(0).setLabel(was.getName() + " " + was.getLastname());
        Person now = men(g, 11L, at + 1, true).get(at).getPlayer().getPerson();
        assertNotNull(now.getRegenOf());
        assertNotEquals(was.getName() + " " + was.getLastname(), now.getName() + " " + now.getLastname());
    }

    private static RegenProfile label(String name) {
        RegenProfile r = new RegenProfile();
        r.setLabel(name);
        return r;
    }

    // ----------------------------------------------------------------------------------------------- one path

    @Test
    void theSameSeedGivesTheSameRegensTwice() {
        List<String> once = describe(men(gameWithTemplate(), 21L, 120, true));
        List<String> twice = describe(men(gameWithTemplate(), 21L, 120, true));
        assertEquals(once, twice);
        assertTrue(once.stream().anyMatch(s -> s.contains("A:old-man-1860")));
    }

    @Test
    void aManWhoIsNotARegenIsDrawnAsBefore() {
        List<Candidate> with = men(gameWithTemplate(), 31L, 120, true);
        List<Candidate> without = men(gameWithTemplate(), 31L, 120, false);
        int plain = 0;
        for (int i = 0; i < with.size(); i++) {
            if (with.get(i).getPlayer().getPerson().getRegenOf() == null) {
                assertEquals(describe(List.of(without.get(i))), describe(List.of(with.get(i))));
                plain++;
            }
        }
        assertTrue(plain > 60);
    }

    /**
     * D31: the pools are the one door every club recruits from (no club argument; the player's club and the AI clubs
     * read the same candidates), so a regen reaches the AI clubs and the player's club alike. The season build makes
     * them through the same path as {@link #men}.
     */
    @Test
    void theSeasonBuildMakesRegensForEveryClub() {
        SaveGame g = gameWithTemplate();
        CandidatePoolsAccess.build(g, SEASON, START, RandomSource.seeded(41L));
        List<Candidate> regens = new ArrayList<>();
        for (Candidate c : g.getCandidates()) {
            if (c.getPlayer().getPerson().getRegenOf() != null) {
                regens.add(c);
            }
        }
        assertEquals(1, regens.size(), "one template, then its ten-season cooldown");
        assertEquals(Integer.valueOf(SEASON), g.getRegenProfiles().get(0).getLastRegenSeason());
        assertFalse(regens.get(0).isReal());
        SaveGame again = gameWithTemplate();
        CandidatePoolsAccess.build(again, SEASON, START, RandomSource.seeded(41L));
        assertEquals(describe(g.getCandidates()), describe(again.getCandidates()), "same seed, same pools");
        assertEquals(WorldMode.HISTORICAL, WorldOptions.worldMode(g));
    }

    private static List<String> describe(List<Candidate> men) {
        List<String> out = new ArrayList<>();
        for (Candidate c : men) {
            Player p = c.getPlayer();
            Person person = p.getPerson();
            out.add(person.getName() + " " + person.getLastname() + " " + person.getBirthDate() + " "
                    + person.getBirthArea() + " " + person.getRegenOf() + " " + p.getPosition() + " "
                    + RegenProfiles.shape(p) + " " + p.getCeiling() + " " + p.getTemperament() + " "
                    + p.getConstitution() + " " + c.getSourceKind());
        }
        return out;
    }

    private static double correlation(double[] x, double[] y) {
        double mx = 0;
        double my = 0;
        for (int i = 0; i < x.length; i++) {
            mx += x[i] / x.length;
            my += y[i] / y.length;
        }
        double sxy = 0;
        double sxx = 0;
        double syy = 0;
        for (int i = 0; i < x.length; i++) {
            sxy += (x[i] - mx) * (y[i] - my);
            sxx += (x[i] - mx) * (x[i] - mx);
            syy += (y[i] - my) * (y[i] - my);
        }
        return sxy / Math.sqrt(sxx * syy);
    }
}
