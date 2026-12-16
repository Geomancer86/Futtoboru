package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;

/** H-14c: the World Cup screen's data never shows the future: fixtures before, played games mid-way, a bracket after. */
@Tag("slow") // D111: 13 s, over the 2 s of a per-merge test
class WorldCupViewTests extends BaseTest {

    private static Tournament.Result cup() {
        return Tournament.play(GameData.loadDefault(), 1966L);
    }

    @Test
    void beforeTheTournamentOnlyFixtures() {
        WorldCupView v = WorldCupView.of(cup(), LocalDate.of(1966, 7, 11));
        assertFalse(v.started());
        assertEquals(4, v.groups().size());
        v.groups().forEach(g -> {
            g.table().forEach(r -> assertEquals(0, r.played()));
            g.lines().forEach(l -> {
                assertFalse(l.played());
                assertNotNull(l.venue());
            });
        });
        assertNull(v.winner());
        v.stages().forEach(s -> s.lines().forEach(l -> assertNull(l.home())));
    }

    @Test
    void midTournamentOnlyPlayedGamesCount() {
        LocalDate day = LocalDate.of(1966, 7, 17);
        WorldCupView v = WorldCupView.of(cup(), day);
        assertTrue(v.started());
        int played = 0;
        for (WorldCupView.Group g : v.groups()) {
            int rows = g.table().stream().mapToInt(Tournament.Row::played).sum();
            long lines = g.lines().stream().filter(WorldCupView.Line::played).count();
            assertEquals(lines * 2, rows);
            for (WorldCupView.Line l : g.lines()) {
                assertEquals(l.date().isBefore(day), l.played());
            }
            played += (int) lines;
        }
        assertTrue(played > 0 && played < 24);
        assertNull(v.winner());
    }

    @Test
    void afterTheFinalTheBracketIsComplete() {
        Tournament.Result r = cup();
        WorldCupView v = WorldCupView.of(r, LocalDate.of(1966, 8, 15));
        assertEquals(r.winner(), v.winner());
        assertEquals(r.runnerUp(), v.runnerUp());
        assertEquals(4, v.stages().size());
        v.stages().forEach(s -> s.lines().forEach(l -> {
            assertTrue(l.played());
            assertNotNull(l.home());
        }));
        for (WorldCupView.Group g : v.groups()) {
            assertEquals(r.tables().get(g.name()).get(0).country(), g.table().get(0).country());
        }
    }

    @Test
    void offeredOnlyNearTheTournamentYear() {
        Tournament.Result r = cup();
        assertTrue(WorldCupView.offered(r, LocalDate.of(1965, 8, 14)));
        assertFalse(WorldCupView.offered(r, LocalDate.of(1888, 9, 1)));
    }
}
