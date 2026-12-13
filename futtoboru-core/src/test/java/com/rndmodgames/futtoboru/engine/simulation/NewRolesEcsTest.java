package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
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
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-11 (D84): on ECS each new role changes what its man does, against the same 4-2-4 with no role: team-mates pass
 * to the playmaker more, the target man receives more long balls, the ball-winner is near the ball more often when the
 * other side has it, the free role plays nearer the ball, the wide man who cuts inside carries it in and shoots more. Paired
 * seeded 1966 matches (the home side's roles only), headless.
 */
@Tag("slow")
class NewRolesEcsTest {

    /**
     * FIX-ECS65-RED: 12 seeds, was 3 (three 40-minute matches let the winger's shots (0-4) and the playmaker's share
     * flip on unrelated engine changes; at 12, ecs-0.73: playmaker share 0.105 v 0.064, the winger 22 shots v 13,
     * carrying inside 0.22 v -0.42 m/s).
     */
    private static final int SEEDS = 12;
    private static final int HALF = 20;
    private static final int SEASON = 1966;
    private static final int BALL_WINNER = 5;
    private static final int PLAYMAKER = 6;
    private static final int RIGHT_WING = 7;
    private static final int TARGET_MAN = 8;
    private static final int FREE_ROLE = 9;
    /** Near the ball when the other side has it, m. */
    private static final double NEAR_M = 6;
    /** A pass that reaches a man above this height came through the air, m. */
    private static final double LOFTED_Z = 0.8;
    /** The middle of their half: past this far from halfway, within this far of the middle, m. */
    private static final double INSIDE_FROM_M = 15, INSIDE_WIDTH_M = 16;
    /** The ball is wide past this off the middle (the free role's test), m. */
    private static final double WIDE_BALL_M = 15;
    /** Carrying: the last toucher within this of the ball, wide past this off the middle, m. */
    private static final double CARRY_M = 2, CARRY_WIDE_M = 10;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private static Stats none;

    /** Per home slot, summed over the seeds. */
    private static final class Stats {
        final double[] received = new double[11];
        final double[] lofted = new double[11];
        double receptions;
        final double[] nearBall = new double[11];
        double defendingSamples;
        final double[] lateralGap = new double[11];
        /** With the ball, wherever it is: the sum of each man's distance from it, m, and the samples. */
        final double[] ballGap = new double[11];
        double possessionSamples;
        double attackingSamples;
        final double[] shots = new double[11];
        /** Touches in the middle of their half (past {@link #INSIDE_FROM_M}, within {@link #INSIDE_WIDTH_M}). */
        final double[] inside = new double[11];
        /** Touches in their half past {@link #INSIDE_FROM_M}. */
        final double[] upfield = new double[11];
        /** Samples of a man carrying the ball wide in their half, and the sum of his speed toward the middle. */
        final double[] carries = new double[11];
        final double[] inward = new double[11];
    }

    private static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(LocalDate.of(1966, 10, 1)), SEASON);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static Stats play(Map<Integer, String> roles) {
        Tactic home = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        roles.forEach(home::setRole);
        List<TacticKnobs> knobs = EcsMatchEngineAdapter.tacticsOf(home,
                TacticCompiler.compile(home, TacticContext.neutral(SEASON), CAT), CAT);
        Stats st = new Stats();
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-11-" + s;
            EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), knobs);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(Shape.FOUR_TWO_FOUR),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h,
                    a);
            observe(engine().start(in, RandomSource.seeded(1966L + s).fork("match:" + key)), st);
        }
        return st;
    }

    private static void observe(EcsMatchEngine.Live live, Stats st) {
        var world = live.world();
        Entity ballE = world.engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
        PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
        BallComponent ball = ballE.getComponent(BallComponent.class);
        TeamTacticsComponent home = null;
        for (Entity e : world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class))) {
            TeamTacticsComponent tc = e.getComponent(TeamTacticsComponent.class);
            if (tc.team == Team.HOME) {
                home = tc;
            }
        }
        BodyComponent[] men = new BodyComponent[11];
        Map<Integer, BodyComponent> byIndex = new java.util.HashMap<>();
        for (Entity e : world.engine().getEntitiesFor(Families.all(BodyComponent.class, AthleteComponent.class))) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            byIndex.put(e.getComponent(IdentityComponent.class).index, b);
            if (b.team == Team.HOME) {
                men[b.slot] = b;
            }
        }
        int homeTeam = Team.HOME.ordinal();
        long touches = -1;
        int lastIndex = -1;
        PossessionComponent poss = null;
        while (!live.finished()) {
            live.tick();
            if (poss == null) {
                poss = ballE.getComponent(PossessionComponent.class);
                if (poss == null) {
                    continue;
                }
            }
            if (poss.touches != touches) {
                touches = poss.touches;
                BodyComponent by = byIndex.get(poss.lastTouchIndex);
                if (by != null && by.team == Team.HOME && poss.lastTouchIntent == ActionIntent.SHOT.ordinal()) {
                    st.shots[by.slot]++;
                }
                if (by != null && by.team == Team.HOME && home.attackSign * ball.x > INSIDE_FROM_M) {
                    st.upfield[by.slot]++;
                    if (Math.abs(ball.y) < INSIDE_WIDTH_M) {
                        st.inside[by.slot]++;
                    }
                }
                if (poss.lastTouchIndex != lastIndex) {
                    lastIndex = poss.lastTouchIndex;
                    // a pass received: a new man on the ball, given it by a team-mate's pass
                    if (by != null && by.team == Team.HOME && poss.prevTouchTeam == homeTeam
                            && poss.prevTouchIntent == ActionIntent.PASS.ordinal()) {
                        st.receptions++;
                        st.received[by.slot]++;
                        if (ball.z > LOFTED_Z) {
                            st.lofted[by.slot]++;
                        }
                    }
                }
            }
            if (live.ticksDone() % 5 != 0 || !play.inPlay()) {
                continue;
            }
            if (poss.lastTouchTeam == homeTeam) {
                if (Math.abs(ball.y) > WIDE_BALL_M) {
                    st.attackingSamples++;
                    for (int k = 1; k < 11; k++) {
                        st.lateralGap[k] += Math.abs(men[k].y - ball.y);
                    }
                }
                st.possessionSamples++;
                for (int k = 1; k < 11; k++) {
                    st.ballGap[k] += Math.hypot(men[k].x - ball.x, men[k].y - ball.y);
                }
                BodyComponent by = byIndex.get(poss.lastTouchIndex);
                if (by != null && by.team == Team.HOME && home.attackSign * by.x > 0 && Math.abs(by.y) > CARRY_WIDE_M
                        && Math.hypot(by.x - ball.x, by.y - ball.y) < CARRY_M) {
                    st.carries[by.slot]++;
                    st.inward[by.slot] += -Math.signum(by.y) * by.vy; // toward the middle, m/s
                }
            } else if (poss.lastTouchTeam >= 0) {
                st.defendingSamples++;
                for (int k = 1; k < 11; k++) {
                    double d = Math.hypot(men[k].x - ball.x, men[k].y - ball.y);
                    st.nearBall[k] += d < NEAR_M ? 1 : 0;
                }
            }
        }
    }

    @BeforeAll
    static void baseline() {
        none = play(Map.of());
    }

    @Test
    void theBallWinnerIsNearTheBallMoreOftenWhenTheyHaveIt() {
        Stats with = play(Map.of(BALL_WINNER, "ball-winner"));
        double a = with.nearBall[BALL_WINNER] / with.defendingSamples;
        double b = none.nearBall[BALL_WINNER] / none.defendingSamples;
        System.out.println(String.format(Locale.ROOT, "TAC66-11 ball-winner near the ball: role %.4f, none %.4f", a, b));
        assertTrue(a > b * 1.15, "role " + a + " vs none " + b);
    }

    @Test
    void theFreeRolePlaysNearerTheBallsSide() {
        Stats with = play(Map.of(FREE_ROLE, "free-role"));
        double a = with.lateralGap[FREE_ROLE] / with.attackingSamples;
        double b = none.lateralGap[FREE_ROLE] / none.attackingSamples;
        double da = with.ballGap[FREE_ROLE] / with.possessionSamples;
        double db = none.ballGap[FREE_ROLE] / none.possessionSamples;
        System.out.println(String.format(Locale.ROOT,
                "TAC66-11 free role (ball wide) across from the ball, m: role %.2f, none %.2f; from the ball with it,"
                        + " m: role %.2f, none %.2f", a, b, da, db));
        assertTrue(a < b - 0.5, "role " + a + " vs none " + b);
        assertTrue(da < db - 0.5, "from the ball " + da + " vs " + db);
    }

    @Test
    void theWideManWhoCutsInsideShootsMore() {
        Stats with = play(Map.of(RIGHT_WING, "cut-inside"));
        double a = with.inward[RIGHT_WING] / Math.max(1, with.carries[RIGHT_WING]);
        double b = none.inward[RIGHT_WING] / Math.max(1, none.carries[RIGHT_WING]);
        System.out.println(String.format(Locale.ROOT,
                "TAC66-11 right winger: shots cut inside %.0f, none %.0f; carrying wide, m/s toward the middle: cut"
                        + " inside %.2f (%.0f), none %.2f (%.0f)",
                with.shots[RIGHT_WING], none.shots[RIGHT_WING], a, with.carries[RIGHT_WING], b,
                none.carries[RIGHT_WING]));
        assertTrue(a > b + 0.4, "carrying inside " + a + " vs " + b);
        assertTrue(with.shots[RIGHT_WING] > none.shots[RIGHT_WING], "cut inside " + with.shots[RIGHT_WING]);
    }

    @Test
    void teamMatesPassToThePlaymakerMore() {
        Stats with = play(Map.of(PLAYMAKER, "playmaker"));
        double a = with.received[PLAYMAKER] / with.receptions;
        double b = none.received[PLAYMAKER] / none.receptions;
        System.out.println(String.format(Locale.ROOT, "TAC66-11 passes to the playmaker, share: role %.4f, none %.4f",
                a, b));
        assertTrue(a > b * 1.15, "role " + a + " vs none " + b);
    }

    @Test
    void theTargetManGetsMoreLongBalls() {
        Stats with = play(Map.of(TARGET_MAN, "target-man"));
        System.out.println(String.format(Locale.ROOT,
                "TAC66-11 long balls received by the target man: role %.0f of %.0f, none %.0f of %.0f",
                with.lofted[TARGET_MAN], with.receptions, none.lofted[TARGET_MAN], none.receptions));
        assertTrue(with.lofted[TARGET_MAN] / with.receptions > 1.15 * none.lofted[TARGET_MAN] / none.receptions,
                "role " + with.lofted[TARGET_MAN] + " vs none " + none.lofted[TARGET_MAN]);
    }
}
