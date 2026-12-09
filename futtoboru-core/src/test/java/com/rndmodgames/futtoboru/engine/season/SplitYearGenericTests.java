package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagueManifest;
import com.rndmodgames.futtoboru.engine.foreign.ForeignLeagues;

/** ARG67-02 (D80): a fictional country with a split block splits by the same rules, no country literal. */
class SplitYearGenericTests {

    private static final String LEAGUE = "testland-liga";
    private List<ForeignLeagueManifest.Entry> saved;

    private static Field field() throws ReflectiveOperationException {
        Field f = ForeignLeagueManifest.class.getDeclaredField("main");
        f.setAccessible(true);
        return f;
    }

    @BeforeEach
    void addTestland() throws ReflectiveOperationException {
        saved = ForeignLeagueManifest.entries();
        List<ForeignLeagueManifest.Entry> all = new ArrayList<>(saved);
        all.addAll(ForeignLeagueManifest.load("foreign-test/testland-split.json"));
        field().set(null, all);
    }

    @AfterEach
    void restore() throws ReflectiveOperationException {
        field().set(null, saved);
    }

    @Test
    void aFictionalCountrySplitsFromItsOwnYear() {
        League liga = new League();
        liga.setDataId(LEAGUE);
        assertFalse(SplitYear.splits(liga, 1959));
        assertTrue(SplitYear.splits(liga, 1960));
        assertEquals("testland-apertura", SplitYear.metroId(LEAGUE, 1962));
        assertEquals("testland-clausura", SplitYear.nacionalId(LEAGUE, 1962));
        assertNull(SplitYear.nacionalId(LEAGUE, 1959));
        assertEquals(3, SplitYear.zones(LEAGUE, 1962));
        assertEquals(-1, SplitYear.zones(LEAGUE, 1959));
    }

    @Test
    void theSplitBlockCarriesGroundAndPrintedOpenings() {
        ForeignLeagues.Split s = ForeignLeagues.split(LEAGUE, 1961);
        assertNotNull(s);
        assertEquals("testland-fc", s.finalGroundClub());
        assertEquals(8, s.secondClubs());
        LocalDate printed = s.firstOpening(1961);
        assertEquals(DayOfWeek.SUNDAY, printed.getDayOfWeek());
        assertEquals(3, printed.getMonthValue());
        assertEquals(2, s.firstOpening(1962).getMonthValue());
        assertEquals(DayOfWeek.SUNDAY, s.secondOpening(1962).getDayOfWeek());
    }
}
