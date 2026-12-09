package com.rndmodgames.futtoboru.autotest.drift;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics.Band;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics.Line;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics.Result;
import com.rndmodgames.futtoboru.autotest.drift.DriftMetrics.Row;

/** DIV-00: the drift measures on a small fixture table (no game, no files but the real 1888-89 CSV). */
class DriftMetricsTest {

    // a three-club double round robin: a beats everyone, b beats c
    static final List<Result> RESULTS = List.of(
            new Result("L", "a", "b", 3, 1), new Result("L", "b", "a", 0, 2),
            new Result("L", "a", "c", 4, 0), new Result("L", "c", "a", 1, 1),
            new Result("L", "b", "c", 2, 1), new Result("L", "c", "b", 2, 2));

    @Test
    void tableFromResults() {
        List<Row> t = DriftMetrics.table(RESULTS);
        assertEquals(List.of("a", "b", "c"), t.stream().map(Row::clubId).toList());
        Row a = t.get(0);
        assertEquals(4, a.played());
        assertEquals(7, a.points()); // 3 wins, 1 draw
        assertEquals(10, a.goalsFor());
        assertEquals(2, a.goalsAgainst());
        assertEquals(19.0 / 6, DriftMetrics.goalsPerGame(t), 1e-9);
        assertEquals(7 / 8.0, DriftMetrics.championShare(t), 1e-9);
    }

    @Test
    void sameOrderIsNoDrift() {
        List<Row> real = DriftMetrics.table(RESULTS);
        assertEquals(1.0, DriftMetrics.spearman(real, real), 1e-9);
        assertEquals(0.0, DriftMetrics.meanPositionDiff(real, real), 1e-9);
    }

    @Test
    void reversedOrderIsFullDrift() {
        List<Row> real = DriftMetrics.table(RESULTS);
        List<Row> reversed = List.of(real.get(2), real.get(1), real.get(0));
        assertEquals(-1.0, DriftMetrics.spearman(reversed, real), 1e-9);
        assertEquals(4.0 / 3, DriftMetrics.meanPositionDiff(reversed, real), 1e-9);
    }

    @Test
    void clubsOutsideHistoryAreIgnored() {
        List<Row> real = DriftMetrics.table(RESULTS);
        Row x = new Row("invented", 4, 0, 0, 4, 0, 9, 0);
        List<Row> sim = List.of(real.get(0), x, real.get(1), real.get(2));
        assertEquals(1.0, DriftMetrics.spearman(sim, real), 1e-9);
    }

    @Test
    void cupReachAndWinnerBand() {
        Map<String, String> reach = DriftMetrics.cupReach(List.of(
                new Result("R1", "a", "z", 2, 0), new Result("SF", "a", "b", 1, 0),
                new Result("SF", "c", "d", 1, 1), new Result("SFr", "c", "d", 2, 1),
                new Result("F", "a", "c", 3, 0)));
        assertEquals("W", reach.get("a"));
        assertEquals("F", reach.get("c"));
        assertEquals("SF", reach.get("b"));
        assertEquals("R1", reach.get("z"));
        assertEquals(Band.GREEN, DriftMetrics.cupWinnerBand("b", reach, true));
        assertEquals(Band.AMBER, DriftMetrics.cupWinnerBand("z", reach, false));
        assertEquals(Band.AMBER, DriftMetrics.cupWinnerBand("q", reach, true));
        assertEquals(Band.RED, DriftMetrics.cupWinnerBand("q", reach, false));
        assertEquals(Band.RED, DriftMetrics.cupWinnerBand(null, reach, true));
    }

    @Test
    void bandsAndGini() {
        assertEquals(Band.GREEN, DriftMetrics.goalsBand(4.4, 4.4));
        assertEquals(Band.AMBER, DriftMetrics.goalsBand(3.0, 4.4));
        assertEquals(Band.RED, DriftMetrics.goalsBand(1.5, 4.4));
        assertEquals(Band.NONE, DriftMetrics.band(Double.NaN, 0, 1, 0, 2));
        assertEquals(0.0, DriftMetrics.gini(List.of(5.0, 5.0, 5.0)), 1e-9);
        assertEquals(0.75, DriftMetrics.gini(List.of(0.0, 0.0, 0.0, 8.0)), 1e-9);
        assertTrue(DriftMetrics.gini(List.of(-10.0, 0.0, 10.0)) > 0); // debts shift, they do not break it
    }

    @Test
    void reportNamesTheWorstBand() {
        List<Line> lines = List.of(
                new Line("1888-89", "goals", 4.0, 3.5, 4.5, "real 4.44", Band.GREEN, null),
                new Line("1888-89", "debt", 0.4, 0.3, 0.5, "band", Band.AMBER, "a \"note\""));
        String md = DriftMetrics.markdown("h", lines, List.of("seed 1"));
        assertTrue(md.startsWith("# Drift probe (DIV-00): AMBER, 0 red, 1 amber of 2 rows"), md);
        String json = DriftMetrics.json("h", lines, List.of("seed 1"));
        assertTrue(json.contains("\"worst\": \"AMBER\""), json);
        assertTrue(json.contains("a \\\"note\\\""), json);
        assertTrue(json.contains("\"value\": 4.0000"), json);
    }

    @Test
    void realSeasonReadsAsHistoryHasIt() throws Exception {
        Path docs = DriftMetrics.findDocsData();
        if (docs == null) {
            return; // run outside the repository
        }
        List<Row> t = DriftMetrics.table(DriftMetrics.readResults(docs.resolve("results_1888-89.csv")));
        assertEquals(12, t.size());
        assertEquals("preston-north-end", t.get(0).clubId());
        assertEquals(40, t.get(0).points()); // the Invincibles: 18 won, 4 drawn
        assertEquals("W", DriftMetrics.cupReach(DriftMetrics.readResults(docs.resolve("facup_1888-89.csv")))
                .get("preston-north-end"));
    }
}
