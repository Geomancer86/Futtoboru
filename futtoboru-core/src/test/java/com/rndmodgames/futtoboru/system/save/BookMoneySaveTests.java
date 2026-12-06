package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.Amount;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.CareerCurrency;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-05 + ECO-06 (D73, ECONOMY_1965 §2.5): every club has a book money; a v9 save holds an Argentine club's books in
 * pesos m$n (the D71 engine pounds x 11.45) and the game keeps them in pesos in memory too. The D71 Argentine fixture
 * climbs to v9 with its books converted once (a second load does not convert again, the same figures come back and
 * read as they did before ECO-06), and an English save is the same text after a round trip.
 */
class BookMoneySaveTests {

    private static final String ARGENTINA = "saves/v0.6.2_1893_argentina_may.json.gz";
    private static final String ENGLAND = "saves/v0.6.1_1888-89_autumn.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final BigDecimal PESOS = new BigDecimal("11.45");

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

    private static GameData data() {
        return DatabaseLoader.getInstance().getGameData();
    }

    @Test
    void theV8StepConvertsAnArgentineClubOnceAndLeavesPoundsAlone() {
        String text = "{saveVersion:8,game:{gameDate:\"1893-05-08T04:00\"},clubs:["
                + "{id:1,country:argentina,clubBalance:\"10.00\",committee:{startBalance:\"2\"},"
                + "playerContracts:[{weeklyExpenses:\"0.10\",relegationWageDrop:\"5\",season:1893}],"
                + "budget:{expectedGates:\"100\"}},"
                + "{id:2,country:scotland,clubBalance:\"10.00\"}]}";
        JsonValue tree = new JsonReader().parse(text);
        SaveMigrations.migrate(tree, 8, 9);
        assertEquals(9, tree.getInt("saveVersion"));
        JsonValue ar = tree.get("clubs").child;
        JsonValue sc = ar.next;
        assertEquals("ars-mn", ar.getString("bookCurrency"));
        assertEquals(0, new BigDecimal("114.5").compareTo(new BigDecimal(ar.getString("clubBalance"))));
        assertEquals(0, new BigDecimal("22.9").compareTo(new BigDecimal(ar.get("committee").getString("startBalance"))));
        JsonValue contract = ar.get("playerContracts").child;
        assertEquals(0, new BigDecimal("1.145").compareTo(new BigDecimal(contract.getString("weeklyExpenses"))));
        assertEquals("5", contract.getString("relegationWageDrop"), "a percentage is not money");
        assertEquals(1893, contract.getInt("season"));
        assertEquals(0, new BigDecimal("1145").compareTo(new BigDecimal(ar.get("budget").getString("expectedGates"))));
        assertEquals(Amount.GBP, sc.getString("bookCurrency"));
        assertEquals("10.00", sc.getString("clubBalance"), "a £ club's books are not touched");

        String once = tree.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json);
        BookMoney.migrate(tree, data());
        assertEquals(once, tree.toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json),
                "a tagged club is never converted twice");
    }

    @Test
    void theD71ArgentineSaveIsConvertedOnceAndShowsTheSameFigures() throws IOException {
        String text = read(ARGENTINA);
        assertFalse(text.contains("\"bookCurrency\""), "written before ECO-05");
        Map<Long, BigDecimal> pounds = balances(new JsonReader().parse(text));
        Map<Long, String> countries = countries(new JsonReader().parse(text));
        assertTrue(countries.containsValue("argentina"));

        LoadResult first = SaveCodec.decode(text);
        assertTrue(first.isLoaded(), first.toString());
        SaveGame game = first.getGame();
        assertEngineBalances(game, pounds, countries);

        String once = SaveCodec.encode(game, "ECO-05", AT);
        JsonValue saved = new JsonReader().parse(once);
        assertEquals(SaveCodec.SAVE_VERSION, saved.getInt("saveVersion"));
        Map<Long, BigDecimal> books = balances(saved);
        int argentine = 0;
        for (Map.Entry<Long, BigDecimal> e : pounds.entrySet()) {
            boolean peso = "argentina".equals(countries.get(e.getKey()));
            BigDecimal expected = peso ? e.getValue().multiply(PESOS) : e.getValue();
            assertEquals(0, expected.compareTo(books.get(e.getKey())), "club " + e.getKey() + " written in its money");
            argentine += peso ? 1 : 0;
        }
        assertTrue(argentine > 0);

        LoadResult second = SaveCodec.decode(once);
        assertTrue(second.isLoaded(), second.toString());
        assertEngineBalances(second.getGame(), pounds, countries);
        assertEquals(once, SaveCodec.encode(second.getGame(), "ECO-05", AT),
                "a v9 save loads without a second conversion and saves to the same text");
    }

    @Test
    void anEnglishSaveIsTheSameTextAfterARoundTrip() throws IOException {
        String text = read(ENGLAND);
        Map<Long, BigDecimal> pounds = balances(new JsonReader().parse(text));

        LoadResult first = SaveCodec.decode(text);
        assertTrue(first.isLoaded(), first.toString());
        for (Club c : first.getGame().getAllClubs()) {
            assertEquals(Amount.GBP, c.getBookCurrency(), c.getName());
        }
        String once = SaveCodec.encode(first.getGame(), "ECO-05", AT);
        Map<Long, BigDecimal> books = balances(new JsonReader().parse(once));
        for (Map.Entry<Long, BigDecimal> e : pounds.entrySet()) {
            assertEquals(e.getValue(), books.get(e.getKey()), "pounds unchanged, scale and all");
        }
        LoadResult second = SaveCodec.decode(once);
        assertTrue(second.isLoaded(), second.toString());
        assertEquals(once, SaveCodec.encode(second.getGame(), "ECO-05", AT), "byte for byte");
    }

    private static void assertEngineBalances(SaveGame game, Map<Long, BigDecimal> pounds, Map<Long, String> countries) {
        for (Map.Entry<Long, BigDecimal> e : pounds.entrySet()) {
            Club c = game.getClubById(e.getKey());
            assertNotNull(c, "club " + e.getKey());
            boolean peso = "argentina".equals(countries.get(e.getKey()));
            assertEquals(peso ? "ars-mn" : Amount.GBP, c.getBookCurrency(), c.getName());
            if (!peso) {
                assertEquals(e.getValue(), c.getClubBalance(), c.getName() + ": a £ club keeps the same pounds");
                continue;
            }
            // ECO-06: the books are pesos in memory, and they read as the D71 career showed its pounds
            assertEquals(0, e.getValue().multiply(PESOS).compareTo(c.getClubBalance()), c.getName() + ": in pesos");
            assertEquals(CareerCurrency.format(e.getValue(), c.getCountry().getCurrency()),
                    BookMoney.text(c, c.getClubBalance()), c.getName() + ": the same figure on the desk");
        }
    }

    private static Map<Long, BigDecimal> balances(JsonValue root) {
        Map<Long, BigDecimal> out = new HashMap<>();
        for (JsonValue c = root.get("clubs").child; c != null; c = c.next) {
            if (c.has("clubBalance") && c.get("clubBalance").isString()) {
                out.put(c.getLong("id"), new BigDecimal(c.getString("clubBalance")));
            }
        }
        return out;
    }

    private static Map<Long, String> countries(JsonValue root) {
        Map<Long, String> out = new HashMap<>();
        for (JsonValue c = root.get("clubs").child; c != null; c = c.next) {
            out.put(c.getLong("id"), c.getString("country", null));
        }
        return out;
    }

    private String read(String resource) throws IOException {
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader().getResourceAsStream(resource))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
