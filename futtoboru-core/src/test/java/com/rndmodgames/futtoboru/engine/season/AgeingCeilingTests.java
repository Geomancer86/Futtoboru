package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.TrainingDrift;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/** RG-3b (D75): {@link Ageing} grows a young man toward his hidden ceiling, never past it; decline and dice as before. */
class AgeingCeilingTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1889, 5, 1);
    private static final int SEASON = 1888;

    private EngineTestWorld world;

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 2);
        world.game.setSeed(1888L);
    }

    /** a half-back of this age, every aged attribute and every key at {@code value}, ceiling {@code ceiling} */
    private Player man(int age, float value, Double ceiling, long id) {
        Player p = new Player();
        Person person = new Person();
        person.setId(id);
        person.setName("Man");
        person.setLastname("N" + id);
        p.setPerson(person);
        p.setId(id);
        p.setPosition(Position.HALF_BACK);
        person.setBirthDate(LocalDateTime.of(1889 - age, 1, 1, 0, 0));
        new PlayerAttributeGenerator().generatePlayerAttributes(p, person, world.game.getGameDate(),
                RandomSource.seeded(id));
        for (String a : Ageing.ATTRIBUTES) {
            TrainingDrift.set(p, a, value);
        }
        p.setTeamwork(value);
        p.setPositioning(value);
        p.setCeiling(ceiling);
        return p;
    }

    private static double mean(Player p) {
        double sum = 0;
        for (String a : Ageing.ATTRIBUTES) {
            sum += TrainingDrift.get(p, a);
        }
        return sum / Ageing.ATTRIBUTES.length;
    }

    @Test
    void aHighCeilingEighteenYearOldGrowsMoreThanALowCeilingOne() {
        Player high = man(18, 11f, 0.9, 501L);
        Player low = man(18, 11f, 0.25, 501L); // same id: same dice
        Ageing.age(world.game, SEASON, DAY, high);
        Ageing.age(world.game, SEASON, DAY, low);
        assertTrue(mean(high) > mean(low) + 0.5, "high " + mean(high) + " > low " + mean(low));
        assertTrue(mean(low) > 11f, "a little room still grows: " + mean(low));
    }

    @Test
    void scaleFollowsTheGapAndIsBounded() {
        double head = Ceiling.headroom(18);
        assertEquals(1.0, Ageing.ceilingScale(18, head), 1e-9, "gap = headroom: on the curve");
        assertEquals(0.0, Ageing.ceilingScale(18, 0), 1e-9);
        assertEquals(0.0, Ageing.ceilingScale(18, -0.1), 1e-9);
        assertEquals(Ageing.MAX_CEILING_SCALE, Ageing.ceilingScale(25, 0.9), 1e-9);
        assertTrue(Ageing.ceilingScale(18, 0.5 * head) < Ageing.ceilingScale(18, head));
    }

    @Test
    void nobodyPassesHisCeiling() {
        for (int i = 0; i < 60; i++) {
            int age = 16 + i % 14;
            double ceiling = 0.2 + (i % 7) * 0.05;
            Player p = man(age, 10.5f + (i % 5), ceiling, 600L + i);
            double start = Ceiling.currentR(p);
            double cap = Math.max(ceiling, start);
            for (int year = 0; year < 12 && age + year < 30; year++) {
                Ageing.age(world.game, SEASON + year, DAY.plusYears(year), p);
                assertTrue(Ceiling.currentR(p) <= cap + 1e-9,
                        "man " + i + " year " + year + ": " + Ceiling.currentR(p) + " > " + cap);
            }
        }
    }

    @Test
    void aManAtHisCeilingStopsRising() {
        Player p = man(19, 13f, null, 700L);
        p.setCeiling(Ceiling.currentR(p));
        double before = Ceiling.currentR(p);
        Ageing.age(world.game, SEASON, DAY, p);
        assertTrue(Ceiling.currentR(p) <= before + 1e-9);
        assertEquals(13.0, mean(p), 0.25, "only the noise moves him");
    }

    @Test
    void declineIsUnchanged() {
        Player withCeiling = man(34, 14f, 0.3, 800L);
        Player without = man(34, 14f, null, 800L);
        boolean a = Ageing.age(world.game, SEASON, DAY, withCeiling);
        boolean b = Ageing.age(world.game, SEASON, DAY, without);
        assertEquals(a, b);
        for (String attr : Ageing.ATTRIBUTES) {
            assertEquals(TrainingDrift.get(without, attr), TrainingDrift.get(withCeiling, attr), 0f, attr);
        }
        assertTrue(mean(withCeiling) < 14f, "the old still fall");
    }

    @Test
    void theYouthCoachMultiplierStillApplies() {
        Club club = world.club(0);
        com.rndmodgames.futtoboru.data.Profession post = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance()
                .getProfessionByDataId(com.rndmodgames.futtoboru.data.Profession.YOUTH_COACH);
        Person coach = new Person();
        coach.setId(world.game.getIdAllocator().nextId());
        coach.setJudgement(new com.rndmodgames.futtoboru.data.StaffJudgement(18, 18, 18, 18, null,
                java.util.Collections.emptyList()));
        coach.setCurrentClubId(club.getId());
        world.game.getAllPersons().add(coach);
        club.setStaffId(post.getId(), coach.getId());

        Player bare = man(18, 11f, 0.7, 900L);
        Player coached = man(18, 11f, 0.7, 900L);
        Ageing.age(world.game, SEASON, DAY, bare);
        Ageing.age(world.game, SEASON, DAY, coached, club);
        assertTrue(mean(coached) > mean(bare), "coached " + mean(coached) + " > " + mean(bare));
        assertTrue(Ceiling.currentR(coached) <= 0.7 + 1e-9, "the coach does not lift him past his ceiling");
    }

    @Test
    void deterministic() {
        for (int i = 0; i < 10; i++) {
            Player p = man(17 + i, 11f, 0.6, 1000L + i);
            Player q = man(17 + i, 11f, 0.6, 1000L + i);
            boolean a = Ageing.age(world.game, SEASON, DAY, p);
            boolean b = Ageing.age(world.game, SEASON, DAY, q);
            assertEquals(a, b);
            for (String attr : Ageing.ATTRIBUTES) {
                assertEquals(TrainingDrift.get(p, attr), TrainingDrift.get(q, attr), 0f, attr);
            }
        }
    }
}
