package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtCompiler;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtLibrary;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Restart;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.pitch.Vec3;

/**
 * B-06H stage 2 drills (MATCH_AI_HYBRID 5, 12): S2-03 the kick-off and throw-in trees play the pre-tree match
 * exactly; S2-04 the corner (taker and positions by rating, two balls); S2-05 the indirect free kick near goal and the
 * retreat; S2-06 the penalty era gate (1888 built-in) and the keeper's permitted advance (1891); S2-07 the 1888
 * keeper bounces the ball with space.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class SetPieceTreesTest {

    private static final double HL = AiSystemsTest.PITCH.halfLength();
    private static final double HW = AiSystemsTest.PITCH.halfWidth();
    private static final double YARD = 0.9144;

    private static final String KICK_OFF = "{\"id\":\"kick_off\",\"when\":{\"restart\":\"KICK_OFF\",\"side\":\"for\"},"
            + "\"taker_tree\":{\"act\":\"take:kickOff\"},\"others_tree\":{\"act\":\"holdPosition\"}}";
    private static final String THROW_IN = "{\"id\":\"throw_in\",\"when\":{\"restart\":\"THROW_IN\",\"side\":\"for\"},"
            + "\"taker_tree\":{\"act\":\"take:throwIn\"},\"others_tree\":{\"act\":\"holdPosition\"}}";

    private static PhysicsParams params(BtLibrary trees, int season) {
        PhysicsParams p = new PhysicsParams();
        p.ai.trees = trees;
        p.rules = RulesProfile.forSeason(season);
        return p;
    }

    @Test
    void kickOffAndThrowInTreesPlayThePreTreeMatchExactly() {
        BtLibrary two = new BtLibrary(List.of(BtCompiler.compile(KICK_OFF), BtCompiler.compile(THROW_IN)));
        AiSystemsTest.Match a = new AiSystemsTest.Match(21, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 4,
                params(BtLibrary.NONE, 1888));
        AiSystemsTest.Match b = new AiSystemsTest.Match(21, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 4,
                params(two, 1888));
        int throwIns = 0;
        ActionSystem actions = b.w.engine().getSystem(ActionSystem.class);
        while (!a.play.fullTime()) {
            a.w.tick();
            b.w.tick();
            assertEquals(a.ball.x, b.ball.x, 0, "ball x at tick " + a.w.tickCount());
            assertEquals(a.ball.y, b.ball.y, 0, "ball y at tick " + a.w.tickCount());
            for (int k = 0; k < actions.recordCount(); k++) {
                throwIns += actions.record(k).outcome == ActionRecord.THROWN ? 1 : 0;
            }
        }
        assertEquals(a.play.homeGoals, b.play.homeGoals);
        assertEquals(a.play.awayGoals, b.play.awayGoals);
        assertTrue(throwIns > 0, "throw-ins were taken through the tree");
    }

    /** Skills: every man average but the given trait set to {@code high} on the given (team, slot) men. */
    private static void skill(AiSystemsTest.Match m, Team team, int slot, double kicking, int trait, double value) {
        for (Entity e : m.players) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == team && b.slot == slot) {
                SkillComponent old = e.getComponent(SkillComponent.class);
                double[] t = new double[Traits.COUNT];
                Arrays.fill(t, 0.5);
                if (old != null) {
                    t = new double[] {old.jumping, old.courage, old.determination, old.leadership, old.perception,
                            old.positioning, old.teamwork, old.longShots, old.trickShots, old.oneTwos, old.freeKicks,
                            old.cornerKicks, old.penaltyKicks, old.throwIns, old.marking, old.areaControl,
                            old.punching, old.rushingOut, old.areaPositioning, old.sense};
                }
                t[trait] = value;
                double head = old != null ? old.heading : 0.5;
                e.add(new SkillComponent(kicking, 0.5, trait < 0 ? value : head, 0.5, 0.5, 0.5, 0.5, t));
            }
        }
    }

    private static void heading(AiSystemsTest.Match m, Team team, int slot, double value) {
        for (Entity e : m.players) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == team && b.slot == slot) {
                double[] t = new double[Traits.COUNT];
                Arrays.fill(t, 0.5);
                e.add(new SkillComponent(0.5, 0.5, value, 0.5, 0.5, 0.5, 0.5, t));
            }
        }
    }

    private static int index(String trait) {
        return Arrays.asList(Traits.NAMES).indexOf(trait);
    }

    private static BrainComponent brain(AiSystemsTest.Match m, Team team, int slot) {
        for (Entity e : m.players) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == team && b.slot == slot) {
                return e.getComponent(BrainComponent.class);
            }
        }
        throw new AssertionError("no player " + team + " " + slot);
    }

    private static ActionRecord awaitKick(AiSystemsTest.Match m, Team team, int maxTicks) {
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        for (int t = 0; t < maxTicks; t++) {
            m.w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (r.team == team.ordinal() && (r.outcome == ActionRecord.KICKED || r.outcome == ActionRecord.THROWN)) {
                    return r;
                }
            }
        }
        throw new AssertionError("no kick by " + team + " in " + maxTicks + " ticks");
    }

    @Test
    void aCornerGoesToTheBestKickerAndItsBallToAPostManPickedByRating() {
        AiSystemsTest.Match m = new AiSystemsTest.Match(3, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45,
                params(BtLibrary.loadDefault(), 1888));
        heading(m, Team.HOME, 1, 0.95); // a back: the best header goes to the near post
        skill(m, Team.HOME, 8, 0.5, index("cornerKicks"), 0.95); // a forward far from the flag still takes it
        skill(m, Team.HOME, 4, 0.5, index("jumping"), 0.9); // a half: the best jumper to the far post
        m.w.runTicks(60);
        int s = m.play.attackSign(Team.HOME);
        m.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.CORNER_KICK, Team.HOME,
                new Vec3(s * HL, HW, 0), false, false, true));
        m.w.tick();
        assertEquals(8, m.home.restartTaker, "the best corner kicker among forwards and halves");
        assertEquals(0, brain(m, Team.HOME, 1).btSpot, "best header: near post");
        assertEquals(1, brain(m, Team.HOME, 4).btSpot, "best jumper: far post");
        assertTrue(brain(m, Team.AWAY, 0).btSpot < 0, "the keeper is never sent to a post");
        ActionRecord r = awaitKick(m, Team.HOME, 30 * 20);
        assertEquals(ActionIntent.CROSS, r.intent);
        boolean near = Math.abs(r.targetX - s * (HL - 5.5)) < 1e-6 && Math.abs(r.targetY - 2.0) < 1e-6;
        boolean far = Math.abs(r.targetX - s * (HL - 6.0)) < 1e-6 && Math.abs(r.targetY + 3.0) < 1e-6;
        assertTrue(near || far, "to a post: " + r.targetX + ", " + r.targetY);
    }

    @Test
    void anIndirectFreeKickNearGoalIsLiftedIntoTheGoalmouthAndTheOtherSideStandsSixYardsOff() {
        int crosses = 0;
        int closest = 0;
        for (long seed : new long[] {5, 9, 13}) {
            AiSystemsTest.Match m = new AiSystemsTest.Match(seed, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45,
                    params(BtLibrary.loadDefault(), 1888));
            m.w.runTicks(60);
            int s = m.play.attackSign(Team.HOME);
            double sx = s * (HL - 22);
            double sy = 6;
            m.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.FREE_KICK, Team.HOME,
                    new Vec3(sx, sy, 0), true, false, true));
            ActionRecord r = awaitKick(m, Team.HOME, 30 * 20);
            crosses += r.intent == ActionIntent.CROSS ? 1 : 0;
            boolean goalmouth = Math.abs(r.targetX - s * (HL - 6)) < 1e-6 || Math.abs(r.targetX - s * (HL - 7)) < 1e-6;
            assertTrue(goalmouth, "seed " + seed + ": into the goalmouth: " + r.targetX);
            for (Entity e : m.players) {
                BodyComponent b = e.getComponent(BodyComponent.class);
                if (b.team == Team.AWAY && Math.hypot(b.x - sx, b.y - sy) < 6 * YARD - 1.0) {
                    closest++;
                }
            }
        }
        assertEquals(3, crosses, "every indirect kick near goal is crossed");
        assertTrue(closest <= 1, closest + " defenders inside six yards at the kick");
    }

    @Test
    void penaltiesFollowTheEraGateAndTheKeeperStaysNearHisLine() {
        // 1888: no penalty law; an awarded one (a tool) falls back to the built-in kick
        AiSystemsTest.Match old = new AiSystemsTest.Match(4, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45,
                params(BtLibrary.loadDefault(), 1888));
        old.w.runTicks(60);
        int s0 = old.play.attackSign(Team.HOME);
        old.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.PENALTY_KICK, Team.HOME,
                new Vec3(s0 * (HL - 12 * YARD), 0, 0), false, true, true));
        assertEquals(ActionIntent.SHOT, awaitKick(old, Team.HOME, 30 * 20).intent, "the built-in penalty");
        // 1891: the tree; the keeper stands at most six yards off his line
        AiSystemsTest.Match m = new AiSystemsTest.Match(4, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45,
                params(BtLibrary.loadDefault(), 1891));
        m.w.runTicks(60);
        int s = m.play.attackSign(Team.HOME);
        m.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.PENALTY_KICK, Team.HOME,
                new Vec3(s * (HL - 12 * YARD), 0, 0), false, true, true));
        ActionRecord r = awaitKick(m, Team.HOME, 30 * 20);
        assertEquals(ActionIntent.SHOT, r.intent);
        for (Entity e : m.players) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == Team.AWAY && b.slot == 0) {
                double out = HL - s * b.x;
                assertTrue(out <= 6 * YARD + 0.5, "keeper " + out + " m off his line");
            }
        }
    }

    @Test
    void theKeeperOf1888BouncesTheBallWithSpaceOnlyWithTheTree() {
        assertTrue(bounces(BtLibrary.loadDefault()) > 0, "the 1888 keeper walks the ball out with a bounce");
        assertEquals(0, bounces(BtLibrary.NONE), "the built-in keeper never bounced");
    }

    private static int bounces(BtLibrary trees) {
        int n = 0;
        for (long seed : new long[] {6, 7}) { // ENG-FIX1 (ecs-0.37): re-found, seed 4 no longer bounces (ENG-TEAM1: 8)
            AiSystemsTest.Match m = new AiSystemsTest.Match(seed, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 10,
                    params(trees, 1888));
            ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
            while (!m.play.fullTime()) {
                m.w.tick();
                for (int k = 0; k < actions.recordCount(); k++) {
                    n += actions.record(k).outcome == ActionRecord.BOUNCED ? 1 : 0;
                }
            }
        }
        return n;
    }
}
