package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** W-04: the pressure ledger's six readers on small fixture worlds, the neutral word, the save, and Historical. */
class PressureLedgerTests {

    private static final LocalDate FROM = LocalDate.of(1888, 9, 1);
    private static final LocalDate TO = LocalDate.of(1889, 3, 1);

    private static long ids = 100;

    private static Club club(SaveGame g, int capacity, String balance) {
        Club c = new Club();
        c.setId(++ids);
        Stadium s = new Stadium();
        s.setCapacity(capacity);
        c.setStadium(s);
        c.setClubBalance(new BigDecimal(balance));
        c.setPlayedMatches(new ArrayList<>());
        g.getAllClubs().add(c);
        return c;
    }

    private static Match match(Club home, Club away, int hg, int ag, int attendance, int injuryDays) {
        Match m = new Match();
        m.setId(++ids);
        m.setCompetitionId(1L);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setIsPlayed(true);
        m.setMatchDateTime(LocalDateTime.of(1888, 11, 3, 15, 0));
        m.setHomeGoals(hg);
        m.setAwayGoals(ag);
        m.setAttendance(attendance);
        if (injuryDays > 0) {
            MatchInjury i = new MatchInjury();
            i.setDaysOut(injuryDays);
            m.setHomeInjuries(new ArrayList<>(List.of(i)));
        }
        home.getPlayedMatches().add(m);
        away.getPlayedMatches().add(m); // on both clubs' lists: counted once
        return m;
    }

    private static SaveGame world(int hg, int ag, int attendance, int injuryDays, String balance) {
        SaveGame g = new SaveGame();
        g.setAllClubs(new ArrayList<>());
        Club a = club(g, 1000, balance);
        Club b = club(g, 1000, balance);
        for (int i = 0; i < 5; i++) {
            match(a, b, hg, ag, attendance, injuryDays);
        }
        return g;
    }

    @Test
    void injuriesReadsInjuryDaysPerMatch() {
        double low = PressureLedger.level(world(1, 1, 100, 0, "10"), PressureLedger.INJURIES, FROM, TO);
        double high = PressureLedger.level(world(1, 1, 100, 30, "10"), PressureLedger.INJURIES, FROM, TO);
        assertEquals(0.0, low, 1e-9);
        assertTrue(high > 0.8, "30 days a match is far above baseline: " + high);
    }

    @Test
    void scoringReadsGoalsPerGame() {
        double low = PressureLedger.level(world(0, 1, 100, 0, "10"), PressureLedger.SCORING, FROM, TO);
        double high = PressureLedger.level(world(5, 3, 100, 0, "10"), PressureLedger.SCORING, FROM, TO);
        double base = PressureLedger.level(world(2, 1, 100, 0, "10"), PressureLedger.SCORING, FROM, TO);
        assertTrue(low < 0.2 && high > 0.9, low + " " + high);
        assertTrue(Math.abs(base - 0.43) < 0.05, "3 goals a game is about the baseline: " + base);
    }

    @Test
    void crowdSafetyReadsGatesAgainstCapacity() {
        double low = PressureLedger.level(world(1, 1, 300, 0, "10"), PressureLedger.CROWD_SAFETY, FROM, TO);
        double high = PressureLedger.level(world(1, 1, 950, 0, "10"), PressureLedger.CROWD_SAFETY, FROM, TO);
        assertEquals(0.0, low, 1e-9);
        assertEquals(1.0, high, 1e-9);
    }

    @Test
    void solvencyReadsClubsInTheRed() {
        double low = PressureLedger.level(world(1, 1, 100, 0, "500"), PressureLedger.SOLVENCY, FROM, TO);
        double high = PressureLedger.level(world(1, 1, 100, 0, "-500"), PressureLedger.SOLVENCY, FROM, TO);
        assertEquals(0.0, low, 1e-9);
        assertEquals(1.0, high, 1e-9);
    }

    @Test
    void competitivenessReadsTheGapBetweenFirstAndFifth() {
        assertEquals(PressureLedger.NEUTRAL, PressureLedger.level(new SaveGame(), PressureLedger.COMPETITIVENESS, FROM, TO),
                "no table finished yet: neutral");
        assertTrue(table(22, 2) > 0.9, "a runaway champion");
        assertTrue(table(12, 10) < 0.2, "a tight table");
    }

