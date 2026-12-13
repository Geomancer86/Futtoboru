package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.SigningBrief;

/** BRIEF-01: the brief's own rules that need no game: the caps stay inside their ceilings, the stars' floors, the model. */
class SigningBriefsTests {

    @Test
    void aCapStaysInsideItsCeilingAndNeverBelowNothing() {
        assertEquals(500L, SigningBriefs.clampCap(900L, 500L));
        assertEquals(300L, SigningBriefs.clampCap(300L, 500L));
        assertEquals(0L, SigningBriefs.clampCap(-40L, 500L));
        assertEquals(0L, SigningBriefs.clampCap(40L, -5L), "a ceiling under nothing leaves nothing to spend");
        assertEquals(900L, SigningBriefs.clampCap(900L, null), "no ceiling set by the board: as asked");
    }

    @Test
    void anAttributeFloorIsTheLowEdgeOfItsStarBand() {
        assertEquals(0f, SigningBriefs.floorValue(0));
        assertEquals(0f, SigningBriefs.floorValue(1));
        assertEquals(7f, SigningBriefs.floorValue(2));
        assertEquals(11f, SigningBriefs.floorValue(3));
        assertEquals(15f, SigningBriefs.floorValue(4));
        assertEquals(19f, SigningBriefs.floorValue(5));
        assertEquals(19f, SigningBriefs.floorValue(9), "past five stars is five stars");
    }

    @Test
    void starsAreSetReadAndClearedPerAttribute() {
        SigningBrief b = new SigningBrief();
        assertEquals(0, b.starsOf("speed"));
        b.setStars("speed", 4);
        b.setStars("passing", 2);
        b.setStars("speed", 3);
        assertEquals(3, b.starsOf("speed"));
        assertEquals(2, b.starsOf("passing"));
        assertEquals(2, b.getMinStars().size());
        b.setStars("speed", 0);
        assertEquals(0, b.starsOf("speed"));
        assertTrue(b.isOpen());
        assertTrue(SigningBriefs.DEADLINE_DAYS.contains(0), "the end of the season is a choice");
    }
}
