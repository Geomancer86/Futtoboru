package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtLibrary;
import com.rndmodgames.futtoboru.match.ecs.ai.bt.BtTree;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Traits;
import com.rndmodgames.futtoboru.match.ecs.laws.LawsSystem;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Restart;
import com.rndmodgames.futtoboru.match.ecs.pitch.RestartType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.pitch.Vec3;

/**
 * TAC66-12: named set-piece takers and routines on ECS. A named corner taker takes the corners; a named man who has
 * left the field leaves it to the best by attribute; each routine sends the ball somewhere else; a named marker takes
 * his man; nobody named and no routine plays byte for byte as before (the routine trees in the library change
 * nothing), while names that are set go into the state hash. Seeded and headless.
 */
@Tag("slow")
class SetPieceTakersTest {

    private static final double HL = AiSystemsTest.PITCH.halfLength();
    private static final double HW = AiSystemsTest.PITCH.halfWidth();

    private static PhysicsParams params(BtLibrary trees) {
        PhysicsParams p = new PhysicsParams();
        p.ai.trees = trees;
        p.rules = RulesProfile.forSeason(1965);
        return p;
    }

    private static AiSystemsTest.Match match(long seed) {
        return new AiSystemsTest.Match(seed, TeamStyle.COMBINATION, TeamStyle.DRIBBLING, 45,
                params(BtLibrary.loadDefault()));
    }

