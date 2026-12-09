package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.SaveGame;

/** BUG-05: each answer to the counter-offer button has its own words (the row and the toast show them). */
class PoachingCounterResultTest extends BaseTest {

    @Test
    void everyResultSaysSomethingDifferent() {
        String sent = Poaching.counterAnswer(Signings.SENT, 52 * 12);
        String down = Poaching.counterAnswer(Signings.VOTED_DOWN, 52 * 12);
        String gone = Poaching.counterAnswer(Signings.GONE, 52 * 12);
        assertNotEquals(sent, down);
        assertNotEquals(down, gone);
        assertTrue(sent.contains("sent") && !sent.contains("poach_counter_result"), sent);
        assertTrue(down.contains("voted"), down);
        assertTrue(!gone.contains("poach_counter_result"), gone);
    }

    @Test
    void aMissingApproachAnswersGone() {
        assertEquals(Signings.GONE,
                Poaching.counter(new SaveGame(), null, 600, LocalDateTime.of(1888, 6, 4, 0, 0)));
    }
}
