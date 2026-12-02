package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.ui.Scoreboard;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;

/** U-21: the watch screen lays itself out again when the window changes size, even if no resize reached it. */
class MatchWatchViewLayoutTest {

    @BeforeAll
    static void theme() throws IOException {
        UiTheme.install(UiTheme.parse(resource(UiTheme.THEME_PATH), resource(UiTheme.SKIN_PATH)));
    }

    @AfterAll
    static void noTheme() {
        UiTheme.install(null);
    }

    private static String resource(String path) throws IOException {
        try (InputStream in = MatchWatchViewLayoutTest.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** MD-02a: the strip fits over the pitch, centred, at the smallest and a large window, at 1x and Auto. */
    @Test
    void scoreboardStripFitsOverThePitch() {
        int[][] windows = { { 1280, 720 }, { 2560, 1440 } };
        for (int[] w : windows) {
            float[] scales = { 1f, UiScale.autoScale(1f, 1f, w[0], w[1]), UiScale.fitToWindow(2f, w[0], w[1]) };
            for (float scale : scales) {
                float worldW = w[0] / scale;
                float pitch = MatchWatchView.pitchWidth(worldW);
                float strip = Scoreboard.preferredWidth();
                assertTrue(strip <= pitch, w[0] + "x" + w[1] + " at " + scale + ": strip " + strip + " > pitch " + pitch);
                float x = MatchWatchView.scoreboardX(worldW, strip);
                assertTrue(x >= 0 && x + strip <= pitch, "strip off the pitch at " + w[0] + "x" + w[1]);
                assertEquals(pitch - (x + strip), x, 1f, "centred over the pitch");
            }
        }
    }

    @Test
    void scoreboardNeverStartsLeftOfTheWindow() {
        assertEquals(0f, MatchWatchView.scoreboardX(400f, 900f), 0f);
        assertEquals(0f, MatchWatchView.pitchWidth(100f), 0f);
    }

    /** MD-02e: the stats open at any moment of play, not over the pre-match scene, a skip or after full time. */
    @Test
    void liveStatsOpenOnlyWhileTheMatchIsPlayed() {
        assertTrue(MatchWatchView.canOpenLiveStats(false, false, false));
        assertFalse(MatchWatchView.canOpenLiveStats(true, false, false));
        assertFalse(MatchWatchView.canOpenLiveStats(false, true, false));
        assertFalse(MatchWatchView.canOpenLiveStats(false, false, true));
        assertEquals("watch_stats_now", MatchWatchView.statsTitleKey(MatchWatchView.StatsMode.LIVE));
        assertEquals("watch_stats_close", MatchWatchView.statsCloseKey(MatchWatchView.StatsMode.LIVE));
        assertEquals("watch_half_time", MatchWatchView.statsTitleKey(MatchWatchView.StatsMode.HALF_TIME));
        assertEquals("watch_second_half", MatchWatchView.statsCloseKey(MatchWatchView.StatsMode.HALF_TIME));
        assertEquals("watch_continue", MatchWatchView.statsCloseKey(MatchWatchView.StatsMode.FULL_TIME));
    }

    @Test
    void maximizedOrRestoredWindowNeedsARefit() {
        assertTrue(MatchWatchView.needsRefit(1280, 720, 1920, 1009)); // maximized
        assertTrue(MatchWatchView.needsRefit(1920, 1009, 1280, 720)); // restored
        assertTrue(MatchWatchView.needsRefit(-1, -1, 1280, 720)); // never laid out
    }

    @Test
    void sameSizeOrMinimizedDoesNot() {
        assertFalse(MatchWatchView.needsRefit(1280, 720, 1280, 720));
        assertFalse(MatchWatchView.needsRefit(1280, 720, 0, 0)); // minimized
    }

    @Test
    void skipShowsThePlayingLineUntilTheMatchIsOver() {
        assertTrue(MatchWatchView.showsSkipLine(true, false));
        assertFalse(MatchWatchView.showsSkipLine(true, true));
        assertFalse(MatchWatchView.showsSkipLine(false, false));
        assertFalse(MatchWatchView.showsSkipLine(false, true));
    }

    /** MD-02d: the "minute N" card is up between clips only when play was skipped, never over a lead-in or a skip. */
    @Test
    void minuteCardShowsBetweenClipsOnly() {
        assertTrue(MatchWatchView.showsMinuteCard(ClipPlayback.Phase.JUMP, false, false, true));
        assertTrue(MatchWatchView.showsMinuteCard(ClipPlayback.Phase.LEAD_IN, false, false, true)); // held
        assertFalse(MatchWatchView.showsMinuteCard(ClipPlayback.Phase.LEAD_IN, true, false, true)); // lead-in plays
        assertFalse(MatchWatchView.showsMinuteCard(ClipPlayback.Phase.LIVE, false, false, true));
        assertFalse(MatchWatchView.showsMinuteCard(ClipPlayback.Phase.JUMP, false, true, true)); // skipping
        assertFalse(MatchWatchView.showsMinuteCard(ClipPlayback.Phase.JUMP, false, false, false)); // nothing skipped
        // the lead-in waits for the card's least time, only when the card is up
        assertTrue(MatchWatchView.leadInReady(false, 0));
        assertFalse(MatchWatchView.leadInReady(true, MatchWatchView.MINUTE_CARD_SECONDS / 2));
        assertTrue(MatchWatchView.leadInReady(true, MatchWatchView.MINUTE_CARD_SECONDS));
        assertTrue(MatchWatchView.minuteCardText(63).contains("63"));
    }

    /** MD-02d: the card sits centred over the pitch at the smallest and a large window, never off its left edge. */
    @Test
    void minuteCardIsCentredOverThePitch() {
        float card = UiTheme.size("ticker.w") * 0.5f;
        int[][] windows = { { 1280, 720 }, { 2560, 1440 } };
        for (int[] w : windows) {
            float worldW = w[0] / UiScale.autoScale(1f, 1f, w[0], w[1]);
            float pitch = MatchWatchView.pitchWidth(worldW);
            float x = MatchWatchView.minuteCardX(worldW, card);
            assertTrue(x >= 0 && x + card <= pitch, "card off the pitch at " + w[0] + "x" + w[1]);
            assertEquals(pitch - (x + card), x, 1f, "centred over the pitch");
        }
        assertEquals(0f, MatchWatchView.minuteCardX(200f, 900f), 0f);
    }

    @Test
    void skippingRedrawsThePitchFrozenNotBlack() {
        assertEquals(0.0, MatchWatchView.viewerFrameSeconds(true, 0.016f), 0.0); // drawn, no time passes
        assertEquals(0.016, MatchWatchView.viewerFrameSeconds(false, 0.016f), 1e-6);
        assertEquals(0.1, MatchWatchView.viewerFrameSeconds(false, 0.5f), 1e-6); // capped
    }
}
