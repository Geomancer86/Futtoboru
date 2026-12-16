package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * C2-04 (D73, COMPETITIONS_V2 §4.3): the game holds its governing bodies ({@code SaveGame.bodies}, the main authority
 * first) and {@link Leagues#all} iterates them. A v7-or-older save climbs to v8 with {@code [mainAuthority]}, so it sees
 * exactly the leagues it saw before, in the same order, and saves again to the same text; a second body and its league
 * survive a save and load.
 */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class SaveBodiesTests {

    private static final String OLD_SAVE = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);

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
    void theV7StepWrapsTheMainAuthorityAsTheOnlyBody() {
        JsonValue tree = new JsonReader().parse("{saveVersion:7,game:{mainAuthority:900000}}");
        SaveMigrations.migrate(tree, 7, 8);
        JsonValue bodies = tree.get("game").get("bodies");
        assertNotNull(bodies);
        assertEquals(1, bodies.size);
        assertEquals(900000L, bodies.child.asLong());
        assertEquals(8, tree.getInt("saveVersion"));

        JsonValue none = SaveMigrations.addBodies(new JsonReader().parse("{game:{}}"));
        assertEquals(0, none.get("game").get("bodies").size, "no main authority: no body");

        JsonValue already = SaveMigrations.addBodies(new JsonReader().parse("{game:{mainAuthority:1,bodies:[1,2]}}"));
        assertEquals(2, already.get("game").get("bodies").size, "a tree with bodies is left as it is");
    }

    @Test
    void anOldSaveLoadsWithItsMainAuthorityAsTheOnlyBodyAndRoundTrips() throws IOException {
        String text;
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader().getResourceAsStream(OLD_SAVE))) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        assertFalse(text.contains("\"bodies\""), "written before C2-04");

        LoadResult old = SaveCodec.decode(text);
        assertTrue(old.isLoaded(), old.toString());
        SaveGame game = old.getGame();
        Authority main = game.getMainAuthority();
        assertNotNull(main);
        assertEquals(List.of(main), game.getBodies(), "the main authority is the one body");
        assertEquals(nonNull(main.getLeagues()), Leagues.all(game), "the same leagues in the same order");
        assertFalse(Leagues.all(game).isEmpty());
        for (League l : Leagues.all(game)) {
            assertSame(main, Leagues.bodyOf(game, l));
        }

        String once = SaveCodec.encode(game, "C2-04", AT);
        assertTrue(once.contains("\"saveVersion\": " + SaveCodec.SAVE_VERSION)
                || once.contains("\"saveVersion\":" + SaveCodec.SAVE_VERSION));
        assertTrue(once.contains("\"bodies\""), "a v8 save writes its bodies");
        LoadResult again = SaveCodec.decode(once);
        assertTrue(again.isLoaded(), again.toString());
        SaveGame reloaded = again.getGame();
        assertEquals(1, reloaded.getBodies().size());
        assertSame(reloaded.getMainAuthority(), reloaded.getBodies().get(0), "one object, not a copy");
        assertEquals(ids(Leagues.all(game)), ids(Leagues.all(reloaded)));
        assertEquals(once, SaveCodec.encode(reloaded, "C2-04", AT), "a second save is the same text");
    }

    @Test
    void aSecondBodyAndItsLeagueRoundTripAfterTheMainOnes() {
        SaveGame game = NewGameFixture.newGame(application);
        List<Long> mainLeagues = ids(Leagues.all(game));
        assertEquals(List.of(game.getMainAuthority()), game.getBodies(), "a new career: the main authority");

        Authority body = new Authority();
        body.setId(game.getIdAllocator().nextId());
        body.setDataId("test-body");
        body.setName("Test Body");
        League league = new League();
        league.setId(game.getIdAllocator().nextId());
        league.setDataId("test-league");
        league.setName("Test League");
        body.getLeagues().add(league);
        game.addBody(body);
        game.addBody(body);
        assertEquals(2, game.getBodies().size(), "no duplicates");
        List<Long> expected = new ArrayList<>(mainLeagues);
        expected.add(league.getId());
        assertEquals(expected, ids(Leagues.all(game)), "the main body's leagues, then the second body's");
        assertSame(body, Leagues.bodyOf(game, league));

        String once = SaveCodec.encode(game, "C2-04 bodies", AT);
        LoadResult loaded = SaveCodec.decode(once);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        assertEquals(2, back.getBodies().size());
        assertSame(back.getMainAuthority(), back.getBodies().get(0));
        assertEquals("test-body", back.getBodies().get(1).getDataId());
        assertEquals(expected, ids(Leagues.all(back)));
        assertEquals("test-league", Leagues.byDataId(back, "test-league").getDataId());
        // (a fresh career's first load fills its owner's languages: compare the second and third saves)
        String twice = SaveCodec.encode(back, "C2-04 bodies", AT);
        LoadResult third = SaveCodec.decode(twice);
        assertTrue(third.isLoaded(), third.toString());
        assertEquals(2, third.getGame().getBodies().size());
        assertEquals(twice, SaveCodec.encode(third.getGame(), "C2-04 bodies", AT), "saves again to the same text");
        SaveCodec.rebind(game);
    }

    @Test
    void replacingTheMainAuthorityKeepsItFirst() {
        SaveGame game = new SaveGame();
        Authority a = new Authority();
        Authority b = new Authority();
        Authority other = new Authority();
        game.setMainAuthority(a);
        game.addBody(other);
        game.setMainAuthority(b);
        assertEquals(List.of(b, other), game.getBodies());
    }

    private static List<League> nonNull(List<League> leagues) {
        List<League> out = new ArrayList<>();
        for (League l : leagues) {
            if (l != null) {
                out.add(l);
            }
        }
        return out;
    }

    private static List<Long> ids(List<League> leagues) {
        List<Long> out = new ArrayList<>();
        for (League l : leagues) {
            out.add(l.getId());
        }
        return out;
    }
}
