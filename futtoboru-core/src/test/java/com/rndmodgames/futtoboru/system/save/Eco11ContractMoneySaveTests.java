package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.junit.jupiter.api.AfterEach;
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
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.CareerCurrency;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;

/**
 * ECO-11 (D73, finishing ECO-06): an Argentine club's contract terms are in pesos m$n in memory as in the save, so the
 * codec converts nothing: the D71 fixture's terms (engine pounds in a v7 save) come up x 11.45 once, are written as
 * they are held, and a second load gives the very same figures, which read as the D71 career showed them. The club's
 * band is in pesos too, and the v9 step turns a committee's wage band into the club's money once.
 */
@Tag("slow") // D111: 9 s, over the 2 s of a per-merge test
class Eco11ContractMoneySaveTests {

    private static final String ARGENTINA = "saves/v0.6.2_1893_argentina_may.json.gz";
    private static final LocalDateTime AT = LocalDateTime.of(2000, 1, 1, 0, 0);
    private static final BigDecimal PESOS = new BigDecimal("16.3296"); // 1893 m$n per pound, exchange_rates.json (FX-ARG D82: dated, not the 1899 parity 11.45)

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
        // FIX-FIXTURELEAK: the 1893 save chose its start season; the next class builds the shipped 1888-89 data
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @AfterEach
    void noCareer() {
        CareerCurrency.useGame(null);
    }

    @Test
    void anArgentineContractIsInPesosAndRoundTripsWithNoConversion() throws IOException {
        String text = read(ARGENTINA);
        Map<Long, BigDecimal> pounds = expenses(new JsonReader().parse(text), "argentina");
        assertTrue(!pounds.isEmpty(), "the fixture has Argentine engagements");

        LoadResult first = SaveCodec.decode(text);
        assertTrue(first.isLoaded(), first.toString());
        SaveGame game = first.getGame();
        int checked = 0;
        for (Club c : game.getAllClubs()) {
            for (PlayerContract k : c.getPlayerContracts()) {
                BigDecimal was = pounds.get(k.getId());
                if (was == null) {
                    continue;
                }
                assertEquals("ars-mn", c.getBookCurrency());
                assertEquals(0, was.multiply(PESOS).compareTo(k.getWeeklyExpenses()),
                        c.getName() + ": the terms are pesos in memory");
                checked++;
            }
        }
        assertTrue(checked > 0);

        String once = SaveCodec.encode(game, "ECO-11", AT);
        JsonValue saved = new JsonReader().parse(once);
        assertEquals(SaveCodec.SAVE_VERSION, saved.getInt("saveVersion"));
        Map<Long, BigDecimal> written = expenses(saved, "argentina");
        for (Club c : game.getAllClubs()) {
            for (PlayerContract k : c.getPlayerContracts()) {
                if (written.containsKey(k.getId())) {
                    assertEquals(0, k.getWeeklyExpenses().compareTo(written.get(k.getId())),
                            "written exactly as held: no conversion in the codec");
                }
            }
        }

        LoadResult second = SaveCodec.decode(once);
        assertTrue(second.isLoaded(), second.toString());
        assertEquals(written, expenses(new JsonReader().parse(SaveCodec.encode(second.getGame(), "ECO-11", AT)),
                "argentina"), "a second load and save give the same pesos");
        assertEquals(once, SaveCodec.encode(second.getGame(), "ECO-11", AT), "byte for byte");
    }

    @Test
    void theTermsReadAsTheD71CareerShowedThemAndTheBandIsInPesos() throws IOException {
        String text = read(ARGENTINA);
        Map<Long, BigDecimal> pounds = expenses(new JsonReader().parse(text), "argentina");
        SaveGame game = SaveCodec.decode(text).getGame();
        CareerCurrency.useGame(game);
        Club club = null;
        PlayerContract contract = null;
        for (Club c : game.getAllClubs()) {
            for (PlayerContract k : c.getPlayerContracts()) {
                if (contract == null && pounds.containsKey(k.getId())) {
                    club = c;
                    contract = k;
                }
            }
        }
        assertNotNull(contract);
        assertEquals(CareerCurrency.format(pounds.get(contract.getId()), club.getCountry().getCurrency()),
                ContractManager.money(contract, contract.getWeeklyExpenses()), "the same figure on the desk");

        int season = ContractCalendar.seasonOf(game.getGameDate().toLocalDate());
        ContractBand band = ContractManager.bandOf(game, club, season);
        ContractBand poundBand = ContractBand.forStanding(DatabaseLoader.getInstance().getContractBands(season),
                club.getDataId(), band.getStanding());
        assertEquals(0, poundBand.getAmateurExpenses().multiply(PESOS).setScale(2, java.math.RoundingMode.HALF_UP)
                .compareTo(band.getAmateurExpenses()), "the club's band, amateur expenses and all, is in pesos");
        assertEquals(0, BookMoney.toBooks(club, poundBand.getAmateurExpenses()).compareTo(band.getAmateurExpenses()));
    }

    @Test
    void theV9StepTurnsACommitteesWageBandIntoTheClubsMoneyOnce() {
        String text = "{saveVersion:9,clubs:[{id:1,country:argentina,bookCurrency:ars-mn,committee:{wageBandPence:360}},"
                + "{id:2,country:england,bookCurrency:gbp,committee:{wageBandPence:360}},{id:3,country:argentina,"
                + "bookCurrency:ars-mn}]}";
        JsonValue tree = new JsonReader().parse(text);
        SaveMigrations.migrate(tree, 9, 10);
        assertEquals(10, tree.getInt("saveVersion"));
        JsonValue ar = tree.get("clubs").child;
        assertEquals(4122, ar.get("committee").getInt("wageBandPence"), "360 pence x 11.45");
        assertEquals(360, ar.next.get("committee").getInt("wageBandPence"), "a £ club is not touched");
    }

    private static Map<Long, BigDecimal> expenses(JsonValue root, String country) {
        Map<Long, BigDecimal> out = new HashMap<>();
        for (JsonValue c = root.get("clubs").child; c != null; c = c.next) {
            if (!country.equals(c.getString("country", null)) || !c.has("playerContracts")) {
                continue;
            }
            for (JsonValue k = c.get("playerContracts").child; k != null; k = k.next) {
                if (k.has("weeklyExpenses") && k.has("id")) {
                    out.put(k.getLong("id"), new BigDecimal(k.getString("weeklyExpenses")));
                }
            }
        }
        return out;
    }

    private String read(String resource) throws IOException {
        try (InputStream in = new GZIPInputStream(getClass().getClassLoader().getResourceAsStream(resource))) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
