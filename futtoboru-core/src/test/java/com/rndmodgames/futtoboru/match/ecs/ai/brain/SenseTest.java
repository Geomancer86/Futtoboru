package com.rndmodgames.futtoboru.match.ecs.ai.brain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** B-06H IQ-07 to IQ-11: Football sense scalings (MATCH_AI_HYBRID 7). */
class SenseTest {

    @Test
    void effectiveSenseFallsWithFatigueUnlessHeConcentrates() {
        assertEquals(0.8, Sense.effective(0.8, 1, 1, 0.5, 0.5), 1e-12, "fresh: his sense");
        double tired = Sense.effective(0.8, 0.2, 1, 0.2, 0.5);
        double focused = Sense.effective(0.8, 0.2, 1, 0.9, 0.5);
        assertTrue(tired < focused && focused < 0.8, tired + " < " + focused);
        assertEquals(0.48 * 1 + 0.4 * 0.5, Sense.fatigue(0.2, 0.5), 1e-12);
    }

    @Test
    void bandEdgesAndWhatEachBandGets() {
        assertEquals(0, Sense.band(0.3499, 0.35, 0.70));
        assertEquals(1, Sense.band(0.35, 0.35, 0.70));
        assertEquals(1, Sense.band(0.6999, 0.35, 0.70));
        assertEquals(2, Sense.band(0.70, 0.35, 0.70));
        assertEquals(0, Sense.planDepth(0), "a low-sense man never plans");
        assertEquals(2, Sense.planDepth(1));
        assertEquals(3, Sense.planDepth(2));
        assertEquals(2, Sense.optionsSeen(0));
        assertEquals(4, Sense.optionsSeen(1));
        assertEquals(Sense.ALL, Sense.optionsSeen(2));
        assertEquals(1.0, Sense.reviewS(0), 0);
        assertEquals(0.5, Sense.reviewS(1), 0);
        assertEquals(0.3, Sense.reviewS(2), 0);
    }

    @Test
    void noiseReactionsAndDuty() {
        assertEquals(1.5, Sense.noise(0), 1e-12);
        assertEquals(1.0, Sense.noise(0.5), 1e-12, "the average man reads as before");
        assertEquals(0.75, Sense.noise(1), 1e-12);
        assertEquals(3, Sense.extraReactionTicks(0, 0, 0.5, 5));
        assertEquals(1, Sense.extraReactionTicks(0.5, 0, 0.5, 5), "fresh average man: +1");
        assertEquals(0, Sense.extraReactionTicks(0.9, 0, 0.5, 5));
        assertTrue(Sense.extraReactionTicks(0.5, 1, 0, 5) > Sense.extraReactionTicks(0.5, 0, 0, 5),
                "worse when tired");
        assertEquals(5, Sense.extraReactionTicks(0, 1, 0, 5), "capped");
        assertEquals(0.6, Sense.adherence(0), 1e-12);
        assertEquals(1.0, Sense.adherence(1), 1e-12);
    }
}
