package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** TB-R2: the pure rules of a board token: the plate text, the pill, the glow of a fit band, the text fit. */
class TokenLayoutTest {

    @Test
    void thePlateIsTheInitialAndTheSurname() {
        assertEquals("E. Marsland", TokenLayout.plate("Edward", "Marsland"));
        assertEquals("E. Marsland", TokenLayout.plate("edward", "Marsland"));
        assertEquals("E. Marsland", TokenLayout.plate("Edward Marsland"));
        assertEquals("J. van der Berg", TokenLayout.plate("Johan van der Berg"));
        assertEquals("Marsland", TokenLayout.plate("", "Marsland"));
        assertEquals("Marsland", TokenLayout.plate(null, "Marsland"));
        assertEquals("Marsland", TokenLayout.plate("Marsland"));
        assertEquals("E. Marsland", TokenLayout.plate("E. Marsland"), "an abbreviated name is left alone");
        assertEquals("", TokenLayout.plate(null, null));
        assertEquals("", TokenLayout.plate("  "));
    }

    @Test
    void thePillIsTheRoleOrNothing() {
        assertEquals("Ball winner", TokenLayout.pill("  Ball winner "));
        assertEquals("", TokenLayout.pill(null));
        assertEquals("", TokenLayout.pill(""));
    }

    @Test
    void thePlaceWordIsTrimmed() {
        assertEquals("Centre half", TokenLayout.placeWord(" Centre half "));
        assertEquals("", TokenLayout.placeWord(null));
    }

    @Test
    void everyBandHasItsGlowAndBlendFollowsTheSkin() {
        assertNull(TokenLayout.glow(0, true), "no band, no glow");
        for (int band = 1; band <= 5; band++) {
            TokenLayout.Glow dark = TokenLayout.glow(band, true);
            TokenLayout.Glow light = TokenLayout.glow(band, false);
            assertEquals("fit.glow." + band, dark.token());
            assertEquals(dark.token(), light.token());
            assertTrue(dark.additive(), "dark skins add the glow to the grass");
            assertFalse(light.additive(), "the magnetic board lays it over");
            assertTrue(dark.alpha() > light.alpha(), "the normal blend is quieter");
            assertTrue(light.alpha() > 0f && dark.alpha() <= 1f);
        }
        assertEquals("fit.glow.5", TokenLayout.glow(9, true).token(), "bands above 5 stay at the top word");
    }

    @Test
    void aTextShrinksOnlyToFitAndNeverBelowTheFloor() {
        assertEquals(1f, TokenLayout.fitScale(40f, 60f, 0.4f), 0f);
        assertEquals(0.5f, TokenLayout.fitScale(100f, 50f, 0.4f), 1e-6);
        assertEquals(0.4f, TokenLayout.fitScale(1000f, 50f, 0.4f), 1e-6);
        assertEquals(1f, TokenLayout.fitScale(0f, 50f, 0.4f), 0f);
    }

    @Test
    void theGlowFallsOffFromTheMiddleToNothingAtTheEdge() {
        assertEquals(1f, TokenArt.glowAlpha(0f), 1e-6);
        assertEquals(0f, TokenArt.glowAlpha(1f), 1e-6);
        assertEquals(0f, TokenArt.glowAlpha(1.5f), 1e-6);
        float last = 1f;
        for (float r = 0.1f; r <= 1f; r += 0.1f) {
            assertTrue(TokenArt.glowAlpha(r) <= last + 1e-6, "monotone at " + r);
            last = TokenArt.glowAlpha(r);
        }
    }
}
