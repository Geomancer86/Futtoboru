package com.rndmodgames.futtoboru.tables.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.tables.jobs.JobBoardData.Column;
import com.rndmodgames.futtoboru.tables.jobs.JobBoardData.Row;

/** QOL-13: the job board's sort (club, division, wage), filters (division, posts I can apply for) and wage words. */
class JobBoardDataTests {

    private static final String LEAGUE = "The Football League";
    private static final String ALLIANCE = "The Football Alliance";
    private static final String NONE = "In no league";

    private static List<Row<String>> board() {
        return List.of(
                new Row<>("a", "Preston", LEAGUE, 1, 1500, true),
                new Row<>("b", "Bootle", NONE, Integer.MAX_VALUE, 800, true),
                new Row<>("c", "Sheffield Wednesday", ALLIANCE, 2, 1200, false),
                new Row<>("d", "accrington", LEAGUE, 1, 2000, true));
    }

    private static List<String> refs(List<Row<String>> rows) {
        return rows.stream().map(Row::ref).collect(Collectors.toList());
    }

    @Test
    void noColumnKeepsTheOrderGivenAndNoFilterKeepsEveryPost() {
        assertEquals(List.of("a", "b", "c", "d"), refs(JobBoardData.apply(board(), null, false, null, false)));
    }

    @Test
    void sortsByClubIgnoringCaseAndReverses() {
        assertEquals(List.of("d", "b", "a", "c"), refs(JobBoardData.apply(board(), Column.CLUB, false, null, false)));
        assertEquals(List.of("c", "a", "b", "d"), refs(JobBoardData.apply(board(), Column.CLUB, true, null, false)));
    }

    @Test
    void sortsByDivisionTopFirstThenClubAndNoLeagueLast() {
        assertEquals(List.of("d", "a", "c", "b"),
                refs(JobBoardData.apply(board(), Column.DIVISION, false, null, false)));
    }

    @Test
    void sortsByTheWageBehindTheWordHighFirstOnTheFirstClick() {
        assertTrue(JobBoardData.defaultDescending(Column.WAGE));
        assertFalse(JobBoardData.defaultDescending(Column.CLUB));
        assertFalse(JobBoardData.defaultDescending(Column.DIVISION));
        assertEquals(List.of("d", "a", "c", "b"), refs(JobBoardData.apply(board(), Column.WAGE, true, null, false)));
    }

    @Test
    void filtersOneDivisionAndThePostsHeCanApplyFor() {
        assertEquals(List.of("a", "d"), refs(JobBoardData.apply(board(), null, false, LEAGUE, false)));
        assertEquals(List.of("a", "b", "d"), refs(JobBoardData.apply(board(), null, false, null, true)));
        assertEquals(List.of(), refs(JobBoardData.apply(board(), null, false, ALLIANCE, true)),
                "both filters together can leave nothing");
    }

    @Test
    void theDivisionChoicesAreTopFirstOnceEachAndNoLeagueLast() {
        assertEquals(List.of(LEAGUE, ALLIANCE, NONE), JobBoardData.divisions(board()));
    }

    @Test
    void theWageWordComparesTheSalaryWithTheBoard() {
        List<Long> board = List.of(800L, 1200L, 1500L, 2000L);
        assertEquals(0, JobBoardData.wageBand(800, board), "the lowest is modest");
        assertEquals(1, JobBoardData.wageBand(1200, board));
        assertEquals(1, JobBoardData.wageBand(1500, board));
        assertEquals(2, JobBoardData.wageBand(2000, board), "the highest is handsome");
        assertEquals(1, JobBoardData.wageBand(900, List.of(900L)), "a board of one is fair");
        assertEquals(1, JobBoardData.wageBand(900, List.of(900L, 900L, 900L)), "equal posts are all fair");
        assertEquals(JobBoardData.WAGE_KEYS.length, 3);
    }
}
