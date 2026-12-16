package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.generators.PlayerAttributeGenerator;

/**
 * FUT-03 IQ-02 / IQ-03: a real v3 save (v0.6.1, autumn 1888) climbs to v4 with every player's football sense (the
 * squad's sourced placeholder row, else derived from his saved attributes), and the v4 game saves and loads with the
 * same values. A new game takes the sourced rows from the data.
 */
@Tag("slow") // D111: 10 s, over the 2 s of a per-merge test
class FootballIqSaveTests {

    private static final String V3_SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";

    private static Futtoboru application;

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        application = new Futtoboru(1888L);
        new HeadlessApplication(application, config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void anOldV3SaveLoadsWithFootballSenseAndRoundTrips() throws IOException {
        String text;
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader().getResourceAsStream(V3_SAVE))) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertTrue(text.contains("\"saveVersion\": 3") || text.contains("\"saveVersion\":3"), "a v3 save");
        assertFalse(text.contains("footballIq"), "written before FUT-03");

        LoadResult old = SaveCodec.decode(text);
        assertTrue(old.isLoaded(), old.toString());
        SaveGame game = old.getGame();

        Map<Long, Float> before = new HashMap<>();
        int players = 0;
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                Float iq = p.getFootballIq();
                assertNotNull(iq, p.getPerson().getDataId());
                assertTrue(iq >= 3 && iq <= 23, String.valueOf(iq));
                before.put(p.getId(), iq);
                players++;
            }
        }
        assertTrue(players > 500, "players: " + players);
        // a sourced placeholder row (squads.json) wins; a man without one is derived from his saved attributes
        Player dewhurst = player(game, "preston-north-end", "fred-dewhurst-1863");
        assertEquals(16f, dewhurst.getFootballIq());
        Player goodall = player(game, "preston-north-end", "john-goodall-1863");
        assertEquals(PlayerAttributeGenerator.deriveFootballIq(goodall.getPerception(), goodall.getPositioning(),
                goodall.getTeamwork(), goodall.getConcentration()), goodall.getFootballIq());

        // old -> new: the migrated game writes a v4 save that loads with the same values
        String saved = SaveCodec.encode(game, "IQ-02", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertTrue(saved.contains("\"saveVersion\":" + SaveCodec.SAVE_VERSION)
                || saved.contains("\"saveVersion\": " + SaveCodec.SAVE_VERSION));
        assertTrue(SaveCodec.SAVE_VERSION >= 14, "v14 or later (v15 NAT-08, v16 NAT-14a, v17 ASM-10)"); // v10 = ECO-11 (contract money), v11 = MGR-03b (rung latch, title), v12 = RG-4 (regen pool), v13 = DC-02 (countries), v14 = SUCC-05 (family)
        LoadResult again = SaveCodec.decode(saved);
        assertTrue(again.isLoaded(), again.toString());
        Map<Long, Float> after = new HashMap<>();
        for (Club club : again.getGame().getAllClubs()) {
            for (Player p : club.getPlayers()) {
                after.put(p.getId(), p.getFootballIq());
            }
        }
        assertEquals(before, after);
        assertEquals(saved, SaveCodec.encode(again.getGame(), "IQ-02", LocalDateTime.of(2000, 1, 1, 0, 0)));
    }

    @Test
    void aNewGameTakesTheSourcedRows() {
        SaveGame game = NewGameFixture.newGame(application);
        assertEquals(16f, player(game, "preston-north-end", "fred-dewhurst-1863").getFootballIq());
        assertEquals(18f, player(game, "everton", "nick-ross-1863").getFootballIq());
        for (Club club : game.getAllClubs()) {
            for (Player p : club.getPlayers()) {
                assertNotNull(p.getFootballIq(), club.getDataId() + " " + p.getPerson().getDataId());
            }
        }
    }

    private static Player player(SaveGame game, String club, String person) {
        for (Club c : game.getAllClubs()) {
            if (club.equals(c.getDataId())) {
                for (Player p : c.getPlayers()) {
                    if (person.equals(p.getPerson().getDataId())) {
                        return p;
                    }
                }
            }
        }
        throw new AssertionError(person + " not at " + club);
    }
}
