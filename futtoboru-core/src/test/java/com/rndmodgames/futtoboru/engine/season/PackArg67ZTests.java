package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues.Split;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * PACK-ARG67Z (D85): the 1967 and 1969 Metropolitano zones are the printed ones (staged RB3-ARG67R / RB3-ARG69R), the
 * knock-out days and grounds of 1967-69 are data, and a Primera B season ends on its sourced last day.
 */
@Tag("slow") // D111: 6 s, over the 2 s of a per-merge test
class PackArg67ZTests {

    private static Split split(int year) {
        return ForeignLeagues.split(ForeignLeagues.ARGENTINA, year);
    }

    @Test
    void the1967And1969ZonesAreThePrintedLists() {
        for (int year : new int[] { 1967, 1969 }) {
            Split.Stage zones = split(year).first(year, Split.ZONES);
            assertEquals(2, zones.members().size(), "two printed zones " + year);
            assertEquals(11, zones.members().get(0).size());
            assertEquals(11, zones.members().get(1).size());
        }
        assertEquals("racing-club-avellaneda", split(1967).first(1967, Split.ZONES).members().get(0).get(0));
        assertEquals("boca-juniors", split(1969).first(1969, Split.ZONES).members().get(0).get(0));
    }

    @Test
    void theKnockOutDaysAndGroundsAreDataAndTheTieRuleIsThePrintedOne() {
        Split.Stage semis = split(1968).first(1968, Split.SEMI_FINALS);
        assertEquals(List.of("07-31", "08-01"), semis.days());
        assertEquals("racing-club-avellaneda", semis.groundOf(0));
        assertEquals("racing-club-avellaneda", semis.groundOf(1));
        Split.Stage fin = split(1968).first(1968, Split.FINAL);
        assertEquals("08-04", fin.dayOf(0));
        assertEquals("river-plate-buenos-aires", fin.groundOf(0));
        assertEquals("extra-time+penalties", fin.tie(), "the 1968 final went to extra time");
        assertNull(split(1967).first(1967, Split.SEMI_FINALS).groundOf(0), "1967: the first semi-final's ground is not printed");
        assertEquals("boca-juniors", split(1967).first(1967, Split.SEMI_FINALS).groundOf(1));
        assertEquals("san-lorenzo-de-almagro", split(1967).first(1967, Split.FINAL).groundOf(0));
        assertEquals("racing-club-avellaneda", split(1969).first(1969, Split.FINAL).groundOf(0));
        assertNull(split(1968).first(1968, Split.FINAL).groundOf(1));
    }

    @Test
    void aPrimeraBSeasonEndsOnItsSourcedLastDayNotTheCalendarsDecember() {
        GameData data = GameData.loadDefault();
        LocalDateTime start = LocalDateTime.of(1968, 3, 9, 15, 0);
        LocalDateTime december = LocalDateTime.of(1968, 12, 15, 23, 0);
        assertEquals(LocalDate.of(1968, 7, 14).atTime(23, 0),
                LeagueFormat.endOf(data, "argentine-primera-b", 1968, start, december));
        assertEquals(december, LeagueFormat.endOf(data, "argentine-primera-b", 1969, start, december), "no dated block: the calendar's");
    }

    @Test
    void primeraBSendsThreeDownAndTakesOneUpFromPrimeraCEachYear1967To1970() {
        GameData data = GameData.loadDefault();
        for (int year = 1967; year <= 1970; year++) {
            PyramidSeason.Link link = null;
            for (PyramidSeason.Link l : Pyramids.read(data.all(GameData.PYRAMID)).get("argentina-afa").links()) {
                if (l.holdsIn(year) && l.upper() != null && l.upper() == 2 && l.lower() != null && l.lower() == 3) {
                    link = l;
                }
            }
            assertEquals(1, link.up().get(0).count().intValue(), "up " + year);
            assertEquals(3, link.down().get(0).count().intValue(), "down " + year);
        }
    }
}
