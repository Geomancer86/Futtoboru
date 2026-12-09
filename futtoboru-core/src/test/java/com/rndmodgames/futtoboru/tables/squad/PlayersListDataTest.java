package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.tables.squad.PlayersListData.Column;
import com.rndmodgames.futtoboru.tables.squad.PlayersListData.Row;

/** QOL-04: the squad list sorts by any column and filters by line. */
class PlayersListDataTest {

    private static Row<String> row(String name, Position pos, int wage, long end, double condition, float speed) {
        Map<Column, Float> attrs = PlayersListData.attributes();
        attrs.put(Column.SPEED, speed);
        return new Row<>(name, name, 25, "England", pos, wage, end, condition, 0, 1, attrs);
    }

    private static final List<Row<String>> SQUAD = List.of(
            row("Ross", Position.CENTRE_FORWARD, 600, 100, 82, 14),
            row("Holmes", Position.FULL_BACK, 0, Long.MAX_VALUE, 60, 10),
            row("Trainer", Position.GOALKEEPER, 480, 90, 90, 9),
            row("Drummond", Position.HALF_BACK, 720, 120, 50, 12),
            row("Goodall", Position.INSIDE_RIGHT, 480, 80, 75, 13));

    private static List<String> names(List<Row<String>> rows) {
        return rows.stream().map(Row::ref).toList();
    }

    @Test
    void sortsByWageHighFirstThenReversed() {
        assertTrue(PlayersListData.defaultDescending(Column.WAGE));
        // the amateur (no wage) last; a tie goes by name, reversed with the column
        assertEquals(List.of("Drummond", "Ross", "Trainer", "Goodall", "Holmes"),
                names(PlayersListData.apply(SQUAD, Column.WAGE, true, null)));
        assertEquals(List.of("Holmes", "Goodall", "Trainer", "Ross", "Drummond"),
                names(PlayersListData.apply(SQUAD, Column.WAGE, false, null)));
    }

    @Test
    void everyColumnSorts() {
        assertEquals(List.of("Goodall", "Trainer", "Ross", "Drummond", "Holmes"),
                names(PlayersListData.apply(SQUAD, Column.CONTRACT, false, null)), "soonest end first, none last");
        assertEquals(List.of("Trainer", "Ross", "Goodall", "Holmes", "Drummond"),
                names(PlayersListData.apply(SQUAD, Column.CONDITION, true, null)));
        assertEquals(List.of("Ross", "Goodall", "Drummond", "Holmes", "Trainer"),
                names(PlayersListData.apply(SQUAD, Column.SPEED, true, null)));
        assertEquals(List.of("Trainer", "Holmes", "Drummond", "Goodall", "Ross"),
                names(PlayersListData.apply(SQUAD, Column.POSITION, false, null)));
        assertFalse(PlayersListData.defaultDescending(Column.NAME));
        for (Column c : Column.values()) {
            assertEquals(SQUAD.size(), PlayersListData.apply(SQUAD, c, PlayersListData.defaultDescending(c), null)
                    .size(), c.name());
        }
    }

    @Test
    void filtersByLine() {
        assertEquals(List.of("Ross", "Goodall"),
                names(PlayersListData.apply(SQUAD, null, false, Position.Line.FORWARD)), "the order given kept");
        assertEquals(List.of("Holmes"), names(PlayersListData.apply(SQUAD, Column.NAME, false, Position.Line.BACK)));
        assertEquals(List.of("Trainer"), names(PlayersListData.apply(SQUAD, Column.NAME, false, Position.Line.GOAL)));
        assertEquals(List.of("Drummond"), names(PlayersListData.apply(SQUAD, Column.WAGE, true, Position.Line.HALF)));
    }

    @Test
    void sortsBySpiritsHighFirst() {
        assertTrue(PlayersListData.defaultDescending(Column.SPIRITS));
        assertFalse(Column.SPIRITS.isAttribute());
        Row<String> low = new Row<>("Low", "Low", 25, "England", Position.FULL_BACK, 0, 1L, 80, 0, 1,
                PlayersListData.attributes(), 20);
        Row<String> high = new Row<>("High", "High", 25, "England", Position.FULL_BACK, 0, 1L, 80, 0, 1,
                PlayersListData.attributes(), 90);
        assertEquals(List.of("High", "Low"), names(PlayersListData.apply(List.of(low, high), Column.SPIRITS, true, null)));
    }
}
