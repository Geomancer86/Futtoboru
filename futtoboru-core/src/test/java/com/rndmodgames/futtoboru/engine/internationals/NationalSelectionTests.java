package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-04: one selector; N, per-club cap and quota come from the row, the XI from the squad. */
class NationalSelectionTests extends BaseTest {

    private static final LocalDate DAY = LocalDate.of(1966, 6, 1);

    private static Player man(long id, Position pos, float level) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("L" + id);
        Country c = new Country();
        c.setDataId("england");
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(pos);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    private static Club club(long id, int n, Position pos, float base) {
        Club c = new Club("C" + id);
        c.setId(id);
        for (int i = 0; i < n; i++) {
            c.getPlayers().add(man(id * 100 + i, pos, base + i * 0.1f));
        }
        return c;
    }

    @Test
    void sizeAndPerClubCapFollowTheParams() {
        List<Club> clubs = List.of(club(1, 10, Position.HALF_BACK, 15f), club(2, 10, Position.HALF_BACK, 12f));
        NationalSelection.Params p = new NationalSelection.Params(8, 3, null, 0, null);
        NationalSelection.Squad s = NationalSelection.choose(clubs, "england", DAY, p, x -> false);
        assertEquals(6, s.men().size(), "two clubs at 3 each fill only 6 of 8");
        assertEquals(3, s.men().stream().filter(c -> c.club() == clubs.get(0)).count());
        assertEquals(s.men().subList(0, 5), s.xi(5), "the XI is the best of the squad");
    }

    @Test
    void quotaTakesItsLinesFirstAndNoCapMeansNone() {
        Club a = club(1, 6, Position.HALF_BACK, 15f);
        Club gk = club(2, 3, Position.GOALKEEPER, 9f);
        NationalSelection.Params p = new NationalSelection.Params(5, 0, new int[] { 2, 0, 0, 0 }, 0, null);
        NationalSelection.Squad s = NationalSelection.choose(List.of(a, gk), "england", DAY, p, x -> false);
        assertEquals(5, s.men().size());
        assertEquals(2, s.men().stream().filter(c -> c.club() == gk).count(), "the goal quota is met first");
    }

    @Test
    void rowsGiveTheKindsSizeAndTheTournamentKeepsNoCapUnlessNamed() {
        NationalData.SelectionRules rules = new NationalData.SelectionRules(List.of(), 3,
                Map.of("home-championship", 11), null, List.of(), false, 0, null, false, 0, false);
        NationalSelection.Params home = NationalSelection.Params.of(rules, "home-championship", 9, 3, null, 0.5);
        assertEquals(11, home.size());
        assertEquals(3, home.perClub());
        NationalSelection.Params cup = NationalSelection.Params.of(rules, "finals", 22, 0, new int[] { 3, 7, 6, 6 }, 0);
        assertEquals(22, cup.size());
        assertEquals(0, cup.perClub());
        assertEquals(4, cup.quota().length);
    }
}
