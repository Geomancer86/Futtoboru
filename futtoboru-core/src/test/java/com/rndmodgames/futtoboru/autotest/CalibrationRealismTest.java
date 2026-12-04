package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.CalibrationRealism.Game;
import com.rndmodgames.futtoboru.autotest.CalibrationRealism.Scorelines;
import com.rndmodgames.futtoboru.autotest.CalibrationRealism.Spread;

class CalibrationRealismTest {

    private static final List<Game> GAMES = List.of(new Game("a", "b", 1, 0, 3000), new Game("b", "c", 0, 0, 5000),
            new Game("c", "a", 2, 1, 0), new Game("a", "c", 4, 0, 7000));

    @Test
    void spreadFromGames() {
        // a: beat b (2), lost to c (0), beat c (2) = 4; b: 0 + 1 = 1; c: 1 + 2 + 0 = 3
        assertEquals(new Spread(4, 1), CalibrationRealism.spread(GAMES));
        assertNull(CalibrationRealism.spread(List.of()));
    }

    @Test
    void spreadBandIsFifteenPercent() {
        Spread real = new Spread(40, 20);
        assertTrue(CalibrationRealism.spreadIn(new Spread(46, 17), real));
        assertFalse(CalibrationRealism.spreadIn(new Spread(47, 20), real));
        assertFalse(CalibrationRealism.spreadIn(new Spread(40, 16), real));
    }

    @Test
    void realSpreadFiltersSeason() {
        List<String> t = List.of("season,pos,club_id,played,won,drawn,lost,gf,ga,points,note,source",
                "1889-90,1,x,22,15,3,4,71,30,33,champions,s", "1889-90,2,y,22,5,3,14,30,70,13,,s",
                "1890-91,1,x,22,18,3,1,71,30,39,champions,s");
        assertEquals(new Spread(33, 13), CalibrationRealism.realSpread(t, "1889-90"));
        assertNull(CalibrationRealism.realSpread(t, "1900-01"));
    }

    @Test
    void scorelineShares() {
        Scorelines s = CalibrationRealism.scorelines(GAMES);
        assertEquals(0.25, s.nilNil(), 1e-9);
        assertEquals(0.25, s.oneNil(), 1e-9);
        assertEquals(0.25, s.twoOne(), 1e-9);
        assertEquals(0.0, s.other(), 1e-9);
        assertEquals(0.25, s.bigMargin(), 1e-9);
        assertEquals(0.0, CalibrationRealism.totalVariation(s, s), 1e-9);
        Scorelines allNil = CalibrationRealism.scorelines(List.of(new Game("a", "b", 0, 0, 0)));
        assertEquals(0.75, CalibrationRealism.totalVariation(s, allNil), 1e-9);
        assertTrue(CalibrationRealism.scorelinesIn(0.10));
        assertFalse(CalibrationRealism.scorelinesIn(0.11));
    }

    @Test
    void attendanceMedianIgnoresUnrecorded() {
        assertEquals(5000, CalibrationRealism.attendanceMedian(GAMES), 1e-9);
        assertEquals(-1, CalibrationRealism.attendanceMedian(List.of(new Game("a", "b", 0, 0, 0))), 1e-9);
        assertTrue(CalibrationRealism.attendanceIn(4000, 5000));
        assertFalse(CalibrationRealism.attendanceIn(3900, 5000));
    }

    @Test
    void parsesCsvAndNamesTables() {
        List<Game> g = CalibrationRealism.parseGames(
                List.of("season,date,home_id,away_id,home_goals,away_goals,attendance,source", "1890-91,,a,b,5,1,,x",
                        "1890-91,,c,d,0,0,4000,x"));
        assertEquals(2, g.size());
        assertEquals(4000, g.get(1).attendance());
        assertEquals("league_table_1889-91.csv", CalibrationRealism.tableFileName(1890, false));
        assertEquals("league_table_1891-92.csv", CalibrationRealism.tableFileName(1891, false));
        assertEquals("league_table_1893-94_second.csv", CalibrationRealism.tableFileName(1893, true));
        assertNull(CalibrationRealism.tableFileName(1888, false));
    }

    @Test
    void lineLogsNoDataAndNeverThrows() {
        String l = CalibrationRealism.line(GAMES, null, null);
        assertTrue(l.contains("table no data") && l.contains("scorelines no data") && l.contains("attendance no data"), l);
        String full = CalibrationRealism.line(GAMES, GAMES, new Spread(4, 1));
        assertTrue(full.contains("table champ 4 (4)") && full.contains("TV 0.00 in")
                && full.contains("median 5000 (5000) in"), full);
    }
}
