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
import com.rndmodgames.futtoboru.engine.report.MatchRatings;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/** F-06: a match's ratings are an optional field of the stored match: they survive a save, an older save has none. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class RatingsSaveTests {

    @BeforeAll
    static void preload() {
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(SeasonMemo.SEED), config);
        BaseTest.awaitHeadlessCreate();
    }

    private static Match played(SaveGame game, Club home, Club away, String ratings) {
        Match m = new Match();
        m.setId(game.getIdAllocator().nextId());
        m.setMatchType(Match.LEAGUE_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(LocalDateTime.of(1888, 9, 15, 15, 0));
        m.setIsPlayed(true);
        m.setRatings(ratings);
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m);
        return m;
    }

    @Test
    void theRatingsSurviveAndAnOldSaveWithoutThemLoads() throws IOException {
        SaveGame game;
        try (InputStream in = RatingsSaveTests.class.getClassLoader().getResourceAsStream(SaveGameTests.FIXTURE)) {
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
        String stored = "70,65,60,60,60,60,60,60,92,60,60,55,55,55,55,55,55,55,55,55,55,55;8";
        Match with = played(game, home, away, stored);
        Match old = played(game, away, home, stored);
        String statsText = com.rndmodgames.futtoboru.engine.report.MatchStats.instant(2, 1).encode(); // F-12b
        with.setStats(statsText);
        old.setStats(statsText);

        JsonValue root = new JsonReader().parse(SaveCodec.encode(game, "F-06", LocalDateTime.of(2026, 11, 28, 12, 0)));
        for (JsonValue m = root.get("matches").child; m != null; m = m.next) {
            if (m.getLong("id") == with.getId()) {
                assertEquals(stored, m.getString("ratings", null));
                assertEquals(statsText, m.getString("stats", null));
            }
            if (m.getLong("id") == old.getId()) {
                m.remove("ratings");
                m.remove("stats");
            }
        }
        LoadResult loaded = SaveCodec.decode(root.toJson(OutputType.json));
        assertTrue(loaded.isLoaded(), loaded.toString());
        Match back = null;
        Match oldBack = null;
        for (Club c : loaded.getGame().getAllClubs()) {
            for (Match m : c.getPlayedMatches()) {
                if (with.getId().equals(m.getId())) {
                    back = m;
                }
                if (old.getId().equals(m.getId())) {
                    oldBack = m;
                }
            }
        }
        assertEquals(stored, back.getRatings());
        assertEquals(8, MatchRatings.of(back).motm());
        assertEquals(9.2, MatchRatings.of(back).rating(true, 8), 1e-9);
        assertNull(oldBack.getRatings());
        assertEquals(statsText, back.getStats());
        assertNull(oldBack.getStats());
        assertEquals(2, com.rndmodgames.futtoboru.engine.report.MatchStats.of(back).value(com.rndmodgames.futtoboru.engine.report.MatchStats.Row.GOALS, true));
        assertTrue(com.rndmodgames.futtoboru.engine.report.MatchStats.of(oldBack).goalsOnly()); // an old save: the fallback
        assertNull(MatchRatings.of(oldBack));
    }
}
