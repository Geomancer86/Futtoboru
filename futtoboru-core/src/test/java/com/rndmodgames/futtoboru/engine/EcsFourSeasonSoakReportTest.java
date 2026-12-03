package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;

/** ECS-SOAK2: the 4-season ECS soak's season lines, drift columns, fail rules and report. */
class EcsFourSeasonSoakReportTest {

    static Match match(long id, int type, int h, int a) {
        Match m = new Match();
        m.setId(id);
        m.setMatchType(type);
        m.setHomeGoals(h);
        m.setAwayGoals(a);
        m.setIsPlayed(true);
        return m;
    }

    /** A clean season: League games of the given scores, a loaded 1 MB save, deterministic. */
    static EcsFourSeasonSoakTests.Season season(int number, int[][] scores) {
        EcsFourSeasonSoakTests.Season s = new EcsFourSeasonSoakTests.Season(number);
        StringBuilder fp = new StringBuilder();
        long id = number * 100L;
        for (int[] sc : scores) {
            s.add(match(id++, Match.LEAGUE_MATCH, sc[0], sc[1]), fp);
        }
        s.fingerprint = fp.toString();
        s.saveBytes = 1024 * 1024;
        s.saveLoaded = true;
        s.deterministic = true;
        return s;
    }

    @Test
    void aSeasonLineCarriesTheNumbersAndTheDriftAgainstSeasonOne() {
        EcsFourSeasonSoakTests.Season one = season(1, new int[][] { { 3, 1 }, { 2, 2 }, { 0, 1 }, { 5, 0 } });
        EcsFourSeasonSoakTests.Season two = season(2, new int[][] { { 1, 0 }, { 1, 0 }, { 0, 0 }, { 2, 2 } });
        two.eventLogBytes = 256 * 1024;
        two.eventLogCount = 4;
        two.add(match(999, Match.CUP_MATCH, 1, 1), new StringBuilder());
        two.injuries = 2; // over 5 matches
        assertEquals("1888-89", one.label());
        assertEquals("1891-92", new EcsFourSeasonSoakTests.Season(4).label());
        String line = two.line(1888, "ecs", one);
        assertTrue(line.startsWith("ECS4-SOAK seed=1888 season=2 label=1889-90 engine=ecs mode=full "), line);
        assertTrue(line.contains(" matches=5 league=4 fl=4 cup=1 friendly=0 "), line);
        assertTrue(line.contains(" save_mb=1.00 save_ceiling_mb=30.00 event_logs=4 event_log_mb=0.25 event_log_pct=25.0 "),
                line);
        // season 1: 14 goals in 4 (3.50), 50/25/25; season 2: 6 in 4 (1.50), 50/50/0
        assertTrue(line.contains(" goals=1.50 goals_d1=-2.00 goals_band=OUT hda=50.0/50.0/0.0 home_d1=+0.0"
                + " draw_d1=+25.0 "), line);
        assertTrue(line.contains(" biggest=1 biggest_score=1-0 injuries_per_match=0.400 injuries_d1=+0.400 "), line);
        assertTrue(line.endsWith(" exception=none deterministic=yes save=loaded result=PASS"), line);
        assertTrue(one.line(1888, "ecs", one).contains(" biggest=5 biggest_score=5-0 "));
    }

    @Test
    void bandsAndErrorsNeverFailOnlyTheHardBreaksDo() {
        EcsFourSeasonSoakTests.Season s = season(1, new int[][] { { 9, 0 } });
        s.errors = 3;
        assertTrue(s.failures().isEmpty(), s.failures().toString());

        s.saveBytes = EcsFourSeasonSoakTests.CEILING_BYTES;
        assertTrue(s.failures().get(0).startsWith("save 30.00 MB"), s.failures().toString());
        s.saveBytes = 1;

        s.unplayed = 2;
        s.unstored = 1;
        s.deterministic = false;
        s.saveLoaded = false;
        s.saveProblem = "does not load: x";
        assertEquals(List.of("2 fixtures dated before today left unplayed", "1 played matches without a stored result",
                "the same seed twice gave different results or save", "save does not load: x"), s.failures());
        assertTrue(s.line(1, "ecs", s).endsWith(" result=FAIL"));

        EcsFourSeasonSoakTests.Season broken = new EcsFourSeasonSoakTests.Season(3);
        broken.exception = "java.lang.IllegalStateException: boom at day 4";
        broken.deterministic = true;
        assertEquals(List.of("exception: java.lang.IllegalStateException: boom at day 4"), broken.failures());
        assertTrue(broken.line(1, "ecs", s).contains(" exception=IllegalStateException deterministic=yes "));
    }

    @Test
    void aMatchWithoutAResultIsUnstored() {
        EcsFourSeasonSoakTests.Season s = season(1, new int[][] {});
        Match m = new Match();
        m.setId(5L);
        s.add(m, new StringBuilder());
        assertEquals(1, s.unstored);
        assertFalse(s.failures().isEmpty());
    }

    @Test
    void determinismComparesEverySeasonAndAMissingOneDiffers() {
        int[][] scores = { { 1, 0 } };
        List<EcsFourSeasonSoakTests.Season> a = List.of(season(1, scores), season(2, scores), season(3, scores));
        List<EcsFourSeasonSoakTests.Season> b = List.of(season(1, scores), season(2, new int[][] { { 0, 1 } }));
        EcsFourSeasonSoakTests.compare(a, b);
        assertTrue(a.get(0).deterministic);
        assertFalse(a.get(1).deterministic);
        assertFalse(a.get(2).deterministic);
    }

    @Test
    void theReportPutsTheFirstFailureOnTop() {
        assertEquals(List.of("soak (ecs 4 seasons): all seeds green", "L1"),
                EcsFourSeasonSoakTests.report(List.of("L1"), List.of()));
        assertEquals("soak (ecs 4 seasons): FIRST FAILING seed 7 season 1889-90: x",
                EcsFourSeasonSoakTests.report(List.of("L1"), List.of("seed 7 season 1889-90: x", "y")).get(0));
    }

    @Test
    void eventLogsAreCountedWhereverTheyNest() {
        String json = "{\"clubs\":[{\"m\":{\"eventLog\":\"abcd\"}}],\"matches\":[{\"eventLog\":\"xy\",\"other\":\"zz\"}]}";
        assertArrayEquals(new long[] { 2, 6 }, EcsFourSeasonSoakTests.eventLogs(json));
    }
}
