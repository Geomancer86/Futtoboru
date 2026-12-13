package com.rndmodgames.futtoboru.match.ecs.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.HashMap;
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
 * TAC66-27: planned set pieces on ECS, by effect over many seeded corners. A near-post routine (with its late run)
 * puts more first contacts at the near post than the far-post routine; a routine against none changes how often a
 * corner ends in a shot, in the expected direction but not to a sure thing; the defending side's set-up changes
 * where its men stand; an 1888 match with no routine and no set-up plays bit for bit with or without the new trees.
 * Seeded and headless; placeholder numbers (D30).
 */
@Tag("slow")
class PlannedSetPiecesTest {

    private static final double HL = AiSystemsTest.PITCH.halfLength();
    private static final double HW = AiSystemsTest.PITCH.halfWidth();
    private static final int TRIALS = Integer.getInteger("trials", 100);
    private static final int HZ = 30;
    /** A corner's shot from beyond this far out is from the edge of the box, m. */
    private static final double EDGE_M = 14;
    /** The six-yard box's depth, with half a metre for a man standing on its line, m. */
    private static final double SIX_YARD_M = 6.0;

    private static PhysicsParams params(BtLibrary trees, int season) {
        PhysicsParams p = new PhysicsParams();
        p.ai.trees = trees;
        p.rules = RulesProfile.forSeason(season);
        return p;
    }

    private static TacticKnobs knobs(String knob, int code) {
        Map<String, Double> m = new HashMap<>();
        if (code > 0) {
            m.put(knob, (double) code);
        }
        return TacticKnobs.of(m, null, null, null);
    }

    /**
     * The HOME men the routines want: a corner kicker (the inside right), a header (the centre forward, near post), a
     * header who jumps (the inside left, far post) and a shot (the outside right, the edge of the box); every other
     * skill average.
     */
    static void cornerMen(AiSystemsTest.Match m) {
        man(m, 7, 1.0, 0.95, 0.5, Map.of("cornerKicks", 0.95));
        man(m, 8, 0.5, 0.5, 0.9, Map.of());
        man(m, 9, 0.5, 0.5, 0.75, Map.of("jumping", 0.9));
        man(m, 6, 0.5, 0.5, 0.5, Map.of("longShots", 0.9));
    }

