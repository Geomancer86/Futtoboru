package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.era.PoliticsState;
import com.rndmodgames.futtoboru.engine.era.Presidency;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * ASM-10 (save v17): a save from before the bump (the D71 Argentina fixture, written long before v17) climbs to v17
 * with no politics state and plays on through the presidency's day step; a career's politics state round-trips byte
 * for byte. ASM-22 (save v18): a v17 save with politics but no exposure ledger loads with a clean ledger.
 */
@Tag("slow")
class PoliticsSaveTests {

    private static final String ARGENTINA = "saves/v0.6.2_1893_argentina_may.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

    @TempDir
    static Path folder;

    @BeforeAll
    static void preload() {
        SaveLoadSystem.setGameFolder(folder.toFile());
        HeadlessApplicationConfiguration config = new HeadlessApplicationConfiguration();
        config.updatesPerSecond = 30;
        new HeadlessApplication(new Futtoboru(1888L), config);
        BaseTest.awaitHeadlessCreate();
    }

    @AfterAll
    static void restore() {
        SaveLoadSystem.setGameFolder(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void anOlderSaveLoadsWithNoPoliticsAndPlaysOn() throws IOException {
        String text = read(ARGENTINA);
        int was = new JsonReader().parse(text).getInt("saveVersion");
        assertTrue(was < 17, "the fixture is from before the bump: v" + was);
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame game = loaded.getGame();
        assertNull(game.getPolitics(), "an older save holds no politics state");
        LocalDate day = game.getGameDate().toLocalDate();
        for (int i = 0; i < 30; i++) {
            Presidency.daily(game, day.plusDays(i), RandomSource.seeded(17), null);
        }
        assertNull(game.getPolitics(), "the day step makes none until he stands");
        JsonValue saved = new JsonReader().parse(SaveCodec.encode(game, "ASM-10", AT));
        assertEquals(SaveCodec.SAVE_VERSION, saved.getInt("saveVersion"));
        assertFalse(saved.get("game").has("politics"));
    }

    @Test
    void thePoliticsStateRoundTrips() throws IOException {
        SaveGame game = SaveCodec.decode(read(ARGENTINA)).getGame();
        PoliticsState s = PoliticsState.of(game);
        s.candidacies().put("afa/president/1969-01-01", "safety");
        s.presidencies().put("afa/president", "1969-01-01");
        s.agenda().put("afa/executive/1968/0", "referees");
        s.motions().put("afa/executive/1968/referees", "1969-02-10|yes,no,abstain||0");
        s.casts().put("afa/executive/1968/referees", "yes");
        s.outcomes().put("afa/executive/1968/referees", "yes|1|1|1|player");
        s.sent().put("agenda/afa/executive/1968/0", "1969-02-03");
        s.advisors().put("player/afa/treasurer", "7|Test Man|14|lawful|good|120|1969-02-03"); // ASM-15
        s.advisorPaid().put("player/afa", "10");
        s.visionAnswers().put("afa/wages", "a");
        s.visions().put("afa/player", "lower,fair");
        s.visions().put("afa/ai:Don Pedro", "earning");
        s.temptations().put("afa/player/1969-03", "tempt-grant-votes|treasurer|1969-03-01|accepted|1969-03-04"); // ASM-22
        s.exposure().put("afa/player/audit", "2.0");
        s.exposureDue().put("afa/player/1970-03-04/tempt-grant-votes", "1969-03-04|audit|2.0");
        s.exposed().put("afa/ai:Don Pedro/1969-05-01/press", "|check|");
        s.advisorMoods().put("player/afa/treasurer", "-1");
        s.consequences().put("afa/player/1969-05-01/cons-suspension", "suspension|1970-05-01|"); // ASM-23
        s.cleanTools().put("afa/player/clean-open-accounts", "adopted|1969-03-01|1969-03-04|"); // ASM-24
        String once = SaveCodec.encode(game, "ASM-10", AT);
        LoadResult again = SaveCodec.decode(once);
        assertTrue(again.isLoaded(), again.toString());
        PoliticsState back = again.getGame().getPolitics();
        assertNotNull(back);
        assertEquals(s.candidacies(), back.candidacies());
        assertEquals(s.presidencies(), back.presidencies());
        assertEquals(s.agenda(), back.agenda());
        assertEquals(s.motions(), back.motions());
        assertEquals(s.casts(), back.casts());
        assertEquals(s.outcomes(), back.outcomes());
        assertEquals(s.sent(), back.sent());
        assertEquals(s.advisors(), back.advisors());
        assertEquals(s.advisorPaid(), back.advisorPaid());
        assertEquals(s.visionAnswers(), back.visionAnswers());
        assertEquals(s.visions(), back.visions());
        assertEquals(s.temptations(), back.temptations());
        assertEquals(s.exposure(), back.exposure());
        assertEquals(s.exposureDue(), back.exposureDue());
        assertEquals(s.exposed(), back.exposed());
        assertEquals(s.advisorMoods(), back.advisorMoods());
        assertEquals(s.consequences(), back.consequences());
        assertEquals(s.cleanTools(), back.cleanTools());
        assertEquals(once, SaveCodec.encode(again.getGame(), "ASM-10", AT), "byte for byte");
    }

    @Test
    void aV17SaveWithPoliticsLoadsWithACleanExposureLedger() throws IOException {
        SaveGame game = SaveCodec.decode(read(ARGENTINA)).getGame();
        PoliticsState s = PoliticsState.of(game);
        s.presidencies().put("afa/president", "1969-01-01");
        JsonValue root = new JsonReader().parse(SaveCodec.encode(game, "ASM-22", AT));
        JsonValue pol = root.get("game").get("politics");
        for (String f : new String[] { "temptations", "exposure", "exposureDue", "exposed", "advisorMoods" }) {
            pol.remove(f);
        }
        root.get("saveVersion").set(17, null);
        LoadResult loaded = SaveCodec.decode(root.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json));
        assertTrue(loaded.isLoaded(), loaded.toString());
        PoliticsState back = loaded.getGame().getPolitics();
        assertNotNull(back);
        assertEquals(s.presidencies(), back.presidencies());
        assertTrue(back.temptations().isEmpty());
        assertTrue(back.exposure().isEmpty());
        assertTrue(back.exposureDue().isEmpty());
        assertTrue(back.exposed().isEmpty());
        assertTrue(back.advisorMoods().isEmpty());
    }

    private static String read(String resource) throws IOException {
        try (InputStream in = new GZIPInputStream(PoliticsSaveTests.class.getClassLoader().getResourceAsStream(resource))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
