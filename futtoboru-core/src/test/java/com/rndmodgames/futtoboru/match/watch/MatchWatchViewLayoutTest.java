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

import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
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

    /**
     * MD-02g: a voice's line sits in the strip after (above) its event, with its minute, its small label and the
     * ticker's ink; at key level only the key voices show, at extended all of them.
     */
    @Test
    void aVoiceLineSitsInTheStripWithItsLabel() {
        MatchTickerText text = new MatchTickerText("Preston", "Wolves", ref -> "Ross");
        MatchEvent goal = new MatchEvent(63 * 1800L, 63, MatchEventType.GOAL, Team.AWAY, 20, -1, 0, 0, 0);
        LiveVoices.Line captain = new LiveVoices.Line(goal.tick(), 63, MatchVoices.Voice.CAPTAIN,
                MatchVoices.Side.HOME, "Ross: heads up, men.", MatchEventLevel.KEY);
        LiveVoices.Line crowd = new LiveVoices.Line(goal.tick() + 900, 63, MatchVoices.Voice.CROWD,
                MatchVoices.Side.NONE, "Impatient voices along the ropes.", MatchEventLevel.EXTENDED);
        java.util.ArrayDeque<MatchWatchView.Printed> printed = new java.util.ArrayDeque<>();
        printed.addFirst(new MatchWatchView.Printed(goal, null));
        printed.addFirst(new MatchWatchView.Printed(null, captain));
        printed.addFirst(new MatchWatchView.Printed(null, crowd));

        text.setLevel(MatchEventLevel.EXTENDED);
        java.util.List<MatchWatchView.TickerRow> rows = MatchWatchView.rows(printed, text);
        assertEquals(3, rows.size(), rows.toString());
        assertEquals("voices_label_crowd", rows.get(0).labelKey());
        MatchWatchView.TickerRow said = rows.get(1);
        assertEquals("63'", said.minute());
        assertEquals("voices_label_captain", said.labelKey());
        assertEquals("Ross: heads up, men.", said.text());
        assertFalse(said.strong());
        assertEquals(null, rows.get(2).labelKey(), "the reporter's goal below it");
        assertEquals("ticker.goal", rows.get(2).colour());
        for (MatchWatchView.TickerRow row : rows) {
            UiTheme.color(row.colour()); // a theme token, not a literal
            if (row.labelKey() != null) {
                String label = com.rndmodgames.localization.LanguageModLoader.getValue(row.labelKey());
                assertFalse(label.equals(row.labelKey()), "label in the bundle: " + row.labelKey());
            }
        }
        // key level: the goal and the captain's key line, not the crowd's
        text.setLevel(MatchEventLevel.KEY);
        rows = MatchWatchView.rows(printed, text);
        assertEquals(2, rows.size(), rows.toString());
        assertEquals("voices_label_captain", rows.get(0).labelKey());
        assertTrue(MatchWatchView.showsVoice(MatchEventLevel.FULL, crowd));
        assertFalse(MatchWatchView.showsVoice(MatchEventLevel.KEY, crowd));
        // the voice's row is as wide as the reporter's: inside the column
        assertTrue(UiTheme.size("ticker.line.w") - UiTheme.size("col.short") * 0.8f > 0);
        assertTrue(UiTheme.size("ticker.line.w") <= UiTheme.size("ticker.w"));
    }

    /** MD-02g: every order button has words for the captain to pass on. */
    @Test
    void everyOrderHasWordsForTheCaptain() {
        for (com.rndmodgames.futtoboru.match.ecs.body.Shape s : com.rndmodgames.futtoboru.match.ecs.body.Shape.values()) {
            assertEquals(s.label(), MatchWatchView.orderLabel(MatchCommand.Kind.SHAPE, s.ordinal()));
        }
        for (TeamStyle s : TeamStyle.values()) {
            assertFalse(MatchWatchView.orderLabel(MatchCommand.Kind.STYLE, s.ordinal()).startsWith("watch_"));
        }
        for (TeamInstruction i : new TeamInstruction[] { TeamInstruction.PRESS, TeamInstruction.KEEP_TIGHT,
                TeamInstruction.WINGS }) {
            assertFalse(MatchWatchView.orderLabel(MatchCommand.Kind.INSTRUCTION, i.ordinal()).startsWith("watch_"));
        }
        assertEquals(null, MatchWatchView.orderLabel(MatchCommand.Kind.INSTRUCTION, TeamInstruction.NONE.ordinal()));
    }

    @Test
    void skippingRedrawsThePitchFrozenNotBlack() {
        assertEquals(0.0, MatchWatchView.viewerFrameSeconds(true, 0.016f), 0.0); // drawn, no time passes
        assertEquals(0.016, MatchWatchView.viewerFrameSeconds(false, 0.016f), 1e-6);
        assertEquals(0.1, MatchWatchView.viewerFrameSeconds(false, 0.5f), 1e-6); // capped
    }
}
