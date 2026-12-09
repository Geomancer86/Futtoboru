package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.foreign.AiSquads;
import com.rndmodgames.futtoboru.engine.foreign.DetailMaterialiser;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * RG-6 (D75, REGENS.md §4.1, §8 P2): regens through the squad-fill doors outside the pools: {@code ContractManager}'s
 * local men (the rollover, a founding or joining club, a club keeping its eleven; every club alike, the player's too)
 * and {@code AiSquads}' generated men (and their live records when the club is raised). The cooldown and the "still
 * playing" rule hold across the doors; a man who is not a regen is drawn exactly as before; the same seed gives the same
 * regens; a squad's regen survives save and load.
 */
class RegensFillTests extends BaseTest {

    private static final int SEASON = 1889;
    private static final LocalDate DAY = LocalDate.of(1889, 5, 1);
    private static final Position[] POSITIONS = Position.values();

    private static RegenProfile profile(int i, String country) {
        RegenProfile r = new RegenProfile();
        r.setId("A:old-man-" + i);
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Template Man" + i);
        r.setCountry(country);
        r.setEra(1888);
        r.setPosition(POSITIONS[i % POSITIONS.length].name());
        TreeMap<String, Double> shape = new TreeMap<>();
        for (String a : RegenProfiles.SHAPE_ATTRIBUTES) {
            shape.put(a, 0.0);
        }
        shape.put("speed", 6.0);
        r.setShape(shape);
        r.setPeakR(0.8);
        r.setFame(50);
        r.setPersonDataId("old-man-" + i);
        return r;
    }

    private static List<RegenProfile> pool(int n, String country) {
        List<RegenProfile> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(profile(i, country));
        }
        return out;
    }

    private static SaveGame game(List<RegenProfile> pool) {
        SaveGame g = new SaveGame();
        g.setGameDate(DAY.atStartOfDay());
        g.setContractsSeason(SEASON);
        g.setRegenProfiles(pool);
        return g;
    }

    private static Club club(SaveGame g, String dataId) {
        Club c = new Club();
        c.setId(g.getIdAllocator().nextId());
        c.setDataId(dataId);
        c.setName(dataId);
        c.setClubBalance(new BigDecimal("50"));
        g.getAllClubs().add(c);
        return c;
    }

    /** a founding club's men (FOUND-DIV3: no free agents, so all local men), for {@code clubs} clubs */
    private static List<Player> fillClubs(SaveGame g, int clubs, long seed) {
        List<Player> out = new ArrayList<>();
        for (int i = 0; i < clubs; i++) {
            Club c = club(g, "fill-test-" + i);
            ContractManager.fillFoundingClub(g, c, SEASON, DAY, RandomSource.seeded(seed));
            out.addAll(c.getPlayers());
        }
        return out;
    }

    private static int age(Player p) {
        return (int) ChronoUnit.YEARS.between(p.getPerson().getBirthDate().toLocalDate(), DAY);
    }

    private static String sig(Player p) {
        return p.getPerson().getName() + " " + p.getPerson().getLastname() + " " + p.getPerson().getBirthDate() + " "
                + p.getSpeed() + " " + p.getHeading() + " " + p.getStamina() + " " + p.getShotStopping() + " "
                + p.getPerson().getRegenOf();
    }

    // ---------------------------------------------------------------------------------- ContractManager's local men

    @Test
    void localMenOfAFillAreSometimesRegensAndKeepTheRules() {
        SaveGame g = game(pool(120, "england"));
        List<Player> men = fillClubs(g, 6, 11L);
        Set<String> templates = new HashSet<>();
        int regens = 0;
        for (Player p : men) {
            String of = p.getPerson().getRegenOf();
            if (of == null) {
                continue;
            }
            regens++;
            assertTrue(templates.add(of), "a template makes one regen in ten seasons, across every club: " + of);
            RegenProfile t = Regens.profile(g, of);
            assertEquals(Integer.valueOf(SEASON), t.getLastRegenSeason(), "the cooldown is stamped");
            assertTrue(age(p) >= 18 && age(p) <= Regens.OLDEST, "a regen local man is 18-19: " + age(p));
            assertEquals(t.getPosition(), p.getPosition().name(), "the template's position");
            assertEquals("england", p.getPerson().getCountry().getDataId());
            assertNotNull(p.getCeiling());
            assertFalse(Regens.sameName(p.getPerson().getName(), p.getPerson().getLastname(), t));
        }
        assertTrue(regens >= 3, "some of " + men.size() + " local men are regens: " + regens);
        assertTrue(regens < men.size(), "not all");
    }

    @Test
    void aTemplateOnCooldownFromThePoolsMakesNoLocalRegen() {
        List<RegenProfile> pool = pool(1, "england");
        pool.get(0).setLastRegenSeason(SEASON - 3); // taken by a pools regen (RG-5) three seasons ago
        SaveGame g = game(pool);
        for (Player p : fillClubs(g, 6, 11L)) {
            assertNull(p.getPerson().getRegenOf(), "cooldown holds across the doors");
        }
        pool.get(0).setLastRegenSeason(SEASON - Regens.COOLDOWN_SEASONS); // ten seasons on: free again
        SaveGame g2 = game(pool);
        int regens = 0;
        for (Player p : fillClubs(g2, 6, 11L)) {
            regens += p.getPerson().getRegenOf() != null ? 1 : 0;
        }
        assertEquals(1, regens, "one regen of the single template, then its cooldown stops the next door");
    }

    @Test
    void aTemplateWhoseOriginalStillPlaysMakesNoLocalRegen() {
        SaveGame g = game(pool(1, "england"));
        Player original = new Player();
        original.setId(g.getIdAllocator().nextId());
        Person person = new Person();
        person.setId(original.getId());
        person.setDataId("old-man-0");
        original.setPerson(person);
        g.getAllPlayers().add(original); // still on the books
        for (Player p : fillClubs(g, 6, 11L)) {
            assertNull(p.getPerson().getRegenOf());
        }
    }

    @Test
    void aLocalManWhoIsNotARegenIsDrawnAsBefore() {
        // one club per game, so the club's id (which names each local man's stream) is the same in both worlds; the
        // club stops at its band's minimum or a fieldable 2-3-5, so compare man by man in signing order
        int compared = 0;
        int regens = 0;
        for (long seed = 1; seed <= 6; seed++) {
            List<Player> plain = fillClubs(game(new ArrayList<>()), 1, seed);
            List<Player> with = fillClubs(game(pool(120, "england")), 1, seed);
            for (int i = 0; i < Math.min(plain.size(), with.size()); i++) {
                if (with.get(i).getPerson().getRegenOf() == null) {
                    assertEquals(sig(plain.get(i)), sig(with.get(i)), "the same man where he is no regen");
                    compared++;
                } else {
                    regens++;
                }
            }
        }
        assertTrue(compared > 10 && regens > 0, "compared " + compared + ", regens " + regens);
    }

    @Test
    void theSameSeedGivesTheSameLocalRegensTwice() {
        List<String> a = new ArrayList<>();
        List<String> b = new ArrayList<>();
        for (Player p : fillClubs(game(pool(120, "england")), 4, 21L)) {
            a.add(sig(p));
        }
        for (Player p : fillClubs(game(pool(120, "england")), 4, 21L)) {
            b.add(sig(p));
        }
        assertEquals(a, b);
    }

    @Test
    void theClubKeepingItsElevenTakesRegensByTheSameDoor() {
        // FIX-SCOTREG's keepEleven reaches the same local man as the rollover and the founding fill (every club
        // alike, the player's too): a club with one engaged man fills to eleven, some of them regens
        int regens = 0;
        for (long seed = 1; seed <= 6; seed++) {
            SaveGame g = game(pool(120, "england"));
            Club c = club(g, "keep-test");
            ContractManager.fillFoundingClub(g, c, SEASON, DAY, RandomSource.seeded(seed));
            while (c.getPlayers().size() > 1) { // men gone mid-season
                Player gone = c.getPlayers().remove(c.getPlayers().size() - 1);
                c.getPlayerContracts().remove(c.getContractForPlayer(gone.getId()));
            }
            for (Player p : ContractManager.keepEleven(g, c, LocalDate.of(1889, 10, 1), RandomSource.seeded(seed))) {
                regens += p.getPerson().getRegenOf() != null ? 1 : 0;
            }
        }
        assertTrue(regens > 0, "regens among the men keeping the eleven: " + regens);
    }

    // ---------------------------------------------------------------------------------------------- AiSquads

    private static AiSquad squad(Regens.Door door, long seed, String club) {
        return AiSquads.generate(RandomSource.seeded(seed), "test-league", "1965-66", club, List.of(),
                new AiSquads.Names(List.of("John", "Bill", "Tom", "Harry"), List.of("Smith", "Brown", "Jones", "Hall")),
                door, "scotland");
    }

    private static List<RegenProfile> pool1965(int n) {
        List<RegenProfile> out = pool(n, "scotland");
        for (RegenProfile r : out) {
            r.setEra(1950);
        }
        return out;
    }

    @Test
    void anAiSquadsYoungMenAreSometimesRegensAndTheRestAsBefore() {
        int regens = 0;
        int sameSlot = 0;
        List<RegenProfile> pool = pool1965(200);
        for (long seed = 1; seed <= 20; seed++) {
            AiSquad plain = squad(null, seed, "club-" + seed);
            AiSquad with = squad(new Regens.Door(pool, new HashSet<>(), WorldMode.DEFAULT), seed, "club-" + seed);
            assertEquals(plain.getMen().size(), with.getMen().size());
            for (int i = 0; i < with.getMen().size(); i++) {
                AiSquadMan m = with.getMen().get(i);
                AiSquadMan p = plain.getMen().get(i);
                assertEquals(p.getPosition(), m.getPosition(), "the slot stands");
                assertEquals(p.getR(), m.getR(), 0.0, "his rating is drawn as before");
                if (m.getRegenOf() == null) {
                    assertEquals(p.toString(), m.toString(), "a man who is no regen is the same man");
                    assertNull(m.getCeiling());
                    continue;
                }
                regens++;
                RegenProfile t = Regens.profile(gameOf(pool), m.getRegenOf());
                assertEquals(Integer.valueOf(1965), t.getLastRegenSeason());
                int age = 1965 - Integer.parseInt(m.getBorn().substring(0, 4));
                assertTrue(age >= AiSquads.AGE_MIN && age <= Regens.OLDEST, "18-19: " + age);
                assertTrue(m.getCeiling() >= m.getR(), "ceiling never under his rating");
                sameSlot += t.getPosition().equals(m.getPosition().name()) ? 1 : 0;
            }
        }
        assertTrue(regens >= 5, "regens in 20 squads: " + regens);
        // unweighted, a template of the slot's position would be about one in POSITIONS.length
        assertTrue(sameSlot * POSITIONS.length > 1.5 * regens,
                "a template of the slot's position likelier: " + sameSlot + "/" + regens);
    }

    private static SaveGame gameOf(List<RegenProfile> pool) {
        SaveGame g = new SaveGame();
        g.setRegenProfiles(pool);
        return g;
    }

    @Test
    void anAiSquadsRegensAreTheSameTwiceAndKeepTheCooldown() {
        List<String> a = new ArrayList<>();
        List<String> b = new ArrayList<>();
        for (int run = 0; run < 2; run++) {
            List<RegenProfile> pool = pool1965(30);
            Regens.Door door = new Regens.Door(pool, new HashSet<>(), WorldMode.DEFAULT);
            Set<String> used = new HashSet<>();
            for (long seed = 1; seed <= 10; seed++) {
                for (AiSquadMan m : squad(door, seed, "club-" + seed).getMen()) {
                    (run == 0 ? a : b).add(m + " " + m.getRegenOf() + " " + m.getCeiling());
                    if (m.getRegenOf() != null) {
                        assertTrue(used.add(m.getRegenOf()), "one regen per template, across squads");
                    }
                }
            }
        }
        assertEquals(a, b);
    }

    @Test
    void aRaisedRegenKeepsHisLabelCeilingAndSlotAndTakesTheShape() {
        List<RegenProfile> pool = pool1965(1);
        SaveGame g = gameOf(pool);
        AiSquadMan m = new AiSquadMan(null, "John", "Smith", "1947-03-02", Position.GOALKEEPER, 0.4, true);
        m.setRegenOf(pool.get(0).getId());
        m.setCeiling(0.95);
        Person person = new Person();
        Player player = new Player();
        player.setPerson(person);
        player.setPosition(Position.GOALKEEPER);
        player.setSpeed(8f);
        player.setCeiling(0.5);
        DetailMaterialiser.raiseRegen(g, m, person, player, RandomSource.seeded(3L));
        assertEquals(pool.get(0).getId(), person.getRegenOf());
        assertEquals(Position.GOALKEEPER, player.getPosition(), "the squad's slot, not the template's");
        assertEquals(0.95, player.getCeiling(), 1e-9);

        AiSquadMan plain = new AiSquadMan(null, "Bill", "Brown", "1940-03-02", Position.GOALKEEPER, 0.4, true);
        Player other = new Player();
        other.setSpeed(8f);
        other.setCeiling(0.5);
        DetailMaterialiser.raiseRegen(g, plain, new Person(), other, RandomSource.seeded(3L));
        assertEquals(8f, other.getSpeed(), 0f, "not a regen: unchanged");
        assertEquals(0.5, other.getCeiling(), 1e-9);
    }

    @Test
    void anAiSquadsRegenSurvivesSaveAndLoad() {
        SaveGame g = game(pool1965(1));
        AiSquad s = new AiSquad("club-x", "test-league", "1965-66");
        AiSquadMan m = new AiSquadMan(null, "John", "Smith", "1947-03-02", Position.GOALKEEPER, 0.4, true);
        m.setRegenOf("A:old-man-0");
        m.setCeiling(0.71);
        s.getMen().add(m);
        s.getMen().add(new AiSquadMan(null, "Bill", "Brown", "1940-03-02", Position.FULL_BACK, 0.5, true));
        g.getAiSquads().add(s);
        LoadResult back = SaveCodec.decode(SaveCodec.encode(g, "rg6", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), back.toString());
        List<AiSquadMan> men = back.getGame().getAiSquads().get(0).getMen();
        assertEquals("A:old-man-0", men.get(0).getRegenOf());
        assertEquals(0.71, men.get(0).getCeiling(), 1e-9);
        assertNull(men.get(1).getRegenOf());
        assertNull(men.get(1).getCeiling());
    }
}
