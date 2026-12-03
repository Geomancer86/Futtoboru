package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubTraining;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.tables.schedule.CalendarData.Cell;
import com.rndmodgames.futtoboru.tables.schedule.CalendarData.Kind;
import com.rndmodgames.futtoboru.tables.schedule.CalendarData.Outcome;

class CalendarDataTest {

    private static final Map<Long, String> NAMES = Map.of(2L, "Bury", 3L, "Wolves");

    private static Match match(long id, int type, long home, long away, LocalDate day, boolean played, int hg, int ag) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(type);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(day.atTime(15, 0));
        m.setIsPlayed(played);
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        return m;
    }

    private static Cell cell(List<Cell> cells, LocalDate day) {
        return cells.stream().filter(c -> c.date().equals(day)).findFirst().orElseThrow();
    }

    @Test
    void scriptedOctober1888() {
        Club club = new Club();
        club.setId(1L);
        // Sat 13 Oct 1888: played away win; Sat 20 Oct: league home, not played; Sat 27: FA Cup (county named) away
        Match won = match(10, Match.LEAGUE_MATCH, 2, 1, LocalDate.of(1888, 10, 13), true, 1, 4);
        Match lost = match(11, Match.FRIENDLY_MATCH, 1, 3, LocalDate.of(1888, 10, 15), true, 0, 2);
        Match drawn = match(12, Match.LEAGUE_MATCH, 1, 2, LocalDate.of(1888, 10, 16), true, 1, 1);
        Match next = match(13, Match.LEAGUE_MATCH, 1, 3, LocalDate.of(1888, 10, 20), false, 0, 0);
        Match county = match(14, Match.CUP_MATCH, 1, 2, LocalDate.of(1888, 10, 27), false, 0, 0);
        county.setCompetitionId(77L);
        Match faCup = match(15, Match.CUP_MATCH, 3, 1, LocalDate.of(1888, 10, 30), false, 0, 0);
        faCup.setCompetitionId(78L);
        club.getPlayedMatches().add(won);
        club.getPlayedMatches().add(lost);
        club.getPlayedMatches().add(drawn);
        club.getScheduledMatches().add(next);
        club.getScheduledMatches().add(county);
        club.getScheduledMatches().add(faCup);
        Competition countyCup = new Competition();
        countyCup.setId(77L);
        countyCup.setName("Lancashire County Cup");
        Competition fa = new Competition();
        fa.setId(78L);
        fa.setName("FA Cup");
        ClubTraining training = new ClubTraining();
        training.getWeeks().add(new SpecialTrainingWeek("seaside", 14L, LocalDateTime.of(1888, 10, 20, 9, 0),
                LocalDateTime.of(1888, 10, 21, 0, 0), LocalDateTime.of(1888, 10, 26, 0, 0), 500));
        club.setTraining(training);
        Message agm = new Message();
        agm.setTitle("AGM");
        agm.setCategory(MessageCategory.AUTHORITY);
        agm.setScheduledDate(LocalDateTime.of(1888, 10, 24, 9, 0));
        Message plain = new Message();
        plain.setTitle("Plain");
        plain.setCategory(MessageCategory.SYSTEM);
        plain.setScheduledDate(LocalDateTime.of(1888, 10, 24, 9, 0));

        List<Cell> cells = CalendarData.cells(YearMonth.of(1888, 10), LocalDate.of(1888, 10, 16), club,
                List.of(countyCup, fa), NAMES::get, List.of(agm, plain));

        assertEquals(0, cells.size() % 7);
        CalendarData.Entry w = cell(cells, LocalDate.of(1888, 10, 13)).entries().get(0);
        assertEquals(Kind.LEAGUE, w.kind());
        assertFalse(w.home());
        assertEquals("Bury", w.opponent());
        assertEquals(Outcome.WIN, w.outcome());
        assertEquals(4, w.own());
        assertEquals(1, w.other());

        CalendarData.Entry l = cell(cells, LocalDate.of(1888, 10, 15)).entries().get(0);
        assertEquals(Kind.FRIENDLY, l.kind());
        assertTrue(l.home());
        assertEquals(Outcome.LOSS, l.outcome());
        assertEquals(Outcome.DRAW, cell(cells, LocalDate.of(1888, 10, 16)).entries().get(0).outcome());

        CalendarData.Entry n = cell(cells, LocalDate.of(1888, 10, 20)).entries().get(0);
        assertFalse(n.played());
        assertNull(n.outcome());
        assertEquals(Kind.COUNTY_CUP, cell(cells, LocalDate.of(1888, 10, 27)).entries().get(0).kind());
        assertEquals(Kind.FA_CUP, cell(cells, LocalDate.of(1888, 10, 30)).entries().get(0).kind());

        for (int d = 21; d <= 26; d++) {
            assertEquals(Kind.TRAINING, cell(cells, LocalDate.of(1888, 10, d)).entries().stream()
                    .filter(e -> e.kind() == Kind.TRAINING).findFirst().orElseThrow().kind());
        }
        assertTrue(cell(cells, LocalDate.of(1888, 10, 27)).entries().stream().noneMatch(e -> e.kind() == Kind.TRAINING));
        List<CalendarData.Entry> letters = cell(cells, LocalDate.of(1888, 10, 24)).entries();
        assertEquals(1, letters.stream().filter(e -> e.kind() == Kind.MESSAGE).count());
        assertEquals("AGM", letters.stream().filter(e -> e.kind() == Kind.MESSAGE).findFirst().get().opponent());
    }

    @Test
    void weeksStartOnMondayAndCoverTheMonth() {
        Club club = new Club();
        club.setId(1L);
        // 1 Oct 1888 was a Monday, 31 Oct a Wednesday
        List<Cell> cells = CalendarData.cells(YearMonth.of(1888, 10), LocalDate.of(1888, 10, 1), club, List.of(),
                id -> null, null);
        assertEquals(DayOfWeek.MONDAY, cells.get(0).date().getDayOfWeek());
        assertEquals(LocalDate.of(1888, 10, 1), cells.get(0).date());
        assertEquals(DayOfWeek.SUNDAY, cells.get(cells.size() - 1).date().getDayOfWeek());
        assertEquals(LocalDate.of(1888, 11, 4), cells.get(cells.size() - 1).date());
        assertEquals(35, cells.size());
        assertTrue(cells.get(0).inMonth());
        assertFalse(cells.get(cells.size() - 1).inMonth());

        // September 1888 starts on a Saturday: the grid begins on Monday 27 August
        List<Cell> sep = CalendarData.cells(YearMonth.of(1888, 9), LocalDate.of(1888, 10, 1), club, List.of(),
                id -> null, null);
        assertEquals(LocalDate.of(1888, 8, 27), sep.get(0).date());
        assertFalse(sep.get(0).inMonth());
        assertEquals(LocalDate.of(1888, 9, 30), sep.get(sep.size() - 1).date());
    }

    @Test
    void todayIsFlaggedOnce() {
        Club club = new Club();
        club.setId(1L);
        List<Cell> cells = CalendarData.cells(YearMonth.of(1888, 10), LocalDate.of(1888, 10, 16), club, List.of(),
                id -> null, null);
        assertEquals(1, cells.stream().filter(Cell::today).count());
        assertTrue(cell(cells, LocalDate.of(1888, 10, 16)).today());
        // another month: no cell is today
        List<Cell> nov = CalendarData.cells(YearMonth.of(1888, 12), LocalDate.of(1888, 10, 16), club, List.of(),
                id -> null, null);
        assertEquals(0, nov.stream().filter(Cell::today).count());
    }

    /** U-21: the upcoming card lists the fixtures not played yet, soonest first, up to the limit */
    @Test
    void upcomingIsSoonestFirstAndSkipsPlayedAndPast() {
        Club club = new Club();
        club.setId(1L);
        club.getPlayedMatches().add(match(20, Match.LEAGUE_MATCH, 1, 2, LocalDate.of(1888, 10, 6), true, 2, 0));
        club.getScheduledMatches().add(match(21, Match.LEAGUE_MATCH, 3, 1, LocalDate.of(1888, 10, 27), false, 0, 0));
        club.getScheduledMatches().add(match(22, Match.LEAGUE_MATCH, 1, 2, LocalDate.of(1888, 10, 20), false, 0, 0));
        club.getScheduledMatches().add(match(23, Match.LEAGUE_MATCH, 1, 3, LocalDate.of(1888, 10, 1), false, 0, 0));
        club.getProposedMatches().add(match(24, Match.FRIENDLY_MATCH, 1, 3, LocalDate.of(1888, 11, 3), false, 0, 0));

        List<CalendarData.Dated> next = CalendarData.upcoming(LocalDate.of(1888, 10, 16), club, List.of(),
                NAMES::get, 6);
        assertEquals(List.of(LocalDate.of(1888, 10, 20), LocalDate.of(1888, 10, 27), LocalDate.of(1888, 11, 3)),
                next.stream().map(CalendarData.Dated::date).toList());
        assertEquals("Bury", next.get(0).entry().opponent());
        assertTrue(next.get(0).entry().home());
        assertFalse(next.get(1).entry().home());
        assertEquals(Kind.FRIENDLY, next.get(2).entry().kind());
        assertEquals(1, CalendarData.upcoming(LocalDate.of(1888, 10, 16), club, List.of(), NAMES::get, 1).size());
    }

    /** LG-1892g (D31): a test match is not an FA Cup tie on the calendar */
    @Test
    void aTestMatchIsItsOwnKind() {
        Match test = match(40, Match.CUP_MATCH, 1, 2, LocalDate.of(1893, 4, 22), false, 0, 0);
        test.setTestMatch(true);
        assertEquals(Kind.TEST_MATCH, CalendarData.kindOf(test, List.of()));
        assertEquals(Kind.FA_CUP, CalendarData.kindOf(match(41, Match.CUP_MATCH, 1, 2, LocalDate.of(1893, 2, 4), false, 0, 0), List.of()));
    }

    @Test
    void everyKindHasAColour() {
        for (Kind kind : Kind.values()) {
            assertTrue(CalendarData.colorToken(kind) != null);
        }
        assertEquals("category.league", CalendarData.colorToken(Kind.LEAGUE));
        assertEquals("category.cup", CalendarData.colorToken(Kind.FA_CUP));
    }

    /** U-21: a friendly waits for an answer until accepted; league and cup fixtures are fixed */
    @Test
    void fixtureStates() {
        Match friendly = match(30, Match.FRIENDLY_MATCH, 1, 2, LocalDate.of(1888, 10, 20), false, 0, 0);
        assertEquals("schedule_awaiting_answer", MonthView.state(friendly));
        friendly.setIsAccepted(true);
        assertEquals("schedule_fixed", MonthView.state(friendly));
        assertEquals("schedule_fixed",
                MonthView.state(match(31, Match.LEAGUE_MATCH, 1, 2, LocalDate.of(1888, 10, 20), false, 0, 0)));
        Match played = match(32, Match.LEAGUE_MATCH, 1, 2, LocalDate.of(1888, 10, 20), true, 1, 0);
        assertEquals("schedule_played", MonthView.state(played));
        assertTrue(MonthView.hasFixture(new Cell(LocalDate.of(1888, 10, 20), true, false,
                List.of(new CalendarData.Entry(Kind.LEAGUE, played, true, "Bury", true, Outcome.WIN, 1, 0)))));
        assertFalse(MonthView.hasFixture(new Cell(LocalDate.of(1888, 10, 21), true, false,
                List.of(new CalendarData.Entry(Kind.TRAINING, null, false, "seaside", false, null, 0, 0)))));
    }

    /** QOL-05: the retained list's days, a draw day and a letter's reply-by day on the month; free days. */
    @Test
    void deadlines() {
        Club club = new Club();
        club.setId(1L);
        LocalDate today = LocalDate.of(1889, 4, 2);
        Message draw = new Message();
        draw.setTitle("FA Cup draw");
        draw.setMessageType("CUP_DRAW");
        draw.setIsMandatory(true);
        draw.setScheduledDate(LocalDateTime.of(1889, 4, 8, 9, 0));
        Message letter = new Message();
        letter.setTitle("An invitation");
        letter.setReplyBy(LocalDateTime.of(1889, 4, 10, 23, 59));
        Message answered = new Message();
        answered.setTitle("Answered");
        answered.setReplyBy(LocalDateTime.of(1889, 4, 11, 23, 59));

        List<CalendarData.Dated> deadlines = CalendarData.deadlines(1888, today, List.of(letter, answered),
                List.of(draw), m -> m != answered);
        List<Cell> cells = CalendarData.cells(YearMonth.of(1889, 4), today, club, List.of(), id -> null,
                List.of(draw), deadlines);

        assertEquals(List.of(Kind.RETAINED_OPENS), kinds(cell(cells, LocalDate.of(1889, 4, 16))));
        assertEquals(List.of(Kind.RETAINED_CLOSES), kinds(cell(cells, LocalDate.of(1889, 4, 30))));
        assertEquals(List.of(Kind.DRAW), kinds(cell(cells, LocalDate.of(1889, 4, 8))), "a draw day, not a plain letter");
        assertEquals("FA Cup draw", cell(cells, LocalDate.of(1889, 4, 8)).entries().get(0).opponent());
        assertEquals(List.of(Kind.REPLY_DUE), kinds(cell(cells, LocalDate.of(1889, 4, 10))));
        assertTrue(kinds(cell(cells, LocalDate.of(1889, 4, 11))).isEmpty(), "an answered letter is no deadline");
        assertTrue(deadlines.stream().anyMatch(d -> d.date().equals(LocalDate.of(1890, 4, 30))), "next season too");

        assertFalse(CalendarData.isFreeDay(cell(cells, LocalDate.of(1889, 4, 3)), today), "too soon to invite");
        assertTrue(CalendarData.isFreeDay(cell(cells, LocalDate.of(1889, 4, 10)), today), "a deadline is no fixture");
        Match fixture = match(20, Match.LEAGUE_MATCH, 1, 2, LocalDate.of(1889, 4, 13), false, 0, 0);
        club.setScheduledMatches(new java.util.ArrayList<>(List.of(fixture)));
        List<Cell> withFixture = CalendarData.cells(YearMonth.of(1889, 4), today, club, List.of(), id -> null, null);
        assertFalse(CalendarData.isFreeDay(cell(withFixture, LocalDate.of(1889, 4, 13)), today), "a match day");
    }

    private static List<Kind> kinds(Cell cell) {
        return cell.entries().stream().map(CalendarData.Entry::kind).toList();
    }
}
