package com.rndmodgames.futtoboru.engine.committee;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.discipline.RuleBook;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/** FIX-FYEAR: an April event counts in the season it closes; the next season starts at the 1 May rollover. */
class FootballYearTests {

    /**
     * FIX-RED-SLOW-1210: the season reckoning reads {@link ContractCalendar}'s static calendar year; an earlier test
     * class in the same JVM that started a calendar-year career (Argentina) left it set, and the April assertions
     * then counted on the calendar year. These checks are England's year.
     */
    @BeforeEach
    void englandsYear() {
        ContractCalendar.useEngland();
    }

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        return g;
    }

    @Test
    void anAprilMatchCountsInTheSeasonItCloses() {
        assertEquals(1888, SeasonCalendar.playedSeasonOf(LocalDate.of(1889, 4, 20)));
        assertEquals(1888, SeasonCalendar.playedSeasonOf(LocalDate.of(1889, 4, 30)));
        assertEquals(1889, SeasonCalendar.playedSeasonOf(LocalDate.of(1889, 5, 1)));
        assertEquals(1889, SeasonCalendar.playedSeasonOf(LocalDate.of(1889, 5, 2)));
        assertEquals(1888, SeasonCalendar.playedSeasonOf(LocalDate.of(1889, 3, 30)));
        SaveGame g = game();
        assertEquals(1888, CommitteeManager.seasonOf(g, LocalDateTime.of(1889, 4, 20, 15, 0)));
        assertEquals(1889, CommitteeManager.seasonOf(g, LocalDateTime.of(1889, 5, 2, 15, 0)));
        // the calendar still prepares the next season from April (editions, expectations)
        assertEquals(1889, CommitteeManager.footballYear(LocalDateTime.of(1889, 4, 20, 15, 0)));
    }

    @Test
    void theFirstAprilOfACareerIsItsOwnSeason() {
        assertEquals(1888, CommitteeManager.seasonOf(game(), LocalDateTime.of(1888, 4, 1, 4, 0)));
        assertEquals(1887, CommitteeManager.seasonOf(null, LocalDateTime.of(1888, 4, 1, 4, 0)));
    }

    @Test
    void anAprilOffenceJoinsTheSeasonsTally() {
        SaveGame g = game();
        Player p = new Player();
        p.setId(7L);
        g.getDisciplineCases().add(offence(p, LocalDateTime.of(1889, 2, 9, 15, 0)));
        g.getDisciplineCases().add(offence(p, LocalDateTime.of(1889, 4, 20, 15, 0)));
        assertEquals(2, RuleBook.offencesThisYear(g, p, LocalDateTime.of(1889, 4, 20, 18, 0)));
        g.getDisciplineCases().add(offence(p, LocalDateTime.of(1889, 5, 2, 15, 0)));
        assertEquals(1, RuleBook.offencesThisYear(g, p, LocalDateTime.of(1889, 5, 2, 18, 0)));
    }

    private static DisciplineCase offence(Player p, LocalDateTime day) {
        DisciplineCase c = new DisciplineCase();
        c.setPlayerId(p.getId());
        c.setKind("drink");
        c.setOffenceDate(day);
        return c;
    }
}
