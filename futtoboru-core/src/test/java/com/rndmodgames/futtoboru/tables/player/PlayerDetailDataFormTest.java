package com.rndmodgames.futtoboru.tables.player;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class PlayerDetailDataFormTest {

    @Test
    void marksBecomeWords() {
        assertEquals(PlayerDetailData.MarkWord.GREAT, PlayerDetailData.markWord(8.0));
        assertEquals(PlayerDetailData.MarkWord.GOOD, PlayerDetailData.markWord(6.5));
        assertEquals(PlayerDetailData.MarkWord.FAIR, PlayerDetailData.markWord(5.5));
        assertEquals(PlayerDetailData.MarkWord.POOR, PlayerDetailData.markWord(4.0));
    }

    @Test
    void trendNeedsThreeMarksAndAGap() {
        assertEquals(PlayerDetailData.Trend.STEADY, PlayerDetailData.trend(List.of(5.0, 9.0)));
        assertEquals(PlayerDetailData.Trend.IMPROVING, PlayerDetailData.trend(List.of(5.0, 5.5, 5.0, 6.5, 7.0)));
        assertEquals(PlayerDetailData.Trend.GOING_BACK, PlayerDetailData.trend(List.of(7.0, 7.0, 6.5, 5.0, 5.0)));
        assertEquals(PlayerDetailData.Trend.STEADY, PlayerDetailData.trend(List.of(6.0, 6.2, 6.0, 6.1, 6.0)));
    }

    @Test
    void figureOnlyWhenAsked() {
        assertEquals("Good", PlayerDetailData.markText(6.8, false, k -> "Good"));
        assertEquals("Good 6.8", PlayerDetailData.markText(6.8, true, k -> "Good"));
    }
}
