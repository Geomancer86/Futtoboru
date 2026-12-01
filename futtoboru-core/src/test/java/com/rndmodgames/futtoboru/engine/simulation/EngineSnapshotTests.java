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
        assertTrue(text.startsWith("S1:"));
        assertTrue(text.length() < 500, "size " + text.length());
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
    }

    @Test
    void aMatchReplaysTheSameAfterTheRatingsChanged() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MatchSimulator sim = new MatchSimulator(application, RandomSource.seeded(7), new EcsMatchEngineAdapter());
        MatchResultRecorder recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        Match match = world.leagueMatch(world.club(0), world.club(1));
        assertTrue(recorder.play(match, sim));
        assertNotNull(match.getEngineSnapshot());
        assertTrue(match.getEngineSnapshot().startsWith("S1:"));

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
