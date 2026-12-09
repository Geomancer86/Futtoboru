package com.rndmodgames.futtoboru.match.ecs.events;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.FrameMember;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** EV-POST: the woodwork, near misses and big saves from scripted shots, and the woodwork seen in a real world. */
class ChanceDetectorTest {

    private static final PitchGeometry G = new PitchGeometry(PitchParams.defaults1888());
    private static final double R = new PhysicsParams().ballRadiusM;
    private static final double HL = G.halfLength();
    private static final double MOUTH = G.goalMouthHalfWidth();
    private static final double BAR = G.crossbarUndersideZ();
    private static final int SHOOTER = MatchEvent.ref(0, 9);
    private static final int KEEPER = MatchEvent.ref(1, 0);

    private final MatchEventLog log = new MatchEventLog(30, 45, -1, 0);
    /** home attacks the east goal (+x), away the west */
    private final ChanceDetector d = new ChanceDetector(log, HL, MOUTH, BAR, R, team -> team == 0 ? 1 : -1);

    private List<MatchEvent> of(MatchEventType type) {
        return log.of(type);
    }

    @Test
    void aShotOffThePostAndOneOffTheBar() {
        d.shot();
        d.woodwork(100, HL - 0.2, MOUTH + 0.05, FrameMember.NORTH_POST.ordinal(), 0, SHOOTER, 0, SHOOTER, true);
        MatchEvent post = of(MatchEventType.WOODWORK).get(0);
        assertEquals(Team.HOME, post.side());
        assertEquals(SHOOTER, post.actor());
        assertEquals(-1, post.other());
        assertFalse(post.hitBar());
        assertTrue(post.nearThing());
        assertEquals(MatchEventLevel.KEY, post.level());

        d.woodwork(101, HL - 0.2, 0, FrameMember.CROSSBAR.ordinal(), 0, SHOOTER, 0, SHOOTER, true);
        assertEquals(1, log.size(), "once per flight: the rebound off the bar a tick later is the same chance");
        d.touched();
        d.woodwork(400, HL - 0.2, 0, FrameMember.CROSSBAR.ordinal(), 0, SHOOTER, 0, SHOOTER, true);
        MatchEvent bar = of(MatchEventType.WOODWORK).get(1);
        assertTrue(bar.hitBar(), "struck the bar");
    }

    @Test
    void theAwaySideAtTheWestGoalAndAKeeperTippingItOnto() {
        d.woodwork(50, -HL + 0.2, -MOUTH, FrameMember.SOUTH_POST.ordinal(), 1, MatchEvent.ref(1, 8), 1,
                MatchEvent.ref(1, 8), true);
        assertEquals(Team.AWAY, of(MatchEventType.WOODWORK).get(0).side());
        d.touched();
        // the home shot, the away keeper's fingertips, then the bar: the shooter's chance, the keeper turned it over
        d.woodwork(90, HL - 0.2, 0, FrameMember.CROSSBAR.ordinal(), 1, KEEPER, 0, SHOOTER, true);
        MatchEvent tipped = of(MatchEventType.WOODWORK).get(1);
        assertEquals(Team.HOME, tipped.side());
        assertEquals(SHOOTER, tipped.actor());
        assertEquals(KEEPER, tipped.other());
    }

    @Test
    void aDeadBallOrAHitFromBehindTheGoalIsNoChance() {
        d.woodwork(10, HL - 0.2, 0, FrameMember.CROSSBAR.ordinal(), 0, SHOOTER, 0, SHOOTER, false);
        d.woodwork(20, HL + 0.3, MOUTH, FrameMember.NORTH_POST.ordinal(), 0, SHOOTER, -1, -1, true);
        assertEquals(0, log.size());
    }

    @Test
    void justWideAndJustOverAreNearMissesButNotAWildOne() {
        d.shot();
        d.outOfPlay(100, HL + 0.05, MOUTH + 0.4, 0.5, 0, SHOOTER);
        MatchEvent wide = of(MatchEventType.NEAR_MISS).get(0);
        assertFalse(wide.missOver());
        assertEquals(40, wide.missCm());
        assertEquals(SHOOTER, wide.actor());
        assertEquals(MatchEventLevel.EXTENDED, wide.level());

        d.shot();
        d.outOfPlay(200, HL + 0.05, 1.0, BAR + R + 0.3, 0, SHOOTER);
        MatchEvent over = of(MatchEventType.NEAR_MISS).get(1);
        assertTrue(over.missOver());
        assertEquals(30, over.missCm());

        d.shot();
        d.outOfPlay(300, HL + 0.05, MOUTH + 3, 0.3, 0, SHOOTER); // a wild one
        d.outOfPlay(310, HL + 0.05, 1.0, BAR + R + 2.5, 0, SHOOTER); // into the crowd
        d.outOfPlay(320, -HL - 0.05, 0.5, 0.3, 0, SHOOTER); // over his own goal line: not his chance
        d.outOfPlay(330, 10, 34.5, 0.3, 0, SHOOTER); // over a touchline
        d.outOfPlay(340, HL + 0.05, MOUTH + 0.2, 0.3, -1, -1); // no shot pending
        assertEquals(2, of(MatchEventType.NEAR_MISS).size());
    }

