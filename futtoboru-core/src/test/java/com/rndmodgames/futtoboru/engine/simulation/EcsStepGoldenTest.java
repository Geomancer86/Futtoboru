package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import java.util.stream.Stream;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.StateTrails;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * CAL-STEP-GOLD (FUT-07 card 13, D101): seeded goldens for the tactic steps an era side actually plays. An engine change
 * that says "sides without it play bit for bit" moves only the goldens of the step it touches; FIX-CAL88 (ecs-0.82)
 * slipped because no golden had a goToMan side, so CAL-TAC66's hold-back played in 1888 unseen.
 *
 * <p>Each case is one short match (two 10-minute halves on the unwatched clock, dry still day) where the home side plays
 * one step and the away side the defaults, on the engine a real fixture of that day gets (the era's Laws through
 * {@code PhysicsParams.withEra}, the clock's tuning, then {@code era/scoring.json}'s row for England's First Division,
 * as {@code EcsMatchEngineAdapter.engineFor} builds it). A per-minute trail sits beside each final hash in
 * {@code src/test/resources/ecs-golden/step-*.trail}, so a failure names the first bad minute (1965-66 has added time:
 * its trail stops at minute 20 and the final hash is checked on its own).
 *
 * <p>Cases: 1888-89 (2-3-5): closing wait/goToMan, defence independent (zonal)/combined (man for man). The 1888 era does
 * not offer tempo (from 1958), closing:pressHigh or defence:mixed (from 1958): {@link #theEraOffersOnlyWhatItHas} pins
 * that, so no golden is skipped silently. 1965-66 (4-2-4): closing wait/goToMan/pressHigh, tempo usual/patient/quick,
 * defence independent/combined/mixed. The sweeper (libero) is a shape, catenaccio or the libero line, from 1967: not in
 * 1965-66 either, so it has no golden here. The default steps (wait, usual, independent) carry no knob, so one
 * {@code defaults} case per era covers them.
 *
 * <p><b>Re-pinning (D101):</b> when a change moves one of these, re-pin with the reason in the merge line: run this class
 * once from {@code futtoboru-core} with {@code -Dfuttoboru.golden.write=true} (trails rewritten), set each moved
 * constant to its trail's last line (1888-89) or the final hash the failure prints (1965-66), and say in the merge line
 * which steps moved and why. A change that claims "bit for bit" for sides without a step must leave every other golden
 * here untouched. Cost: about 0.4 s a golden after the data loads, so the class stays in the fast tier.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class EcsStepGoldenTest {

    private static final int HALF = 10;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    /** One golden: the home side plays {@code setting:step} in {@code season}; {@code golden} is the final hash. */
    private record Case(String name, int season, String setting, String step, long golden) {
    }

    private static final List<Case> CASES = List.of(
            new Case("step-1888-defaults", 1888, "closing", "wait", 0xb06e7f2a30712bccL),
            new Case("step-1888-goToMan", 1888, "closing", "goToMan", 0x63924edeaabb45cbL),
            new Case("step-1888-combined", 1888, "defence", "combined", 0x0b7f1dd923528d31L),
            new Case("step-1965-defaults", 1965, "closing", "wait", 0x208c67081d68c6cdL),
            new Case("step-1965-goToMan", 1965, "closing", "goToMan", 0xcbd7528d66fb6c2fL),
            new Case("step-1965-pressHigh", 1965, "closing", "pressHigh", 0x32f7e922c6676439L),
            new Case("step-1965-patient", 1965, "tempo", "patient", 0x8a1d74e2e85c04f9L),
            new Case("step-1965-quick", 1965, "tempo", "quick", 0x320ccadb4a408ffeL),
            new Case("step-1965-combined", 1965, "defence", "combined", 0xb989917f6dd8676dL),
            new Case("step-1965-mixed", 1965, "defence", "mixed", 0xa6fb6ae9e80cf67dL));

    @TestFactory
    Stream<DynamicTest> aStepSideIsPinnedByAGoldenTrail() {
        return CASES.stream().map(c -> DynamicTest.dynamicTest(c.name(), () -> pinned(c)));
    }

    /** Each step's golden differs from its era's defaults: the step moves play (checked on the constants, no run). */
    @Test
    void everyStepMovesPlayOffTheDefaults() {
        for (Case c : CASES) {
            if (!c.name().endsWith("defaults")) {
                Case d = CASES.stream().filter(x -> x.season() == c.season() && x.name().endsWith("defaults"))
                        .findFirst().orElseThrow();
                assertNotEquals(d.golden(), c.golden(), c.name() + " plays as the defaults");
            }
        }
    }

    /**
     * FIX-CAL88 replayed: CAL-TAC66's hold-back (ai.closingHoldsBack) switched on in 1888 moves the goToMan golden and
     * leaves the defaults bit for bit, so the slip that took 1888-89 to 4.93 goals a game is caught here now.
     */
    @Test
    void theGoToManGoldenCatchesFixCal88sSlip() {
        EcsMatchEngine slipped = new EcsMatchEngine(
                engine(1888).params().withTuning(Map.of("ai.closingHoldsBack", 1.0)));
        Case goToMan = CASES.get(1);
        Case defaults = CASES.get(0);
        assertEquals("step-1888-goToMan", goToMan.name());
        assertNotEquals(goToMan.golden(), run(goToMan, slipped).result().finalStateHash(), "the hold-back in 1888");
        assertEquals(defaults.golden(), run(defaults, slipped).result().finalStateHash(), "no step: bit for bit");
    }

    private static void pinned(Case c) {
        StateTrails.Run run = run(c, engine(c.season()));
        long whole = 2L * HALF * 60 * run.trail().tickHz();
        if (c.season() < 1898) {
            assertEquals(whole, run.result().ticks(), c.name() + ": two halves, no added time");
            StateTrails.assertGolden(c.name(), c.golden(), run);
        } else {
            assertTrue(run.result().ticks() > whole, c.name() + ": two halves and added time");
            StateTrails.assertGoldenWithAddedTime(c.name(), c.golden(), run);
        }
    }

    private static StateTrails.Run run(Case c, EcsMatchEngine engine) {
        String name = c.name();
        int season = c.season();
        String setting = c.setting();
        String step = c.step();
        Tactic home = tactic(season);
        home.setStep(setting, step);
        TacticEffect effect = TacticCompiler.compile(home, TacticContext.neutral(season), CAT);
        assertEquals(step, effect.step(setting), name + ": the era plays the step");
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home, effect, CAT);
        boolean defaults = CAT.step(setting, step).ecs().knobs().isEmpty();
        if (!defaults) {
            assertFalse(knobs.get(0).neutral(), name + ": the side uses the step");
        }
        EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(shape(season)),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
        EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(shape(season)),
                EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), defaultKnobs(season));
        EcsMatchInput in = new EcsMatchInput(name, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h, a);
        return StateTrails.play(engine, in, RandomSource.seeded(season).fork("match:" + name));
    }

    /** The steps without a golden are the ones the era does not offer; the steps with one move play off the defaults. */
    @Test
    void theEraOffersOnlyWhatItHas() {
        assertFalse(CAT.step("closing", "pressHigh").allowedIn(1888));
        assertFalse(CAT.step("defence", "mixed").allowedIn(1888));
        assertFalse(CAT.step("tempo", "patient").allowedIn(1888));
        assertFalse(CAT.step("tempo", "quick").allowedIn(1888));
        assertFalse(CAT.step("shape", "catenaccio").allowedIn(1965), "no sweeper in 1965-66");
        assertFalse(CAT.step("shape", "liberoLine").allowedIn(1965), "no libero in 1965-66");
        for (String s : List.of("closing:goToMan", "closing:pressHigh", "tempo:patient", "tempo:quick",
                "defence:combined", "defence:mixed")) {
            assertTrue(CAT.step(s).allowedIn(1965), s);
        }
        assertTrue(CAT.step("closing:goToMan").allowedIn(1888));
        assertTrue(CAT.step("defence:combined").allowedIn(1888));
    }

    private static Tactic tactic(int season) {
        return new Tactic("t", null, season < 1958 ? TeamShape.TWO_THREE_FIVE : TeamShape.FOUR_TWO_FOUR, null);
    }

    private static Shape shape(int season) {
        return season < 1958 ? Shape.TWO_THREE_FIVE : Shape.FOUR_TWO_FOUR;
    }

    private static List<TacticKnobs> defaultKnobs(int season) {
        Tactic t = tactic(season);
        return EcsMatchEngineAdapter.tacticsOf(t, TacticCompiler.compile(t, TacticContext.neutral(season), CAT), CAT);
    }

    private static final Map<Integer, EcsMatchEngine> ENGINES = new HashMap<>();

    /** The engine a First Division fixture of the season's opening day gets (EcsMatchEngineAdapter.engineFor). */
    private static synchronized EcsMatchEngine engine(int season) {
        return ENGINES.computeIfAbsent(season, y -> {
            LocalDate day = y == 1888 ? LocalDate.of(1888, 9, 8) : LocalDate.of(y, 8, 21);
            TickProfiles data = TickProfiles.loadDefault();
            PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(day), y);
            return new EcsMatchEngine(data.apply(era, data.unwatched(null))
                    .withTuning(EraScoring.ecsTuning(day, "england", "football-league")));
        });
    }
}
