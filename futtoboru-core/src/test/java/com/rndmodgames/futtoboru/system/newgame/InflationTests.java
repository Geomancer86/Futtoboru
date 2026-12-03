package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** CRAM-INFLATION: the drift per mode, the badge and the save round-trip. */
class InflationTests {

    @AfterEach
    void reset() {
        Inflation.select(Inflation.DEFAULT);
    }

    private static SaveGame game(String mode) {
        SaveGame game = new SaveGame();
        game.setSeed(1L);
        game.setGameStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        Season season = new Season();
        season.setStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        Inflation.select(mode);
        WorldOptions.record(game, season, "ecs"); // E06-FLIP: the default engine (D53)
        return game;
    }

    @Test
    void driftPerMode() {
        assertEquals(1.0, Inflation.factor(Inflation.HISTORICAL, 0), 0);
        assertEquals(1.0, Inflation.factor(Inflation.OFF, 4), 0);
        assertEquals(Math.pow(1.02, 4), Inflation.factor(Inflation.HISTORICAL, 4), 1e-12);
        assertEquals(Math.pow(1.01, 4), Inflation.factor(Inflation.REDUCED, 4), 1e-12);
        assertTrue(Inflation.factor(Inflation.HISTORICAL, 4) < 1.09, "nearly invisible in 1.0");
        assertEquals(Inflation.DEFAULT, Inflation.parse("nonsense"));
    }

    @Test
    void costFactorFollowsSeasonsFromTheStart() {
        SaveGame game = game(Inflation.HISTORICAL);
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.costFactor(game, LocalDate.of(1889, 3, 1))));
        assertEquals(0, new BigDecimal("1.020000").compareTo(Inflation.costFactor(game, LocalDate.of(1889, 10, 1))));
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.costFactor(game("off"), LocalDate.of(1891, 10, 1))));
        assertEquals(0, BigDecimal.ONE.compareTo(Inflation.costFactor(new SaveGame(), LocalDate.of(1891, 10, 1))));
    }

    @Test
    void recordedBadgedAndSaved() {
        SaveGame def = game(Inflation.HISTORICAL);
        assertTrue(WorldOptions.nonDefault(def).isEmpty());
        SaveGame reduced = game(Inflation.REDUCED);
        assertEquals("reduced", WorldOptions.nonDefault(reduced).get(WorldOptions.INFLATION));
        String text = SaveCodec.encode(reduced, "World", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult result = SaveCodec.decode(text);
        assertEquals("reduced", result.getGame().getWorld().get(WorldOptions.INFLATION));
    }

    @Test
    void wagesRentAndGatesFollowTheSameLevel() {
        SaveGame game = game(Inflation.HISTORICAL);
        BigDecimal start = Inflation.costFactor(game, LocalDate.of(1888, 11, 1));
        BigDecimal later = Inflation.costFactor(game, LocalDate.of(1890, 11, 1));
        BigDecimal wages = new BigDecimal("120.00");
        assertEquals(wages, Inflation.apply(wages, start), "1.0 in the start season: untouched");
        assertEquals(new BigDecimal("124.85"), Inflation.apply(wages, later), "two seasons of 2%");
        assertEquals(new BigDecimal("0.0300"), Inflation.apply(new BigDecimal("0.0300"), start));
        assertEquals(new BigDecimal("0.03"), Inflation.apply(new BigDecimal("0.0250"), Inflation.costFactor(game, LocalDate.of(1889, 10, 1))),
                "a 2d gate becomes 2.04d, to the penny");
        assertEquals(new BigDecimal("55.00"), Inflation.apply(new BigDecimal("55.00"),
                Inflation.costFactor(game("off"), LocalDate.of(1891, 10, 1))));
        assertEquals(null, Inflation.apply(null, later));
    }
}
