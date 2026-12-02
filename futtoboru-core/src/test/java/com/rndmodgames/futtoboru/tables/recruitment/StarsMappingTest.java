package com.rndmodgames.futtoboru.tables.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.person.ManagerDetailsData;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;

/**
 * STARS-01 (D46): values of other scales (a match mark, a reputation, the committee's confidence) as exact stars that
 * read like an attribute's, their word and stars never disagreeing; our own man's attribute as exact stars; a change
 * shown by its sign only unless "Show figures" is on.
 */
class StarsMappingTest {

    private static final double[] CUTS = { 20, 40, 60, 80 };

    @Test
    void theCutsLandOnTheAttributeBandEdges() {
        assertEquals(7f, PerceptionStars.toAttributeScale(20, CUTS), 1e-4);
        assertEquals(11f, PerceptionStars.toAttributeScale(40, CUTS), 1e-4);
        assertEquals(13f, PerceptionStars.toAttributeScale(50, CUTS), 1e-4);
        assertEquals(19f, PerceptionStars.toAttributeScale(80, CUTS), 1e-4);
        // the outer bands are as wide as their neighbours
        assertEquals(3f, PerceptionStars.toAttributeScale(0, CUTS), 1e-4);
        assertEquals(23f, PerceptionStars.toAttributeScale(100, CUTS), 1e-4);
        assertThrows(IllegalArgumentException.class, () -> PerceptionStars.toAttributeScale(1, new double[] { 1, 2 }));
    }

    @Test
    void aBandsMiddleIsItsWholeStarAndTheStarsAreExact() {
        for (int band = 1; band <= 5; band++) {
            double middle = band * 20 - 10; // 10, 30, 50, 70, 90
            PerceptionStars.Rating r = PerceptionStars.onScale(middle, CUTS);
            assertTrue(r.exact(), "a judgement everyone sees alike is exact");
            assertEquals(band * 2, r.lo(), "the middle of band " + band);
            assertEquals(band, PerceptionStars.band(middle, CUTS));
        }
        // the word's band and the stars never part by more than half a star
        for (int v = 0; v <= 100; v++) {
            int stars = PerceptionStars.onScale(v, CUTS).lo();
            int band = PerceptionStars.band(v, CUTS);
            assertTrue(Math.abs(stars - band * 2) <= 1, v + ": " + stars + " half stars, band " + band);
        }
        assertEquals(2, PerceptionStars.onScale(-50, CUTS).lo(), "never under one star");
        assertEquals(10, PerceptionStars.onScale(500, CUTS).lo(), "never over five");
    }

    @Test
    void ourOwnManIsExactAtHisBand() {
        PerceptionStars.Rating r = PerceptionStars.exact(17f);
        assertTrue(r.exact());
        assertEquals(8, r.lo());
        assertEquals("perceive_band_4", Perception.bandKey(Perception.exact(17f)));
        assertEquals(PerceptionStars.of(Perception.exact(9.3f)), PerceptionStars.exact(9.3f));
    }

    @Test
    void aMarkFollowsItsWord() {
        assertEquals(PlayerDetailData.MarkWord.GREAT, PlayerDetailData.markWord(8.0));
        assertEquals(10, PlayerDetailData.markStars(8.5).lo());
        assertEquals(8, PlayerDetailData.markStars(7.0).lo(), "good: four stars");
        assertEquals(6, PlayerDetailData.markStars(6.0).lo(), "fair: three stars");
        assertEquals(4, PlayerDetailData.markStars(5.0).lo(), "poor: two stars");
        assertEquals(2, PlayerDetailData.markStars(3.0).lo(), "very poor: one star");
        for (int tenths = 10; tenths <= 100; tenths++) {
            double mark = tenths / 10.0;
            int stars = PlayerDetailData.markStars(mark).lo();
            int word = switch (PlayerDetailData.markWord(mark)) {
            case GREAT -> 10;
            case GOOD -> 8;
            case FAIR -> 6;
            case POOR -> 4;
            };
            assertTrue(stars <= word + 1 && (word == 4 || stars >= word - 1), mark + ": " + stars + " half stars");
        }
    }

    @Test
    void reputationAndConfidenceHaveWordsAndStars() {
        assertEquals("pd_reputation_1", ManagerDetailsData.reputationKey(5));
        assertEquals("pd_reputation_3", ManagerDetailsData.reputationKey(50));
        assertEquals("pd_reputation_5", ManagerDetailsData.reputationKey(95));
        assertEquals(6, ManagerDetailsData.reputationStars(50).lo());
        assertTrue(ManagerDetailsData.reputationStars(50).exact());
        // the confidence stars follow its words: delighted five, satisfied three, displeased one
        assertEquals("committee_confidence_delighted", Committee.confidenceKey(90));
        assertEquals(10, ManagerDetailsData.confidenceStars(90).lo());
        assertEquals("committee_confidence_satisfied", Committee.confidenceKey(57));
        assertEquals(6, ManagerDetailsData.confidenceStars(57).lo());
        assertEquals(2, ManagerDetailsData.confidenceStars(25).lo());
    }

    @Test
    void aChangeShowsItsSignOnlyWithoutFigures() {
        assertEquals("+", Cards.changeShown("[+1.5]", false));
        assertEquals("-", Cards.changeShown("-2.0", false));
        assertEquals("", Cards.changeShown("[=]", false));
        assertEquals("", Cards.changeShown("", false));
        assertEquals("[+1.5]", Cards.changeShown("[+1.5]", true));
    }
}
