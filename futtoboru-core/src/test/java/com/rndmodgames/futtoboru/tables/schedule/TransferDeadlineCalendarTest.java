package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.schedule.CalendarData.Cell;
import com.rndmodgames.futtoboru.tables.schedule.CalendarData.Kind;

/**
 * POL-05: the transfer deadline on the Fixtures calendar. The one reader ({@link TransferDeadline#marker}) gives the
 * deadline day, the year its rule began and the why line; none before the rule exists (the shipped era of 1888-89 has
 * no deadline); no transfer window is modelled (the era data has none, and a window is a word of a later time).
 * A test rule from 1906 (the League's, 17 March) stands in for the shipped 1965 event.
 */
@Tag("slow")
class TransferDeadlineCalendarTest extends BaseTest {

    private SaveGame game;
    private Club club;

    /** The Football League formed by hand around every club of the new game; the rule needs its league id. */
    static SaveGame leagueWorld(Futtoboru application) {
        application.setSeed(1888L);
        SaveGame save = NewGameFixture.newGame(application);
        League fl = new League();
        fl.setId(save.getIdAllocator().nextId());
        fl.setName("Football League");
        fl.setDataId(Leagues.FOOTBALL_LEAGUE);
        fl.setLevel(1);
        fl.setLeagueClubs(new java.util.ArrayList<>());
        save.getMainAuthority().getLeagues().add(fl);
        if (save.getAllLeagues() == null) {
            save.setAllLeagues(new java.util.ArrayList<>());
        }
        Competition record = new Competition();
        record.setId(save.getIdAllocator().nextId());
        record.setName("Football League");
        record.setDataId(Leagues.FOOTBALL_LEAGUE);
        save.getAllLeagues().add(record);
        for (Club c : ContractManager.uniqueClubs(save)) {
            fl.getLeagueClubs().add(c);
        }
        return save;
    }

    @BeforeEach
    void world() {
        game = leagueWorld(application);
        club = game.getCurrentClub();
    }

    @AfterEach
    void shippedEra() {
        EraTestOverride.clear();
    }

    @Test
    void noMarkerBeforeTheRuleExists() {
        assertNull(TransferDeadline.marker(game, club, LocalDate.of(1889, 3, 1)), "none in the shipped 1888-89 era");
        assertTrue(TransferDeadline.markers(game, club, LocalDate.of(1889, 3, 1)).isEmpty());
        EraTestOverride.transferDeadline("03-17", "1906-05-01");
        assertNull(TransferDeadline.marker(game, club, LocalDate.of(1906, 3, 1)), "the day before the rule began");
        assertNull(TransferDeadline.marker(game, club, null));
        game.setGameDate(LocalDateTime.of(1889, 3, 1, 9, 0));
        for (Cell cell : CalendarData.forGame(game, YearMonth.of(1889, 3))) {
            assertTrue(cell.entries().stream().noneMatch(e -> e.kind() == Kind.TRANSFER_DEADLINE), "no chip in 1889");
        }
    }

    @Test
    void theMarkerNamesTheDayTheYearAndTheWhy() {
        EraTestOverride.transferDeadline("03-17", "1906-05-01");
        TransferDeadline.Marker m = TransferDeadline.marker(game, club, LocalDate.of(1907, 3, 1));
        assertNotNull(m);
        assertEquals(LocalDate.of(1907, 3, 17), m.date());
        assertEquals(1906, m.sinceYear(), "the year its rule began");
        assertEquals(TransferDeadline.whyOf(m.date(), 1906), m.why());
        assertTrue(m.why().startsWith("Registrations close"), m.why());
        assertTrue(m.why().contains("(1906)"), "the source year in words: " + m.why());
        List<TransferDeadline.Marker> both = TransferDeadline.markers(game, club, LocalDate.of(1907, 3, 1));
        assertEquals(List.of(LocalDate.of(1907, 3, 17), LocalDate.of(1908, 3, 17)),
                both.stream().map(TransferDeadline.Marker::date).toList(), "this season and the next");
    }

    @Test
    void theCalendarMarksTheDeadlineDayOnly() {
        EraTestOverride.transferDeadline("03-17", "1906-05-01");
        game.setGameDate(LocalDateTime.of(1907, 3, 1, 9, 0));
        List<Cell> cells = CalendarData.forGame(game, YearMonth.of(1907, 3));
        int found = 0;
        for (Cell cell : cells) {
            for (CalendarData.Entry e : cell.entries()) {
                if (e.kind() == Kind.TRANSFER_DEADLINE) {
                    found++;
                    assertEquals(LocalDate.of(1907, 3, 17), cell.date());
                    assertEquals("Registrations close", MonthView.shortText(e));
                    assertTrue(MonthView.longText(e).contains("(1906)"), "the tooltip is the why line");
                    assertTrue(CalendarData.isDeadline(e.kind()));
                }
            }
        }
        assertEquals(1, found);
    }
}
