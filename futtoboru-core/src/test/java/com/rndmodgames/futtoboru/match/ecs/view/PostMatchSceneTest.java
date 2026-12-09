package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;

/** ANIM-04: the full-time scene's timeline, cheers, exit and independence from the simulation (headless). */
class PostMatchSceneTest {

    private final PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());

    private PostMatchScene scene() {
        PostMatchScene s = new PostMatchScene(pitch);
        s.setHomeSide(-1);
        return s;
    }

    private PostMatchScene.Placement at(PostMatchScene s, SpawnRole who, int slot, double t) {
        PostMatchScene.Placement p = new PostMatchScene.Placement();
        s.place(who, slot, 10, 5, t, p);
        return p;
    }

    @Test
    void phasesRunInOrderAndTheSceneEnds() {
        PostMatchScene s = scene();
        assertEquals(PostMatchScene.Phase.GATHER, s.phase());
        s.advance(PostMatchScene.cheersStart() + 0.01);
        assertEquals(PostMatchScene.Phase.CHEERS, s.phase());
        s.advance(PostMatchScene.handshakeStart() - s.time() + 0.01);
        assertEquals(PostMatchScene.Phase.HANDSHAKE, s.phase());
        s.advance(PostMatchScene.HANDSHAKE_SECONDS);
        assertEquals(PostMatchScene.Phase.WALK_OFF, s.phase());
        s.advance(PostMatchScene.totalSeconds());
        assertFalse(s.active());
        assertEquals(PostMatchScene.Phase.DONE, s.phase());
        assertTrue(PostMatchScene.totalSeconds() < 12, "a few seconds of view time");
    }

    @Test
    void threeCheersHappenInOrderWithArmsUpThenDown() {
        int ups = 0;
        int last = -1;
        boolean was = false;
        for (double t = 0; t < PostMatchScene.totalSeconds(); t += 0.01) {
            boolean up = PostMatchScene.armsUp(t);
            if (up && !was) {
                ups++;
                int n = PostMatchScene.cheerNumber(t);
                assertEquals(last + 1, n, "cheers come in order");
                last = n;
            }
            was = up;
        }
        assertEquals(3, ups);
        // a man cheers (celebrate pose) exactly while the arms are up, facing his opponents
        PostMatchScene s = scene();
        double t = PostMatchScene.cheersStart() + 0.1;
        PostMatchScene.Placement home = at(s, SpawnRole.HOME_PLAYER, 3, t);
        PostMatchScene.Placement away = at(s, SpawnRole.AWAY_PLAYER, 3, t);
        assertTrue(home.cheering && away.cheering);
        assertEquals(0, home.heading, 1e-9);
        assertEquals(Math.PI, away.heading, 1e-9);
        assertTrue(home.x < 0 && away.x > 0, "two lines facing each other");
        assertFalse(at(s, SpawnRole.HOME_PLAYER, 3, PostMatchScene.cheersStart() + 0.7).cheering);
        assertFalse(at(s, SpawnRole.HOME_PLAYER, 3, 0.2).cheering, "no cheering before the lines form");
        assertFalse(at(s, SpawnRole.OFFICIAL, 0, t).cheering);
    }

    @Test
    void captainsMeetAtTheCentre() {
        PostMatchScene s = scene();
        double t = PostMatchScene.walkStart() - 0.01;
        PostMatchScene.Placement h = at(s, SpawnRole.HOME_PLAYER, PostMatchScene.CAPTAIN_SLOT, t);
        PostMatchScene.Placement a = at(s, SpawnRole.AWAY_PLAYER, PostMatchScene.CAPTAIN_SLOT, t);
        assertEquals(-PostMatchScene.HANDSHAKE_GAP_M, h.x, 1e-9);
        assertEquals(PostMatchScene.HANDSHAKE_GAP_M, a.x, 1e-9);
        assertEquals(0, h.y, 1e-9);
    }

    @Test
    void everybodyEndsOffThePitchAndTrainersFollow() {
        PostMatchScene s = scene();
        double end = PostMatchScene.totalSeconds();
        for (SpawnRole who : new SpawnRole[] { SpawnRole.HOME_PLAYER, SpawnRole.AWAY_PLAYER }) {
            for (int slot = 0; slot < 11; slot++) {
                PostMatchScene.Placement p = at(s, who, slot, end);
                assertTrue(Math.abs(p.y) > pitch.halfWidth() || Math.abs(p.x) > pitch.halfLength(), who + " " + slot);
                assertEquals(0, p.vx + p.vy, 0);
            }
        }
        for (int o = 0; o < 3; o++) {
            PostMatchScene.Placement p = at(s, SpawnRole.OFFICIAL, o, end);
            assertTrue(Math.abs(p.y) > pitch.halfWidth());
        }
        for (int team = 0; team < 2; team++) {
            PostMatchScene.Placement p = new PostMatchScene.Placement();
            s.placeTrainer(team, 7, pitch.halfWidth() + 1, end, p);
            assertTrue(Math.abs(p.y) > pitch.halfWidth());
        }
        // players leave before the officials set off
        double early = PostMatchScene.walkStart() + 0.4;
        PostMatchScene.Placement player = at(s, SpawnRole.HOME_PLAYER, 0, early);
        assertTrue(player.vx != 0 || player.vy != 0);
        assertEquals(0, at(s, SpawnRole.OFFICIAL, 0, early).vx, 0);
    }

    @Test
    void skipEndsTheSceneAtOnceAndOverridesStop() {
        PostMatchScene s = scene();
        s.advance(1);
        assertTrue(s.active());
        s.skip();
        assertFalse(s.active());
        s.advance(1);
        assertFalse(s.active());
        assertEquals(PostMatchScene.totalSeconds(), s.time(), 0);
        assertFalse(s.override(0, new ActorSprites.Pose()));
    }

    @Test
    void theSceneNeverTicksTheSimulationNorTouchesTheReplayBuffer() {
        MatchWorld shown = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(shown, MatchViewerTest.frame(), MatchViewerTest.clock(shown));
        viewer.frame(0.2);
        int recorded = viewer.recorder().size();
        long hash = shown.stateHash();
        long tick = shown.tickCount();
        PostMatchScene s = new PostMatchScene(pitch);
        viewer.setOutro(s);
        int ticks = 0;
        for (int i = 0; i < 60 && s.active(); i++) {
            ticks += viewer.frame(0.5);
        }
        assertFalse(s.active());
        assertEquals(0, ticks, "no tick runs while the scene plays");
        assertEquals(tick, shown.tickCount());
        assertEquals(hash, shown.stateHash());
        assertEquals(recorded, viewer.recorder().size(), "nothing is recorded while it plays");
    }
}
