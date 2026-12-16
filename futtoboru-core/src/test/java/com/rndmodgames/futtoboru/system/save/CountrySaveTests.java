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
import java.time.LocalDateTime;
import java.util.Map;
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
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * DC-02 (D80): leagues save their country; a v12-or-older save's leagues, clubs and domestic competitions without a
 * country climb to v13 with England's (the only country that could be missing), and a new save round-trips its
 * countries to the same text.
 */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class CountrySaveTests {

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
    void theV12StepGivesEnglandToObjectsWithoutACountry() {
        JsonValue tree = new JsonReader().parse("{saveVersion:12,"
                + "leagues:[{id:1},{id:2,countryDataId:scotland},{id:3,country:argentina}],"
                + "clubs:[{id:10},{id:11,country:wales}],"
                + "competitions:[{id:20},{id:21,dataId:scottish-cup},{id:22,countryId:7},{id:23,kind:CONTINENTAL},"
                + "{id:24,dataId:british-home-championship}]}");
        Map<String, Long> ids = Map.of("england", 1L, "scotland", 2L);
        SaveMigrations.addCountries(tree, ids::get,
                c -> c == null ? CountryContext.LEGACY_COUNTRY : "scottish-cup".equals(c) ? "scotland" : null);

        JsonValue leagues = tree.get("leagues");
        assertEquals("england", leagues.get(0).getString("country"), "no country: England");
        assertEquals("scotland", leagues.get(1).getString("country"), "its calendar country");
        assertEquals("argentina", leagues.get(2).getString("country"), "kept");
        assertEquals("england", tree.get("clubs").get(0).getString("country"));
        assertEquals("wales", tree.get("clubs").get(1).getString("country"));
        JsonValue comps = tree.get("competitions");
        assertEquals(1L, comps.get(0).getLong("countryId"), "made in play, no record: England");
        assertEquals(2L, comps.get(1).getLong("countryId"), "its record's country");
        assertEquals(7L, comps.get(2).getLong("countryId"), "kept");
        assertFalse(comps.get(3).has("countryId"), "continental: no country");
        assertFalse(comps.get(4).has("countryId"), "a record of no country stays without");

        JsonValue climbed = SaveMigrations.migrate(new JsonReader().parse("{saveVersion:12,leagues:[{id:1}]}"), 12, 13);
        assertEquals(13, climbed.getInt("saveVersion"));
        assertEquals("england", climbed.get("leagues").get(0).getString("country"));
        assertTrue(SaveCodec.SAVE_VERSION >= 14, "v14 or later (v15 NAT-08, v16 NAT-14a, v17 ASM-10)");
    }

    @Test
    void anOldSaveLoadsWithEnglandOnEveryLeagueAndRoundTrips() throws IOException {
        String text;
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader().getResourceAsStream(OLD_SAVE))) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        LoadResult old = SaveCodec.decode(text);
        assertTrue(old.isLoaded(), old.toString());
        SaveGame game = old.getGame();
        assertFalse(Leagues.all(game).isEmpty());
        for (League l : Leagues.all(game)) {
            assertNotNull(l.getCountry(), l.getName());
            assertEquals("england", l.getCountry().getDataId(), l.getName() + ": a pre-DC-02 league is England's");
        }
        for (Club c : game.getAllClubs()) {
            assertNotNull(CountryContext.of(c), c.getName());
        }

        String once = SaveCodec.encode(game, "DC-02", AT);
        LoadResult again = SaveCodec.decode(once);
        assertTrue(again.isLoaded(), again.toString());
        assertEquals(once, SaveCodec.encode(again.getGame(), "DC-02", AT), "a second save is the same text");
        SaveCodec.rebind(game);
    }

    @Test
    void aNewGamesLeagueCountriesRoundTrip() {
        SaveGame game = NewGameFixture.newGame(application);
        // leagues formed by hand (the new game starts before the founding days): England's and Scotland's
        League fl = league(game, "football-league", "england");
        league(game, "scottish-league", "scotland").setCountryDataId("scotland");

        String once = SaveCodec.encode(game, "DC-02 new", AT);
        LoadResult loaded = SaveCodec.decode(once);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame back = loaded.getGame();
        League backFl = Leagues.byDataId(back, "football-league");
        assertEquals("england", backFl.getCountry().getDataId(), "the league's country is saved");
        assertNull(backFl.getCountryDataId(), "England's calendar country stays unset");
        assertEquals("scotland", Leagues.byDataId(back, "scottish-league").getCountry().getDataId());
        assertEquals(CountryContext.of(fl), CountryContext.of(backFl));
        String twice = SaveCodec.encode(back, "DC-02 new", AT);
        LoadResult third = SaveCodec.decode(twice);
        assertTrue(third.isLoaded(), third.toString());
        assertEquals(twice, SaveCodec.encode(third.getGame(), "DC-02 new", AT), "saves again to the same text");
        SaveCodec.rebind(game);
    }

    private static League league(SaveGame game, String dataId, String country) {
        League l = new League();
        l.setId(game.getIdAllocator().nextId());
        l.setDataId(dataId);
        l.setName(dataId);
        l.setLevel(1);
        l.setLeagueClubs(new java.util.ArrayList<>());
        l.setCountry(DatabaseLoader.getInstance().getCountryByDataId(country));
        game.getMainAuthority().getLeagues().add(l);
        return l;
    }
}
