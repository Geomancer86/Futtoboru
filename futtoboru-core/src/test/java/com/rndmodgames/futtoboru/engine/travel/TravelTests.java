package com.rndmodgames.futtoboru.engine.travel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * TRAVEL-01: the journey to an away match: distance from the grounds' places, the cost of each plan, the freshness the
 * men arrive with, the AI clubs' standing policy, and the deterministic booking at kick-off.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class TravelTests {

    private static final TravelRules R = TravelRules.CODE;
    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 6, 15, 0);

    private static Travel.Journey journey(String a, String b) {
        return Travel.journey(R, a, b, 1888);
    }

    private static Club club(long id, String ground, String balance) {
        Club c = new Club("Club " + id);
        c.setId(id);
        Stadium s = new Stadium();
        s.setDataId(ground);
        c.setStadium(s);
        c.setClubBalance(new BigDecimal(balance));
        return c;
    }

    private static Match match(Club home, Club away) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DAY);
        return m;
    }

    private static List<Player> men(int n) {
        List<Player> l = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            l.add(new Player());
        }
        return l;
    }

    @Test
    void distanceIsGreatCircleTimesTheRailFactor() {
        double gc = com.rndmodgames.futtoboru.engine.season.GroundPlaces.km("deepdale", "blue-house-field");
        Travel.Journey j = journey("deepdale", "blue-house-field"); // Preston to Sunderland
        assertTrue(j.known());
        assertEquals(gc * 1.3, j.km(), 1e-9);
        assertTrue(j.km() > 150 && j.km() < 220, "Preston to Sunderland by rail about 180 km, was " + j.km());
        Travel.Journey unknown = journey("deepdale", "nowhere");
        assertFalse(unknown.known());
        assertEquals(120, unknown.km(), 0);
        assertTrue(j.rail(R), "League towns are on the rail by 1888");
        assertFalse(Travel.journey(R, "deepdale", "anfield", 1860).rail(R));
    }

    @Test
    void aBrakeIsForShortTripsOnly() {
        Travel.Journey near = journey("anfield", "hawthorne-road"); // Liverpool to Bootle
        Travel.Journey far = journey("deepdale", "vincent-square"); // Preston to London
        assertTrue(near.km() < 25);
        assertTrue(Travel.allowed(R, near, TravelPlan.Mode.BRAKE));
        assertFalse(Travel.allowed(R, far, TravelPlan.Mode.BRAKE));
        assertEquals(6, Travel.options(R, near).size());
        assertEquals(4, Travel.options(R, far).size());
    }

    @Test
    void costGrowsWithComfortAndTheNight() {
        Travel.Journey j = journey("deepdale", "bramall-lane"); // Preston to Sheffield
        int third = Travel.option(R, j, new TravelPlan(TravelPlan.Mode.THIRD, false)).costPence();
        int saloon = Travel.option(R, j, new TravelPlan(TravelPlan.Mode.SALOON, false)).costPence();
        int night = Travel.option(R, j, new TravelPlan(TravelPlan.Mode.THIRD, true)).costPence();
        assertTrue(saloon > 2 * third, "a saloon costs far more than third class");
        assertEquals(third + 14 * 72, night, "a night is the hotel for the whole party");
        assertTrue(third > 14 * 60, "a trip of about 100 km for the party costs over 5s a man");
    }

    @Test
    void aLongSameDayTripTiresTheMenAndTheNightSpares() {
        Travel.Journey shortTrip = journey("anfield", "hawthorne-road");
        Travel.Journey longTrip = journey("deepdale", "vincent-square");
        TravelPlan day = new TravelPlan(TravelPlan.Mode.THIRD, false);
        TravelPlan night = new TravelPlan(TravelPlan.Mode.THIRD, true);
        Travel.Option s = Travel.option(R, shortTrip, day);
        Travel.Option l = Travel.option(R, longTrip, day);
        Travel.Option ln = Travel.option(R, longTrip, night);
        assertTrue(l.fatigueAdd() > s.fatigueAdd());
        assertTrue(ln.fatigueAdd() < l.fatigueAdd() / 2, "the night removes most of it");
        assertTrue(ln.costPence() > l.costPence());
        assertTrue(Travel.option(R, longTrip, new TravelPlan(TravelPlan.Mode.SALOON, false)).fatigueAdd() < l.fatigueAdd());
        assertEquals(0, ln.lateChance(), 0, "no lateness after a night at the ground");
        assertEquals(0, s.lateChance(), 0, "no lateness on a short trip");
        assertTrue(l.lateChance() > 0 && l.lateChance() <= 0.2);
        assertTrue(l.fatigueAdd() <= 14);
    }

    @Test
    void anAiClubChoosesByDistanceAndHealth() {
        Travel.Journey near = journey("anfield", "hawthorne-road");
        Travel.Journey far = journey("deepdale", "vincent-square");
        Travel.Journey mid = journey("deepdale", "turf-moor"); // Preston to Burnley
        assertEquals(new TravelPlan(TravelPlan.Mode.BRAKE, false), Travel.aiPlan(R, near, 0));
        assertEquals(new TravelPlan(TravelPlan.Mode.THIRD, false), Travel.aiPlan(R, mid, 1_000_000));
        assertEquals(new TravelPlan(TravelPlan.Mode.THIRD, false), Travel.aiPlan(R, far, 100 * 240), "poor: on the day");
        assertEquals(new TravelPlan(TravelPlan.Mode.THIRD, true), Travel.aiPlan(R, far, 200 * 240), "comfortable: the night");
        assertEquals(new TravelPlan(TravelPlan.Mode.SALOON, true), Travel.aiPlan(R, far, 700 * 240), "rich: a saloon");
    }

    @Test
    void thePlanInForceIsTheMatchsThenTheClubsThenTheSecretarys() {
        Club home = club(1, "vincent-square", "0");
        Club away = club(2, "deepdale", "100");
        Match m = match(home, away);
        Travel.Journey j = journey("deepdale", "vincent-square");
        assertEquals(new TravelPlan(TravelPlan.Mode.THIRD, false), Travel.planFor(R, m, away, j));
        away.setTravelPolicy("saloon:night");
        assertEquals(new TravelPlan(TravelPlan.Mode.SALOON, true), Travel.planFor(R, m, away, j));
        m.setAwayTravel("third:night");
        assertEquals(new TravelPlan(TravelPlan.Mode.THIRD, true), Travel.planFor(R, m, away, j));
        m.setAwayTravel("brake:day"); // not open on a trip to London: the club's usual way
        assertEquals(new TravelPlan(TravelPlan.Mode.SALOON, true), Travel.planFor(R, m, away, j));
        assertNull(TravelPlan.decode("nonsense"));
        assertEquals("saloon:night", TravelPlan.decode("saloon:night").encode());
    }

    @Test
    void theJourneyIsMadeOnceAndDeterministically() {
        Club home = club(1, "vincent-square", "0");
        Match m = match(home, club(2, "deepdale", "0"));
        long[] draws = new long[2];
        for (int run = 0; run < 2; run++) {
            Club away = club(2, "deepdale", "1000");
            Match mm = match(home, away);
            List<Player> eleven = men(11);
            Travel.Option o = Travel.atKickOff(R, mm, false, home, away, eleven, RandomSource.seeded(7).fork("travel:x"), DAY);
            assertNotNull(o);
            assertEquals(o.costPence(), mm.getAwayTravelPence());
            assertEquals(new BigDecimal(1000).subtract(new BigDecimal(o.costPence()).divide(new BigDecimal(240))).stripTrailingZeros(),
                    away.getClubBalance().stripTrailingZeros());
            assertEquals(1, away.getExpensesHistory().size());
            assertEquals(Fatigue.start() + o.fatigueAdd() + (mm.getAwayLateMinutes() > 0 ? 2.0 : 0),
                    Fatigue.of(eleven.get(0)), 0.01);
            assertNull(Travel.atKickOff(R, mm, false, home, away, eleven, RandomSource.seeded(7).fork("travel:x"), DAY),
                    "made once");
            assertEquals(1, away.getExpensesHistory().size());
            draws[run] = mm.getAwayLateMinutes() * 1000L + mm.getAwayTravelPence();
        }
        assertEquals(draws[0], draws[1], "same seed, same journey");
        assertNull(m.getAwayTravelPence());
    }

    /**
     * FIX-PINS41 (D31): the fare's record names its match, so a journey whose match is later stopped for bad light and
     * voided (the void clears the match's travel) still reads as that match's fare in the books.
     */
    @Test
    void theFareRecordIsTaggedWithItsMatch() {
        Club home = club(1, "vincent-square", "0");
        Club away = club(2, "deepdale", "1000");
        Match m = match(home, away);
        m.setId(4242L);
        assertNotNull(Travel.atKickOff(R, m, false, home, away, men(11), RandomSource.seeded(7).fork("travel:x"), DAY));
        assertEquals("TRAVEL:4242", away.getExpensesHistory().get(0).getTag());
        assertEquals(Travel.TAG, Travel.tagOf(null));
    }

    @Test
    void homeAndNeutralMatchesAreUntouched() {
        Club home = club(1, "vincent-square", "1000");
        Club away = club(2, "deepdale", "1000");
        Match m = match(home, away);
        List<Player> eleven = men(11);
        assertNull(Travel.atKickOff(R, m, true, home, away, eleven, RandomSource.seeded(1), DAY), "neutral ground");
        assertNull(m.getAwayTravelPence());
        assertEquals(new BigDecimal(1000), home.getClubBalance());
        assertEquals(new BigDecimal(1000), away.getClubBalance());
        assertEquals(Fatigue.start(), Fatigue.of(eleven.get(0)), 0);
    }

    @Test
    void aLateArrivalHappensOnlyOnALongSameDayTripAndAddsHurry() {
        Club home = club(1, "vincent-square", "0");
        int late = 0;
        int n = 400;
        for (int i = 0; i < n; i++) {
            Club away = club(2, "deepdale", "100");
            Match m = match(home, away);
            m.setAwayTravel("third:day");
            Travel.atKickOff(R, m, false, home, away, men(1), RandomSource.seeded(99).fork("travel:" + i), DAY);
            if (m.getAwayLateMinutes() > 0) {
                late++;
                assertTrue(m.getAwayLateMinutes() >= 5 && m.getAwayLateMinutes() <= 30);
            }
        }
        assertTrue(late > 0 && late < n / 3, "now and then, never often: " + late + " of " + n);
        Club away = club(2, "deepdale", "100");
        Match m = match(home, away);
        m.setAwayTravel("third:night");
        for (int i = 0; i < 50; i++) {
            m.setAwayTravelPence(null);
            Travel.atKickOff(R, m, false, home, away, men(1), RandomSource.seeded(5).fork("travel:" + i), DAY);
            assertEquals(0, m.getAwayLateMinutes());
        }
    }

    @Test
    void theShippedFileHoldsTheCodeDefaults() {
        GameData data = GameData.loadDefault();
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        TravelRules loaded = TravelRules.of(data);
        assertTrue(loaded != TravelRules.CODE, "the file is read");
        for (var e : TravelRules.DEFAULTS.entrySet()) {
            assertEquals(e.getValue(), loaded.get(e.getKey()), 1e-12, e.getKey());
        }
    }
}
