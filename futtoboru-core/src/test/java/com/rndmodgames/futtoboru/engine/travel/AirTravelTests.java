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

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * CONT-13: the continental away leg by air: the flight's hours, days away, fatigue and cost; the departure the player
 * chooses changes the fatigue and the cost booked; the AI rule; the travel letter; and the sea leg of an 1890s or
 * 1900s journey unchanged.
 */
class AirTravelTests {

    private static final TravelRules R = TravelRules.CODE;
    private static final LocalDateTime TIE = LocalDateTime.of(1965, 10, 20, 19, 30);

    private static Club club(long id, String balance) {
        Club c = new Club("Club " + id);
        c.setId(id);
        Stadium s = new Stadium();
        c.setStadium(s);
        c.setClubBalance(new BigDecimal(balance));
        return c;
    }

    private static Match tie(Club home, Club away, LocalDateTime when, boolean continental) {
        Match m = new Match();
        m.setId(100L);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        m.setMatchType(Match.CUP_MATCH);
        if (continental) {
            m.setCompetitionKind(CompetitionKind.CONTINENTAL);
        }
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
    void theFlightsHoursDaysAwayFatigueAndCost() {
        AirTravel.AirLeg leg = AirTravel.leg(R, 1600);
        assertEquals(1600 / 400.0 + 2.0, leg.hours(), 1e-9);
        assertEquals(30 * 240, leg.farePence());
        AirTravel.Trip one = AirTravel.trip(R, leg, AirTravel.Departure.DAY_BEFORE);
        AirTravel.Trip two = AirTravel.trip(R, leg, AirTravel.Departure.TWO_DAYS_BEFORE);
        assertEquals(3, one.daysAway());
        assertEquals(4, two.daysAway());
        // fares there and back for 18, and the hotel nights (2 and 3) at £8
        assertEquals(30 * 240 * 2 * 18 + 8 * 240 * 18 * 2, one.costPence());
        assertEquals(one.costPence() + 8 * 240 * 18, two.costPence());
        double flight = Math.min(16, 5 + 1.5 * leg.hours());
        assertEquals(Math.round(flight * 0.5 * 100) / 100.0, one.fatigueAdd(), 1e-9);
        assertEquals(Math.round(flight * 0.2 * 100) / 100.0, two.fatigueAdd(), 1e-9);
        assertTrue(two.fatigueAdd() < one.fatigueAdd(), "two days before rests the men");
        assertTrue(two.costPence() > one.costPence(), "and costs more");
    }

    @Test
    void unknownGroundsFlyTheDefaultDistance() {
        assertEquals(1500, AirTravel.km(R, null, "deepdale"), 1e-9);
    }

    @Test
    void onlyContinentalTiesOfTheAirEraFly() {
        Club a = club(1, "100");
        Club b = club(2, "100");
        assertTrue(AirTravel.applies(R, tie(a, b, TIE, true)));
        assertFalse(AirTravel.applies(R, tie(a, b, TIE, false)), "a domestic match goes by rail");
        assertFalse(AirTravel.applies(R, tie(a, b, LocalDateTime.of(1930, 10, 1, 15, 0), true)),
                "before the air era a continental tie goes by rail and sea");
    }

    @Test
    void theChoiceChangesFatigueAndCost() {
        double[] fatigue = new double[2];
        int[] pence = new int[2];
        BigDecimal[] balance = new BigDecimal[2];
        AirTravel.Departure[] ds = AirTravel.Departure.values();
        for (int i = 0; i < 2; i++) {
            Club home = club(1, "100");
            Club away = club(2, "100");
            Match m = tie(home, away, TIE, true);
            assertTrue(AirTravel.choose(m, ds[i]));
            List<Player> eleven = men(11);
            double before = Fatigue.of(eleven.get(0));
            assertNull(Travel.atKickOff(R, m, false, home, away, eleven, RandomSource.seeded(1), TIE),
                    "a flown leg is booked by AirTravel");
            fatigue[i] = Fatigue.of(eleven.get(0)) - before;
            pence[i] = m.getAwayTravelPence();
            balance[i] = away.getClubBalance();
            assertEquals(ds[i].code(), m.getAwayTravel());
            assertEquals(0, m.getAwayLateMinutes());
            assertFalse(AirTravel.canChoose(m), "the party has flown");
            assertFalse(AirTravel.choose(m, ds[1 - i]));
        }
        assertTrue(fatigue[1] < fatigue[0], "two days before: fresher");
        assertTrue(pence[1] > pence[0], "two days before: dearer");
        assertTrue(balance[1].compareTo(balance[0]) < 0, "the dearer trip is booked off the balance");
    }

    @Test
    void theAiRuleIsDeterministic() {
        assertEquals(AirTravel.Departure.DAY_BEFORE, AirTravel.aiChoice(R, 4999L * 240));
        assertEquals(AirTravel.Departure.TWO_DAYS_BEFORE, AirTravel.aiChoice(R, 5000L * 240));
        Club home = club(1, "100");
        Club poor = club(2, "100");
        Club rich = club(3, "9000");
        for (int i = 0; i < 3; i++) {
            assertEquals(AirTravel.Departure.DAY_BEFORE, AirTravel.planFor(R, tie(home, poor, TIE, true), poor));
            assertEquals(AirTravel.Departure.TWO_DAYS_BEFORE, AirTravel.planFor(R, tie(home, rich, TIE, true), rich));
        }
        Match chosen = tie(home, rich, TIE, true);
        AirTravel.choose(chosen, AirTravel.Departure.DAY_BEFORE);
        assertEquals(AirTravel.Departure.DAY_BEFORE, AirTravel.planFor(R, chosen, rich), "the letter's answer wins");
        Match ai = tie(home, rich, TIE, true);
        Travel.atKickOff(R, ai, false, home, rich, men(11), RandomSource.seeded(3), TIE);
        assertEquals(AirTravel.Departure.TWO_DAYS_BEFORE.code(), ai.getAwayTravel());
    }

    private static SaveGame game(Club mine, Club other) {
        SaveGame save = new SaveGame();
        save.getAllClubs().add(mine);
        save.getAllClubs().add(other);
        Person owner = new Person();
        owner.setCurrentClubId(mine.getId());
        save.setOwner(owner);
        save.setGameDate(LocalDateTime.of(1965, 9, 1, 9, 0));
        return save;
    }

    @Test
    void theLetterIsScheduledForThePlayersAwayLegOnly() {
        Club mine = club(1, "100");
        Club home = club(2, "100");
        home.setName("Benfica");
        SaveGame save = game(mine, home);
        Match away = tie(home, mine, TIE, true);
        Message letter = AirTravel.dated(save, away, R);
        assertNotNull(letter);
        assertEquals(AirTravel.MSG_LETTER, letter.getMessageType());
        assertEquals(TIE.toLocalDate().minusDays(5), letter.getScheduledDate().toLocalDate());
        assertTrue(save.getScheduledMessages().contains(letter));
        assertTrue(letter.getTitle().contains("Benfica"), letter.getTitle());
        assertNull(AirTravel.dated(save, away, R), "one letter a leg");
        Match homeLeg = tie(mine, home, TIE.plusDays(14), true);
        homeLeg.setId(101L);
        assertNull(AirTravel.dated(save, homeLeg, R), "no letter for a home leg");
        Match old = tie(home, mine, LocalDateTime.of(1930, 10, 1, 15, 0), true);
        old.setId(102L);
        assertNull(AirTravel.dated(save, old, R), "no flight before the air era");
        mine.getScheduledMatches().add(away);
        assertEquals(away, AirTravel.matchOf(save, letter));
    }

    @Test
    void aLateDatedLegGetsItsLetterToday() {
        Club mine = club(1, "100");
        Club home = club(2, "100");
        SaveGame save = game(mine, home);
        save.setGameDate(TIE.minusDays(2));
        Message letter = AirTravel.dated(save, tie(home, mine, TIE, true), R);
        assertEquals(save.getGameDate(), letter.getScheduledDate());
    }

    @Test
    void theSeaLegOfAnOldContinentalJourneyIsUnchanged() {
        // an 1890s tour: the ocean crossing as SEA-LEG-01 made it
        Travel.SeaLeg sea = Travel.ocean(R, 1895);
        assertEquals(Travel.oceanDays(R, 1895), sea.days());
        assertEquals(22 * 240, sea.farePence());
        // a continental tie before the air era goes the old way (rail and sea), with an Option back
        Club home = club(1, "100");
        Club away = club(2, "100");
        Match m = tie(home, away, LocalDateTime.of(1905, 10, 1, 15, 0), true);
        Travel.Option o = Travel.atKickOff(R, m, false, home, away, men(11), RandomSource.seeded(2), m.getMatchDateTime());
        assertNotNull(o);
        assertNull(AirTravel.Departure.decode(m.getAwayTravel()));
    }
}
