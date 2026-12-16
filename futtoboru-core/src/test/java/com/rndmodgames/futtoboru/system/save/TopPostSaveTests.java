package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.club.RoleTitles;
import com.rndmodgames.futtoboru.engine.club.TopPost;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * MGR-03b (D73): a version 10 save (no {@code rung} on its clubs, no {@code contractTitle} on its men) loads at
 * version 11: every club latches its rung, every top post gets his club's as his title, a legacy {@code manager}
 * loads as a secretary-manager, and the game saves and loads back byte for byte.
 */
@Tag("slow") // D111: 12 s, over the 2 s of a per-merge test
class TopPostSaveTests {

    private static final String AUTUMN = "saves/v0.6.1_1888-89_autumn.json.gz";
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

    @Test
    void aVersion10SaveLoadsWithLatchAndTitlesAndRoundTrips() throws IOException {
        LoadResult fixture = SaveCodec.decode(read(AUTUMN));
        assertTrue(fixture.isLoaded(), fixture.toString());
        SaveGame game = fixture.getGame();

        // an AI club whose secretary sits in the old job market's manager post (an old save's secretary-manager)
        Profession secretary = DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY);
        Profession manager = DatabaseLoader.getInstance().getProfessionByDataId(Profession.MANAGER);
        assertNotNull(manager);
        Club legacy = null;
        Person man = null;
        for (Club c : game.getAllClubs()) {
            Person s = c == game.getCurrentClub() ? null : StaffRoles.topPostOf(game, c);
            if (s != null && s.getId().equals(c.getStaffId(secretary.getId()))) {
                legacy = c;
                man = s;
                break;
            }
        }
        assertNotNull(legacy, "the fixture has an AI club with a secretary");
        legacy.setStaffId(secretary.getId(), null);
        legacy.setStaffId(manager.getId(), man.getId());
        man.setPrimaryProfession(manager);
        long manId = man.getId();
        long legacyId = legacy.getId();

        // written as version 10: no latch, no title, the old version number
        JsonValue tree = new JsonReader().parse(SaveCodec.encode(game, "MGR-03b", AT));
        for (JsonValue c = tree.get("clubs").child; c != null; c = c.next) {
            c.remove("rung");
        }
        for (JsonValue p = tree.get("persons").child; p != null; p = p.next) {
            p.remove("contractTitle");
        }
        tree.get("saveVersion").set(10, null);
        String v10 = tree.prettyPrint(OutputType.json, 100);
        assertTrue(!v10.contains("\"rung\"") && !v10.contains("contractTitle"), "a version 10 save");

        LoadResult loaded = SaveCodec.decode(v10);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame g = loaded.getGame();
        for (Club c : g.getAllClubs()) {
            assertNotNull(c.getRung(), c.getName() + " latched its rung");
            assertEquals(RoleTitles.of(g, c).rung(), c.getRung(), c.getName());
            Person top = StaffRoles.topPostOf(g, c);
            if (top != null) {
                assertNotNull(top.getContractTitle(), c.getName() + "'s top post has his title");
            }
        }
        Club legacyNow = g.getClubById(legacyId);
        Person manNow = StaffRoles.topPostOf(g, legacyNow);
        assertEquals(manId, manNow.getId(), "the legacy manager is still the club's top post");
        assertEquals(TopPost.LEGACY_MANAGER_TITLE, manNow.getContractTitle(), "an old manager is a secretary-manager");
        assertNotNull(g.getOwner().getContractTitle(), "the player has his title");

        String once = SaveCodec.encode(g, "MGR-03b", AT);
        JsonValue saved = new JsonReader().parse(once);
        assertEquals(SaveCodec.SAVE_VERSION, saved.getInt("saveVersion"));
        assertTrue(SaveCodec.SAVE_VERSION >= 14, "v14 or later (v15 NAT-08, v16 NAT-14a, v17 ASM-10)"); // v12 RG-4, v13 DC-02
        LoadResult again = SaveCodec.decode(once);
        assertTrue(again.isLoaded(), again.toString());
        assertEquals(TopPost.LEGACY_MANAGER_TITLE,
                StaffRoles.topPostOf(again.getGame(), again.getGame().getClubById(legacyId)).getContractTitle());
        assertEquals(once, SaveCodec.encode(again.getGame(), "MGR-03b", AT), "byte for byte");
    }

    @Test
    void aManTakingATopPostIsEngagedUnderTheClubsRungAndOtherPostsAreNotTitled() throws IOException {
        SaveGame game = SaveCodec.decode(read(AUTUMN)).getGame();
        Club club = game.getCurrentClub();
        Person p = new Person();
        TopPost.engaged(game, club, DatabaseLoader.getInstance().getProfessionByDataId(Profession.TRAINER), p);
        assertNull(p.getContractTitle());
        TopPost.engaged(game, club, DatabaseLoader.getInstance().getProfessionByDataId(Profession.SECRETARY), p);
        assertEquals(RoleTitles.of(game, club).rung(), p.getContractTitle());
    }

    private static String read(String resource) throws IOException {
        try (InputStream in = TopPostSaveTests.class.getClassLoader().getResourceAsStream(resource)) {
            assertNotNull(in, resource);
            return new String(new GZIPInputStream(in).readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
