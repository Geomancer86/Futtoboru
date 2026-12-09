package com.rndmodgames.futtoboru.system.newgame;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;

/**
 * FIX-CARRYOVER: the men the committee engaged while it finished the save's season are told apart from the save's own
 * (by person identity, the objects the carry-over moves), and the result carries them.
 */
class CarryOverSeasonEndSigningsTests {

    private static Player man(long id, String last) {
        Person person = new Person();
        person.setId(id);
        person.setLastname(last);
        Player p = new Player();
        p.setPerson(person);
        return p;
    }

    @Test
    void theMenWhoJoinedSinceAreTheOnesNotInTheSquadBefore() {
        Club club = new Club();
        Player dewhurst = man(361, "Dewhurst");
        Player ross = man(374, "Ross");
        club.setPlayers(new ArrayList<>(List.of(dewhurst, ross)));
        Set<Person> before = CareerCarryOver.menOf(club);

        club.getPlayers().remove(ross); // his engagement ended at the rollover
        Player suter = man(434, "Suter");
        club.getPlayers().add(suter); // the committee filled the squad
        dewhurst.getPerson().setId(1_000_123L); // renumbered by the carry-over: still the same man

        assertEquals(List.of(434L), CareerCarryOver.joinedSince(before, club));
    }

    @Test
    void aSameNamedOtherPersonIsANewMan() {
        Club club = new Club();
        club.setPlayers(new ArrayList<>(List.of(man(1, "Graham"))));
        Set<Person> before = CareerCarryOver.menOf(club);
        club.getPlayers().add(man(1, "Graham")); // equal fields, another object
        assertEquals(1, CareerCarryOver.joinedSince(before, club).size());
    }

    @Test
    void theResultCarriesTheSigningsAndDefaultsToNone() {
        CareerCarryOver.Result r = new CareerCarryOver.Result(null, null, Map.of(), List.of(), List.of(), List.of(), 0);
        assertTrue(r.seasonEndSignings().isEmpty());
        assertEquals(List.of(7L, 8L), r.withSeasonEndSignings(List.of(7L, 8L)).seasonEndSignings());
    }
}
