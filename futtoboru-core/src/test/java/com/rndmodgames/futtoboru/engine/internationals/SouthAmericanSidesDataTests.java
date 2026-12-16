package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-D-CSUR (D88): Chile, Peru and Paraguay windows and managers, and posts and selection for every CONMEBOL side. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class SouthAmericanSidesDataTests extends BaseTest {

    private static final NationalData N = NationalData.of(GameData.loadDefault());

    @Test
    void chileHasAWindowIn1966AndAManagerIn1970() {
        assertTrue(anyWindowIn("ffch", 1966), "Chile has own window rows in 1966");
        assertTrue(!N.windows("ffch", LocalDate.of(1966, 7, 12)).isEmpty() || !N.windows("ffch", LocalDate.of(1966, 7, 13)).isEmpty()
                || anyWindowIn("ffch", 1966));
        assertEquals("Francisco Hormazabal", N.selection("chile", LocalDate.of(1970, 3, 1)).person());
        assertEquals("Fernando Riera", N.selection("chile", LocalDate.of(1970, 9, 1)).person());
    }

    @Test
    void peruHasAWindowRoundItsFirst1970WorldCupMatch() {
        assertTrue(!N.windows("fpf-peru", LocalDate.of(1970, 6, 2)).isEmpty(), "Peru v Bulgaria, Leon, 2 Jun 1970");
        assertEquals("Didi", N.selection("peru", LocalDate.of(1970, 6, 2)).person());
    }

    @Test
    void paraguayHasAManagerIn1979() {
        assertEquals("Ranulfo Miranda", N.selection("paraguay", LocalDate.of(1979, 12, 1)).person());
        assertTrue(anyWindowIn("apf", 1969), "Paraguay has own window rows in 1969");
    }

    @Test
    void everyConmebolSideHasAPostAndASelectionRowIn1975() {
        LocalDate day = LocalDate.of(1975, 6, 1);
        Map<String, String> body = Map.of("argentina", "argentine-association-football-league", "brazil", "cbd", "uruguay", "auf",
                "chile", "ffch", "peru", "fpf-peru", "paraguay", "apf", "bolivia", "fbf", "colombia", "fcf", "ecuador", "fef",
                "venezuela", "fvf");
        for (Map.Entry<String, String> e : body.entrySet()) {
            assertNotNull(N.posts(e.getValue(), day), e.getKey() + " has a post row in 1975");
            assertNotNull(N.selection(e.getKey(), day), e.getKey() + " has a selection row in 1975");
        }
    }

    private static boolean anyWindowIn(String body, int year) {
        for (LocalDate d = LocalDate.of(year, 1, 1); d.getYear() == year; d = d.plusDays(1)) {
            if (!N.windows(body, d).isEmpty()) {
                return true;
            }
        }
        return false;
    }
}
