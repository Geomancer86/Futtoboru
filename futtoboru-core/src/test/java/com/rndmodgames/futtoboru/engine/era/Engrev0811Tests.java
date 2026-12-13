package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.TestMatchSeries;
import com.rndmodgames.futtoboru.engine.season.TestMatchReport;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionsScreenTable;
import com.rndmodgames.futtoboru.tables.history.HistoryScreenTable;

/** ENGREV-08..11: the History default, the Rules book, readable sources and the Competitions list in a 1965 career. */
class Engrev0811Tests extends BaseTest {

    private static HistoryEntry entry(String season, int year, String country) {
        List<HistoryEntry.TableRow> table = List.of(new HistoryEntry.TableRow(1, "X", 1, 1, 0, 0, 1, 0, 2));
        return new HistoryEntry(season, year, "League", false, HistoryEntry.Source.REFERENCE, "X", "Y", table,
                List.of(), country, country, 1);
    }

    @Test
    void historyOpensOnTheMostRecentSeasonWhenTheHomeCountryIsFarBehind() {
        HistoryEntry old = entry("1925-26", 1925, "a");
        HistoryEntry recent = entry("1964-65", 1964, "b");
        // FIX-REV3-ARG: never another country's table, however recent
        assertSame(old, HistoryScreenTable.defaultSelection(List.of(recent, old), "a", 1965));
        assertSame(old, HistoryScreenTable.defaultSelection(List.of(old), "a", 1965));
        assertSame(old, HistoryScreenTable.defaultSelection(List.of(recent, old), "a", 1926), "home is current enough");
    }

    @Test
    void theRulesBookSkipsRulesSettledBeforeTheCareer() {
        LocalDate start = LocalDate.of(1965, 8, 1);
        assertTrue(RulesOfGame.settledBeforeCareer(start, LocalDate.of(1891, 9, 1), null));
        assertFalse(RulesOfGame.settledBeforeCareer(start, LocalDate.of(1965, 8, 21), null), "the career's own time");
        assertFalse(RulesOfGame.settledBeforeCareer(start, LocalDate.of(1891, 9, 1),
                new EraSchedule.Entry(LocalDate.of(1891, 9, 1), EraSchedule.How.VOTE)), "a vote stays");
        assertFalse(RulesOfGame.settledBeforeCareer(null, LocalDate.of(1891, 9, 1), null));
    }

    @Test
    void sourcesReadAsSiteAndPage() {
        assertEquals("Wikipedia: Penalty kick (association football)",
                SourceLabel.of("https://en.wikipedia.org/wiki/Penalty_kick_(association_football)"));
        assertEquals("Wikipedia: 1888–89 Football League",
                SourceLabel.of("https://en.wikipedia.org/wiki/1888%E2%80%9389_Football_League"));
        assertEquals("Nachspielzeiten: law 5 the referee en",
                SourceLabel.of("https://nachspielzeiten.de/law-5-the-referee-en/"));
        assertEquals("Minute book of 1889", SourceLabel.of("Minute book of 1889"));
        assertEquals("", SourceLabel.of(null));
    }

    @Test
    void aTestSeriesOfAnOldSeasonIsNotListed() {
        LocalDate today = LocalDate.of(1965, 9, 1);
        assertFalse(CompetitionsScreenTable.testSeriesActive(series(1898), today));
        assertTrue(CompetitionsScreenTable.testSeriesActive(series(1965), today));
        assertTrue(CompetitionsScreenTable.testSeriesActive(series(1964), today), "the season just played");
    }

    private static TestMatchReport.Series series(int year) {
        return new TestMatchReport.Series(new TestMatchSeries(year), "s", null, null, List.of(), false);
    }
}
