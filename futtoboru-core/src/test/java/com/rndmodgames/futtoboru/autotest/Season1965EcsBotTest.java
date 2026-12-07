package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.simulation.MatchEngines;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * LONG-65 (D79 gate): the 1965-66 season of a Liverpool career on the ECS engine, chosen the way New Career does
 * ({@code NewCareerChoices.ecsEngine(true)}, recorded in the world options), to the 1 June 1966 rollover.
 * Prints one LONG65 report line. Jenkins nightly only ({@code Jenkinsfile.long}): never run locally.
 */
@Tag("slow")
class Season1965EcsBotTest extends BaseTest {

    static final LocalDate ROLLOVER = LocalDate.of(1966, 6, 1);
    static Career1965 run;

    @BeforeAll
    static void play() {
        run = Career1965.start("1965-66", "england", "liverpool", List.of("england", "scotland"), true);
        run.playTo(ROLLOVER);
        System.out.println(run.longReport("Season1965EcsBot"));
    }

    @AfterAll
    static void finish() {
        MatchEngines.reset();
        Career1965.finish();
    }

    @Test
    void theCareerIsOnTheEcsEngine() {
        assertEquals("ecs", run.game.getWorld().get(WorldOptions.MATCH_ENGINE));
    }

    @Test
    void theSeasonRunsToTheRolloverWithoutAnExceptionOrAStall() {
        assertTrue(run.problems.isEmpty(), run.problems.toString());
        assertEquals(ROLLOVER.plusDays(1), run.today());
    }

    @Test
    void theResultsArePlausible() {
        double goals = run.leagueGoalsPerGame();
        assertTrue(goals > 1.5 && goals < 5.0, "goals per game " + goals);
        assertFalse(run.finalTables().isEmpty(), "the leagues finished their tables");
        assertEquals(List.of(), run.unplayedLeagueFixtures(ROLLOVER));
    }
}
