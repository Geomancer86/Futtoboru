package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewData;

/** REV65-15: the keys overlay's Orders row says the orders the sheet sets; the preview's forecast says how sure it is. */
class DeadBallOrdersLineTest {

    private static final Map<String, String> WORDS = Map.of(
            "keys_overlay_orders", "FIXED",
            "keys_overlay_orders_set", "Orders: {0}",
            "keys_overlay_orders_best", "the best man",
            "keys_overlay_orders_corners", "corners {0}",
            "keys_overlay_orders_freekicks", "free kicks {0}",
            "keys_overlay_orders_throwins", "throw-ins {0}",
            "keys_overlay_orders_penalties", "penalties {0}");

    @Test
    void theOrdersRowListsTheSetPieceMenTheSheetNames() {
        SetPieceTakers t = new SetPieceTakers(1L, 2L, null, null, null);
        String line = KeysOverlay.ordersWords(WORDS::get, t, 3L, true, id -> "Man" + id);
        assertEquals("Orders: corners Man1; free kicks Man2; throw-ins the best man; penalties Man3", line);
        String shown = String.join("\n", KeysOverlay.lines(WORDS::get, line));
        assertTrue(shown.contains("O  " + line));
        assertFalse(shown.contains("FIXED"), "the fixed words no longer show when the sheet speaks");
    }

    @Test
    void noPenaltiesBeforeTheEraHasThemAndNoSheetKeepsTheFixedWords() {
        String line = KeysOverlay.ordersWords(WORDS::get, null, 3L, false, id -> "Man" + id);
        assertEquals("Orders: corners the best man; free kicks the best man; throw-ins the best man", line);
        assertTrue(String.join("\n", KeysOverlay.lines(WORDS::get, null)).contains("O  FIXED"));
    }

    @Test
    void theForecastIsSurerTheLessWideTheViews() {
        Perception.Range narrow = Perception.seen(12f, 13f, 12.5f);
        Perception.Range wide = Perception.seen(Perception.MIN, Perception.MAX, 12.5f);
        assertEquals(0, MatchPreviewData.forecastSure(narrow, Perception.UNSEEN));
        assertEquals(5, MatchPreviewData.forecastSure(narrow, narrow));
        assertEquals(1, MatchPreviewData.forecastSure(narrow, wide));
        assertEquals("preview_forecast_sure_3", MatchPreviewData.forecastSureKey(3));
    }
}
