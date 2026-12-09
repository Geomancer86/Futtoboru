package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.GameOptions.FollowMode;

/** MD-01e: how the match is followed at kick-off: the choice, its order on the hub, and remembering it. */
class FollowModeTests {

    @AfterEach
    void reset() {
        GameOptions.reset();
    }

    @Test
    void minuteByMinuteByDefault() {
        GameOptions.reset();
        assertEquals(FollowMode.TICKER, GameOptions.followMode(), "what Play match did before the choice");
        GameOptions.setFollowMode(null);
        assertEquals(FollowMode.TICKER, GameOptions.followMode());
    }

    @Test
    void theChoiceIsRemembered() {
        GameOptions.setFollowMode(FollowMode.RESULT);
        assertEquals(FollowMode.RESULT, GameOptions.followMode());
        GameOptions.setFollowMode(FollowMode.WATCH);
        assertEquals(FollowMode.WATCH, GameOptions.followMode());
    }

    @Test
    void savedValuesParse() {
        assertEquals(FollowMode.RESULT, FollowMode.parse("RESULT"));
        assertEquals(FollowMode.WATCH, FollowMode.parse(" watch "));
        assertEquals(FollowMode.TICKER, FollowMode.parse(null));
        assertEquals(FollowMode.TICKER, FollowMode.parse("bogus"));
        for (FollowMode mode : FollowMode.values()) {
            assertEquals(mode, FollowMode.parse(mode.name()), "round trip " + mode);
        }
    }

    @Test
    void watchFallsBackToTheTickerWithoutTheNewEngine() {
        assertEquals(FollowMode.WATCH, GameOptions.followModeFor(FollowMode.WATCH, true));
        assertEquals(FollowMode.TICKER, GameOptions.followModeFor(FollowMode.WATCH, false));
        assertEquals(FollowMode.RESULT, GameOptions.followModeFor(FollowMode.RESULT, false));
        assertEquals(FollowMode.TICKER, GameOptions.followModeFor(null, true));
    }

    @Test
    void theRememberedChoiceIsOfferedFirst() {
        assertEquals(List.of(FollowMode.RESULT, FollowMode.TICKER, FollowMode.WATCH),
                GameOptions.followChoices(FollowMode.RESULT, true));
        assertEquals(List.of(FollowMode.TICKER, FollowMode.RESULT, FollowMode.WATCH),
                GameOptions.followChoices(FollowMode.TICKER, false));
        assertEquals(List.of(FollowMode.WATCH, FollowMode.RESULT, FollowMode.TICKER),
                GameOptions.followChoices(FollowMode.WATCH, true));
        // Watch remembered but not possible: minute by minute first, Watch still offered (disabled, with a why)
        assertEquals(List.of(FollowMode.TICKER, FollowMode.RESULT, FollowMode.WATCH),
                GameOptions.followChoices(FollowMode.WATCH, false));
    }

    @Test
    void eachModeHasItsLabel() {
        assertEquals("follow_result", FollowMode.RESULT.labelKey());
        assertEquals("follow_ticker", FollowMode.TICKER.labelKey());
        assertEquals("follow_watch", FollowMode.WATCH.labelKey());
    }
}
