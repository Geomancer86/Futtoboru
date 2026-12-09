package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-15: the national manager's pool: every eligible man (the weak too), the filters, the watch list, a named squad
 * and XI the next international uses (a man he names who would never be picked by the selectors is called up), the
 * squad size from the dated row, and the selectors filling the gaps.
 */
class NationalPoolTests extends BaseTest {

    private static final LocalDate OVAL = LocalDate.of(1889, 4, 13);
    private static final CallUps.Fixture ENG_SCO = new CallUps.Fixture("hc-1889-04-13-england-v-scotland", OVAL,
            "england", "scotland", "Kennington Oval, London", "British Home Championship 1888-89");
    private static final Function<String, String> NAMES = id -> id;

    private static Player man(long id, Position pos, float level) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("Man" + id);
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

    /** club 1: ten plain men (level 10, ids 101..110; 101 a goalkeeper); club 2: five stars (level 16, ids 201..205) */
    private static SaveGame game() {
        Club plain = new Club("Plain");
        plain.setId(1L);
        for (int i = 1; i <= 10; i++) {
            plain.getPlayers().add(man(100 + i, i == 1 ? Position.GOALKEEPER : Position.HALF_BACK, 10f));
        }
        Club stars = new Club("Stars");
        stars.setId(2L);
        for (int i = 1; i <= 5; i++) {
            stars.getPlayers().add(man(200 + i, Position.CENTRE_FORWARD, 16f));
        }
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        game.setOwner(owner);
        List<Club> clubs = new ArrayList<>(List.of(plain, stars));
        game.setAllClubs(clubs);
        game.setGameDate(OVAL.minusDays(CallUps.NOTICE_DAYS + 3).atStartOfDay());
        game.setNationalPost(new NationalPost("england", OVAL.minusDays(40)));
        return game;
    }

    private static List<Long> ids(List<NationalPool.Row> rows) {
        return rows.stream().map(r -> r.player().getId()).toList();
    }

    @Test
    void thePoolHoldsEveryEligibleManBestFirstAndFilters() {
        SaveGame g = game();
        LocalDate day = OVAL.minusDays(10);
        List<NationalPool.Row> all = NationalPool.pool(g, "england", day, NationalPool.Filter.NONE);
        assertEquals(15, all.size(), "the weak men too: the selectors' cut does not apply");
        assertTrue(ids(all).subList(0, 5).stream().allMatch(id -> id > 200), "the stars come first");
        assertTrue(all.get(0).band() > all.get(14).band(), "his words follow his ability");
        assertTrue(all.get(0).rating().seen());

        NationalPool.Filter keepers = new NationalPool.Filter(Position.Line.GOAL, null, NationalPool.AgeBand.ANY, false,
                false);
        assertEquals(List.of(101L), ids(NationalPool.pool(g, "england", day, keepers)));
        NationalPool.Filter ofStars = new NationalPool.Filter(null, 2L, NationalPool.AgeBand.ANY, false, false);
        assertEquals(5, NationalPool.pool(g, "england", day, ofStars).size());

        assertTrue(NationalPool.toggleWatch(g, "england", 105L));
        NationalPool.Filter watched = new NationalPool.Filter(null, null, NationalPool.AgeBand.ANY, false, true);
        List<NationalPool.Row> w = NationalPool.pool(g, "england", day, watched);
        assertEquals(List.of(105L), ids(w));
        assertTrue(w.get(0).watched());
        assertTrue(w.get(0).rating().hi() - w.get(0).rating().lo()
                <= NationalPool.pool(g, "england", day, NationalPool.Filter.NONE).stream()
                        .filter(r -> r.player().getId() == 106L).findFirst().orElseThrow().rating().hi()
                        - NationalPool.pool(g, "england", day, NationalPool.Filter.NONE).stream()
                                .filter(r -> r.player().getId() == 106L).findFirst().orElseThrow().rating().lo(),
                "a man he has watched is seen closer than one he has not");
        assertFalse(NationalPool.toggleWatch(g, "england", 105L));
        assertTrue(NationalPool.pool(g, "england", day, watched).isEmpty());
    }

    @Test
    void theSquadSizeComesFromTheDatedRow() {
        assertEquals(11, NationalPool.squadSize("england", ENG_SCO, OVAL));
    }

    @Test
    void theNamedMenAreCalledUpAndTheSelectorsFillTheRest() {
        SaveGame g = game();
        int size = NationalPool.squadSize("england", ENG_SCO, OVAL);
        assertTrue(NationalPool.toggleSquad(g, "england", 108L, size));
        assertTrue(NationalPool.toggleSquad(g, "england", 107L, size));
        assertTrue(NationalPool.toggleSquad(g, "england", 109L, size));
        assertEquals(List.of(108L, 107L, 109L), NationalSideState.peek(g, "england").xi(), "the first named make the XI");
        assertFalse(NationalPool.toggleXi(g, "england", 109L), "out of the XI to the bench");
        assertTrue(NationalPool.toggleXi(g, "england", 109L));
        assertFalse(NationalPool.toggleXi(g, "england", 101L), "an unnamed man is not in the XI");

        g.setGameDate(OVAL.minusDays(CallUps.NOTICE_DAYS).atStartOfDay());
        CallUps.daily(g, g.getGameDate(), null, List.of(ENG_SCO), NAMES);
        List<Long> called = new ArrayList<>();
        for (Club c : g.getAllClubs()) {
            for (Player p : c.getPlayers()) {
                if (ENG_SCO.id().equals(p.getCallUpMatch())) {
                    called.add(p.getId());
                }
            }
        }
        assertTrue(called.containsAll(List.of(107L, 108L, 109L)), "the plain men he named go, though the selectors would not");
        assertFalse(called.contains(110L), "an unnamed plain man does not");
        assertTrue(called.stream().anyMatch(id -> id > 200), "the selectors fill the squad with their men");
        assertTrue(called.size() <= size);

        NationalDesk desk = NationalDesk.of(g, g.getGameDate().toLocalDate(), List.of(ENG_SCO));
        assertEquals(called.size(), desk.squad().size(), "the desk shows the squad named");

        NationalSelection.Squad picked = NationalPool.order(g, "england", new NationalSelection.Squad(List.of(
                new NationalSelection.Chosen(g.getAllClubs().get(1).getPlayers().get(0), g.getAllClubs().get(1)),
                new NationalSelection.Chosen(g.getAllClubs().get(0).getPlayers().get(7), g.getAllClubs().get(0)))));
        assertEquals(108L, picked.men().get(0).player().getId(), "his XI plays first");
    }

    @Test
    void droppingAManTakesHimOutOfSquadAndXi() {
        SaveGame g = game();
        NationalPool.toggleSquad(g, "england", 108L, 11);
        assertFalse(NationalPool.toggleSquad(g, "england", 108L, 11));
        assertTrue(NationalSideState.peek(g, "england").squad().isEmpty());
        assertTrue(NationalSideState.peek(g, "england").xi().isEmpty());
        assertFalse(NationalPool.toggleSquad(g, "england", 108L, 0), "a full squad takes no one more");
        assertNull(NationalSideState.peek(g, "scotland"));
        assertNotNull(NationalSideState.of(g, "scotland"));
    }
}
