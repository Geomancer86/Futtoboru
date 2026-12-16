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
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * TAC-01: the tactic library in the save. An old save (a real v3 file) climbs to v6 with each club's standing sheet
 * turned into a default tactic that plays the same shape and style; a library with a chosen tactic saves and loads
 * unchanged, and the load is idempotent (save, load, save gives the same text).
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class TacticSaveTests {

    private static final String V3_SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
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
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static String oldSave() throws IOException {
        try (InputStream in = new GZIPInputStream(TacticSaveTests.class.getClassLoader().getResourceAsStream(V3_SAVE))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theMigrationTurnsEachStandingSheetIntoADefaultTactic() {
        JsonValue root = new JsonReader().parse("{\"clubs\":[{\"id\":1,\"teamSheet\":{\"shape\":\"TWO_TWO_SIX\","
                + "\"style\":\"DRIBBLING\"}},{\"id\":2,\"teamSheet\":{}},{\"id\":3}]}");
        SaveMigrations.addTactics(root);
        JsonValue c1 = root.get("clubs").child;
        assertEquals("default", c1.getString("activeTacticId"));
        JsonValue t = c1.get("tactics").child;
        assertEquals("TWO_TWO_SIX", t.getString("shape"));
        assertEquals("dribbling", t.get("settings").getString("passing"));
        assertEquals("TWO_TWO_SIX", c1.get("teamSheet").get("tactic").getString("shape"));
        JsonValue c2 = c1.next;
        assertFalse(c2.get("tactics").child.has("settings"), "a combination 2-3-5 side chooses nothing");
        assertFalse(c2.next.has("tactics"), "a club with no sheet waits for TacticLibrary.ensure");
        assertTrue(SaveMigrations.steps().containsKey(5));
    }

    @Test
    void anOldSaveLoadsWithLibrariesThatPlayAsBefore() throws IOException {
        String text = oldSave();
        assertFalse(text.contains("\"tactics\""), "written before TAC-01");
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        int clubs = 0;
        for (Club club : loaded.getGame().getAllClubs()) {
            TeamSheet sheet = club.getTeamSheet();
            if (sheet == null) {
                continue;
            }
            clubs++;
            assertEquals(1, club.getTactics().size(), club.getDataId());
            Tactic t = TacticLibrary.active(club);
            assertNotNull(t, club.getDataId());
            assertTrue(sheet.hasTactic());
            assertEquals(t, sheet.getTactic(), "the sheet carries the library tactic");
            assertEquals(t.getShape(), sheet.getShape());
            assertEquals(t.legacyStyle(), sheet.getStyle());
            assertTrue(t.getSettings().isEmpty() || t.legacyStyle() == ClubStyle.DRIBBLING, t.toString());
        }
        assertTrue(clubs > 5, "clubs with a sheet: " + clubs);
    }

    @Test
    void aChosenTacticRoundTrips() throws IOException {
        LoadResult loaded = SaveCodec.decode(oldSave());
        SaveGame game = loaded.getGame();
        Club club = game.getCurrentClub();
        TacticLibrary.ensure(club, game.getGameDate());
        Tactic cup = new Tactic(null, "Cup tie, heavy ground", TeamShape.TWO_TWO_SIX, game.getGameDate());
        cup.setStep("passing", "longShort");
        cup.setStep("backs", "stayHome");
        cup.setNote(Position.RIGHT_WING, "middleEarly");
        Tactic kept = TacticLibrary.add(club, cup);
        assertTrue(TacticLibrary.setActive(club, kept.getId()));
        assertEquals(TeamShape.TWO_TWO_SIX, club.getTeamSheet().getShape());
        assertEquals(ClubStyle.COMBINATION, club.getTeamSheet().getStyle());

        String saved = SaveCodec.encode(game, "TAC-01", AT);
        assertTrue(saved.contains("\"saveVersion\": " + SaveCodec.SAVE_VERSION)
                || saved.contains("\"saveVersion\":" + SaveCodec.SAVE_VERSION));
        LoadResult again = SaveCodec.decode(saved);
        assertTrue(again.isLoaded(), again.toString());
        Club back = again.getGame().getCurrentClub();
        assertEquals(club.getTactics(), back.getTactics());
        assertEquals(kept.getId(), back.getActiveTacticId());
        assertEquals(kept, back.getTeamSheet().getTactic());
        assertEquals(TeamShape.TWO_TWO_SIX, back.getTeamSheet().getShape());
        assertEquals(saved, SaveCodec.encode(again.getGame(), "TAC-01", AT), "save, load, save is the same text");
    }
}
