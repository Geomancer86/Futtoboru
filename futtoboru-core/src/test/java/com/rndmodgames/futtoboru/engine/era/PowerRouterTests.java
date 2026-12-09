package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData;
import com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body;

/** GBH-04: the power router, owner by power / country / date, authority as the fallback. */
class PowerRouterTests {

    private static final LivingHistoryData DATA = LivingHistoryData.loadDefault();

    private static EraProfile.Event event(String authority, String power, List<String> countries) {
        LocalDate d = LocalDate.of(1900, 1, 1);
        return new EraProfile.Event("x", "rule", authority, d, d, countries, List.of(), List.of(), "k", List.of(),
                List.of(), "NORMAL", false, false, null, List.of(), "V", null, null, false, null, power);
    }

    private static String id(Body b) {
        return b == null ? null : b.id();
    }

    /** Every shipped event resolves to today's body (its authority's) for the whole 1888-1939 span. */
    @Test
    void everyCoreEventResolvesToTodaysBody() {
        List<EraProfile.Event> events = EraProfile.loadDefault().events();
        assertNotNull(events);
        for (EraProfile.Event e : events) {
            for (int y = 1888; y <= 1939; y += 3) {
                LocalDate d = LocalDate.of(y, 6, 1);
                assertEquals(id(DATA.body(e.authority())), id(DATA.ownerOf(e, d)), e.id() + " " + d);
            }
        }
    }

    @Test
    void powerMovesByDate() {
        assertNull(DATA.owner("wages-transfers", "england", LocalDate.of(1892, 1, 1)));
        assertEquals("football-league", id(DATA.owner("wages-transfers", "england", LocalDate.of(1895, 6, 1))));
        assertEquals("fa", id(DATA.owner("wages-transfers", "england", LocalDate.of(1905, 6, 1))));
    }

    @Test
    void powerMovesByCountry() {
        assertEquals("sfa", id(DATA.owner("discipline", "scotland", LocalDate.of(1900, 6, 1))));
        assertEquals("fa", id(DATA.owner("discipline", "england", LocalDate.of(1900, 6, 1))));
    }

    @Test
    void eventWithPowerFollowsTheOwnerAndFallsBack() {
        EraProfile.Event w = event("football-league", "wages-transfers", List.of());
        assertEquals("football-league", id(DATA.ownerOf(w, LocalDate.of(1895, 6, 1))));
        assertEquals("fa", id(DATA.ownerOf(w, LocalDate.of(1905, 6, 1))));
        // no holder yet: the sourced authority decides
        assertEquals("football-league", id(DATA.ownerOf(w, LocalDate.of(1890, 6, 1))));
        // no power: today's body
        assertEquals("ifab", id(DATA.ownerOf(event("ifab", null, List.of()), LocalDate.of(1905, 6, 1))));
        assertEquals("sfa", id(DATA.ownerOf(event("fa", "discipline", List.of("scotland")), LocalDate.of(1900, 6, 1))));
    }
}
