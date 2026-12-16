package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.StateSpan;

/**
 * W65-15 (WORLD_1965 Q2): a club keeps its modern country (the place) and plays for the historical state standing for
 * it on the day; {@code stateHistory} settles the two Germanies; nothing changes before 1918 or for England.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class ClubStateTests {

    private static final Map<String, Country> BY_ID = new LinkedHashMap<>();

    private static final LocalDate Y1888 = LocalDate.of(1888, 9, 8);
    private static final LocalDate Y1965 = LocalDate.of(1965, 8, 21);
    private static final LocalDate Y1995 = LocalDate.of(1995, 8, 1);

    @BeforeAll
    static void load() {
        GameData data = GameData.loadDefault();
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        List<Country> all = new ArrayList<>();
        for (DataRecord r : data.all(GameData.COUNTRY)) {
            Country c = new Country();
            c.setDataId(r.id());
            c.setCommonName(r.str("name"));
            StatesByDate.dateFrom(c, r, data);
            BY_ID.put(r.id(), c);
            all.add(c);
        }
        StatesByDate.linkPredecessors(all);
    }

    private static Country c(String id) {
        Country c = BY_ID.get(id);
        assertNotNull(c, id);
        return c;
    }

    private static Club club(String name, String country, StateSpan... history) {
        Club club = new Club();
        club.setName(name);
        club.setCountry(c(country));
        club.setStateHistory(history.length == 0 ? null : new ArrayList<>(Arrays.asList(history)));
        return club;
    }

    @Test
    void kyivClubIsSovietIn1965AndUkrainianIn1995() {
        Club kyiv = club("Dynamo Kyiv", "ukraine");
        assertSame(c("soviet-union"), StatesByDate.stateOf(kyiv, Y1965));
        assertSame(c("ukraine"), StatesByDate.stateOf(kyiv, Y1995));
        assertSame(c("ukraine"), StatesByDate.stateOf(kyiv, Y1888), "before the USSR the place stands");
        assertSame(c("ukraine"), kyiv.getCountry(), "the record keeps its modern country");
        assertEquals("Soviet Union", StatesByDate.countryNameOf(kyiv, Y1965));
        assertEquals("Dynamo Kyiv (Soviet Union)", StatesByDate.displayName(kyiv, Y1965));
        assertEquals("Dynamo Kyiv", StatesByDate.displayName(kyiv, Y1995));
    }

    @Test
    void croatianClubIsYugoslavIn1965() {
        Club zagreb = club("Dinamo Zagreb", "croatia");
        assertSame(c("yugoslavia"), StatesByDate.stateOf(zagreb, Y1965));
        assertSame(c("croatia"), StatesByDate.stateOf(zagreb, LocalDate.of(1918, 11, 30)), "the day before 1918-12-01");
        assertSame(c("croatia"), StatesByDate.stateOf(zagreb, Y1995));
    }

    @Test
    void germanClubIsWestGermanUnlessItsStateHistorySaysEast() {
        Club west = club("Borussia Dortmund", "germany");
        assertSame(c("west-germany"), StatesByDate.stateOf(west, Y1965));
        assertSame(c("germany"), StatesByDate.stateOf(west, Y1995));
        assertSame(c("germany"), StatesByDate.stateOf(west, LocalDate.of(1938, 6, 4)));
        Club east = club("Dynamo Dresden", "germany", new StateSpan("1949-10-07", "1990-10-02", "east-germany"));
        assertSame(c("east-germany"), StatesByDate.stateOf(east, Y1965));
        assertSame(c("west-germany"), StatesByDate.stateOf(east, LocalDate.of(1949, 6, 1)),
                "before the GDR the spell does not cover the day: the default holds");
        assertSame(c("germany"), StatesByDate.stateOf(east, Y1995));
        assertEquals("Dynamo Dresden (East Germany)", StatesByDate.displayName(east, Y1965));
    }

    @Test
    void englandAndPre1918DatesUnchanged() {
        Club villa = club("Aston Villa", "england");
        assertSame(c("england"), StatesByDate.stateOf(villa, Y1965));
        assertSame(c("england"), StatesByDate.stateOf(villa, Y1888));
        assertEquals(c("england").getCommonName(), StatesByDate.countryNameOf(villa, Y1965));
        assertEquals("Aston Villa", StatesByDate.displayName(villa, Y1965));
        Club belfast = club("Linfield", "ireland");
        assertEquals("Ireland", StatesByDate.countryNameOf(belfast, Y1965), "own country: its common name as before");
        assertSame(c("russia"), StatesByDate.stateOf(club("Moscow side", "russia"), Y1888));
        assertSame(c("germany"), StatesByDate.stateOf(club("Berlin side", "germany"), null));
        assertNull(StatesByDate.stateOf(null, Y1965));
    }

    @Test
    void predecessorsAreLinkedFromSuccessors() {
        assertEquals(Arrays.asList(c("soviet-union")), c("ukraine").getPredecessors());
        assertEquals(2, c("germany").getPredecessors().size());
        assertTrue(c("england").getPredecessors().isEmpty());
    }
}
