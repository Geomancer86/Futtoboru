package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;

/** F-07b: a match keeps the engine inputs it was played with, so watching it again ignores later rating changes. */
public class EngineSnapshotTests extends BaseTest {

    @Test
    void encodeDecodeRoundTripsAndIsSmall() {
        TeamSheet sheet = TeamSheet.stub(Shape.TWO_THREE_FIVE);
        AthleteInputs odd = sheet.players().get(3).withSpeed(17.625).withShinPads(true);
        java.util.List<AthleteInputs> players = new java.util.ArrayList<>(sheet.players());
        players.set(3, odd);
        TeamSheet home = new TeamSheet(Shape.TWO_THREE_FIVE, players);
        String text = EngineSnapshot.encode(3000, home, TeamStyle.COMBINATION, sheet, TeamStyle.DRIBBLING);
        assertTrue(text.startsWith("S2:"));
        assertTrue(text.length() < 560, "size " + text.length());
        EngineSnapshot.Decoded d = EngineSnapshot.decode(text);
        assertNotNull(d);
        assertEquals(3000, d.attendance());
        assertEquals(home, d.homeSheet());
        assertEquals(sheet, d.awaySheet());
        assertEquals(TeamStyle.COMBINATION, d.homeStyle());
        assertEquals(TeamStyle.DRIBBLING, d.awayStyle());
        assertNull(EngineSnapshot.decode(null));
        assertNull(EngineSnapshot.decode("S9:abc"));
        assertNull(EngineSnapshot.decode("S1:@@@"));
        // B-04: tackling and concentration ride in the snapshot
        AthleteInputs hard = sheet.players().get(5).withDefending(21.5, 6.25);
        players.set(5, hard);
        TeamSheet tough = new TeamSheet(Shape.TWO_THREE_FIVE, players);
        EngineSnapshot.Decoded t = EngineSnapshot.decode(EngineSnapshot.encode(10, tough, TeamStyle.DRIBBLING, sheet,
                TeamStyle.DRIBBLING));
        assertEquals(21.5, t.homeSheet().players().get(5).tackling(), 0);
        assertEquals(6.25, t.homeSheet().players().get(5).concentration(), 0);
    }

    @Test
    void anOldS1SnapshotStillDecodesWithAverageDefending() {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(4 + 2 * (2 + 11 * 15));
        b.putInt(1234);
        for (int side = 0; side < 2; side++) {
            b.put((byte) 0).put((byte) 0);
            for (int s = 0; s < 11; s++) {
                b.put((byte) 0);
                for (int k = 0; k < 11; k++) {
                    b.put((byte) (13 * 8));
                }
                b.put((byte) 25).put((byte) 100).put((byte) 0);
            }
        }
        EngineSnapshot.Decoded d = EngineSnapshot.decode(
                "S1:" + java.util.Base64.getEncoder().withoutPadding().encodeToString(b.array()));
        assertNotNull(d);
        assertEquals(1234, d.attendance());
        assertEquals(AthleteInputs.AVERAGE, d.homeSheet().players().get(0).tackling(), 0);
        assertEquals(AthleteInputs.AVERAGE, d.awaySheet().players().get(10).concentration(), 0);
    }

    @Test
    void aMatchReplaysTheSameAfterTheRatingsChanged() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        Match match = world.leagueMatch(world.club(0), world.club(1));
        assertTrue(recorder.play(match, sim));
        assertNotNull(match.getEngineSnapshot());
        assertTrue(match.getEngineSnapshot().startsWith("S2:"));

        for (var club : new com.rndmodgames.futtoboru.data.Club[] { world.club(0), world.club(1) }) {
            for (Player p : club.getPlayers()) {
                p.setSpeed(3f);
                p.setDribbling(23f);
                p.setKicking(4f);
                p.setStamina(22f);
            }
        }
        MatchSimulator.Replay replay = sim.replay(match);
        assertNotNull(replay);
        assertTrue(replay.matchesRecord(), "same score, scorers and events despite the new ratings");

        match.setEngineSnapshot(null); // a match saved before F-07b: today's ratings, which no longer fit
        assertNotNull(sim.replay(match));
    }
}
