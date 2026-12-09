package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;

/**
 * VOICE-ERA: the era table steps {@code rules.benchOrders} up over the years, and the bench-orders rule (the voice
 * params built by {@link PhysicsParams#withEra}) picks the rows up: none in 1888, more in later seasons. Data only.
 */
class EraBenchOrdersTest {

    private static int bench(LocalDate day) {
        return new PhysicsParams().withEra(EraRules.at(day), day.getYear()).voice.benchOrders;
    }

    @Test
    void eighteenEightyEightHasNoOrdersInPlay() {
        assertEquals(0, EraRules.at(LocalDate.of(1888, 9, 8)).getInt("rules.benchOrders"));
        assertEquals(0, bench(LocalDate.of(1888, 9, 8)));
        assertEquals(0, bench(LocalDate.of(1892, 3, 1)), "the 1.0 seasons stay at 0");
    }

    @Test
    void laterSeasonsGiveTheBenchMore() {
        int nineties = bench(LocalDate.of(1895, 1, 5));
        int thirties = bench(LocalDate.of(1935, 1, 5));
        int modern = bench(LocalDate.of(1994, 1, 5));
        assertTrue(nineties > 0, "1890s: word through the captain at a dead ball");
        assertTrue(thirties > nineties, "the dugout: the touchline voice");
        assertTrue(modern > thirties, "the technical area: full instructions");
        assertEquals(3, modern);
    }
}
