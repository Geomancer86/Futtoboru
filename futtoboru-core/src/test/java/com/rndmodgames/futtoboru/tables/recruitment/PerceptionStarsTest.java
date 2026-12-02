package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Attr;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Group;
import com.rndmodgames.futtoboru.engine.recruitment.Perception.Range;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.ui.LanguageBundleKeysTest;

/** PT1-04: a perceived range as 1-5 stars, as precise as the observer; PT1-06 settings help keys. */
class PerceptionStarsTest {

    @Test
    void starsFollowTheBandWords() {
        // the band centres (5, 9, 13, 17, 21) are whole stars; the band edges (7, 11, 15, 19) are half stars
        assertEquals(2, PerceptionStars.halves(5f));
        assertEquals(4, PerceptionStars.halves(9f));
        assertEquals(6, PerceptionStars.halves(13f));
        assertEquals(8, PerceptionStars.halves(17f));
        assertEquals(10, PerceptionStars.halves(21f));
        assertEquals(3, PerceptionStars.halves(7f));
        assertEquals(7, PerceptionStars.halves(15f));
        // the ends of the scale stay inside one to five stars
        assertEquals(2, PerceptionStars.halves(Perception.MIN));
        assertEquals(10, PerceptionStars.halves(Perception.MAX));
    }

    @Test
    void ourOwnManAndANarrowRangeAreExactStars() {
        PerceptionStars.Rating own = PerceptionStars.of(Perception.exact(13f));
        assertTrue(own.exact());
        assertEquals(6, own.lo());
        // 13 +- 1.28: one star wide, shown exact at his estimate
        PerceptionStars.Rating sure = PerceptionStars.of(Perception.range(13f, 1.0, 0, 0));
        assertTrue(sure.exact());
        assertEquals(6, sure.hi());
        assertEquals(PerceptionStars.Half.SURE, sure.half(6));
        assertEquals(PerceptionStars.Half.EMPTY, sure.half(7));
    }

    @Test
    void aWideRangeIsAStarRangeWithTheDoubtfulStarsBetween() {
        // 13 +- 6.4 (7..19): sure of one and a half stars, doubt up to four and a half
        PerceptionStars.Rating hearsay = PerceptionStars.of(Perception.range(13f, 5.0, 0, 0));
        assertTrue(hearsay.seen());
        assertFalse(hearsay.exact());
        assertEquals(3, hearsay.lo());
        assertEquals(9, hearsay.hi());
        assertEquals(PerceptionStars.Half.SURE, hearsay.half(3));
        assertEquals(PerceptionStars.Half.DOUBT, hearsay.half(4));
        assertEquals(PerceptionStars.Half.DOUBT, hearsay.half(9));
        assertEquals(PerceptionStars.Half.EMPTY, hearsay.half(10));
        assertEquals("perceive_stars_range", PerceptionStars.tipKey(hearsay));
        // a sharper observer on the same man: a narrower star range
        PerceptionStars.Rating fair = PerceptionStars.of(Perception.range(13f, 2.5, 0, 0));
        assertTrue(fair.hi() - fair.lo() < hearsay.hi() - hearsay.lo());
    }

    @Test
    void neverSeenIsNoOpinion() {
        PerceptionStars.Rating none = PerceptionStars.of(Perception.UNSEEN);
        assertFalse(none.seen());
        assertEquals(PerceptionStars.Half.EMPTY, none.half(1));
        assertEquals("perceive_stars_none", PerceptionStars.tipKey(none));
        assertFalse(PerceptionStars.of(null).seen());
    }

    @Test
    void anAreaIsTheMeanOfItsSeenAttributes() {
        Map<Attr, Range> ranges = new LinkedHashMap<>();
        for (Attr a : Perception.ATTRIBUTES) {
            ranges.put(a, Perception.UNSEEN);
        }
        Attr first = null;
        Attr second = null;
        for (Attr a : Perception.ATTRIBUTES) {
            if (a.group() == Group.PHYSICAL) {
                if (first == null) {
                    first = a;
                } else if (second == null) {
                    second = a;
                }
            }
        }
        ranges.put(first, Perception.exact(9f));
        ranges.put(second, Perception.exact(17f));
        Range physical = Perception.groupView(ranges, Group.PHYSICAL);
        assertTrue(physical.seen());
        assertEquals(13f, physical.centre(), 1e-4);
        assertEquals(6, PerceptionStars.of(physical).lo());
        assertFalse(Perception.groupView(ranges, Group.MENTAL).seen());
    }

    @Test
    void theNewKeysAreInEveryBundle() throws IOException {
        for (Group g : Group.values()) {
            LanguageBundleKeysTest.assertKeyInAllBundles(PerceptionCard.AREA_KEY
                    + g.name().toLowerCase(java.util.Locale.ROOT));
        }
        for (GameOptions.StopRule rule : GameOptions.StopRule.values()) {
            LanguageBundleKeysTest.assertKeyInAllBundles("settings_stop_" + rule.id() + "_tip");
        }
        LanguageBundleKeysTest.assertKeyInAllBundles("perceive_stars_none");
    }
}