    @Test
    void offTheWoodworkAndOutIsNotAlsoANearMiss() {
        d.shot();
        d.woodwork(100, HL - 0.2, MOUTH, FrameMember.NORTH_POST.ordinal(), 0, SHOOTER, 0, SHOOTER, true);
        d.outOfPlay(103, HL + 0.05, MOUTH + 0.3, 0.2, 0, SHOOTER);
        assertEquals(0, of(MatchEventType.NEAR_MISS).size());
        d.shot();
        d.outOfPlay(203, HL + 0.05, MOUTH + 0.3, 0.2, 0, SHOOTER);
        assertEquals(1, of(MatchEventType.NEAR_MISS).size());
    }

    private static ActionRecord keeperTouch(double x, double y, double z, double vx, double vy, double vz) {
        ActionRecord r = new ActionRecord();
        r.team = 1; // the away keeper defends the east goal
        r.actor = 11;
        r.outcome = ActionRecord.PARRIED;
        r.beforeX = x;
        r.beforeY = y;
        r.beforeZ = z;
        r.beforeVx = vx;
        r.beforeVy = vy;
        r.beforeVz = vz;
        return r;
    }

    @Test
    void aBigSaveIsAHardShotThatWasGoingIn() {
        assertTrue(d.bigSave(keeperTouch(HL - 8, 0.5, 0.4, 20, 0, 1)), "hard and on target");
        assertFalse(d.bigSave(keeperTouch(HL - 8, 0.5, 0.4, 8, 0, 0)), "too soft");
        assertFalse(d.bigSave(keeperTouch(HL - 8, 0, 0.4, 20, 10, 0)), "going wide");
        assertFalse(d.bigSave(keeperTouch(HL - 8, 0, 0.4, 20, 0, 12)), "going over");
        assertFalse(d.bigSave(keeperTouch(HL - 8, 0, 0.4, -20, 0, 0)), "going away from his goal");
        ActionRecord home = keeperTouch(-HL + 6, 0, 0.3, -18, 0, 0.5);
        home.team = 0;
        assertTrue(d.bigSave(home), "the home keeper at the west goal");
    }

    /** The real ball system and laws: a ball fired at the bar in play is one WOODWORK of the bar, nothing more. */
    @Test
    void aBallFiredAtTheBarInARealWorldIsSeen() {
        PhysicsParams p = new PhysicsParams();
        MatchWorld w = new MatchWorld(p, new UniformPitch(Surface.DRY, 0), RandomSource.seeded(3).fork("match:post"));
        MatchSystems.installSimulation(w, G);
        Entity ball = w.spawn(SpawnRole.BALL);
        BallComponent b = BallComponent.atRest(HL - 6, 0, p.ballDryMassKg);
        ball.add(b);
        PlayStateComponent play = PlayStateComponent.attach(ball, new MatchEnds(Team.HOME), Team.HOME, 45, p.tickHz);
        play.started = true;
        play.phase = PlayStateComponent.IN_PLAY;
        MatchEventDetector det = new MatchEventDetector(w, G, ball, play, null, 45, p.ballDryMassKg);
        int sign = play.attackSign(Team.HOME);
        b.x = sign * (HL - 6);
        b.z = G.crossbarCentreZ() - R;
        b.vx = sign * 25;
        b.vz = 1.2; // about level with the bar's axis when it gets there (gravity over ~0.25 s)
        b.state = BallComponent.AIR;
        for (int t = 0; t < 30; t++) {
            w.tick();
            det.afterTick();
        }
        List<MatchEvent> hits = det.log().of(MatchEventType.WOODWORK);
        assertEquals(1, hits.size(), det.log().events().toString());
        assertTrue(hits.get(0).hitBar(), hits.get(0).toString());
        assertEquals(Team.HOME, hits.get(0).side());
    }
}
