package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.tables.schedule.GateBookData.Column;
import com.rndmodgames.futtoboru.tables.schedule.GateBookData.Row;

/** QOL-13: the gate book's sort (date, gate) and competition filter. */
class GateBookDataTests {

    private static final String LEAGUE = "The Football League";
    private static final String FRIENDLY = "Friendlies";

    private static List<Row<String>> book() {
        return List.of(
                new Row<>("a", LocalDateTime.of(1888, 9, 8, 15, 0), 4000, LEAGUE),
                new Row<>("b", LocalDateTime.of(1888, 10, 1, 15, 0), 1500, FRIENDLY),
                new Row<>("c", LocalDateTime.of(1888, 9, 22, 15, 0), 6000, LEAGUE),
                new Row<>("d", LocalDateTime.of(1888, 9, 1, 15, 0), 1500, FRIENDLY));
    }

    private static List<String> refs(List<Row<String>> rows) {
        return rows.stream().map(Row::ref).collect(Collectors.toList());
    }

    @Test
    void sortsByDateAndByGateBiggestFirstOnTheFirstClick() {
        assertTrue(GateBookData.defaultDescending(Column.DATE));
        assertTrue(GateBookData.defaultDescending(Column.GATE));
        assertEquals(List.of("b", "c", "a", "d"), refs(GateBookData.apply(book(), Column.DATE, true, null)));
        assertEquals(List.of("c", "a", "b", "d"), refs(GateBookData.apply(book(), Column.GATE, true, null)),
                "equal gates: the newer first");
        assertEquals(List.of("d", "b", "a", "c"), refs(GateBookData.apply(book(), Column.GATE, false, null)));
    }

    @Test
    void filtersOneCompetition() {
        assertEquals(List.of("a", "c"), refs(GateBookData.apply(book(), null, false, LEAGUE)));
        assertEquals(List.of(), refs(GateBookData.apply(book(), null, false, "FA Cup")));
        assertEquals(List.of(LEAGUE, FRIENDLY), GateBookData.competitions(book()));
    }
}
