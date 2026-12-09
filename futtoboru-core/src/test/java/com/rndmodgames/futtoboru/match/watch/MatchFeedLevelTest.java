package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLevel;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.GameOptions;

/** MD-02c: the feed at key / extended / full, and the remembered choice. */
class MatchFeedLevelTest {

    private static final MatchEvent GOAL = ev(MatchEventType.GOAL, 0);
    private static final MatchEvent SHOT = ev(MatchEventType.SHOT, 0);
    private static final MatchEvent APPEAL_REFUSED = ev(MatchEventType.OFFSIDE_APPEAL,
            MatchEvent.appeal(0, 0, false, -1, false, 0));

    private static MatchEvent ev(MatchEventType type, int data) {
        return new MatchEvent(300L, 10, type, Team.HOME, 0, -1, 0, 0, data);
    }

    @AfterEach
    void reset() {
        GameOptions.reset();
    }

    @Test
    void keyShowsGoalsOnlyExtendedAddsShotsFullAddsRefusedAppeals() {
        assertTrue(MatchTickerText.passes(MatchEventLevel.KEY, GOAL));
        assertFalse(MatchTickerText.passes(MatchEventLevel.KEY, SHOT));
        assertFalse(MatchTickerText.passes(MatchEventLevel.KEY, APPEAL_REFUSED));

        assertTrue(MatchTickerText.passes(MatchEventLevel.EXTENDED, GOAL));
        assertTrue(MatchTickerText.passes(MatchEventLevel.EXTENDED, SHOT));
        assertFalse(MatchTickerText.passes(MatchEventLevel.EXTENDED, APPEAL_REFUSED));

        assertTrue(MatchTickerText.passes(MatchEventLevel.FULL, GOAL));
        assertTrue(MatchTickerText.passes(MatchEventLevel.FULL, SHOT));
        assertTrue(MatchTickerText.passes(MatchEventLevel.FULL, APPEAL_REFUSED));

        assertTrue(MatchTickerText.passes(null, SHOT)); // the default, extended
        assertFalse(MatchTickerText.passes(MatchEventLevel.FULL, null));
    }

    @Test
    void tickerFollowsTheChosenLevel() {
        MatchTickerText text = new MatchTickerText("Preston", "Aston Villa", ref -> "Ross");
        assertEquals(MatchEventLevel.EXTENDED, text.level());
        assertTrue(text.shows(SHOT));
        text.setLevel(MatchEventLevel.KEY);
        assertFalse(text.shows(SHOT));
        assertTrue(text.speaks(SHOT)); // kept, so a switch back reprints it
        assertTrue(text.shows(GOAL));
        text.setLevel(null);
        assertEquals(MatchTickerText.DEFAULT_LEVEL, text.level());
    }

    @Test
    void theChoiceIsRememberedInTheOptions() {
        assertEquals(MatchEventLevel.EXTENDED, GameOptions.feedLevel());
        GameOptions.setFeedLevel(MatchEventLevel.FULL);
        assertEquals(MatchEventLevel.FULL, GameOptions.feedLevel());
        GameOptions.setFeedLevel(null);
        assertEquals(GameOptions.DEFAULT_FEED_LEVEL, GameOptions.feedLevel());

        assertEquals(MatchEventLevel.KEY, GameOptions.parseFeedLevel("KEY"));
        assertEquals(MatchEventLevel.FULL, GameOptions.parseFeedLevel(" full "));
        assertEquals(MatchEventLevel.EXTENDED, GameOptions.parseFeedLevel(null));
        assertEquals(MatchEventLevel.EXTENDED, GameOptions.parseFeedLevel("loud"));
    }

    @Test
    void everyLevelHasItsButtonLabel() {
        for (MatchEventLevel level : MatchEventLevel.values()) {
            String key = MatchWatchView.feedKey(level);
            assertFalse(key.equals(com.rndmodgames.localization.LanguageModLoader.getValue(key)), key);
        }
    }
}
