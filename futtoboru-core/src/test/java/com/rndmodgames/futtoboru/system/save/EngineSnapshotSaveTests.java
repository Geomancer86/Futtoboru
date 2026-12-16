package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** F-07b: a match's engine snapshot survives a save and load; a save made before it (no field) still loads. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class EngineSnapshotSaveTests {

    @BeforeAll
    static void preload() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    private static Match played(SaveGame game, Club home, Club away, String snapshot) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 15, 15, 0));
        m.setIsPlayed(true);
        m.setAttendance(4000);
        m.setHomeGoals(1);
        m.setAwayGoals(0);
        m.getHomeGoalMinutes().add(23);
        m.setEngineSnapshot(snapshot);
        m.setSeed(snapshot.length() * 1234567890123L);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        return m;
    }

    private static Match find(SaveGame game, Long id) {
        for (Club club : game.getAllClubs()) {
            for (Match m : club.getPlayedMatches()) {
                if (id.equals(m.getId())) {
                    return m;
                }
            }
        }
        throw new AssertionError("match " + id + " not loaded");
    }

    @Test
    void theSnapshotSurvivesAndAnOldSaveWithoutItLoads() throws IOException {
        SaveGame game;
        try (InputStream in = EngineSnapshotSaveTests.class.getClassLoader()
                .getResourceAsStream(SaveGameTests.FIXTURE)) {
            assertNotNull(in);
            LoadResult result = SaveCodec.decode(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            assertTrue(result.isLoaded(), result.toString());
            game = result.getGame();
        }
        Club home = game.getCurrentClub();
        Club away = null;
        for (Club c : game.getAllClubs()) {
            if (c != home) {
                away = c;
                break;
            }
        }
        assertNotNull(away);
        String snapshot = "S1:AAAAAA";
        Match with = played(game, home, away, snapshot);
        Match old = played(game, away, home, snapshot);

        JsonValue root = new JsonReader()
                .parse(SaveCodec.encode(game, "F-07b", LocalDateTime.of(2026, 11, 28, 12, 0)));
        boolean written = false;
        for (JsonValue m = root.get("matches").child; m != null; m = m.next) {
            if (m.getLong("id") == with.getId()) {
                written = snapshot.equals(m.getString("engineSnapshot", null));
            }
            if (m.getLong("id") == old.getId()) {
                m.remove("seed");
                m.remove("engineSnapshot"); // a save made before F-07b never had the field
            }
        }
        assertTrue(written, "the snapshot is written as its compact string");
        LoadResult loaded = SaveCodec.decode(root.toJson(OutputType.json));
        assertTrue(loaded.isLoaded(), loaded.toString());
        assertEquals(snapshot, find(loaded.getGame(), with.getId()).getEngineSnapshot());
        assertNull(find(loaded.getGame(), old.getId()).getEngineSnapshot());
        assertEquals(with.getSeed(), find(loaded.getGame(), with.getId()).getSeed());
        assertNull(find(loaded.getGame(), old.getId()).getSeed());
    }
}
