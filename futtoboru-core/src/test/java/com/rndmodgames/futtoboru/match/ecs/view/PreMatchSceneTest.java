package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchEnd;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** F-21: the pre-match scene's timeline, toss and independence from the simulation (headless). */
class PreMatchSceneTest {

    private static final double CARD = PreMatchScene.CARD_SECONDS;
    private static final double WALK_END = CARD + PreMatchScene.WALK_SECONDS;
    private static final double GATHER_END = WALK_END + PreMatchScene.GATHER_SECONDS;
    private static final double TOSS_END = GATHER_END + PreMatchScene.TOSS_SECONDS;

    private final PitchGeometry pitch = new PitchGeometry(PitchParams.defaults1888());

    private PreMatchScene scene(Team kickingOff) {
        return new PreMatchScene(pitch, new MatchEnds(Team.HOME), kickingOff);
    }

    private PreMatchScene.Placement at(PreMatchScene s, SpawnRole who, int slot, double sx, double sy, double t) {
        PreMatchScene.Placement p = new PreMatchScene.Placement();
        s.place(who, slot, sx, sy, t, p);
        return p;
    }

    @Test
    void walkOutStartsAtThePavilionSideAndEndsOnTheKickOffSpot() {
        PreMatchScene s = scene(Team.HOME);
        double sx = -12;
        double sy = 6;
        PreMatchScene.Placement start = at(s, SpawnRole.HOME_PLAYER, 0, sx, sy, 0);
        assertTrue(start.y > pitch.halfWidth(), "enters beyond the far touchline (the pavilion side)");
        assertEquals(0, start.vx, 0);
        PreMatchScene.Placement mid = at(s, SpawnRole.HOME_PLAYER, 0, sx, sy, CARD + PreMatchScene.WALK_SECONDS / 2);
        assertTrue(mid.y < start.y && mid.y > sy, "on the way in");
        assertTrue(Math.hypot(mid.vx, mid.vy) > 1, "running: the sprite gets a speed");
        assertFalse(Double.isNaN(mid.heading));
        PreMatchScene.Placement end = at(s, SpawnRole.HOME_PLAYER, 0, sx, sy, WALK_END);
        assertEquals(sx, end.x, 1e-9);
        assertEquals(sy, end.y, 1e-9);
        assertEquals(0, end.vx, 0);
        // the last man out (away, shape slot 10) is on his spot by the end of the walk too
        PreMatchScene.Placement last = at(s, SpawnRole.AWAY_PLAYER, 10, 30, -4, WALK_END);
        assertEquals(30, last.x, 1e-9);
        assertEquals(-4, last.y, 1e-9);
    }

    @Test
    void captainsMeetTheRefereeAtTheCentreThenReturn() {
        PreMatchScene s = scene(Team.HOME);
        double t = GATHER_END + 0.1;
        PreMatchScene.Placement home = at(s, SpawnRole.HOME_PLAYER, PreMatchScene.CAPTAIN_SLOT, -10, 4, t);
        PreMatchScene.Placement away = at(s, SpawnRole.AWAY_PLAYER, PreMatchScene.CAPTAIN_SLOT, 10, -4, t);
        PreMatchScene.Placement ref = at(s, SpawnRole.OFFICIAL, 0, 0, -40, t);
        assertEquals(-PreMatchScene.CAPTAIN_GAP_M, home.x, 1e-9); // home defends the west end
        assertEquals(PreMatchScene.CAPTAIN_GAP_M, away.x, 1e-9);
        assertEquals(0, ref.x, 1e-9);
        assertEquals(PreMatchScene.REFEREE_Y_M, ref.y, 1e-9);
        PreMatchScene.Placement other = at(s, SpawnRole.HOME_PLAYER, 7, -20, 8, t);
        assertEquals(-20, other.x, 1e-9);
        assertEquals(8, other.y, 1e-9);
        PreMatchScene.Placement back = at(s, SpawnRole.HOME_PLAYER, PreMatchScene.CAPTAIN_SLOT, -10, 4,
                PreMatchScene.totalSeconds());
        assertEquals(-10, back.x, 1e-9);
        assertEquals(4, back.y, 1e-9);
        assertTrue(TOSS_END < PreMatchScene.totalSeconds());
    }

    @Test
    void tossIsPhrasedFromTheEnginesKickOffSideAndEnds() {
        PreMatchScene homeKicks = scene(Team.HOME);
        assertEquals(Team.AWAY, homeKicks.tossWinner()); // the loser kicks off
        assertEquals(PitchEnd.EAST, homeKicks.winnerDefends()); // home defends west, so the winner has the east goal
        PreMatchScene awayKicks = new PreMatchScene(pitch, new MatchEnds(Team.AWAY), Team.AWAY);
        assertEquals(Team.HOME, awayKicks.tossWinner());
        assertEquals(PitchEnd.EAST, awayKicks.winnerDefends());
    }

