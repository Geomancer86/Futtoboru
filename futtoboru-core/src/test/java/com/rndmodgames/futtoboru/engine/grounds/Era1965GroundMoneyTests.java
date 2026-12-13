package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Inflation;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;

/**
 * ENGREV-13/21 (D31): a 1965 career pays ground works at 1965 prices (the price list is in 1888 pounds, carried by the
 * index), the 1888 career is unchanged, and a floodlight costs about twelve thousand pounds in 1965.
 */
class Era1965GroundMoneyTests {

    private static SaveGame game(LocalDateTime start) {
        SaveGame game = new SaveGame();
        game.setSeed(1L);
        game.setGameStartDate(start);
        game.setGameDate(start);
        Season season = new Season();
        season.setStartDate(start);
        Inflation.select(Inflation.HISTORICAL);
        WorldOptions.record(game, season, "ecs");
        return game;
    }

    @Test
    void the1888CareerPaysTheListPrices() {
        SaveGame g = game(LocalDateTime.of(1888, 9, 1, 0, 0));
        assertEquals(GroundWorks.of(GroundWorks.STAND).costPence(), GroundWorks.priced(g, GroundWorks.STAND).costPence());
        assertEquals(GroundWorks.of(GroundWorks.STAND).costPence(), GroundWorks.priced(null, GroundWorks.STAND).costPence());
    }

    @Test
    void the1965CareerPaysTheEraPrices() {
        SaveGame g = game(LocalDateTime.of(1965, 8, 1, 0, 0));
        GroundWorks.Work stand = GroundWorks.priced(g, GroundWorks.STAND);
        assertEquals(Math.round(600 * 240 * 6.4), stand.costPence(), 1, "1888 pounds x the 1965 price level (6.4)");
        assertEquals(GroundWorks.of(GroundWorks.STAND).places(), stand.places(), "the room built does not change");
        BigDecimal lights = BigDecimal.valueOf(GroundWorks.priced(g, GroundWorks.FLOODLIGHTS).costPence())
                .divide(BigDecimal.valueOf(240));
        assertTrue(lights.compareTo(BigDecimal.valueOf(10000)) > 0 && lights.compareTo(BigDecimal.valueOf(15000)) < 0,
                "floodlights about 12,000 pounds in 1965: " + lights);
        assertNotNull(GroundWorks.priced(g, GroundWorks.PRESS));
        assertFalse(GroundWorks.priced(g, GroundWorks.STAND).costPence() == GroundWorks.of(GroundWorks.STAND).costPence());
    }
}
