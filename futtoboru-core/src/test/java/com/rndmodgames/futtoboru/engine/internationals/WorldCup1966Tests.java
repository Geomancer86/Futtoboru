package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;

/** H-14a: the sixteen sides and four groups load, and the tournament has a winner and round news, deterministically. */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class WorldCup1966Tests extends BaseTest {

    @Test
    void sixteenSidesInFourGroupsPlayToAWinner() {
        GameData data = GameData.loadDefault();
        Tournament.Result r = Tournament.play(data, 1966L);
        assertNotNull(r);
        assertEquals(4, r.tables().size());
        Set<String> sides = new HashSet<>(r.sides());
        assertEquals(16, sides.size());
        assertTrue(sides.containsAll(List.of("england", "west-germany", "north-korea", "soviet-union", "bulgaria")));
        assertEquals(24, r.stage("group").size());
        assertEquals(4, r.stage("quarter-final").size());
        assertEquals(2, r.stage("semi-final").size());
        assertEquals(1, r.stage("final").size());
        assertTrue(sides.contains(r.winner()));
        assertNotEquals(r.winner(), r.runnerUp());
        for (var rows : r.tables().values()) {
            assertEquals(4, rows.size());
            rows.forEach(row -> assertEquals(3, row.played()));
        }
        assertEquals(r.winner(), Tournament.play(data, 1966L).winner()); // the same career, the same winner
    }

    @Test
    void roundNewsInTheWeeksOfTheTournament() {
        Tournament.Result r = Tournament.play(GameData.loadDefault(), 7L);
        List<String> lines = new ArrayList<>();
        LocalDate monday = LocalDate.of(1966, 7, 11);
        while (monday.isBefore(LocalDate.of(1966, 8, 8))) {
            lines.addAll(Tournament.weekLines(r, monday, monday.plusDays(7), id -> id, key -> key + " {0}"));
            monday = monday.plusDays(7);
        }
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("paper_wc_round_group")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("paper_wc_round_quarter_final")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("paper_wc_round_semi_final")));
        assertTrue(lines.stream().anyMatch(l -> l.startsWith("paper_wc_champions")));
        assertTrue(Tournament.weekLines(r, LocalDate.of(1966, 8, 8), LocalDate.of(1966, 8, 15), id -> id, k -> k)
                .isEmpty());
    }
}
