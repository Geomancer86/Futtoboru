package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Split;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * TEST-SPLITKO: the data-driven knock-out stages of a split year (PACK-ARG67Z): a printed day is used only when it falls
 * after the career's last zone day, else the old spacing; a printed ground is the tie's venue, else the stage's default;
 * a level final is decided as its printed tie rule says; Primera B 1967 ends on its printed 5 August.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class SplitKnockOutStageTests {

    private static Split.Stage stage(String kind, String tie, List<String> days, List<String> grounds) {
        return new Split.Stage(kind, 0, 0, 0, 0, 0, List.of(), List.of(), tie, null, days, grounds);
    }

    private static LocalDate printedDay(Split.Stage st, int i, int year, LocalDate after, LocalDate fallback) throws Exception {
        Method m = SplitYear.class.getDeclaredMethod("printedDay", Split.Stage.class, int.class, int.class, LocalDate.class,
                LocalDate.class);
        m.setAccessible(true);
        return (LocalDate) m.invoke(null, st, i, year, after, fallback);
    }

    @Test
    void aPrintedDayIsUsedOnlyWhenItFallsAfterTheLastZoneDayElseTheOldSpacing() throws Exception {
        Split.Stage semis = stage(Split.SEMI_FINALS, null, List.of("07-31", ""), List.of());
        LocalDate fallback = LocalDate.of(1968, 7, 23);
        assertEquals(LocalDate.of(1968, 7, 31), printedDay(semis, 0, 1968, LocalDate.of(1968, 7, 20), fallback), "printed, after the zones");
        assertEquals(fallback, printedDay(semis, 0, 1968, LocalDate.of(1968, 7, 31), fallback), "the same day as the last zone match: spacing");
        assertEquals(fallback, printedDay(semis, 0, 1968, LocalDate.of(1968, 8, 10), fallback), "the career ran late: spacing");
        assertEquals(fallback, printedDay(semis, 1, 1968, LocalDate.of(1968, 7, 20), fallback), "an empty entry prints no day");
        assertEquals(fallback, printedDay(semis, 5, 1968, LocalDate.of(1968, 7, 20), fallback), "no entry for the tie");
        assertEquals(fallback, printedDay(null, 0, 1968, LocalDate.of(1968, 7, 20), fallback), "no stage");
        assertEquals(fallback, printedDay(stage(Split.FINAL, null, List.of(), List.of()), 0, 1968, LocalDate.of(1968, 7, 20), fallback),
                "no days printed");
    }

    @Test
    void theGroundComesFromTheDataElseTheBestNonFinalistsGround() throws Exception {
        Method m = SplitYear.class.getDeclaredMethod("neutralGround", SaveGame.class, List.class, Long.class, Long.class, String.class);
        m.setAccessible(true);
        SaveGame game = new SaveGame();
        for (long id = 1; id <= 4; id++) {
            Club c = new Club();
            c.setId(id);
            Stadium s = new Stadium();
            s.setDataId("ground-" + id);
            c.setStadium(s);
            game.addClub(c);
        }
        List<LeagueStandingRow> table = List.of(LeagueStandingRow.of(1, 1L, 10, 0, 0, 0, 0, 0, 9),
                LeagueStandingRow.of(2, 2L, 10, 0, 0, 0, 0, 0, 8), LeagueStandingRow.of(3, 3L, 10, 0, 0, 0, 0, 0, 7),
                LeagueStandingRow.of(4, 4L, 10, 0, 0, 0, 0, 0, 6));
        // no printed ground (or one the world does not hold): the best club that is not in the tie
        assertEquals("ground-3", m.invoke(null, game, table, 1L, 2L, null));
        assertEquals("ground-2", m.invoke(null, game, table, 1L, 3L, "no-such-club-in-the-data"));
        assertEquals("ground-1", m.invoke(null, game, table, 2L, 3L, null), "the leader hosts when it is not playing");
    }

    @Test
    void aLevelFinalIsDecidedAsItsPrintedTieRuleSays() {
        List<LeagueStandingRow> table = List.of(LeagueStandingRow.of(1, 2L, 10, 0, 0, 0, 0, 0, 9),
                LeagueStandingRow.of(2, 1L, 10, 0, 0, 0, 0, 0, 8));
        RandomSource rng = RandomSource.seeded(1968L);
        int kicked = 0;
        for (long id = 1; id <= 60; id++) {
            Match m = level(id);
            SplitYear.settle(new SaveGame(), m, "extra-time+penalties", rng);
            assertEquals(Boolean.TRUE, m.getExtraTime());
            Long w = SplitYear.knockOutWinner(m, table, "extra-time+penalties");
            if (m.getHomeGoals().equals(m.getAwayGoals())) {
                kicked++;
                assertNotNull(m.getShootoutHome(), "still level after extra time: kicks");
                assertEquals(m.getShootoutHome() > m.getShootoutAway() ? 1L : 2L, w.longValue());
            } else {
                assertNull(m.getShootoutHome(), "decided in extra time: no kicks");
                assertEquals(m.getHomeGoals() > m.getAwayGoals() ? 1L : 2L, w.longValue());
            }
        }
        assertTrue(kicked > 0 && kicked < 60, "both endings occur: " + kicked);
        // extra time alone: a side that scored wins; still level, the club higher in the table (no kicks, no coin)
        for (long id = 100; id < 140; id++) {
            Match m = level(id);
            SplitYear.settle(new SaveGame(), m, "extra-time", rng);
            assertNull(m.getShootoutHome());
            Long w = SplitYear.knockOutWinner(m, table, "extra-time");
            if (m.getHomeGoals().equals(m.getAwayGoals())) {
                assertEquals(2L, w.longValue(), "the table's leader");
            } else {
                assertEquals(m.getHomeGoals() > m.getAwayGoals() ? 1L : 2L, w.longValue());
            }
        }
    }

    @Test
    void primeraB1967EndsOnItsPrintedFifthOfAugust() {
        GameData data = GameData.loadDefault();
        LocalDateTime start = LocalDateTime.of(1967, 3, 4, 15, 0);
        LocalDateTime december = LocalDateTime.of(1967, 12, 15, 23, 0);
        assertEquals(LocalDate.of(1967, 8, 5).atTime(23, 0),
                LeagueFormat.endOf(data, "argentine-primera-b", 1967, start, december));
    }

    private static Match level(long id) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setBracketPath(SplitYear.FINAL);
        m.setMatchDateTime(LocalDate.of(1968, 8, 4).atTime(15, 0));
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        m.setIsPlayed(true);
        return m;
    }
}
