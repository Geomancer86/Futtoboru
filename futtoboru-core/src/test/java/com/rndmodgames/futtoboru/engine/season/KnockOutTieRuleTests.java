package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-KO-TIES: a level knock-out match of the zoned Nacional is played out as the stage's tie rule says (extra time,
 * kicks from the mark, a replay), never a coin; goals-for / table leaves the club higher in the table.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class KnockOutTieRuleTests {

    private static final long HOME = 1L;
    private static final long AWAY = 2L;

    private static Match level(long id, String path) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(HOME);
        m.setAwayClubId(AWAY);
        m.setBracketPath(path);
        m.setMatchDateTime(LocalDate.of(1971, 12, 19).atTime(15, 0));
        m.setHomeGoals(1);
        m.setAwayGoals(1);
        m.setIsPlayed(true);
        return m;
    }

    @Test
    void extraTimeAddsThirtyMinutesOnceAndKeepsTheScoreWhenStillLevel() {
        RandomSource rng = RandomSource.seeded(1971L);
        for (long id = 1; id < 40; id++) {
            Match m = level(id, SplitYear.NAC_FINAL);
            assertFalse(SplitYear.settle(new SaveGame(), m, "extra-time", rng));
            assertEquals(Boolean.TRUE, m.getExtraTime());
            assertNull(m.getShootoutHome(), "extra time alone plays no kicks");
            int h = m.getHomeGoals();
            int a = m.getAwayGoals();
            SplitYear.settle(new SaveGame(), m, "extra-time", rng); // already settled: nothing more
            assertEquals(h, m.getHomeGoals().intValue());
            assertEquals(a, m.getAwayGoals().intValue());
        }
    }

    @Test
    void penaltiesDecideWithAShootoutThatIsTheSameOnAReplayOfTheDay() {
        RandomSource rng = RandomSource.seeded(1970L);
        int homeWins = 0;
        for (long id = 1; id <= 60; id++) {
            Match m = level(id, SplitYear.NAC_SEMI + "1");
            SplitYear.settle(new SaveGame(), m, "penalties", rng);
            assertNotNull(m.getShootoutHome());
            assertNotEquals(m.getShootoutHome(), m.getShootoutAway(), "kicks end with a winner");
            Long winner = SplitYear.knockOutWinner(m, null, "penalties");
            assertEquals(m.getShootoutHome() > m.getShootoutAway() ? HOME : AWAY, winner.longValue());
            Match again = level(id, SplitYear.NAC_SEMI + "1");
            SplitYear.settle(new SaveGame(), again, "penalties", RandomSource.seeded(1970L));
            assertEquals(winner, SplitYear.knockOutWinner(again, null, "penalties"), "seeded: the same kicks");
            homeWins += winner == HOME ? 1 : 0;
        }
        assertTrue(homeWins > 5 && homeWins < 55, "not a fixed side: " + homeWins);
    }

    @Test
    void extraTimeThenPenaltiesKicksOnlyWhenExtraTimeLeavesItLevel() {
        RandomSource rng = RandomSource.seeded(1972L);
        int kicked = 0;
        int decidedInExtraTime = 0;
        for (long id = 1; id <= 80; id++) {
            Match m = level(id, SplitYear.NAC_FINAL);
            SplitYear.settle(new SaveGame(), m, "extra-time+penalties", rng);
            assertEquals(Boolean.TRUE, m.getExtraTime());
            boolean level = m.getHomeGoals().equals(m.getAwayGoals());
            assertEquals(level, m.getShootoutHome() != null);
            kicked += level ? 1 : 0;
            decidedInExtraTime += level ? 0 : 1;
        }
        assertTrue(kicked > 0 && decidedInExtraTime > 0, kicked + " kicks, " + decidedInExtraTime + " in extra time");
    }

    @Test
    void replayIsAskedForOnlyOnTheFirstMatchOfTheTie() {
        RandomSource rng = RandomSource.seeded(1L);
        Match first = level(7, SplitYear.NAC_FINAL);
        assertTrue(SplitYear.settle(new SaveGame(), first, "replay", rng));
        assertNull(first.getExtraTime());
        Match replay = level(8, SplitYear.NAC_FINAL + SplitYear.REPLAY_SUFFIX);
        assertFalse(SplitYear.settle(new SaveGame(), replay, "replay+penalties", rng));
        assertNotNull(replay.getShootoutHome(), "a level replay goes on to the next step");
    }

    @Test
    void goalsForAndTableLeaveALevelMatchToTheTable() {
        Match m = level(9, SplitYear.NAC_FINAL);
        assertFalse(SplitYear.settle(new SaveGame(), m, "goals-for", RandomSource.seeded(1L)));
        assertNull(m.getExtraTime());
        assertNull(m.getShootoutHome());
        assertEquals(HOME, SplitYear.knockOutWinner(m, List.of(), "goals-for").longValue(), "no table: the first club");
        m.setHomeGoals(0);
        assertEquals(AWAY, SplitYear.knockOutWinner(m, null, "table").longValue());
    }

    private static void assertNotEquals(Object a, Object b, String why) {
        org.junit.jupiter.api.Assertions.assertNotEquals(a, b, why);
    }
}
