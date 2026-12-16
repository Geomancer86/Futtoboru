package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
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
import com.rndmodgames.futtoboru.match.ecs.body.Traits;

/** F-07b: a match keeps the engine inputs it was played with, so watching it again ignores later rating changes. */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
public class EngineSnapshotTests extends BaseTest {

    @Test
    void encodeDecodeRoundTripsAndIsSmall() {
        TeamSheet sheet = TeamSheet.stub(Shape.TWO_THREE_FIVE);
        AthleteInputs odd = sheet.players().get(3).withSpeed(17.625).withShinPads(true);
        java.util.List<AthleteInputs> players = new java.util.ArrayList<>(sheet.players());
        players.set(3, odd);
        TeamSheet home = new TeamSheet(Shape.TWO_THREE_FIVE, players);
        String text = EngineSnapshot.encode(3000, home, TeamStyle.COMBINATION, sheet, TeamStyle.DRIBBLING);
        assertTrue(text.startsWith("S4:"));
        assertTrue(text.length() < 1110, "size " + text.length());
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
        // B-14: the nineteen traits and the real condition ride in the snapshot (S3)
        double[] r = new double[Traits.COUNT];
        for (int k = 0; k < r.length; k++) {
            r[k] = 3 + k * 0.875;
        }
        AthleteInputs rich = sheet.players().get(7).withTraits(Traits.of(r)).withCondition(0.63);
        players.set(7, rich);
        TeamSheet traits = new TeamSheet(Shape.TWO_THREE_FIVE, players);
        EngineSnapshot.Decoded u = EngineSnapshot.decode(EngineSnapshot.encode(10, traits, TeamStyle.DRIBBLING, sheet,
                TeamStyle.DRIBBLING));
        assertEquals(rich, u.homeSheet().players().get(7));
        assertEquals(Traits.of(r), u.homeSheet().players().get(7).traits());
        assertEquals(0.63, u.homeSheet().players().get(7).condition(), 0);
    }

    @Test
    void anOldS2SnapshotStillDecodesWithAverageTraits() {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(4 + 2 * (2 + 11 * 17));
        b.putInt(77);
        for (int side = 0; side < 2; side++) {
            b.put((byte) 0).put((byte) 0);
            for (int s = 0; s < 11; s++) {
                b.put((byte) 0);
                for (int k = 0; k < 13; k++) {
                    b.put((byte) (k == 11 ? 20 * 8 : 13 * 8));
                }
                b.put((byte) 25).put((byte) 100).put((byte) 0);
            }
        }
        EngineSnapshot.Decoded d = EngineSnapshot.decode(
                "S2:" + java.util.Base64.getEncoder().withoutPadding().encodeToString(b.array()));
        assertNotNull(d);
        assertEquals(77, d.attendance());
        assertEquals(20, d.homeSheet().players().get(0).tackling(), 0);
        assertEquals(Traits.AVERAGE, d.awaySheet().players().get(10).traits());
        assertEquals(1.0, d.awaySheet().players().get(10).condition(), 0);
    }

    @Test
    void anOldS3SnapshotDerivesFootballSense() {
        int ratings = 13 + Traits.COUNT - 1;
        java.nio.ByteBuffer b = java.nio.ByteBuffer.allocate(4 + 2 * (2 + 11 * (ratings + 4)));
        b.putInt(55);
        for (int side = 0; side < 2; side++) {
            b.put((byte) 0).put((byte) 0);
            for (int s = 0; s < 11; s++) {
                b.put((byte) 0);
                for (int k = 0; k < ratings; k++) {
                    // perception 20, positioning 16, teamwork 12, concentration 8; the rest 13
                    int v = k == 13 + 4 ? 20 : k == 13 + 5 ? 16 : k == 13 + 6 ? 12 : k == 12 ? 8 : 13;
                    b.put((byte) (v * 8));
                }
                b.put((byte) 25).put((byte) 100).put((byte) 0);
            }
        }
        EngineSnapshot.Decoded d = EngineSnapshot.decode(
                "S3:" + java.util.Base64.getEncoder().withoutPadding().encodeToString(b.array()));
        assertNotNull(d);
        AthleteInputs a = d.homeSheet().players().get(4);
        assertEquals(20, a.traits().perception(), 0);
        // (35 * 20 + 25 * 16 + 20 * 12 + 20 * 8 + 50) / 100 = 15
        assertEquals(15, a.footballIq(), 0);
        // and a new snapshot carries it as it was played
        AthleteInputs sharp = TeamSheet.stub(Shape.TWO_THREE_FIVE).players().get(4).withTraits(a.traits()
                .map(r -> r == 15 ? 21.5 : r));
        java.util.List<AthleteInputs> players = new java.util.ArrayList<>(TeamSheet.stub(Shape.TWO_THREE_FIVE).players());
        players.set(4, sharp);
        TeamSheet sheet = new TeamSheet(Shape.TWO_THREE_FIVE, players);
        EngineSnapshot.Decoded e = EngineSnapshot.decode(EngineSnapshot.encode(1, sheet, TeamStyle.COMBINATION,
                sheet, TeamStyle.COMBINATION));
        assertEquals(21.5, e.homeSheet().players().get(4).footballIq(), 0);
    }

    @Test
    void theAdapterReadsFootballSenseOrDerivesIt() {
        Player p = new Player();
        p.setFootballIq(19f);
        assertEquals(19, EcsMatchEngineAdapter.inputs(p, com.rndmodgames.futtoboru.data.Position.HALF_BACK, null)
                .footballIq(), 0);
        p.setFootballIq(null);
        p.setPerception(20f);
        p.setPositioning(16f);
        p.setTeamwork(12f);
        p.setConcentration(8f);
        assertEquals(15, EcsMatchEngineAdapter.footballIq(p), 0);
    }

    @Test
    void theAdapterReadsTheNineteenRatingsAndTheRealCondition() {
        Player p = new Player();
        p.setJumping(21f);
        p.setAreaPositioning(5f);
        p.setCondition(64.0);
        AthleteInputs in = EcsMatchEngineAdapter.inputs(p, com.rndmodgames.futtoboru.data.Position.GOALKEEPER,
                null);
        assertEquals(21, in.traits().jumping(), 0);
        assertEquals(5, in.traits().areaPositioning(), 0);
        assertEquals(AthleteInputs.AVERAGE, in.traits().marking(), 0);
        assertEquals(0.64, in.condition(), 1e-12);
        p.setCondition(null);
        assertEquals(EcsMatchEngineAdapter.CONDITION_START / 100, EcsMatchEngineAdapter.condition(p), 1e-12);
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
        assertTrue(match.getEngineSnapshot().startsWith("S4:"));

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
