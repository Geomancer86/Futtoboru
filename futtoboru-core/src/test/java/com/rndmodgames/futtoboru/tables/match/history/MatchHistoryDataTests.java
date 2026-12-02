package com.rndmodgames.futtoboru.tables.match.history;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryData.Column;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryData.Result;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryData.Row;
import com.rndmodgames.futtoboru.tables.match.history.MatchHistoryData.Venue;

/** QOL-13: match history's sort (date, opponent) and filters (competition, home/away, result). */
class MatchHistoryDataTests {

    private static final String LEAGUE = "The Football League";
    private static final String CUP = "FA Cup";
    private static final String FRIENDLY = "Friendlies";

    private static LocalDateTime day(int month, int day) {
        return LocalDateTime.of(1888, month, day, 15, 0);
    }

    private static List<Row<String>> history() {
        return List.of(
                new Row<>("a", day(9, 8), "Burnley", LEAGUE, true, Result.WON),
                new Row<>("b", day(10, 27), "Bootle", CUP, false, Result.LOST),
                new Row<>("c", day(9, 15), "aston Villa", LEAGUE, false, Result.DRAWN),
                new Row<>("d", day(9, 1), "Hibernian", FRIENDLY, true, Result.WON));
    }

    private static List<String> refs(List<Row<String>> rows) {
        return rows.stream().map(Row::ref).collect(Collectors.toList());
    }

    @Test
    void theResultIsReadFromTheClubsSide() {
        assertEquals(Result.WON, MatchHistoryData.resultOf(true, 3, 1));
        assertEquals(Result.LOST, MatchHistoryData.resultOf(false, 3, 1));
        assertEquals(Result.WON, MatchHistoryData.resultOf(false, 0, 2));
        assertEquals(Result.DRAWN, MatchHistoryData.resultOf(false, 1, 1));
    }

    @Test
    void sortsByDateNewestFirstOnTheFirstClickAndReverses() {
        assertTrue(MatchHistoryData.defaultDescending(Column.DATE));
        assertFalse(MatchHistoryData.defaultDescending(Column.OPPONENT));
        assertEquals(List.of("b", "c", "a", "d"),
                refs(MatchHistoryData.apply(history(), Column.DATE, true, null, null, null)));
        assertEquals(List.of("d", "a", "c", "b"),
                refs(MatchHistoryData.apply(history(), Column.DATE, false, null, null, null)));
    }

    @Test
    void sortsByOpponentIgnoringCase() {
        assertEquals(List.of("c", "b", "a", "d"),
                refs(MatchHistoryData.apply(history(), Column.OPPONENT, false, null, null, null)));
    }

    @Test
    void filtersCompetitionGroundAndResult() {
        assertEquals(List.of("a", "c"), refs(MatchHistoryData.apply(history(), null, false, LEAGUE, null, null)));
        assertEquals(List.of("a", "d"), refs(MatchHistoryData.apply(history(), null, false, null, Venue.HOME, null)));
        assertEquals(List.of("b", "c"), refs(MatchHistoryData.apply(history(), null, false, null, Venue.AWAY, null)));
        assertEquals(List.of("a", "d"), refs(MatchHistoryData.apply(history(), null, false, null, null, Result.WON)));
        assertEquals(List.of("c"),
                refs(MatchHistoryData.apply(history(), null, false, LEAGUE, Venue.AWAY, Result.DRAWN)));
        assertEquals(List.of(), refs(MatchHistoryData.apply(history(), null, false, CUP, Venue.HOME, null)),
                "filters together can leave nothing");
    }

    @Test
    void theCompetitionChoicesAreEachOnceInTheOrderMet() {
        assertEquals(List.of(LEAGUE, CUP, FRIENDLY), MatchHistoryData.competitions(history()));
    }
}