    private static void man(AiSystemsTest.Match m, int slot, double kicking, double technique, double heading,
            Map<String, Double> traits) {
        for (Entity e : m.players) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.team == Team.HOME && b.slot == slot) {
                double[] t = new double[Traits.COUNT];
                Arrays.fill(t, 0.5);
                traits.forEach((k, v) -> t[Arrays.asList(Traits.NAMES).indexOf(k)] = v);
                e.add(new SkillComponent(kicking, technique, heading, 0.5, 0.5, 0.5, 0.5, t));
            }
        }
    }

    /** What came of one corner. */
    private record Corner(boolean nearContact, boolean contact, boolean shot, boolean fromEdge) {
    }

    /**
     * One corner for HOME, from the flag on the side {@code seed} picks: the first man to play the ball after the kick
     * (either side) and whether HOME shot (a kick or a header at goal) within six seconds of the kick, and from where
     * (beyond 14 m of the goal line: from the edge of the box). The routine
     * and set-up are set once the sides are on the field; the taker is good enough to reach the far post.
     */
    private static Corner corner(long seed, int routine, int defence) {
        AiSystemsTest.Match m = new AiSystemsTest.Match(seed, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 45,
                params(BtLibrary.loadDefault(), 1965));
        cornerMen(m);
        m.w.runTicks(60);
        m.home.setTactics(new TacticKnobs[] {knobs("cornerRoutine", routine)});
        m.away.setTactics(new TacticKnobs[] {knobs("cornerDefence", defence)});
        int s = m.play.attackSign(Team.HOME);
        double flag = seed % 2 == 0 ? HW : -HW;
        m.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.CORNER_KICK, Team.HOME,
                new Vec3(s * HL, flag, 0), false, false, true));
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        long kicked = -1;
        int kicker = -1;
        boolean contact = false;
        boolean near = false;
        boolean shot = false;
        boolean fromEdge = false;
        for (int t = 0; t < 40 * HZ; t++) {
            m.w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                ActionRecord r = actions.record(k);
                if (kicked < 0) {
                    if (r.team == Team.HOME.ordinal() && r.outcome == ActionRecord.KICKED) {
                        kicked = m.w.tickCount();
                        kicker = r.actor;
                    }
                    continue;
                }
                if (!contact && r.actor != kicker) {
                    contact = true;
                    // at the near post: within 8 m of the goal line, 2 m or more toward the flag from the goal's middle
                    near = Math.abs(r.beforeX - s * HL) <= 8 && r.beforeY * Math.signum(flag) >= 2;
                }
                if (r.team == Team.HOME.ordinal() && ((r.outcome == ActionRecord.KICKED && r.intent == ActionIntent.SHOT)
                        || (r.outcome == ActionRecord.HEADED && r.targetX * s >= HL - 1.5 && Math.abs(r.targetY) < 5.2))) {
                    shot = true;
                    fromEdge = Math.abs(r.beforeX - s * HL) > EDGE_M;
                }
            }
            if (kicked >= 0 && (m.w.tickCount() - kicked > 6L * HZ || shot)) {
                break;
            }
        }
        assertTrue(kicked >= 0, "the corner was taken, seed " + seed);
        return new Corner(near, contact, shot, fromEdge);
    }

    private static int[] tally(int routine, int defence) {
        int near = 0;
        int contacts = 0;
        int shots = 0;
        int edge = 0;
        for (int seed = 1; seed <= TRIALS; seed++) {
            Corner c = corner(seed, routine, defence);
            near += c.nearContact() ? 1 : 0;
            contacts += c.contact() ? 1 : 0;
            shots += c.shot() ? 1 : 0;
            edge += c.fromEdge() ? 1 : 0;
        }
        return new int[] {near, contacts, shots, edge};
    }

    @Test
    void theNearPostRoutineWinsMoreFirstContactsAtTheNearPostThanTheFarPost() {
        int[] nearPost = tally(1, 0);
        int[] farPost = tally(2, 0);
        System.out.printf("near-post routine: %d/%d near; far-post routine: %d/%d near%n", nearPost[0], nearPost[1],
                farPost[0], farPost[1]);
        assertTrue(nearPost[0] > farPost[0] + TRIALS / 10, "near " + nearPost[0] + " vs far " + farPost[0]);
    }

    /**
     * The edge-of-the-box routine against none: the corner's shot moves out to the edge of the box (a larger share of
     * corners end in a shot from beyond 14 m), while the share of corners ending in any shot stays well short of a
     * sure thing.
     */
    @Test
    void aRoutineChangesTheCornerShotShareButIsNoSureThing() {
        int[] none = tally(0, 0);
        int[] edge = tally(4, 0);
        System.out.printf("corners ending in a shot: none %d (%d from the edge), edge routine %d (%d from the edge) of %d%n",
                none[2], none[3], edge[2], edge[3], TRIALS);
        assertTrue(edge[3] >= none[3] + 3, "the edge routine shoots from the edge more: " + edge[3] + " vs " + none[3]);
        assertTrue(edge[2] < 0.6 * TRIALS && none[2] < 0.6 * TRIALS, "no sure thing: " + edge[2] + ", " + none[2]);
    }

    @Test
    void theDefendingSetUpChangesWhereItsMenStand() {
        // the engine plays both set-ups; the sheet gates them off until they let in fewer shots than as usual
        double[] plain = goalmouthMen(0);
        double[] zonal = goalmouthMen(1);
        double[] man = goalmouthMen(2);
        System.out.printf("away men in the six-yard box: plain %.0f, zonal %.0f, man %.0f; marking gap plain %.1f, "
                + "zonal %.1f, man %.1f%n", plain[0], zonal[0], man[0], plain[1], zonal[1], man[1]);
        assertTrue(zonal[0] > plain[0], "zonal fills the six-yard box");
        assertTrue(man[1] < plain[1], "man for man stands closer to the attackers: " + man[1] + " vs " + plain[1]);
    }

    /**
     * Just as HOME's corner is struck: AWAY's outfielders in the six-yard box, and the mean distance from each HOME
     * outfielder within 18 m of the goal line to the nearest AWAY outfielder (how tightly the attackers are marked).
     */
    private static double[] goalmouthMen(int defence) {
        AiSystemsTest.Match m = new AiSystemsTest.Match(11, TeamStyle.COMBINATION, TeamStyle.COMBINATION, 45,
                params(BtLibrary.loadDefault(), 1965));
        cornerMen(m);
        m.w.runTicks(60);
        m.away.setTactics(new TacticKnobs[] {knobs("cornerDefence", defence)});
        int s = m.play.attackSign(Team.HOME);
        m.w.engine().getSystem(LawsSystem.class).award(new Restart(RestartType.CORNER_KICK, Team.HOME,
                new Vec3(s * HL, HW, 0), false, false, true));
        ActionSystem actions = m.w.engine().getSystem(ActionSystem.class);
        boolean kicked = false;
        for (int t = 0; t < 30 * HZ && !kicked; t++) {
            m.w.tick();
            for (int k = 0; k < actions.recordCount(); k++) {
                kicked |= actions.record(k).team == Team.HOME.ordinal()
                        && actions.record(k).outcome == ActionRecord.KICKED;
            }
        }
        assertTrue(kicked, "the corner was taken");
        int inSix = 0;
        double gap = 0;
        int counted = 0;
        for (Entity e : m.players) {
            BodyComponent b = e.getComponent(BodyComponent.class);
            if (b.slot == 0) {
                continue;
            }
            double out = Math.abs(b.x - s * HL);
            if (b.team == Team.AWAY && out < SIX_YARD_M && Math.abs(b.y) < 9.2) {
                inSix++;
            }
            if (b.team == Team.HOME && out < 18 && Math.abs(b.y) < 20) {
                double best = Double.MAX_VALUE;
                for (Entity o : m.players) {
                    BodyComponent ob = o.getComponent(BodyComponent.class);
                    if (ob.team == Team.AWAY && ob.slot != 0) {
                        best = Math.min(best, Math.hypot(ob.x - b.x, ob.y - b.y));
                    }
                }
                gap += best;
                counted++;
            }
        }
        return new double[] {inSix, counted == 0 ? 99 : gap / counted};
    }

    @Test
    void an1888MatchPlaysAsBeforeWithTheNewTrees() {
        java.util.List<BtTree> old = new java.util.ArrayList<>();
        for (BtTree t : BtLibrary.loadDefault().trees()) {
            if (!t.id.equals("corner_for_edge") && !t.id.startsWith("corner_against_")) {
                old.add(t);
            }
        }
        assertEquals(BtLibrary.loadDefault().trees().size() - 3, old.size());
        AiSystemsTest.Match a = new AiSystemsTest.Match(27, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 1.5,
                params(new BtLibrary(old), 1888));
        AiSystemsTest.Match b = new AiSystemsTest.Match(27, TeamStyle.DRIBBLING, TeamStyle.COMBINATION, 1.5,
                params(BtLibrary.loadDefault(), 1888));
        while (!a.play.fullTime()) {
            a.w.tick();
            b.w.tick();
            assertEquals(a.w.stateHash(), b.w.stateHash(), "tick " + a.w.tickCount());
        }
    }
}
