package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-08 (D84 Q-5): on ECS the side ahead with "when ahead" takes its time. Seeded headless matches with the home
 * side given a lead before kick-off (so the condition holds all match): its own dead balls last longer with "keep the
 * ball"; with "waste time" the referee adds more time from 1898 and none before; where the era takes names (1938 on,
 * dated data) a time-waster is cautioned, never in 1898.
 */
@Tag("slow")
class LeadPlayEcsEffectTest {

    private static final int SEEDS = 2;
    private static final int HALF = 15;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    private static final TacticKnobs WASTE = TacticKnobs.of(Map.of("keepBall", 1.0, "restartDelayS", 8.0), null, null,
            null);

    private static EcsMatchEngine engine(LocalDate day, int season) {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(day), season);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    /** The 1965 catalogue step as both engines compile it (the ECS knobs of the one compiled effect). */
    private static List<TacticKnobs> step1965(String leadPlay) {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setStep("leadPlay", leadPlay);
        return EcsMatchEngineAdapter.tacticsOf(t, TacticCompiler.compile(t, TacticContext.neutral(1965), CAT), CAT);
    }

    /** Sums over the seeds: home dead-ball ticks (not kick-offs), ticks added to both halves, home cautions. */
    private static long[] play(LocalDate day, int season, Shape shape, List<TacticKnobs> home) {
        long[] sum = new long[3];
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-08-" + s;
            EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(shape),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), home);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(shape),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h,
                    a);
            EcsMatchEngine.Live live = engine(day, season).start(in, RandomSource.seeded(1966L + s).fork("match:" + key));
            Entity ballE = live.world().engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
            PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
            play.homeGoals = 9; // the home side leads all match
            while (!live.finished()) {
                live.tick();
                if (play.stopped() && play.restartTeam == Team.HOME.ordinal()
                        && play.restartType != RestartType.KICK_OFF.ordinal()) {
                    sum[0]++;
                }
            }
            sum[1] += play.addedFirst + play.addedSecond;
            sum[2] += play.wasteCautions[Team.HOME.ordinal()];
        }
        return sum;
    }

    @Test
    void keepingTheBallSlowsTheLeadingSidesDeadBalls() {
        LocalDate day = LocalDate.of(1965, 10, 2);
        long[] on = play(day, 1965, Shape.FOUR_TWO_FOUR, step1965("playOn"));
        long[] keep = play(day, 1965, Shape.FOUR_TWO_FOUR, step1965("keepBall"));
        long[] waste = play(day, 1965, Shape.FOUR_TWO_FOUR, step1965("wasteTime"));
        System.out.println(String.format(Locale.ROOT,
                "TAC66-08 home dead-ball ticks: play on %d, keep %d, waste %d; added %d / %d / %d; cautions %d",
                on[0], keep[0], waste[0], on[1], keep[1], waste[1], waste[2]));
        assertTrue(keep[0] > on[0], "keep the ball " + keep[0] + " vs play on " + on[0]);
        assertTrue(waste[0] > keep[0], "waste time " + waste[0] + " vs keep " + keep[0]);
        assertTrue(waste[1] > on[1], "the referee adds the wasted time back in part");
        assertEquals(0, on[2], "no caution for a side that plays on");
        assertTrue(waste[2] > 0, "1965: the referee takes a time-waster's name");
    }

    @Test
    void theRefereeAddsWastedTimeFrom1898AndNotBefore() {
        Shape shape = Shape.TWO_THREE_FIVE;
        long[] before = play(LocalDate.of(1897, 10, 2), 1897, shape, List.of(WASTE));
        long[] beforeOn = play(LocalDate.of(1897, 10, 2), 1897, shape, List.of(TacticKnobs.NEUTRAL));
        long[] after = play(LocalDate.of(1898, 10, 1), 1898, shape, List.of(WASTE));
        long[] afterOn = play(LocalDate.of(1898, 10, 1), 1898, shape, List.of(TacticKnobs.NEUTRAL));
        System.out.println(String.format(Locale.ROOT, "TAC66-08 added ticks: 1897 %d / %d, 1898 %d / %d",
                beforeOn[1], before[1], afterOn[1], after[1]));
        assertTrue(before[0] > beforeOn[0], "the dead balls are slower in 1897 too");
        assertEquals(0, before[1], "1897-98: no added time, wasted or not");
        assertEquals(0, beforeOn[1]);
        assertTrue(after[1] > afterOn[1], "1898-99: more time added for the time wasted");
        assertEquals(0, after[2], "1898: the era takes no names for time-wasting (dated data from 1938)");
    }
}
