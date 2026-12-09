package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-07 (D84 Q-4): on ECS the back four's step-up wins more offsides than the static trap line, a man always out of
 * step lets the runners through (fewer offsides won), and a 2-3-5's trap plays exactly as before. Seeded, headless,
 * full matches: the home side plays the trap, the away side the default. Offsides are rare in the engine, so the
 * sample is a dozen matches per case (placeholder numbers, D30).
 */
@Tag("slow")
class OffsideTrapStepEcsTest {

    private static final int SEEDS = 12;
    private static final int HALF = 45;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static PhysicsParams params(int season, Map<String, Double> tuning) {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(season, 10, 2)),
                season);
        return data.apply(era, data.unwatched(null)).withTuning(tuning);
    }

    /** The home side's knobs for {@code shape} with the offside trap, its step-up knob moved by {@code trapDelta}. */
    private static List<TacticKnobs> trap(TeamShape shape, int season, double trapDelta) {
        Tactic t = new Tactic("t", null, shape, null);
        t.setStep("backs", "offsideTrap");
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(t,
                TacticCompiler.compile(t, TacticContext.neutral(season), CAT), CAT);
        if (trapDelta == 0) {
            return knobs;
        }
        double[] delta = new double[TacticKnobs.Knob.values().length];
        delta[TacticKnobs.Knob.TRAP_STEP.ordinal()] = trapDelta;
        return knobs.stream().map(k -> k.plus(delta, null)).toList();
    }

    /** Totals over the seeds: [offsides won by home, goals home conceded, offsides, goals, ball actions]. */
    private static long[] play(TeamShape shape, int season, List<TacticKnobs> home, Map<String, Double> tuning,
            int seeds, int half) {
        Shape s = EcsMatchEngineAdapter.shapeOf(shape);
        EcsMatchEngine engine = new EcsMatchEngine(params(season, tuning));
        long[] out = new long[5];
        for (int seed = 0; seed < seeds; seed++) {
            String key = "tac66-07-" + seed;
            EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(s),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), home);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(s),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, half, h,
                    a);
            EcsMatchResult r = engine.play(in, RandomSource.seeded(1966L + seed).fork("match:" + key));
            for (MatchEvent e : r.events().events()) {
                if (e.type() == MatchEventType.OFFSIDE_APPEAL && e.side() == Team.HOME && e.given()) {
                    out[0]++;
                }
            }
            out[1] += r.awayGoals();
            out[2] += r.offsides();
            out[3] += r.homeGoals() + r.awayGoals();
            out[4] += r.ballActions();
        }
        return out;
    }

    @Test
    void theStepUpWinsMoreOffsidesForABackFour() {
        TeamShape four = TeamShape.FOUR_FOUR_TWO;
        long[] stepUp = play(four, 1967, trap(four, 1967, 0), Map.of(), SEEDS, HALF);
        long[] still = play(four, 1967, trap(four, 1967, -1), Map.of(), SEEDS, HALF);
        long[] missing = play(four, 1967, trap(four, 1967, 0), Map.of("ai.trapMisstepBase", 1.0), SEEDS, HALF);
        System.out.println(String.format(Locale.ROOT,
                "TAC66-07 offsides won: step-up %d, static line %d, a man always out of step %d; conceded %d / %d / %d",
                stepUp[0], still[0], missing[0], stepUp[1], still[1], missing[1]));
        assertTrue(stepUp[0] > still[0], "step-up " + stepUp[0] + " vs static " + still[0]);
        assertTrue(missing[0] < stepUp[0], "a man out of step plays them on: " + missing[0] + " vs " + stepUp[0]);
    }

    @Test
    void aTwoThreeFiveTrapIsUnchanged() {
        List<TacticKnobs> plain = trap(TeamShape.TWO_THREE_FIVE, 1930, 0);
        assertEquals(0.0, plain.get(0).trapStep(), "no step-up compiled for a 2-3-5");
        long[] before = play(TeamShape.TWO_THREE_FIVE, 1930, plain, Map.of(), 2, 20);
        // even a step-up knob forced onto the old shape changes no play: it keeps the static line and its jitter
        long[] forced = play(TeamShape.TWO_THREE_FIVE, 1930, trap(TeamShape.TWO_THREE_FIVE, 1930, 1), Map.of(), 2, 20);
        assertEquals(before[2], forced[2], "offsides");
        assertEquals(before[3], forced[3], "goals");
        assertEquals(before[4], forced[4], "ball actions");
    }
}
