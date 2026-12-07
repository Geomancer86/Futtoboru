package com.rndmodgames.futtoboru.tables.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;

/** FC-01d: open Saturdays skip League and cup dates; opponents come same league first, nearest first. */
class FriendlyChoicesTest {

    private static final LocalDate TODAY = LocalDate.of(1888, 9, 3); // a Monday

    private static Club club(long id, String name, League league) {
        Club c = new Club();
        c.setId(id);
        c.setName(name);
        c.setCurrentLeague(league);
        return c;
    }

    private static Match on(Club own, LocalDate day, int type, Long other) {
        Match m = new Match();
        m.setId(100L + day.getDayOfYear());
        m.setMatchType(type);
        m.setHomeClubId(own.getId());
        m.setAwayClubId(other);
        m.setMatchDateTime(day.atTime(15, 0));
        return m;
    }

    private static PoolRegion region(String id, String area, String country) {
        return new PoolRegion(id, 0, id, country, area, List.of(), List.of(), 0, 0, List.of(), List.of(), List.of(),
                Map.of(), new PoolRegion.Upbringing("x", Map.of(), 0), List.of());
    }

    @Test
    void openSaturdaysSkipLeagueAndCupDatesAndAreSaturdays() {
        Club own = club(1, "Own", null);
        LocalDate first = LocalDate.of(1888, 9, 8);
        LocalDate second = first.plusDays(7);
        LocalDate third = first.plusDays(14);
        own.getScheduledMatches().add(on(own, first, Match.LEAGUE_MATCH, 2L));
        own.getScheduledMatches().add(on(own, third, Match.CUP_MATCH, 3L));
        own.getProposedMatches().add(on(own, first.plusDays(21), Match.FRIENDLY_MATCH, 4L));

        List<LocalDate> days = FriendlyChoices.openSaturdays(own, TODAY);
        assertFalse(days.contains(first));
        assertTrue(days.contains(second));
        assertFalse(days.contains(third));
        assertFalse(days.contains(first.plusDays(21)));
        assertEquals(second, days.get(0));
        for (LocalDate d : days) {
            assertEquals(DayOfWeek.SATURDAY, d.getDayOfWeek());
        }
    }

    @Test
    void aSaturdayTooSoonIsNotOffered() {
        Club own = club(1, "Own", null);
        // Thursday 6 Sep: the 8th is only two days ahead, so it is the first
        assertEquals(LocalDate.of(1888, 9, 8), FriendlyChoices.openSaturdays(own, LocalDate.of(1888, 9, 6)).get(0));
        // Friday 7 Sep: the 8th is one day ahead, too soon
        assertEquals(LocalDate.of(1888, 9, 15), FriendlyChoices.openSaturdays(own, LocalDate.of(1888, 9, 7)).get(0));
    }

    @Test
    void nearestClubsComeFirstAndFiltersApply() {
        League first = new League();
        League second = new League();
        Club own = club(1, "Own", first);
        Club sameRegionOtherLeague = club(2, "B", second);
        Club sameLeagueFar = club(3, "A", first);
        Club sameArea = club(4, "C", second);
        Club sameCountry = club(5, "D", second);
        Map<Club, PoolRegion> regions = Map.of(own, region("lancs", "north", "england"),
                sameRegionOtherLeague, region("lancs", "north", "england"),
                sameLeagueFar, region("kent", "south", "england"),
                sameArea, region("yorks", "north", "england"),
                sameCountry, region("kent", "south", "england"));
        List<Club> all = List.of(own, sameRegionOtherLeague, sameLeagueFar, sameArea, sameCountry);

        List<FriendlyChoices.Opponent> list = FriendlyChoices.opponents(own, all, FriendlyChoices.Filter.ALL,
                regions::get);
        assertEquals(4, list.size());
        assertEquals(sameLeagueFar, list.get(0).club()); // same league first
        assertEquals(sameRegionOtherLeague, list.get(1).club()); // then near
        assertEquals(sameArea, list.get(2).club());
        assertEquals(sameCountry, list.get(3).club());

        List<FriendlyChoices.Opponent> league = FriendlyChoices.opponents(own, all, FriendlyChoices.Filter.LEAGUE,
                regions::get);
        assertEquals(1, league.size());
        List<FriendlyChoices.Opponent> near = FriendlyChoices.opponents(own, all, FriendlyChoices.Filter.REGION,
                regions::get);
        assertEquals(1, near.size());
        assertEquals(sameRegionOtherLeague, near.get(0).club());
    }

    private static Club inCountry(long id, String name, String country) {
        Club c = club(id, name, null);
        Country k = new Country();
        k.setDataId(country);
        c.setCountry(k);
        return c;
    }

    @Test
    void aClubWithNoRegionIsNearItsCountryAndTheRegionListFallsBack() {
        // FIX-ARG65-POOLS: no pool region for anyone: same country is COUNTRY, else FAR
        Club own = inCountry(1, "Own", "argentina");
        Club local = inCountry(2, "Local", "argentina");
        Club abroad = inCountry(3, "Abroad", "uruguay");
        List<Club> all = List.of(own, local, abroad);
        java.util.function.Function<Club, PoolRegion> none = c -> null;
        List<FriendlyChoices.Opponent> list = FriendlyChoices.opponents(own, all, FriendlyChoices.Filter.ALL, none);
        assertEquals(FriendlyChoices.COUNTRY, list.get(0).nearness());
        assertEquals(local, list.get(0).club());
        assertEquals(FriendlyChoices.FAR, list.get(1).nearness());
        List<FriendlyChoices.Opponent> region = FriendlyChoices.opponents(own, all, FriendlyChoices.Filter.REGION,
                none);
        assertEquals(List.of(local), region.stream().map(FriendlyChoices.Opponent::club).toList());
        assertTrue(FriendlyChoices.regionFallsBack(own, all, none));
    }
}
