package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** RG-3a: the hidden ceiling's scale, its three ways (generated, sourced, derived) and the load backfill. */
class CeilingTests {

    private static Player man(float level, int bornYear) {
        Player p = new Player();
        Person person = new Person();
        person.setBirthDate(LocalDateTime.of(bornYear, 3, 1, 0, 0));
        p.setPerson(person);
        p.setPosition(Position.fromDataId("centre-forward"));
        for (String a : new String[] { "Kicking", "Speed", "Acceleration", "TrickShots", "OneTwos", "Dexterity",
                "Passing", "Tackling", "Strength", "Heading" }) {
            try {
                Player.class.getMethod("set" + a, Float.class).invoke(p, level);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return p;
    }

    @Test
    void theScaleReadsTheKeyAttributesOfHisLine() {
        assertEquals(0.0, Ceiling.currentR(man(9f, 1870)), 1e-9);
        assertEquals(0.5, Ceiling.currentR(man(14f, 1870)), 1e-9);
        assertEquals(1.0, Ceiling.currentR(man(23f, 1870)), 1e-9);
        assertEquals(0.5, Ceiling.tierR(3), 1e-9);
        assertEquals(0.9, Ceiling.tierR(5), 1e-9);
    }

    @Test
    void headroomIsTheGrowthTheYearsStillHold() {
        assertEquals(0.64, Ceiling.headroom(17), 1e-9);
        assertEquals(0.24, Ceiling.headroom(21), 1e-9);
        assertEquals(0.0, Ceiling.headroom(27), 1e-9);
        assertEquals(0.0, Ceiling.headroom(35), 1e-9);
        assertTrue(Ceiling.sigma(1888) < Ceiling.sigma(1966));
    }

    @Test
    void aGeneratedCeilingIsInRangeSeededAndSpread() {
        Player p = man(12f, 1870);
        double now = Ceiling.currentR(p);
        double sum = 0;
        double sq = 0;
        int n = 400;
        for (int s = 0; s < n; s++) {
            double c = Ceiling.generated(p, 18, 1888, RandomSource.seeded(s).fork("ceiling"));
            assertTrue(c >= now && c <= 1.0, "ceiling " + c);
            assertEquals(c, Ceiling.generated(p, 18, 1888, RandomSource.seeded(s).fork("ceiling")), 0.0, "seeded");
            sum += c;
            sq += c * c;
        }
        double mean = sum / n;
        double sd = Math.sqrt(sq / n - mean * mean);
        assertEquals(now + Ceiling.headroom(18), mean, 0.03, "centred on the growth the years give");
        assertTrue(sd > 0.06 && sd < 0.14, "spread " + sd);
    }

    @Test
    void assignGeneratedDoesNotDrawFromHisOwnStream() {
        RandomSource a = RandomSource.seeded(7);
        RandomSource b = RandomSource.seeded(7);
        Ceiling.assignGenerated(man(12f, 1870), 18, 1888, a);
        assertEquals(b.nextLong(), a.nextLong(), "the fork leaves the stream where it was");
    }

    @Test
    void aSourcedCeilingFollowsHisRAndAge() {
        Player young = man(14f, 1870);
        assertEquals(0.6 + 0.5 * Ceiling.headroom(19), Ceiling.sourced(young, 0.6, 19), 1e-3);
        Player old = man(14f, 1855);
        assertEquals(0.6, Ceiling.sourced(old, 0.6, 33), 1e-9, "past his growth his ceiling is his R");
        Player better = man(20f, 1855);
        assertEquals(Ceiling.currentR(better), Ceiling.sourced(better, 0.6, 33), 1e-3, "never under what he is");
    }

    @Test
    void anOldSavesManIsBackfilledOnceWithNoDice() {
        SaveGame g = new SaveGame();
        g.setGameDate(LocalDateTime.of(1888, 10, 1, 0, 0));
        Player inAll = man(12f, 1870);
        Player inClub = man(13f, 1868);
        Player free = man(11f, 1860);
        Player pool = man(10f, 1871);
        Player kept = man(12f, 1866);
        kept.setCeiling(0.777);
        g.getAllPlayers().add(inAll);
        g.getAllPlayers().add(kept);
        Club club = new Club();
        club.getPlayers().add(inClub);
        g.setAllClubs(new ArrayList<>(java.util.List.of(club)));
        g.getFreeAgents().add(free);
        Candidate c = new Candidate();
        c.setPlayer(pool);
        g.getCandidates().add(c);

        assertEquals(4, Ceiling.backfill(g));
        assertEquals(0.777, kept.getCeiling(), 0.0, "a saved ceiling is kept");
        for (Player p : new Player[] { inAll, inClub, free, pool }) {
            assertNotNull(p.getCeiling());
            assertEquals(Ceiling.derive(p, com.rndmodgames.futtoboru.engine.contracts.ContractTerms.age(p,
                    LocalDate.of(1888, 10, 1))), p.getCeiling(), 0.0);
            assertTrue(p.getCeiling() >= Ceiling.currentR(p) && p.getCeiling() <= 1.0);
        }
        assertEquals(0, Ceiling.backfill(g), "a second load changes nothing");
        assertNotEquals(inAll.getCeiling(), free.getCeiling(), "the young man has more ahead of him");
    }
}
