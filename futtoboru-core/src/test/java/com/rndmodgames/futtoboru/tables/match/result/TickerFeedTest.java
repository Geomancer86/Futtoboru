package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Goal;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Hurt;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Injury;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Input;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Line;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.GameOptions.TickerMode;
import com.rndmodgames.futtoboru.system.GameOptions.TickerSpeed;

/** MD-01i: the ticker's "Key events" / "All voices" filter, its speed and their remembered options, pure. */
class TickerFeedTest {

    /** the key as the text: the token of every line shows */
    private static final Function<String, String> KEYS = k -> k;

    @AfterEach
    void reset() {
        GameOptions.reset();
    }

    private static List<Line> match() {
        Input in = new Input("m:1", "Preston North End", "Everton",
                List.of(new Goal(12, true, "Goodall", 2), new Goal(40, false, "Chadwick", -1),
                        new Goal(67, true, "Ross", -1)),
                90, 1, 0.4, 7000, 10000, true)
                .withInjuries(List.of(new Injury(true, new Hurt(30, "Drummond", InjuryKind.CARRIED_OFF, null, 21)),
                        new Injury(false, new Hurt(75, "Holt", InjuryKind.KNOCK, null, 0))));
        return MatchVoices.lines(in, KEYS);
    }

    @Test
    void keyEventsKeepTheGoalsTheHurtTheIntervalAndTheWhistleOnly() {
        List<Line> all = match();
        List<Line> key = TickerFeed.filter(all, TickerMode.KEY);
        List<String> told = new ArrayList<>();
        for (Line l : key) {
            told.add(l.minute() + " " + l.voice() + " " + l.text().replaceAll("_\\d+$", ""));
        }
        assertEquals(List.of("12 REPORTER voices_goal", "30 REPORTER voices_injury_off", "40 REPORTER voices_goal",
                "45 INTERVAL voices_ends", "45 REPORTER voices_half_level", "67 REPORTER voices_goal",
                "75 REPORTER voices_injury_knock", "90 REPORTER voices_full_win"), told);
        assertTrue(all.size() > key.size(), "all voices say more");
        assertTrue(all.stream().anyMatch(l -> l.voice() == Voice.CROWD), "the crowd speaks in all voices");
        assertFalse(key.stream().anyMatch(l -> l.voice() == Voice.CROWD), "the crowd is not a key event");
        assertFalse(key.stream().anyMatch(l -> l.text().startsWith("voices_weather")), "nor the weather");
    }

    @Test
    void allVoicesKeepEveryLineInOrder() {
        List<Line> all = match();
        assertSame(all, TickerFeed.filter(all, TickerMode.ALL));
        assertSame(all, TickerFeed.filter(all, null));
        assertEquals(List.of(), TickerFeed.filter(null, TickerMode.KEY));
    }

    @Test
    void theReporterTellsAManHurtAtHisMinuteOnHisSide() {
        Line off = match().stream().filter(l -> l.minute() == 30).findFirst().orElseThrow();
        assertEquals(MatchVoices.Side.HOME, off.side());
        assertTrue(off.key());
        // a minute past the end is told at the whistle, not after it
        Input late = new Input("m:2", "A", "B", List.of(), 90, -1, 0, 0, 0, false)
                .withInjuries(List.of(new Injury(false, new Hurt(95, null, InjuryKind.PASSENGER, null, 3))));
        Line l = MatchVoices.lines(late, KEYS).stream().filter(x -> x.text().startsWith("voices_injury"))
                .findFirst().orElseThrow();
        assertEquals(90, l.minute());
        assertEquals(MatchVoices.Side.AWAY, l.side());
    }

    @Test
    void theSpeedScalesTheTickerClock() {
        assertEquals(0.5f, TickerFeed.scaled(1f, TickerSpeed.SLOW), 1e-6);
        assertEquals(1f, TickerFeed.scaled(1f, TickerSpeed.NORMAL), 1e-6);
        assertEquals(2f, TickerFeed.scaled(1f, TickerSpeed.FAST), 1e-6);
        assertEquals(1f, TickerFeed.scaled(1f, null), 1e-6);
        assertEquals(MinuteTicker.SECONDS * 2, TickerFeed.matchSeconds(TickerSpeed.SLOW), 1e-6);
        assertEquals(MinuteTicker.SECONDS / 2, TickerFeed.matchSeconds(TickerSpeed.FAST), 1e-6);

        // a fast ticker reaches full time in half the real time
        MinuteTicker ticker = new MinuteTicker(List.of());
        ticker.advance(TickerFeed.scaled(MinuteTicker.SECONDS / 2, TickerSpeed.FAST));
        assertTrue(ticker.finished());
        MinuteTicker slow = new MinuteTicker(List.of());
        slow.advance(TickerFeed.scaled(MinuteTicker.SECONDS, TickerSpeed.SLOW));
        assertEquals(MinuteTicker.HALF, slow.minute());
    }

    @Test
    void modeAndSpeedAreRememberedWithDefaults() {
        assertEquals(TickerMode.ALL, GameOptions.tickerMode());
        assertEquals(TickerSpeed.NORMAL, GameOptions.tickerSpeed());
        GameOptions.setTickerMode(TickerMode.KEY);
        GameOptions.setTickerSpeed(TickerSpeed.FAST);
        assertEquals(TickerMode.KEY, GameOptions.tickerMode());
        assertEquals(TickerSpeed.FAST, GameOptions.tickerSpeed());
        GameOptions.setTickerMode(null);
        GameOptions.setTickerSpeed(null);
        assertEquals(TickerMode.ALL, GameOptions.tickerMode());
        assertEquals(TickerSpeed.NORMAL, GameOptions.tickerSpeed());
        assertEquals(TickerMode.KEY, TickerMode.parse(" key "));
        assertEquals(TickerMode.ALL, TickerMode.parse("nonsense"));
        assertEquals(TickerSpeed.SLOW, TickerSpeed.parse("SLOW"));
        assertEquals(TickerSpeed.NORMAL, TickerSpeed.parse(null));
        assertEquals("ticker_mode_key", TickerMode.KEY.labelKey());
        assertEquals("ticker_speed_fast", TickerSpeed.FAST.labelKey());
    }

    @Test
    void anInstantMatchKnowsItsGoalsAndItsHurtAndNamesTheRest() {
        MatchStats s = MatchStats.instant(2, 1);
        List<MatchStats.Row> unknown = s.unknownRows(1888);
        assertFalse(unknown.contains(MatchStats.Row.GOALS));
        assertTrue(unknown.contains(MatchStats.Row.SHOTS));
        assertTrue(unknown.contains(MatchStats.Row.POSSESSION));
        assertNull(com.rndmodgames.futtoboru.match.watch.MatchStatsTable.noCountLine(List.of()));
    }
}
