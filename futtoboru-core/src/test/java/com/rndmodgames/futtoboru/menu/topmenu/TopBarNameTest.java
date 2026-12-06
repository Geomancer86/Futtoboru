package com.rndmodgames.futtoboru.menu.topmenu;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Person;

/** U-20 polish: the top bar shows the manager's whole name under the club ("Test Manager", not "Test"). */
class TopBarNameTest {

    @Test
    void firstAndLastName() {
        assertEquals("Test Manager", MainGameMenuTable.fullName(person("Test", "Manager")));
        assertEquals("Test", MainGameMenuTable.fullName(person("Test", null)));
        assertEquals("Manager", MainGameMenuTable.fullName(person(null, "Manager")));
        assertNull(MainGameMenuTable.fullName(person(null, " ")));
        assertNull(MainGameMenuTable.fullName(null));
    }

    /** FIX-ARG-MATCHDAY: a long opponent ends in "..." in the next-fixture fact, cut at a word */
    @Test
    void longOpponentNamesAreCutAtAWord() {
        assertEquals("Accrington", MainGameMenuTable.barName("Accrington"));
        assertEquals("Preston North End", MainGameMenuTable.barName("Preston North End"));
        assertEquals("Buenos Aires English...", MainGameMenuTable.barName("Buenos Aires English High School"));
        assertEquals("Buenos Aires and...", MainGameMenuTable.barName("Buenos Aires and Rosario Railway"));
        assertNull(MainGameMenuTable.barName(null));
    }

    private static Person person(String name, String lastname) {
        Person p = new Person();
        p.setName(name);
        p.setLastname(lastname);
        return p;
    }
}
