package com.rndmodgames.futtoboru.engine.messages;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Properties;
import java.util.function.Function;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * PRESS-FIN (ERA_ECONOMY_MONEY §7 item 2): the season's-end price line and the Finances "prices since" line read the
 * drift of the World option: Off holds, Reduced rises a very little, Historical a little; a save with no option holds.
 */
class PriceLineTest {

    private static Properties en;
    /** the end of the first season (1888-89): the letter speaks of the coming season */
    private static final LocalDate SEASON_END = LocalDate.of(1889, 4, 20);

    @BeforeAll
    static void bundle() throws IOException {
        en = new Properties();
        try (InputStream in = PriceLineTest.class.getResourceAsStream("/mods/language/BaseBundle_en_uk.properties")) {
            assertNotNull(in);
            en.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
    }

    private static Function<String, String> text() {
        return key -> en.getProperty(key, key);
    }

    private static SaveGame game(String mode) {
        SaveGame game = new SaveGame();
        game.setGameStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        if (mode != null) {
            game.getWorld().put(WorldOptions.INFLATION, mode);
        }
        return game;
    }

    @Test
    void historicalRisesALittle() {
        String line = PriceLine.seasonEnd(game(Inflation.HISTORICAL), SEASON_END, text());
        assertEquals("Prices have risen a little this year: what cost £100 in 1888 will cost £100 5s next season, and "
                + "wages and rent follow.", line);
    }

    @Test
    void reducedRisesAVeryLittle() {
        String line = PriceLine.seasonEnd(game(Inflation.REDUCED), SEASON_END, text());
        assertTrue(line.startsWith("Prices have risen a very little this year"), line);
        assertTrue(line.contains("will cost £100 2s 5d next season"), line);
    }

    @Test
    void offAndAnOldSaveHoldPrices() {
        for (String mode : new String[] { Inflation.OFF, null }) {
            String line = PriceLine.seasonEnd(game(mode), SEASON_END, text());
            assertTrue(line.startsWith("Prices have held this year: what cost £100 in 1888 still costs £100"), line);
            assertFalse(line.contains("{"), line);
        }
    }

    @Test
    void theSecondSeasonCompoundsTheSameDrift() {
        // the end of 1889-90: the UK index from 1888 (100) to 1890 (100.5), the drift the costs use
        String line = PriceLine.seasonEnd(game(Inflation.HISTORICAL), LocalDate.of(1890, 4, 19), text());
        assertTrue(line.contains("will cost £100 10s next season"), line);
    }

    @Test
    void theFinancesLineReadsTodaysLevelSinceTheStart() {
        LocalDate secondSeason = LocalDate.of(1889, 10, 5);
        assertEquals("Prices since 1888: what cost £100 then costs £100 5s now.",
                PriceLine.since(game(Inflation.HISTORICAL), secondSeason, text()));
        assertEquals("Prices since 1888: what cost £100 then costs £100 now.",
                PriceLine.since(game(Inflation.HISTORICAL), LocalDate.of(1888, 10, 6), text()),
                "the start season is the base");
        assertEquals("Prices since 1888 have held: £100 then is £100 now.",
                PriceLine.since(game(Inflation.OFF), secondSeason, text()));
    }
}