    @Test
    void phasesRunInOrderAndSkipEndsTheSceneAtOnce() {
        PreMatchScene s = scene(Team.HOME);
        assertEquals(PreMatchScene.Phase.CARD, s.phase());
        assertEquals(1.0, s.cardAlpha(), 0);
        s.advance(CARD + 0.1);
        assertEquals(PreMatchScene.Phase.WALK_OUT, s.phase());
        s.advance(PreMatchScene.WALK_SECONDS);
        assertEquals(PreMatchScene.Phase.GATHER, s.phase());
        s.advance(PreMatchScene.GATHER_SECONDS);
        assertEquals(PreMatchScene.Phase.TOSS, s.phase());
        assertTrue(s.tossShown());
        s.advance(PreMatchScene.TOSS_SECONDS);
        assertEquals(PreMatchScene.Phase.RETURN, s.phase());
        s.skip();
        assertFalse(s.active());
        assertEquals(PreMatchScene.Phase.DONE, s.phase());
        assertEquals(0, s.cardAlpha(), 0);
    }

    @Test
    void theSceneNeverTicksTheSimulationAndLeavesItsHashUntouched() {
        MatchWorld shown = MatchViewerTest.kickedOff();
        MatchWorld plain = MatchViewerTest.kickedOff();
        MatchViewer viewer = new MatchViewer(shown, MatchViewerTest.frame(), MatchViewerTest.clock(shown));
        PreMatchScene s = scene(Team.HOME);
        viewer.setIntro(s);
        long before = shown.stateHash();
        int ticks = 0;
        for (int i = 0; i < 40 && s.active(); i++) {
            ticks += viewer.frame(0.5);
        }
        assertFalse(s.active());
        assertEquals(0, ticks, "no tick runs while the scene plays");
        assertEquals(0, shown.tickCount());
        assertEquals(before, shown.stateHash());
        assertEquals(plain.stateHash(), shown.stateHash());
        // afterwards the match runs as it would have without the scene
        for (int i = 0; i < 30; i++) {
            shown.tick();
            plain.tick();
        }
        assertEquals(plain.stateHash(), shown.stateHash());
        assertNotEquals(before, shown.stateHash());
    }

    @Test
    void walkOutStartsAtTheGroundsPavilionDoorElseTheStockSpot() {
        GroundStands stands = GroundStands.load();
        // Wellington Road: its pavilion stands on the near touchline, west of halfway
        GroundStands.Layout wellington = stands.layout("wellington-road");
        assertTrue(wellington.hasPavilion());
        PreMatchScene s = scene(Team.HOME);
        s.setStands(wellington);
        double[] door = s.entry();
        assertTrue(door[1] < -pitch.halfWidth(), "the near-side pavilion: out beyond the near touchline");
        assertTrue(door[0] < 0, "west of halfway");
        PreMatchScene.Placement ref = at(s, SpawnRole.OFFICIAL, 0, 0, -40, 0);
        assertEquals(door[0], ref.x, 1e-9);
        assertEquals(door[1], ref.y, 1e-9);
        PreMatchScene.Placement player = at(s, SpawnRole.HOME_PLAYER, 3, -12, 6, 0);
        assertEquals(door[1], player.y, 1e-9, "players leave from the same touchline");
        PreMatchScene.Placement end = at(s, SpawnRole.HOME_PLAYER, 3, -12, 6, WALK_END);
        assertEquals(-12, end.x, 1e-9);
        assertEquals(6, end.y, 1e-9);

        // a ground with no pavilion (Pikes Lane: banks only) and no stands at all keep the stock pavilion spot
        double[] stock = scene(Team.HOME).entry();
        assertEquals(PreMatchScene.PAVILION_X * pitch.halfLength(), stock[0], 1e-9);
        assertEquals(pitch.halfWidth() + PreMatchScene.ENTRY_BEYOND_M, stock[1], 1e-9);
        PreMatchScene pikes = scene(Team.HOME);
        pikes.setStands(stands.layout("pikes-lane"));
        assertEquals(stock[0], pikes.entry()[0], 1e-9);
        assertEquals(stock[1], pikes.entry()[1], 1e-9);
        PreMatchScene none = scene(Team.HOME);
        none.setStands(null);
        PreMatchScene.Placement ref0 = at(none, SpawnRole.OFFICIAL, 0, 0, -40, 0);
        assertEquals(stock[0], ref0.x, 1e-9);
        assertEquals(stock[1], ref0.y, 1e-9);
    }

    @Test
    void anEndPavilionSendsThePlayersOutFromBehindTheGoal() {
        String json = "{\"schemaVersion\":1,\"grounds\":{\"deepdale\":{\"status\":\"placeholder\","
                + "\"far\":{\"open\":\"ropes\",\"openShare\":0.25},\"near\":{\"open\":\"ropes\",\"openShare\":0.25},"
                + "\"left\":{\"open\":\"bank\",\"openShare\":0.2,\"structures\":[{\"kind\":\"pavilion\",\"at\":0.5,\"length\":10,\"share\":0.05}]},"
                + "\"right\":{\"open\":\"bank\",\"openShare\":0.25}}}}";
        GroundStands.Layout layout = GroundStands.parse(json, java.util.Set.of("deepdale")).layout("deepdale");
        PreMatchScene s = scene(Team.HOME);
        s.setStands(layout);
        double[] door = s.entry();
        assertEquals(-pitch.halfLength() - PreMatchScene.ENTRY_BEYOND_M, door[0], 1e-9);
        assertEquals(0.5 * pitch.halfWidth(), door[1], 1e-9);
        PreMatchScene.Placement player = at(s, SpawnRole.AWAY_PLAYER, 2, 20, -10, 0);
        assertEquals(door[0], player.x, 1e-9, "behind the left goal line");
    }
}
