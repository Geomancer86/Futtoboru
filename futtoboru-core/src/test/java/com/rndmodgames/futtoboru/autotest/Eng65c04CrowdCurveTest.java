package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.engine.season.Leagues;

/**
 * ENG65C-04: a club's 1965-66 League crowd curve centres on its sourced home average (docs/data/attendance_1965-66.csv;
 * test code only, D17), capped by its ground: big clubs are no longer flat (Liverpool 29.9k v 46.3k), small ones no longer
 * overshoot (Blackburn 17.3k v 13.5k).
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class Eng65c04CrowdCurveTest extends BaseTest {

    static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start();
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void curveCentresOnTheSourcedAverage() throws Exception {
        Map<String, Integer> real = Gate65AdvisoryTest.realAverages();
        for (String id : new String[] { "liverpool", "everton", "blackburn-rovers" }) {
            Club c = run.game.getAllClubs().stream().filter(x -> id.equals(x.getDataId())).findFirst().orElse(null);
            assertNotNull(c, id);
            ClubEconomy eco = ClubEconomies.of(run.game, c, LocalDate.of(1965, 9, 1));
            double curve = eco.leagueCrowdOf(c, Leagues.effectiveLevelOf(run.game, Leagues.of(run.game, c)));
            double crowd = Math.min(c.getStadium().getCapacity(), curve);
            double sourced = real.get(id);
            assertEquals(1.0, crowd / sourced, 0.10, id + " crowd " + crowd + " v sourced " + sourced);
            assertTrue(c.getLeagueCrowdAverage() != null && c.getLeagueCrowdAverage() == (int) sourced, id);
        }
    }
}
