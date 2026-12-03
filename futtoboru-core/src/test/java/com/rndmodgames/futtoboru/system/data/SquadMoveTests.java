package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.system.DatabaseLoader;

/** GD-PACK2: a sourced squad move registers a man for the old club until its date and the new club from it. */
class SquadMoveTests {

    private static final SquadMove MOVE = new SquadMove("a-man", "old", "new", "1892-11", "src");

    @Test
    void dateParsesYearMonthDayAndBadIsNull() {
        assertEquals(LocalDate.of(1892, 1, 1), new SquadMove("p", "a", "b", "1892", null).day());
        assertEquals(LocalDate.of(1892, 11, 1), MOVE.day());
        assertEquals(LocalDate.of(1892, 11, 5), new SquadMove("p", "a", "b", "1892-11-05", null).day());
        assertNull(new SquadMove("p", "a", "b", "soon", null).day());
        assertNull(new SquadMove("p", "a", "b", null, null).day());
    }

    @Test
    void registeredForFromUntilTheDateThenTo() {
        assertEquals("old", SquadMove.clubOn(List.of(MOVE), LocalDate.of(1892, 10, 31)));
        assertEquals("new", SquadMove.clubOn(List.of(MOVE), LocalDate.of(1892, 11, 1)));
        assertNull(SquadMove.clubOn(List.of(), LocalDate.of(1892, 11, 1)), "no move: no say");
    }

    @Test
    void anUndatedMoveCountsAsDoneFromTheStart() {
        assertEquals("new", SquadMove.clubOn(List.of(new SquadMove("p", "old", "new", null, null)),
                LocalDate.of(1890, 1, 1)));
    }

    @Test
    void theLoaderKeepsHimInOnlyTheClubHeIsRegisteredFor() {
        LocalDate start = LocalDate.of(1892, 9, 1);
        assertTrue(DatabaseLoader.registeredHere(List.of(MOVE), "old", start));
        assertFalse(DatabaseLoader.registeredHere(List.of(MOVE), "new", start));
        assertTrue(DatabaseLoader.registeredHere(List.of(MOVE), "new", LocalDate.of(1892, 12, 1)));
        assertFalse(DatabaseLoader.registeredHere(List.of(MOVE), "old", LocalDate.of(1892, 12, 1)));
        assertTrue(DatabaseLoader.registeredHere(null, "old", start), "no moves: as before");
        assertTrue(DatabaseLoader.registeredHere(List.of(MOVE), "third", start), "a third club's squad is left alone");
    }
}
