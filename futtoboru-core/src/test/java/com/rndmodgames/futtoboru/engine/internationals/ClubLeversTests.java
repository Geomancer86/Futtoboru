package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-22 (D88): the club levers. The decision follows the man's importance and the fixture's weight and the body's
 * release rule; the player's club asks and gets an answer; an AI club's ask reaches a player national manager; a man
 * hurt with his country is told to his club and returns tired.
 */
class ClubLeversTests extends BaseTest {

    private static final LocalDate OVAL = LocalDate.of(1889, 4, 13);
    private static final CallUps.Fixture FIXTURE = new CallUps.Fixture("hc-1889-04-13-england-v-scotland", OVAL,
            "england", "scotland", "Kennington Oval, London", "British Home Championship 1888-89");

    private static final class Letters extends MessageManager {
        final List<Message> got = new ArrayList<>();

        Letters() {
            super(null);
        }

        @Override
        public void deliverMessage(Message message) {
            got.add(message);
        }
    }

    private static Player scot(long id, float level) {
        Country c = new Country();
        c.setDataId("scotland");
        c.setCommonName("Scotland");
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname("Scot" + id);
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        p.setCallUp(OVAL.atStartOfDay(), FIXTURE.id());
        return p;
    }

    private static SaveGame game(Club mine, Club other) {
        SaveGame game = new SaveGame();
        Person owner = new Person();
        owner.setId(1L);
        owner.setCurrentClubId(mine.getId());
        game.setOwner(owner);
        game.setAllClubs(new ArrayList<>(List.of(mine, other)));
        game.setGameDate(OVAL.minusDays(5).atStartOfDay());
        return game;
    }

    @Test
    void decisionFollowsImportanceWeightAndTheBodysRule() {
        assertEquals(ClubLevers.GRANTED, ClubLevers.decide(1.0, ClubLevers.WEIGHT_FRIENDLY, false));
        assertEquals(ClubLevers.REFUSED, ClubLevers.decide(1.0, ClubLevers.WEIGHT_OTHER, false));
        assertEquals(ClubLevers.OBLIGED, ClubLevers.decide(0.1, ClubLevers.WEIGHT_TOUR, true));
    }

    @Test
    void theClubsAskIsAnsweredAndAGrantedManStaysHome() {
        Club mine = new Club("Mine");
        mine.setId(1L);
        Club other = new Club("Other");
        other.setId(2L);
        Player p = scot(150, 11f); // a weak man: the selectors can do without him
        mine.getPlayers().add(p);
        SaveGame game = game(mine, other);
        Letters letters = new Letters();
        assertTrue(ClubLevers.canAsk(game, p));
        String state = ClubLevers.ask(game, p, OVAL.minusDays(5), letters);
        assertNotNull(state);
        assertEquals(1, letters.got.size());
        assertEquals(ClubLevers.MSG_REPLY, letters.got.get(0).getMessageType());
        assertNull(ClubLevers.ask(game, p, OVAL.minusDays(5), letters), "one ask per call-up");
        if (ClubLevers.GRANTED.equals(state)) {
            assertNull(p.getCallUpMatch());
        } else {
            assertEquals(FIXTURE.id(), p.getCallUpMatch());
        }
    }

    @Test
    void anAiClubsAskReachesAPlayerNationalManagerWhoAnswersIt() {
        Club mine = new Club("Mine");
        mine.setId(1L);
        Club other = new Club("Other");
        other.setId(2L);
        for (int i = 0; i < 40; i++) {
            other.getPlayers().add(scot(200 + i, 15f));
        }
        SaveGame game = game(mine, other);
        game.setNationalPost(new NationalPost("scotland", OVAL.minusYears(1)));
        Letters letters = new Letters();
        ClubLevers.daily(game, OVAL.minusDays(5).atStartOfDay(), RandomSource.seeded(7L), letters);
        List<Message> asks = letters.got.stream().filter(m -> ClubLevers.MSG_ASK.equals(m.getMessageType())).toList();
        assertTrue(!asks.isEmpty(), "some AI club asks the player's side");
        Player man = ClubLevers.playerOf(game, asks.get(0).getActionData());
        assertNotNull(man);
        assertEquals(ClubLevers.ASKED, man.getSpareAsk());
        assertEquals(ClubLevers.GRANTED, ClubLevers.answer(man, true));
        assertNull(man.getCallUpMatch());
    }

    @Test
    void aManHurtWithHisCountryTellsHisClubAndReturnsTired() {
        Club mine = new Club("Mine");
        mine.setId(1L);
        Club other = new Club("Other");
        other.setId(2L);
        List<Player> xi = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            Player p = scot(300 + i, 15f);
            mine.getPlayers().add(p);
            xi.add(p);
        }
        SaveGame game = game(mine, other);
        Letters letters = new Letters();
        ClubLevers.afterMatch(game, RandomSource.seeded(3L), FIXTURE, xi, List.of(), letters);
        assertTrue(xi.stream().allMatch(p -> p.getFatigue() != null && p.getFatigue() > 30));
        long hurt = xi.stream().filter(p -> p.getInjury() != null).count();
        assertTrue(hurt > 0, "some man is hurt");
        assertEquals(hurt, letters.got.stream().filter(m -> ClubLevers.MSG_INJURY.equals(m.getMessageType())).count());
    }
}
