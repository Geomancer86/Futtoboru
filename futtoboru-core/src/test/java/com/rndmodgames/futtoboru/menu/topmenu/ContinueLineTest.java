package com.rndmodgames.futtoboru.menu.topmenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.ContinueProgress;

/** CT-01: the busy bar's line from the sink's snapshot. */
class ContinueLineTest {

    @Test
    void beforeTheFirstPostTheLineIsEmptySoTheBarSaysWorking() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(1);
        assertEquals("", ContinueLine.of(p.snapshot()));
    }

    @Test
    void aMatchDayNamesTheCompetitionAndTheCount() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(0);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        p.fixturesPlanned("First Division", 11);
        for (int i = 0; i < 4; i++) {
            p.fixtureDone("First Division", "H", "A", 1, 0);
        }
        String line = ContinueLine.of(p.snapshot());
        assertTrue(line.contains("11") && line.contains("First Division") && line.contains("(4/11)"), line);
    }

    @Test
    void aQuietDayNamesTheDateAndAKnownTargetAddsThePercentage() {
        ContinueProgress p = new ContinueProgress();
        p.beginRun(2);
        p.dayStarted(LocalDate.of(1888, 9, 8));
        p.dayEnded();
        p.dayStarted(LocalDate.of(1888, 9, 9));
        String line = ContinueLine.of(p.snapshot());
        assertTrue(line.contains("1888-09-09") && line.contains("50%"), line);
    }
}
