package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

/** CMP-01: the minute ticker over the stored goal minutes. */
class MinuteTickerTest {

    private static MinuteTicker ticker() {
        return new MinuteTicker(List.of(new MinuteTicker.Goal(70, false, "Ross"),
                new MinuteTicker.Goal(12, true, "Goodall"), new MinuteTicker.Goal(44, true, "Dewhurst")));
    }

    @Test
    void scoreAtAMinute() {
        MinuteTicker t = ticker();
        assertEquals(0, t.minute());
        assertEquals(0, t.homeScore() + t.awayScore());
        t.advance(MinuteTicker.SECONDS * 30 / 90f); // minute 30
        assertEquals(30, t.minute());
        assertEquals(1, t.homeScore());
        assertEquals(0, t.awayScore());
        assertEquals("Goodall", t.shown().get(0).scorer());
        t.advance(MinuteTicker.SECONDS * 45 / 90f); // minute 75
        assertEquals(75, t.minute());
        assertEquals(2, t.homeScore());
        assertEquals(1, t.awayScore());
        assertFalse(t.finished());
    }

    /** MATCH-01: at the change of ends the ticker holds the first half's score; the second half's goals wait. */
    @Test
    void theHalfTimeScoreShowsBeforeTheSecondHalf() {
        MinuteTicker t = ticker();
        t.advance(MinuteTicker.SECONDS * MinuteTicker.HALF / MinuteTicker.MINUTES);
        assertEquals(MinuteTicker.HALF, t.minute());
        assertEquals(2, t.homeScore(), "Goodall 12, Dewhurst 44");
        assertEquals(0, t.awayScore(), "Ross's 70th-minute goal is not shown yet");
        assertEquals(2, t.shown().size());
        t.advance(MinuteTicker.SECONDS * 30 / 90f); // minute 75
        assertEquals(1, t.awayScore());
    }

    @Test
    void skipGivesTheFinalScore() {
        MinuteTicker t = ticker();
        t.advance(1f);
        t.skip();
        assertTrue(t.finished());
        assertEquals(MinuteTicker.MINUTES, t.minute());
        assertEquals(2, t.homeScore());
        assertEquals(1, t.awayScore());
    }

    @Test
    void theWholeMatchTakesAboutTwentySeconds() {
        MinuteTicker t = new MinuteTicker(List.of());
        for (int frame = 0; frame < 60 * 19; frame++) {
            t.advance(1 / 60f);
        }
        assertFalse(t.finished());
        t.advance(1.1f);
        assertTrue(t.finished());
        assertEquals(0, t.homeScore() + t.awayScore());
    }

    @Test
    void aLateGoalLengthensTheMatch() {
        MinuteTicker t = new MinuteTicker(List.of(new MinuteTicker.Goal(93, true, null)));
        assertEquals(93, t.length());
        t.skip();
        assertEquals(1, t.homeScore());
    }
}
