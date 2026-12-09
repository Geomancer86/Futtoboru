package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * TAC-08: the effects over many seeded matches (slow tier, about 7 s): a settled side is steadier and a little better
 * than a chopped-and-changed one; combined marking with backs new to each other lets in more, and more than
 * independent marking; on the ECS engine a side that does not know its tactic loses its places in spells, the same
 * inputs giving the same match. The fast checks are {@link TacticUnderstandingTest}.
 */
@Tag("slow")
class TacticUnderstandingEffectTest {

    /** Over paired matches: the home side's goals for, against, and the squared spread of its goal difference. */
    private static double[] season(SideUnderstanding home, Tactic tactic, int matches) {
        InstantMatchEngine engine = new InstantMatchEngine();
        long gf = 0;
        long ga = 0;
        double[] diffs = new double[matches];
        for (int i = 0; i < matches; i++) {
            Club h = MatchEngineContractTests.club(1, 100, 13);
            Club a = MatchEngineContractTests.club(2, 200, 13);
            TeamSheet hs = MatchEngineContractTests.sheet(h);
            if (tactic != null) {
                hs.applyTactic(tactic.copy());
            }
            MatchFixture f = new MatchFixture("u" + i, h, a, TacticUnderstandingTest.KICK_OFF, MatchWeather.DRY, false,
                    hs, MatchEngineContractTests.sheet(a), List.of(), List.of(), InjuryRules.current())
                    .withUnderstanding(home, null);
            MatchOutcome o = engine.play(f, RandomSource.seeded(9000 + i).fork("match:u" + i));
            gf += o.homeGoals();
            ga += o.awayGoals();
            diffs[i] = o.homeGoals() - o.awayGoals();
        }
        double mean = (gf - ga) / (double) matches;
        double sq = 0;
        for (double d : diffs) {
            sq += (d - mean) * (d - mean);
        }
        return new double[] { gf, ga, mean, sq / matches };
    }

    @Test
    void aSettledSideIsSteadierAndALittleBetterThanAChoppedOne() {
        double[] settled = season(SideUnderstanding.uniform(0.95, 0.95), null, 2000);
        double[] chopped = season(SideUnderstanding.uniform(0.15, 0.15), null, 2000);
        double[] start = season(SideUnderstanding.uniform(0.6, 0.6), null, 2000);
        assertTrue(settled[2] > start[2] && start[2] > chopped[2],
                "goal difference settled > start > chopped: " + settled[2] + " / " + start[2] + " / " + chopped[2]);
        assertTrue(settled[3] < chopped[3], "the settled side is more predictable: spread " + settled[3] + " vs "
                + chopped[3]);
        TacticEffect s = TacticCompiler.compile(TacticUnderstandingTest.tactic(null, null),
                SideUnderstanding.uniform(0.95, 0.95).context(TacticContext.of(TacticUnderstandingTest.KICK_OFF)));
        TacticEffect c = TacticCompiler.compile(TacticUnderstandingTest.tactic(null, null),
                SideUnderstanding.uniform(0.15, 0.15).context(TacticContext.of(TacticUnderstandingTest.KICK_OFF)));
        assertTrue(s.variance() < 0 && c.variance() > 0, "a narrower form range for the settled side");
        assertTrue(s.understood().attack() - 1 < 1 - c.understood().attack(), "a small lift, a larger loss");
    }

    @Test
    void combinedMarkingWithNewBacksLetsInMore() {
        Tactic combined = TacticUnderstandingTest.tactic("defence", "combined");
        Tactic independent = TacticUnderstandingTest.tactic(null, null);
        double[] knownC = season(TacticUnderstandingTest.lines(0.6, 0.6, 0.6), combined, 1500);
        double[] newC = season(TacticUnderstandingTest.lines(0.6, 0.6, 0.1), combined, 1500);
        double[] knownI = season(TacticUnderstandingTest.lines(0.6, 0.6, 0.6), independent, 1500);
        double[] newI = season(TacticUnderstandingTest.lines(0.6, 0.6, 0.1), independent, 1500);
        assertTrue(newC[1] > knownC[1], "new backs let in more: " + newC[1] + " vs " + knownC[1]);
        assertTrue(newC[1] - knownC[1] > newI[1] - knownI[1],
                "combined marking suffers most: " + (newC[1] - knownC[1]) + " vs " + (newI[1] - knownI[1]));
        assertEquals(knownC[0], newC[0], "the attack does not hang on the backs");
    }

    /** A short ECS match (two halves of six minutes) played to the end on the same stream. */
    private static EcsMatchEngine.Live play(TeamUnderstanding home, TeamUnderstanding away) {
        EcsMatchEngine.Live live = TacticUnderstandingTest.engine().start(TacticUnderstandingTest.input("und", home,
                away), RandomSource.seeded(8).fork("match:und"));
        while (!live.finished()) {
            live.tick();
        }
        return live;
    }

    @Test
    void aSideThatDoesNotKnowItsTacticLosesItsPlacesInSpellsDeterministically() {
        TeamUnderstanding lost = TacticUnderstandingTest.ecs(SideUnderstanding.uniform(0.0, 0.2));
        TeamUnderstanding start = TacticUnderstandingTest.ecs(SideUnderstanding.uniform(0.6, 0.6));
        EcsMatchEngine.Live a = play(lost, start);
        assertTrue(TacticUnderstandingTest.side(a, Team.HOME).spells > 0, "the men lost their places for a spell");
        assertEquals(0, TacticUnderstandingTest.side(a, Team.AWAY).spells, "never at the neutral point");
        EcsMatchEngine.Live b = play(lost, start);
        assertEquals(a.trail().encode(), b.trail().encode(), "same inputs, same match");
        assertEquals(a.homeGoals() + "-" + a.awayGoals(), b.homeGoals() + "-" + b.awayGoals());
        EcsMatchEngine.Live c = play(start, start);
        assertNotEquals(a.trail().encode(), c.trail().encode(), "the readings change the match");
    }
}