    private static void set(LeagueStandingRow r, String field, int value) {
        try {
            java.lang.reflect.Field f = LeagueStandingRow.class.getDeclaredField(field);
            f.setAccessible(true);
            f.set(r, value);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static double table(int firstWins, int fifthWins) {
        SaveGame g = new SaveGame();
        CompetitionEdition ed = new CompetitionEdition();
        ed.setEndDate(LocalDateTime.of(1889, 2, 1, 0, 0));
        List<LeagueStandingRow> rows = new ArrayList<>();
        for (int p = 1; p <= 12; p++) {
            LeagueStandingRow r = new LeagueStandingRow();
            set(r, "position", p);
            set(r, "played", 22);
            set(r, "won", p == 1 ? firstWins : p == 5 ? fifthWins : 5);
            rows.add(r);
        }
        ed.setFinalStandings(rows);
        Competition c = new Competition();
        c.setEditions(new ArrayList<>(List.of(ed)));
        g.setAllLeagues(new ArrayList<>(List.of(c)));
        return PressureLedger.level(g, PressureLedger.COMPETITIVENESS, FROM, TO);
    }

    @Test
    void wagesWithNoIncomeYetIsNeutral() {
        SaveGame g = world(1, 1, 100, 0, "10");
        assertEquals(PressureLedger.NEUTRAL, PressureLedger.level(g, PressureLedger.WAGES, FROM, LocalDate.of(1888, 12, 1)));
    }

    @Test
    void anUnreadWordIsNeutral() {
        SaveGame g = world(9, 9, 1000, 30, "-5");
        for (String w : List.of("discipline", "officiating-disputes", "time-wasting", "fixture-congestion", "league-size")) {
            assertEquals(PressureLedger.NEUTRAL, PressureLedger.level(g, w, FROM, TO), w);
            assertEquals(PressureLedger.NEUTRAL, PressureLedger.stored(g, w), w);
        }
    }

    @Test
    void wordsAndStarsFollowTheLevel() {
        assertEquals(1, PressureLedger.stars(0.0));
        assertEquals(3, PressureLedger.stars(0.5));
        assertEquals(5, PressureLedger.stars(1.0));
        PressureLedger.Reading r = PressureLedger.reading(PressureLedger.SCORING, 0.5);
        assertEquals("pressure_level_3", r.levelKey());
        assertEquals("pressure_word_scoring", r.wordKey());
        assertTrue(r.rating().exact());
    }

    @Test
    void livingHistoryMeasuresMonthlyAndKeepsThirtySix() {
        SaveGame g = world(5, 3, 950, 30, "-500");
        g.setGameStartDate(LocalDateTime.of(1888, 4, 1, 4, 0));
        WorldOptions.recordWorldMode(g, WorldMode.LIVING_HISTORY);
        assertFalse(PressureLedger.monthly(g, LocalDate.of(1888, 12, 2)), "only on the 1st");
        for (int i = 0; i < 40; i++) {
            assertTrue(PressureLedger.monthly(g, LocalDate.of(1888, 12, 1)));
        }
        for (String w : PressureLedger.WORDS) {
            assertEquals(PressureLedger.KEEP, PressureLedger.values(g, w).size(), w);
        }
        assertEquals(100, PressureLedger.values(g, PressureLedger.CROWD_SAFETY).get(0));
        assertEquals(1.0, PressureLedger.stored(g, PressureLedger.SOLVENCY), 1e-9);
    }

    @Test
    void aHistoricalGameDoesNotMeasure() {
        SaveGame g = world(5, 3, 950, 30, "-500");
        assertFalse(PressureLedger.monthly(g, LocalDate.of(1888, 12, 1)));
        assertTrue(g.getPressureLedger().isEmpty());
        WorldOptions.recordWorldMode(g, WorldMode.SANDBOX);
        assertFalse(PressureLedger.monthly(g, LocalDate.of(1888, 12, 1)));
        assertTrue(g.getPressureLedger().isEmpty());
    }

    @Test
    void theLedgerSurvivesASaveAndAnEmptyOneIsNotWritten() {
        SaveGame g = new SaveGame();
        g.getPressureLedger().put(PressureLedger.INJURIES, "40,55,60");
        g.getPressureLedger().put(PressureLedger.WAGES, "50");
        String text = SaveCodec.encode(g, "W-04", LocalDateTime.of(2000, 1, 1, 0, 0));
        assertTrue(text.contains("pressureLedger"));
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        assertEquals(List.of(40, 55, 60), PressureLedger.values(result.getGame(), PressureLedger.INJURIES));
        assertEquals(0.5, PressureLedger.stored(result.getGame(), PressureLedger.WAGES), 1e-9);
        assertEquals(text, SaveCodec.encode(result.getGame(), "W-04", LocalDateTime.of(2000, 1, 1, 0, 0)));
        g.getPressureLedger().clear();
        assertFalse(SaveCodec.encode(g, "W-04", LocalDateTime.of(2000, 1, 1, 0, 0)).contains("pressureLedger"));
    }
}
