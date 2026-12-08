package com.rndmodgames.futtoboru.engine.temporal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;

/** FIX-APRIL-WINDOW: a rearranged April League match is judged against the closing of the season it belongs to. */
class AprilWindowPostponementTests {

    @Test
    void anAprilMatchUsesTheRunningSeasonsCalendar() {
        Match m = new Match();
        m.setMatchDateTime(LocalDate.of(1889, 4, 13).atTime(15, 0));
        assertEquals(1888, Postponements.seasonOfMatch(m, LocalDate.of(1889, 4, 6)).getStartYear());
        m.setMatchDateTime(LocalDate.of(1889, 9, 7).atTime(15, 0));
        assertEquals(1889, Postponements.seasonOfMatch(m, LocalDate.of(1889, 9, 1)).getStartYear());
        m.setMatchDateTime(null); // no date: today's
        assertEquals(1888, Postponements.seasonOfMatch(m, LocalDate.of(1889, 4, 6)).getStartYear());
    }
}
