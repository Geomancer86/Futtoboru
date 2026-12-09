package com.rndmodgames.futtoboru.tables.match.result;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.system.GameOptions;

/**
 * MD-01i: what the minute ticker prints and how fast it runs, pure. "Key events" keeps the goals, the men hurt, the
 * change of ends, half time and full time ({@link MatchVoices.Line#key()}); "All voices" keeps every line. The speed
 * scales the real time the ticker's clock is given.
 */
final class TickerFeed {

    private TickerFeed() {
    }

    /** the lines of {@code mode}, in their order (null mode: all voices) */
    static List<MatchVoices.Line> filter(List<MatchVoices.Line> lines, GameOptions.TickerMode mode) {
        if (lines == null) {
            return List.of();
        }
        if (mode != GameOptions.TickerMode.KEY) {
            return lines;
        }
        List<MatchVoices.Line> out = new ArrayList<>();
        for (MatchVoices.Line l : lines) {
            if (l.key()) {
                out.add(l);
            }
        }
        return out;
    }

    /** the ticker's time for {@code delta} real seconds at {@code speed} (null: normal) */
    static float scaled(float delta, GameOptions.TickerSpeed speed) {
        return delta * (speed != null ? speed.factor : 1f);
    }

    /** the real seconds a whole match takes on the ticker at {@code speed} */
    static float matchSeconds(GameOptions.TickerSpeed speed) {
        return MinuteTicker.SECONDS / (speed != null ? speed.factor : 1f);
    }
}
