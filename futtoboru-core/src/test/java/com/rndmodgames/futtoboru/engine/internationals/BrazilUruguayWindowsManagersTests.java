package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-D-BRURU2 (D88): Brazil and Uruguay windows drawn round printed match dates, and real managers 1950-89. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class BrazilUruguayWindowsManagersTests extends BaseTest {

    private static final NationalData N = NationalData.of(GameData.loadDefault());

    @Test
    void brazilHasAWindowRoundSevenAugust1968AndZagalloInJune1970() {
        assertTrue(!N.windows("cbd", LocalDate.of(1968, 8, 7)).isEmpty(), "the 7-11 Aug 1968 friendlies v Argentina");
        assertTrue(!N.windows("cbd", LocalDate.of(1970, 6, 10)).isEmpty(), "the 1970 World Cup");
        assertEquals("Mario Zagallo", N.selection("brazil", LocalDate.of(1970, 6, 10)).person());
        assertEquals("Aymore Moreira", N.selection("brazil", LocalDate.of(1968, 6, 20)).person());
        assertEquals("Yustrich", N.selection("brazil", LocalDate.of(1968, 12, 19)).person());
        assertEquals("Tele Santana", N.selection("brazil", LocalDate.of(1982, 6, 20)).person());
        assertEquals("Sebastiao Lazaroni", N.selection("brazil", LocalDate.of(1989, 7, 1)).person());
    }

    @Test
    void uruguayHasManagersIn1966And1980AndAWindowInJuly1967() {
        assertEquals("Ondino Viera", N.selection("uruguay", LocalDate.of(1966, 7, 15)).person());
        assertEquals("Roque Gaston Maspoli", N.selection("uruguay", LocalDate.of(1980, 6, 1)).person());
        assertEquals("Juan Eduardo Hohberg", N.selection("uruguay", LocalDate.of(1970, 6, 14)).person());
        assertTrue(!N.windows("auf", LocalDate.of(1967, 7, 1)).isEmpty(), "Copa Rio Branco, 25 Jun-1 Jul 1967");
    }

    @Test
    void conflictingManagerYearsAreTheirOwnRows() {
        assertEquals("selection-uruguay-1975-rodriguez", N.selection("uruguay", LocalDate.of(1976, 1, 1)).id());
        assertEquals("selection-brazil-1968-yustrich", N.selection("brazil", LocalDate.of(1968, 12, 19)).id());
        assertNotNull(N.selection("uruguay", LocalDate.of(1995, 1, 1)));
    }
}
