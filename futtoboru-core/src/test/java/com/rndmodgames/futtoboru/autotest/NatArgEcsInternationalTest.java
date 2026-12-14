package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalJob;
import com.rndmodgames.futtoboru.engine.internationals.NationalMatchDay;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.simulation.EcsMatchEngineAdapter;

/** REV-NAT66-ARG: one Argentine international (a 1965 friendly v Chile) played end to end on the ECS engine and recorded. */
@Tag("slow")
class NatArgEcsInternationalTest extends BaseTest {

    private static Career1965 run;

    @BeforeAll
    static void start() {
        run = Career1965.start("1965", "argentina", "boca-juniors", List.of("argentina"), true);
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    @Test
    void anArgentineInternationalPlaysOnTheEcsEngineAndIsRecorded() {
        LocalDate day = run.game.getGameDate().toLocalDate().plusDays(30);
        NationalJob.appoint(run.game, "argentina", day.minusDays(20), true, null);
        CallUps.Fixture f = new CallUps.Fixture("natarg-ecs", day, "argentina", "chile", CallUps.groundOf("argentina"), "friendly");
        NationalMatchDay.Sides sides = NationalMatchDay.sides(run.game, f);
        assertNotNull(sides);
        assertTrue(sides.home().men().size() >= 11 && sides.away().men().size() >= 11);
        NationalRecord.Entry e = NationalMatchDay.play(run.game, RandomSource.seeded(1965L), null, f, new EcsMatchEngineAdapter());
        assertNotNull(e);
        assertEquals("argentina", e.home());
        assertEquals(1, run.game.getNationalRecord().size());
    }
}
