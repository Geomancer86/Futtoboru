package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.CareerCurrency;
import com.rndmodgames.futtoboru.engine.finances.Redenominations;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * ECO-09 (D73): a game saved the day before the peso ley loads, crosses 1 Jan 1970 (every Argentine club's books
 * divided by 100 and kept in pesos ley), saves and loads again with the same figures and money, and is never
 * converted twice.
 */
@Tag("slow") // D111: 11 s, over the 2 s of a per-merge test
class Eco09RedenominationSaveTests {

    private static final String ARGENTINA = "saves/v0.6.2_1893_argentina_may.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final LocalDate PESO_LEY = LocalDate.of(1970, 1, 1);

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

    @AfterEach
    void noDay() {
        CareerCurrency.useGame(null);
        BookMoney.useDay(null);
    }

    @Test
    void aSaveRoundTripsAcrossThePesoLeyDay() throws IOException {
        LoadResult loaded = SaveCodec.decode(read(ARGENTINA));
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame game = loaded.getGame();
        game.setGameDate(PESO_LEY.minusDays(1).atTime(4, 0));
        String eve = SaveCodec.encode(game, "ECO-09", AT);

        SaveGame before = SaveCodec.decode(eve).getGame();
        Map<Long, BigDecimal> mn = new HashMap<>();
        for (Club c : before.getAllClubs()) {
            mn.put(c.getId(), c.getClubBalance());
            if ("ars-mn".equals(c.getBookCurrency())) {
                assertEquals("argentina", c.getCountry().getDataId());
            }
        }
        before.setGameDate(PESO_LEY.atTime(4, 0));
        Map<String, Redenominations.Change> changes = Redenominations.daily(before, PESO_LEY, null);
        assertTrue(changes.containsKey("ars-mn"), changes.toString());
        int argentine = changes.get("ars-mn").clubs();
        assertTrue(argentine > 0);

        String after = SaveCodec.encode(before, "ECO-09", AT);
        LoadResult again = SaveCodec.decode(after);
        assertTrue(again.isLoaded(), again.toString());
        int converted = 0;
        for (Club c : again.getGame().getAllClubs()) {
            BigDecimal was = mn.get(c.getId());
            if ("argentina".equals(c.getCountry() == null ? null : c.getCountry().getDataId())) {
                assertEquals("ars-ley", c.getBookCurrency(), c.getName());
                if (was != null) {
                    assertEquals(0, was.divide(BigDecimal.valueOf(100)).compareTo(c.getClubBalance()), c.getName());
                }
                converted++;
            } else if (was != null) {
                assertEquals(0, was.compareTo(c.getClubBalance()), c.getName() + ": not touched");
            }
        }
        assertEquals(argentine, converted);

        // the next day, after a load: nothing converts again, and the save is the same text
        SaveGame next = again.getGame();
        assertTrue(Redenominations.daily(next, PESO_LEY.plusDays(1), null).isEmpty());
        assertEquals(after, SaveCodec.encode(next, "ECO-09", AT), "never converted twice");
    }

    private String read(String resource) throws IOException {
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader().getResourceAsStream(resource))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
