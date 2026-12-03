package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/** STARS-04 (D46): a ground's capacity in words and stars; the same facts, the same stars; visits narrow the spread. */
class GroundViewTest {

    private static GroundView.Facts facts(Integer capacity, int visits) {
        return new GroundView.Facts(capacity, null, null, visits);
    }

    @Test
    void theSameFactsGiveTheSameStarsAndABiggerGroundMore() {
        Perception.Range a = GroundView.capacity(facts(10000, 0));
        Perception.Range b = GroundView.capacity(facts(10000, 0));
        assertEquals(PerceptionStars.onScale(a, GroundView.CAPACITY_CUTS), PerceptionStars.onScale(b, GroundView.CAPACITY_CUTS));
        int small = PerceptionStars.onScale(GroundView.capacity(facts(3000, 99)), GroundView.CAPACITY_CUTS).lo();
        int large = PerceptionStars.onScale(GroundView.capacity(facts(20000, 99)), GroundView.CAPACITY_CUTS).lo();
        assertTrue(large > small);
        assertEquals("ground_size_1", GroundView.capacityWordKey(GroundView.capacity(facts(3000, 99))));
        assertEquals("ground_size_3", GroundView.capacityWordKey(GroundView.capacity(facts(10000, 99))));
        assertEquals("ground_size_5", GroundView.capacityWordKey(GroundView.capacity(facts(25000, 99))));
    }

    @Test
    void eachVisitNarrowsTheSpreadAndHisOwnGroundIsExact() {
        float never = width(GroundView.capacity(facts(10000, 0)));
        float twice = width(GroundView.capacity(facts(10000, 2)));
        assertTrue(never > twice && twice > 0, never + " > " + twice);
        PerceptionStars.Rating own = PerceptionStars.onScale(GroundView.capacity(facts(10000, GroundView.OWN_VISITS)),
                GroundView.CAPACITY_CUTS);
        assertTrue(own.exact());
        PerceptionStars.Rating stranger = PerceptionStars.onScale(GroundView.capacity(facts(10000, 0)),
                GroundView.CAPACITY_CUTS);
        assertFalse(stranger.exact(), "a ground never seen is in doubt");
        assertTrue(stranger.hi() >= own.lo() && stranger.lo() <= own.lo());
    }

    @Test
    void aMissingValueIsNotKnownWithNoStars() {
        assertFalse(GroundView.capacity(null).seen());
        assertFalse(GroundView.capacity(facts(null, 5)).seen());
        assertFalse(PerceptionStars.onScale(GroundView.capacity(facts(null, 5)), GroundView.CAPACITY_CUTS).seen());
        assertEquals("ground_not_known", GroundView.capacityWordKey(GroundView.capacity(facts(null, 5))));
        // accommodation is stored nowhere: never invented
        assertFalse(GroundView.quality(null, 3).seen());
        assertEquals("ground_not_known", GroundView.qualityWordKey("ground_pitch_", GroundView.quality(null, 3)));
        GroundView.Facts f = GroundView.factsOf(new Club(), new Stadium());
        assertEquals(100, f.pitch()); // WEAR-01: no turf stored = fresh
        assertEquals(null, f.accommodation());
    }

    @Test
    void aStoredQualityReadsAsWordAndStarsAndNarrowsWithVisits() {
        assertEquals("ground_pitch_4", GroundView.qualityWordKey("ground_pitch_", GroundView.quality(70, 99)));
        assertTrue(width(GroundView.quality(70, 0)) > width(GroundView.quality(70, 3)));
    }

    @Test
    void visitsCountMatchesAtTheirGroundAndOwnIsKnown() {
        Club mine = new Club();
        Stadium own = new Stadium();
        own.setDataId("mine");
        mine.setStadium(own);
        Stadium theirs = new Stadium();
        theirs.setDataId("theirs");
        theirs.setClubOwnerId(7L);
        assertEquals(GroundView.OWN_VISITS, GroundView.visits(mine, own));
        assertEquals(0, GroundView.visits(mine, theirs));
        assertEquals(0, GroundView.visits(null, theirs));
        Match away = new Match();
        away.setHomeClubId(7L);
        away.setIsPlayed(true);
        Match unplayed = new Match();
        unplayed.setHomeClubId(7L);
        unplayed.setIsPlayed(false);
        mine.setPlayedMatches(List.of(away, unplayed));
        assertEquals(1, GroundView.visits(mine, theirs));
    }

    private static float width(Perception.Range r) {
        return r.hi() - r.lo();
    }
}