    /** Sets one trait of the HOME man of original slot {@code slot}, every other skill average. */
    private static void trait(AiSystemsTest.Match m, int slot, String trait, double value) {
        int k = Arrays.asList(Traits.NAMES).indexOf(trait);
        for (Entity e : m.players) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == Team.HOME && b.slot == slot) {
                double[] t = new double[Traits.COUNT];
                Arrays.fill(t, 0.5);
                t[k] = value;
                e.add(new SkillComponent(0.5, 0.5, 0.5, 0.5, 0.5, 0.5, 0.5, t));
            }
        }
    }

    private static void routine(AiSystemsTest.Match m, String knob, int code) {
        m.home.setTactics(new TacticKnobs[] {TacticKnobs.of(Map.of(knob, (double) code), null, null, null)});
    }

    private static void award(AiSystemsTest.Match m, RestartType type, double fwd, double y, boolean direct) {
        int s = m.play.attackSign(Team.HOME);
        m.w.engine().getSystem(LawsSystem.class).award(new Restart(type, Team.HOME, new Vec3(s * fwd, y, 0), false,
                direct, true));
    }

    private static ActionRecord awaitKick(AiSystemsTest.Match m) {
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        for (int t = 0; t < 30 * 25; t++) {
            m.w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (r.team == Team.HOME.ordinal()
                        && (r.outcome == ActionRecord.KICKED || r.outcome == ActionRecord.THROWN)) {
                    return r;
                }
            }
        }
        throw new AssertionError("no home kick");
    }

    @Test
    void aNamedCornerTakerTakesTheCorners() {
        AiSystemsTest.Match m = match(3);
        trait(m, 8, "cornerKicks", 0.95); // the best corner kicker by the tree, not named
        m.w.runTicks(60);
        m.home.takers = new NamedTakers(2, -1, -1, -1, -1); // a back the tree's pool never picks
        award(m, RestartType.CORNER_KICK, HL, HW, false);
        m.w.tick();
        assertEquals(2, m.home.restartTaker, "the named man takes it");
        ActionRecord r = awaitKick(m);
        assertEquals(ActionIntent.CROSS, r.intent);
        assertEquals(m.home.restartTaker, 2);
    }

    @Test
    void anAbsentNamedTakerFallsBackToTheBestByAttribute() {
        AiSystemsTest.Match m = match(3);
        trait(m, 3, "cornerKicks", 0.95); // a half: the best of the side
        trait(m, 2, "cornerKicks", 0.9); // the named back
        m.w.runTicks(60);
        m.home.takers = new NamedTakers(2, -1, -1, -1, -1);
        m.home.substituted(2); // a substitute took his place: the man named has gone
        award(m, RestartType.CORNER_KICK, HL, HW, false);
        m.w.tick();
        assertEquals(3, m.home.restartTaker, "the best corner kicker on the field");
    }

    @Test
    void eachRoutineChangesTheDelivery() {
        int s;
        // corners: near post and far post, each every time
        AiSystemsTest.Match near = match(3);
        near.w.runTicks(60);
        routine(near, "cornerRoutine", 1);
        award(near, RestartType.CORNER_KICK, HL, HW, false);
        s = near.play.attackSign(Team.HOME);
        ActionRecord n = awaitKick(near);
        assertEquals(s * (HL - 5.5), n.targetX, 1e-6, "near post");
        assertEquals(2.0, n.targetY, 1e-6);

        AiSystemsTest.Match far = match(3);
        far.w.runTicks(60);
        routine(far, "cornerRoutine", 2);
        award(far, RestartType.CORNER_KICK, HL, HW, false);
        ActionRecord f = awaitKick(far);
        assertEquals(s * (HL - 6.0), f.targetX, 1e-6, "far post");
        assertEquals(-3.0, f.targetY, 1e-6);

        AiSystemsTest.Match shortCorner = match(3);
        shortCorner.w.runTicks(60);
        routine(shortCorner, "cornerRoutine", 3);
        award(shortCorner, RestartType.CORNER_KICK, HL, HW, false);
        ActionRecord sc = awaitKick(shortCorner);
        boolean played = sc.intent == ActionIntent.PASS && Math.abs(sc.targetX - s * (HL - 4.0)) < 1e-6
                && Math.abs(sc.targetY - 22.0) < 1e-6;
        boolean marked = sc.intent == ActionIntent.CROSS && Math.abs(sc.targetY - 2.0) < 1e-6;
        assertTrue(played || marked, "short, or the near post when marked: " + sc.intent + " " + sc.targetY);

        // free kicks 30 m out (direct): the base tree crosses; shoot shoots, work it passes, cross crosses
        assertEquals(ActionIntent.CROSS, freeKick(-1), "the base tree from 30 m");
        assertEquals(ActionIntent.SHOT, freeKick(1), "shoot");
        assertEquals(ActionIntent.CROSS, freeKick(2), "cross");
        assertEquals(ActionIntent.PASS, freeKick(3), "work it");

        // throw-ins 20 m from their goal line: the long throw goes into the goalmouth
        AiSystemsTest.Match base = match(5);
        base.w.runTicks(60);
        award(base, RestartType.THROW_IN, HL - 20, HW, false);
        ActionRecord b = awaitKick(base);
        AiSystemsTest.Match lng = match(5);
        lng.w.runTicks(60);
        routine(lng, "throwRoutine", 1);
        award(lng, RestartType.THROW_IN, HL - 20, HW, false);
        ActionRecord l = awaitKick(lng);
        assertEquals(ActionIntent.THROW_IN, l.intent);
        int ts = lng.play.attackSign(Team.HOME);
        assertEquals(ts * (HL - 6.0), l.targetX, 1e-6, "long throw to the near post");
        assertEquals(6.0, l.targetY, 1e-6);
        assertNotEquals(l.targetX, b.targetX, "the plain throw goes elsewhere");
    }

    private static ActionIntent freeKick(int code) {
        AiSystemsTest.Match m = match(9);
        m.w.runTicks(60);
        if (code > 0) {
            routine(m, "freeKickRoutine", code);
        }
        award(m, RestartType.FREE_KICK, HL - 30, 6, true);
        return awaitKick(m).intent;
    }

    @Test
    void aNamedMarkerTakesHisManFirst() {
        AiSystemsTest.Match m = match(7);
        m.home.takers = new NamedTakers(-1, -1, -1, 4, 6); // the centre half on their outside right
        m.w.runTicks(3);
        DecisionSystem ds = m.w.engine().getSystem(DecisionSystem.class);
        assertEquals(6, ds.dutySlot(Team.HOME.ordinal(), 4));
        assertNotEquals(6, ds.dutySlot(Team.HOME.ordinal(), 5), "nobody else has him");
    }

    @Test
    void nobodyNamedAndNoRoutinePlaysAsBeforeAndNamesGoIntoTheHash() {
        List<BtTree> base = new ArrayList<>();
        for (BtTree t : BtLibrary.loadDefault().trees()) {
            if (t.routine == 0) {
                base.add(t);
            }
        }
        assertEquals(10, base.size());
        AiSystemsTest.Match a = new AiSystemsTest.Match(21, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 1.5,
                params(new BtLibrary(base)));
        AiSystemsTest.Match b = new AiSystemsTest.Match(21, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 1.5,
                params(BtLibrary.loadDefault()));
        b.home.takers = NamedTakers.NONE;
        while (!a.play.fullTime()) {
            a.w.tick();
            b.w.tick();
            assertEquals(a.w.stateHash(), b.w.stateHash(), "tick " + a.w.tickCount());
        }
        // names that are set go into the hash
        AiSystemsTest.Match c = match(4);
        AiSystemsTest.Match d = match(4);
        d.home.takers = new NamedTakers(9, 9, 9, -1, -1);
        c.w.tick();
        d.w.tick();
        assertNotEquals(c.w.stateHash(), d.w.stateHash());
    }
}
