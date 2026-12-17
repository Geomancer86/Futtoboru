package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.national.NationalMatchScreenTable;

/** FIX-NATREV-A: club letters, balanced XI, dated identity and names, venues of friendlies. */
class NatrevAFixesTests extends BaseTest {

    @AfterEach
    void clear() {
        EraRules.useGame(null);
    }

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

    @Test
    void everySideIsBalancedByLineWithNoQuotaRow() {
        Club c = new Club("C");
        c.setId(1L);
        long id = 1;
        for (int i = 0; i < 4; i++) { // the keepers are the best men
            c.getPlayers().add(man(id++, Position.GOALKEEPER, 15f + i * 0.1f));
        }
        for (int i = 0; i < 8; i++) {
            c.getPlayers().add(man(id++, Position.FULL_BACK, 10f + i * 0.1f));
        }
        for (int i = 0; i < 6; i++) {
            c.getPlayers().add(man(id++, Position.HALF_BACK, 10f + i * 0.1f));
        }
        for (int i = 0; i < 6; i++) {
            c.getPlayers().add(man(id++, Position.CENTRE_FORWARD, 10f + i * 0.1f));
        }
        LocalDate day = LocalDate.of(1966, 6, 1);
        NationalSelection.Params p = new NationalSelection.Params(16, 0, null, 0, null);
        NationalSelection.Squad squad = NationalSelection.choose(List.of(c), "england", day, p, x -> false);
        assertEquals(16, squad.men().size());
        assertEquals(2, squad.men().stream().filter(m -> m.player().getPosition() == Position.GOALKEEPER).count());
        List<NationalSelection.Chosen> xi = squad.xi(11);
        assertEquals(11, xi.size());
        assertEquals(1, xi.stream().filter(m -> m.player().getPosition() == Position.GOALKEEPER).count(), "one keeper");
        assertEquals(4, xi.stream().filter(m -> m.player().getPosition() == Position.FULL_BACK).count());
    }

    @Test
    void aSquadOfElevenKeepsTheStandardShape() {
        Club c = new Club("C");
        c.setId(1L);
        long id = 1;
        for (int i = 0; i < 3; i++) {
            c.getPlayers().add(man(id++, Position.GOALKEEPER, 15f + i * 0.1f));
        }
        for (int i = 0; i < 12; i++) {
            c.getPlayers().add(man(id++, i < 5 ? Position.FULL_BACK : i < 9 ? Position.HALF_BACK : Position.CENTRE_FORWARD,
                    10f + i * 0.1f));
        }
        NationalSelection.Params p = new NationalSelection.Params(11, 0, null, 0, null);
        NationalSelection.Squad s = NationalSelection.choose(List.of(c), "england", LocalDate.of(1966, 6, 1), p,
                x -> false);
        assertEquals(1, s.men().stream().filter(m -> m.player().getPosition() == Position.GOALKEEPER).count());
    }

    @Test
    void aClublessNationalManagerGetsNoClubDrawLetters() {
        EngineTestWorld world = new EngineTestWorld(application, 4);
        MessageManager messages = world.engine.getMessageManager();
        EngineTestWorld.Cup cup = world.cup(world.clubs);
        assertNotNull(messages.createCupDrawMessage(cup.competition, cup.edition, 1, "First Round"));
        if (world.game.getOwner() == null) {
            Person owner = new Person();
            owner.setId(900L);
            owner.setName("Test");
            owner.setLastname("Manager");
            world.game.setOwner(owner);
        }
        NationalJob.appoint(world.game, "england", LocalDate.of(1966, 6, 1), true, null);
        assertTrue(NationalJob.deskOnly(world.game));
        assertNull(messages.createCupDrawMessage(cup.competition, cup.edition, 1, "First Round"));
        assertNull(messages.createCupDrawResultMessage(cup.competition, world.clubs.get(0), world.clubs.get(1), null,
                "First Round"));
    }

    @Test
    void aNationalSideStartsOnItsDatedIdentity() {
        Tactic t = NationalMatchScreenTable.startTactic(null, "england", LocalDate.of(1966, 3, 1));
        assertNotNull(t, "England 1966 has an identity row");
        assertTrue(t.getName().contains("England"), t.getName());
        assertNull(NationalMatchScreenTable.startTactic(null, "england", LocalDate.of(1930, 3, 1)),
                "no row: the era default");
        Tactic own = new Tactic(null, "mine", null, LocalDateTime.of(1966, 3, 1, 0, 0));
        SaveGame none = new SaveGame();
        NationalSideState state = NationalSideState.of(none, "england");
        state.setTactic(own);
        assertEquals("mine", NationalMatchScreenTable.startTactic(state, "england", LocalDate.of(1966, 3, 1)).getName());
    }

    @Test
    void friendliesAreHeldAtTheHomeSidesGround() {
        assertEquals("Wembley Stadium", CallUps.groundOf("england"));
        assertFalse(CallUps.groundOf("republic-of-ireland").isBlank());
    }

    @Test
    void theIfaSideIsNorthernIrelandIn1965() {
        SaveGame g = new SaveGame();
        g.setGameDate(LocalDateTime.of(1965, 10, 1, 0, 0));
        EraRules.useGame(g);
        assertEquals("Northern Ireland", CallUps.countryName("ireland"));
        assertEquals("Republic of Ireland", CallUps.countryName("republic-of-ireland"));
        g.setGameDate(LocalDateTime.of(1890, 3, 1, 0, 0));
        assertEquals("Ireland", CallUps.countryName("ireland"));
        // NATREV-11: the side kept the name until FIFA ruled in 1953, long after partition
        g.setGameDate(LocalDate.of(1938, 11, 16).atStartOfDay());
        assertEquals("Ireland", CallUps.countryName("ireland"));
        assertEquals("Eire", CallUps.countryName("republic-of-ireland"));
        g.setGameDate(LocalDate.of(1954, 10, 2).atStartOfDay());
        assertEquals("Northern Ireland", CallUps.countryName("ireland"));
        assertEquals("Republic of Ireland", CallUps.countryName("republic-of-ireland"));
    }
}
